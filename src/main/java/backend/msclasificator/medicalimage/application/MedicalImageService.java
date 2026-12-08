package backend.msclasificator.medicalimage.application;

import backend.msclasificator.medicalimage.api.dto.MedicalImageCreateDTO;
import backend.msclasificator.medicalimage.api.dto.MedicalImageResponseDTO;
import backend.msclasificator.medicalimage.api.dto.MedicalImageSummaryDTO;
import backend.msclasificator.shared.api.PageRequestDTO;
import backend.msclasificator.shared.api.ApiResponse;
import backend.msclasificator.shared.api.PagedResponse;
import backend.msclasificator.shared.application.PageResult;
import backend.msclasificator.medicalimage.api.mapper.MedicalImageMapper;
import backend.msclasificator.clinicalrecord.domain.ClinicalRecord;
import backend.msclasificator.medicalimage.domain.MedicalImageType;
import backend.msclasificator.medicalimage.domain.MedicalImage;
import backend.msclasificator.clinicalrecord.application.port.out.ClinicalRecordRepository;
import backend.msclasificator.classification.application.port.out.ImageClassificationRepository;
import backend.msclasificator.medicalimage.application.port.out.MedicalImageTypeRepository;
import backend.msclasificator.medicalimage.application.port.out.MedicalImageRepository;
import backend.msclasificator.medicalimage.application.port.out.ImageFile;
import backend.msclasificator.medicalimage.application.port.out.ImageStorage;
import backend.msclasificator.medicalimage.application.port.out.StoredImage;
import backend.msclasificator.medicalimage.api.dto.MedicalImageUrlDTO;
import backend.msclasificator.medicalimage.application.exception.ImageStorageException;
import backend.msclasificator.medicalimage.application.exception.InvalidImageTypeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import backend.msclasificator.identity.application.AccessPolicy;

@Slf4j
@Service
@RequiredArgsConstructor
public class MedicalImageService {

    private final MedicalImageRepository medicalImgRepository;
    private final MedicalImageTypeRepository medicalImageTypeRepository;
    private final ImageClassificationRepository imageDiagnosticRepository;
    private final ClinicalRecordRepository clinicalRecordRepository;
    private final ImageStorage imageStorage;
    private final MedicalImageMapper medicalImgMapper;
    private final AccessPolicy accessPolicy;

    static final String NO_CURRENT_DOCTOR = "Doctor no encontrado para el usuario actual";

    private static final String DEFAULT_FOLDER = "diagnostics";

    // Vigencia de la URL firmada opcional (ADR-014)
    static final Duration URL_TTL = Duration.ofSeconds(60);

    // Tipos MIME permitidos para imágenes médicas (antes en el adaptador MinIO, ADR-012)
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/tiff",        // común en diagnósticos
            "application/dicom"  // DICOM médico
    );

    private static final long MAX_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB

    // UPLOAD
    @Transactional
    public ApiResponse<MedicalImageResponseDTO> uploadImage(ImageFile file, MedicalImageCreateDTO dto) {
        // ADR-014: solo admin y doctores modifican datos clínicos (el paciente solo los consulta)
        accessPolicy.requireClinicalWrite();
        try {
            if (file == null || file.isEmpty()) {
                return ApiResponse.error("El archivo de imagen no puede estar vacío");
            }

            MedicalImageType medicalImageType = medicalImageTypeRepository.findByIdIncludingRetired(dto.getMedicalImageTypeId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Tipo de imagen medica no encontrada con ID: " + dto.getMedicalImageTypeId()
                    ));
            // Un tipo retirado no admite imágenes nuevas (ADR-013)
            if (Boolean.FALSE.equals(medicalImageType.getActive())) {
                return ApiResponse.error("El tipo de imagen '" + medicalImageType.getName() + "' está retirado");
            }

            ClinicalRecord clinicalRecord = null;
            if (dto.getClinicalRecordId() != null) {
                clinicalRecord = clinicalRecordRepository.findById(dto.getClinicalRecordId()).filter(accessPolicy::canSeeClinicalRecord)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Clinical record no encontrado con ID: " + dto.getClinicalRecordId()
                        ));
            }

            String folder = (dto.getFolder() != null && !dto.getFolder().isBlank())
                    ? dto.getFolder()
                    : DEFAULT_FOLDER;

            validateImageType(file);
            validateImageSize(file);

            // 1. Subir al storage — si falla, no toca la BD
            String imageKey = imageStorage.upload(file, folder);
            log.info("[MedicalImageService] Imagen subida. provider={}, key={}",
                    imageStorage.providerName(), imageKey);

            // 2. Persistir en MySQL solo si el upload fue exitoso
            MedicalImage medicalImg = MedicalImage.builder()
                    .imageKey(imageKey)
                    .provider(imageStorage.providerName())
                    .contentType(file.contentType())
                    .fileSize(file.size())
                    .medicalImageType(medicalImageType)
                    .clinicalRecord(clinicalRecord)
                    .build();

            MedicalImage saved = medicalImgRepository.save(medicalImg);

            // 3. Delegar la construcción del DTO al mapper
            return ApiResponse.success(medicalImgMapper.toResponseDTO(saved), "Imagen médica subida exitosamente");

        } catch (InvalidImageTypeException ex) {
            return ApiResponse.error("Tipo de imagen no permitido: " + ex.getReceivedContentType());
        } catch (ImageStorageException ex) {
            log.error("[MedicalImageService] Error de storage [{}]: {}", ex.getProvider(), ex.getMessage());
            return ApiResponse.error("Error al subir imagen al storage: " + ex.getMessage());
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    // LECTURAS
    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<MedicalImageSummaryDTO>> findAll(PageRequestDTO pageRequest) {
        PageResult<MedicalImageSummaryDTO> page = accessPolicy.scopedPage(pageRequest.toPageQuery(), medicalImgRepository::findAll, medicalImgRepository::findByPatientId)
                .map(medicalImgMapper::toSummaryDTO);

        return ApiResponse.success(
                PagedResponse.<MedicalImageSummaryDTO>builder()
                        .content(page.content())
                        .page(page.page())
                        .size(page.size())
                        .totalElements(page.totalElements())
                        .totalPages(page.totalPages())
                        .last(page.last())
                        .build(),
                "Imágenes médicas obtenidas exitosamente"
        );
    }

    @Transactional(readOnly = true)
    public ApiResponse<Long> count() {
        return ApiResponse.success(accessPolicy.scopedCount(medicalImgRepository::count, medicalImgRepository::countByPatientId), "Total de imágenes médicas");
    }

    @Transactional(readOnly = true)
    public ApiResponse<MedicalImageResponseDTO> findById(Integer id) {
        try {
            // Por id también se ve una imagen retirada, marcada con active=false (ADR-013)
            MedicalImageResponseDTO img = medicalImgRepository.findByIdIncludingRetired(id).filter(accessPolicy::canSeeImage)
                    .map(medicalImgMapper::toResponseDTO)
                    .orElseThrow(() -> new IllegalArgumentException("Imagen médica no encontrada con ID: " + id));
            return ApiResponse.success(img, "Imagen médica obtenida exitosamente");
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<MedicalImageResponseDTO>> findByMedicalImageType(Integer medicalImageTypeId, PageRequestDTO pageRequest) {
        try {
            // Las imágenes de un tipo retirado siguen visibles (ADR-013)
            if (!medicalImageTypeRepository.existsByIdIncludingRetired(medicalImageTypeId)) {
                return ApiResponse.error("No se encontró el tipo de imagen médica con ID: " + medicalImageTypeId);
            }

            PageResult<MedicalImageResponseDTO> page = accessPolicy.scopedPage(pageRequest.toPageQuery(), q -> medicalImgRepository.findByMedicalImageTypeId(medicalImageTypeId, q),
                            (patientId, q) -> medicalImgRepository.findByMedicalImageTypeIdAndPatientId(medicalImageTypeId, patientId, q))
                    .map(medicalImgMapper::toResponseDTO);

            return ApiResponse.success(
                    PagedResponse.<MedicalImageResponseDTO>builder()
                            .content(page.content())
                            .page(page.page())
                            .size(page.size())
                            .totalElements(page.totalElements())
                            .totalPages(page.totalPages())
                            .last(page.last())
                            .build(),
                    "Imágenes médicas obtenidas exitosamente"
            );
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error("Error al obtener imágenes médicas por tipo: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<MedicalImageSummaryDTO>> findByClinicalRecord(Integer clinicalRecordId, PageRequestDTO pageRequest) {
        try {
            if (!clinicalRecordRepository.existsById(clinicalRecordId) || !accessPolicy.canSeeClinicalRecordId(clinicalRecordId)) {
                return ApiResponse.error("No se encontró el registro clínico con ID: " + clinicalRecordId);
            }

            PageResult<MedicalImageSummaryDTO> page = medicalImgRepository
                    .findByClinicalRecordId(clinicalRecordId, pageRequest.toPageQuery())
                    .map(medicalImgMapper::toSummaryDTO);

            return ApiResponse.success(
                    PagedResponse.<MedicalImageSummaryDTO>builder()
                            .content(page.content())
                            .page(page.page())
                            .size(page.size())
                            .totalElements(page.totalElements())
                            .totalPages(page.totalPages())
                            .last(page.last())
                            .build(),
                    page.isEmpty()
                            ? "No se encontraron imágenes médicas para este clinical record"
                            : "Imágenes médicas obtenidas exitosamente"
            );
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error("Error al obtener imágenes médicas por registro clínico: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<List<MedicalImageResponseDTO>> findUndiagnosedByDoctorAndMedicalImageType(Integer doctorId, Integer medicalImageTypeId) {
        try {
            // ADR-014: un doctor solo ve su propia cola; otro id se responde como inexistente
            if (!accessPolicy.canActAsDoctor(doctorId)) {
                return ApiResponse.error("Doctor no encontrado con ID: " + doctorId);
            }
            if(!medicalImageTypeRepository.existsById(medicalImageTypeId)){
                return ApiResponse.error("No se encontró el tipo de imagen médica con ID: " + medicalImageTypeId);
            }

            List<MedicalImageResponseDTO> dtos = medicalImgRepository
                    .findUndiagnosedImagesByDoctorAndMedicalImageType(doctorId, medicalImageTypeId)
                    .stream()
                    .map(medicalImgMapper::toResponseDTO)
                    .toList();

            return ApiResponse.success(dtos, "Imágenes médicas no diagnosticadas obtenidas exitosamente");
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error("Error al obtener imágenes médicas no diagnosticadas: " + ex.getMessage());
        }
    }

    // CONTENIDO Y URL TEMPORAL (ADR-014): la imagen se entrega a través de la API, nunca con URLs largas.
    // También para imágenes retiradas: su historial de clasificaciones las sigue mostrando (ADR-013).
    // Si la imagen no existe lanza IllegalArgumentException (400); si falla el storage, ImageStorageException (503).
    @Transactional(readOnly = true)
    public StoredImage openContent(Integer id) {
        MedicalImage img = findIncludingRetired(id);
        StoredImage stored = imageStorage.open(img.getImageKey());
        // El tipo guardado al subir manda si el storage no lo informa
        String contentType = stored.contentType() != null ? stored.contentType() : img.getContentType();
        return new StoredImage(stored.content(), contentType, stored.size());
    }

    @Transactional(readOnly = true)
    public ApiResponse<MedicalImageUrlDTO> temporaryUrl(Integer id) {
        try {
            MedicalImage img = findIncludingRetired(id);
            String url = imageStorage.presignedUrl(img.getImageKey(), URL_TTL);
            return ApiResponse.success(new MedicalImageUrlDTO(url, URL_TTL.getSeconds()), "URL temporal generada exitosamente");
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    // Tamaño de la cola del doctor, sin descargarla (contadores del front)
    @Transactional(readOnly = true)
    public ApiResponse<Long> countUndiagnosedByDoctorAndMedicalImageType(Integer doctorId, Integer medicalImageTypeId) {
        // ADR-014: un doctor solo ve su propia cola; otro id se responde como inexistente
        if (!accessPolicy.canActAsDoctor(doctorId)) {
            return ApiResponse.error("Doctor no encontrado con ID: " + doctorId);
        }
        if (!medicalImageTypeRepository.existsById(medicalImageTypeId)) {
            return ApiResponse.error("No se encontró el tipo de imagen médica con ID: " + medicalImageTypeId);
        }
        long pendientes = medicalImgRepository.countUndiagnosedImagesByDoctorAndMedicalImageType(doctorId, medicalImageTypeId);
        return ApiResponse.success(pendientes, "Imágenes médicas pendientes de clasificar");
    }

    // ADR-014: cola y conteo del doctor que hace la petición (rutas doctor/me)
    @Transactional(readOnly = true)
    public ApiResponse<List<MedicalImageResponseDTO>> findUndiagnosedForCurrentDoctor(Integer medicalImageTypeId) {
        return accessPolicy.currentDoctorId()
                .map(doctorId -> findUndiagnosedByDoctorAndMedicalImageType(doctorId, medicalImageTypeId))
                .orElseGet(() -> ApiResponse.error(NO_CURRENT_DOCTOR));
    }

    @Transactional(readOnly = true)
    public ApiResponse<Long> countUndiagnosedForCurrentDoctor(Integer medicalImageTypeId) {
        return accessPolicy.currentDoctorId()
                .map(doctorId -> countUndiagnosedByDoctorAndMedicalImageType(doctorId, medicalImageTypeId))
                .orElseGet(() -> ApiResponse.error(NO_CURRENT_DOCTOR));
    }

    private MedicalImage findIncludingRetired(Integer id) {
        return medicalImgRepository.findByIdIncludingRetired(id).filter(accessPolicy::canSeeImage)
                .orElseThrow(() -> new IllegalArgumentException("Imagen médica no encontrada con ID: " + id));
    }

    // DELETE — soft delete (ADR-013): la imagen se retira; su archivo en el storage y sus clasificaciones se conservan.
    // Pendiente de decisión (ADR-013): qué hacer con el archivo en el storage de una imagen retirada.
    @Transactional
    public ApiResponse<Void> delete(Integer id) {
        // ADR-014: solo admin y doctores modifican datos clínicos (el paciente solo los consulta)
        accessPolicy.requireClinicalWrite();
        try {
            MedicalImage img = medicalImgRepository.findById(id).filter(accessPolicy::canSeeImage)
                    .orElseThrow(() -> new IllegalArgumentException("Imagen médica no encontrada con ID: " + id));

            long clasificaciones = imageDiagnosticRepository.countByMedicalImageId(id);

            img.retire();
            medicalImgRepository.save(img);
            log.info("[MedicalImageService] Imagen retirada: id={}, key={} (el archivo se conserva)", id, img.getImageKey());

            if (clasificaciones == 0) {
                return ApiResponse.success("Imagen médica retirada exitosamente");
            }
            return ApiResponse.success("Imagen médica retirada. "
                    + (clasificaciones == 1 ? "Su clasificación se conserva." : "Sus " + clasificaciones + " clasificaciones se conservan."));

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    // VALIDACIONES DEL ARCHIVO (mismos mensajes que tenía el adaptador MinIO)
    private static void validateImageType(ImageFile file) {
        String contentType = file.contentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new InvalidImageTypeException(contentType != null ? contentType : "null");
        }
    }

    private static void validateImageSize(ImageFile file) {
        if (file.size() > MAX_SIZE_BYTES) {
            throw new IllegalArgumentException(
                    "La imagen excede el tamaño máximo permitido de " + (MAX_SIZE_BYTES / 1024 / 1024) + " MB"
            );
        }
    }
}
