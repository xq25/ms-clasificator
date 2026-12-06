package backend.msclasificator.doctor.application;

import backend.msclasificator.identity.application.port.out.IdentityProvider;

import backend.msclasificator.doctor.api.dto.DoctorCreateDTO;
import backend.msclasificator.doctor.api.dto.DoctorResponseDTO;
import backend.msclasificator.doctor.api.dto.DoctorSummaryDTO;
import backend.msclasificator.doctor.api.dto.DoctorUpdateDTO;
import backend.msclasificator.shared.api.PageRequestDTO;
import backend.msclasificator.shared.api.ApiResponse;
import backend.msclasificator.shared.api.PagedResponse;
import backend.msclasificator.shared.application.PageResult;
import backend.msclasificator.doctor.api.mapper.DoctorMapper;
import backend.msclasificator.doctor.domain.Doctor;
import backend.msclasificator.doctor.domain.EvaluationArea;
import backend.msclasificator.doctor.application.port.out.DoctorRepository;
import backend.msclasificator.classification.application.port.out.ImageClassificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import backend.msclasificator.identity.application.ActorDirectory;

@Service
@Transactional
public class DoctorService {

    @Autowired
    private ActorDirectory actorDirectory;

    @Autowired
    private DoctorRepository doctorRepository;

    @Autowired
    private DoctorMapper doctorMapper;

    @Autowired
    private ImageClassificationRepository imageDiagnosticRepository;

    @Autowired
    private IdentityProvider identityProvider;

    /**
     * Obtener todos los doctores
     * @return Lista de todos los doctores
     */
    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<DoctorSummaryDTO>> findAll(PageRequestDTO pageRequest) {
        PageResult<DoctorSummaryDTO> page = doctorRepository.findAll(pageRequest.toPageQuery())
                .map(doctorMapper::toSummaryDTO);

        return ApiResponse.success(
                PagedResponse.<DoctorSummaryDTO>builder()
                        .content(page.content())
                        .page(page.page())
                        .size(page.size())
                        .totalElements(page.totalElements())
                        .totalPages(page.totalPages())
                        .last(page.last())
                        .build(),
                "Doctores encontrados exitosamente"
        );
    }

    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<DoctorSummaryDTO>> searchByCode(String query, PageRequestDTO pageRequest) {
        try {
            PageResult<DoctorSummaryDTO> page = doctorRepository
                    .searchByCode(query, pageRequest.toPageQuery())
                    .map(doctorMapper::toSummaryDTO);

            return ApiResponse.success(
                    PagedResponse.<DoctorSummaryDTO>builder()
                            .content(page.content())
                            .page(page.page())
                            .size(page.size())
                            .totalElements(page.totalElements())
                            .totalPages(page.totalPages())
                            .last(page.last())
                            .build(),
                    "Resultados de búsqueda por código"
            );
        } catch (Exception ex) {
            return ApiResponse.error("Error al buscar doctores por código: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<Long> count() {
        return ApiResponse.success(doctorRepository.count(), "Total de doctores");
    }

    /**
     * Obtener un doctor por ID
     * @param id ID del doctor
     * @return Doctor encontrado
     * @throws IllegalArgumentException si el doctor no existe
     */
    @Transactional(readOnly = true)
    public ApiResponse<DoctorResponseDTO> findById(Integer id) {
        try{
            DoctorResponseDTO doctor =  doctorRepository.findById(id)
                    .map(doctorMapper::toResponseDTO)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor no encontrado con ID: " + id));

            // Si ms-security falla lanza SecurityServiceException, que GlobalExceptionHandler traduce a 503
            doctor.setUserInfo(identityProvider.getUserInfo(doctor.getUserId()));

            return ApiResponse.success(doctor, "Doctor encontrado exitosamente");
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    /**
     * Buscar un doctor por código
     * @param code Código del doctor
     * @return Doctor encontrado o null
     */
    @Transactional(readOnly = true)
    public ApiResponse<DoctorResponseDTO> findByCode(String code) {
        try{
            DoctorResponseDTO doctor =  doctorRepository.findByCode(code)
                    .map(doctorMapper::toResponseDTO)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor no encontrado con código: " + code));

            // Si ms-security falla lanza SecurityServiceException, que GlobalExceptionHandler traduce a 503
            doctor.setUserInfo(identityProvider.getUserInfo(doctor.getUserId()));

            return ApiResponse.success(doctor, "Doctor encontrado exitosamente");
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<DoctorResponseDTO> findByUserId(String userId) {
        try{
            DoctorResponseDTO doctor =  doctorRepository.findByUserId(userId)
                    .map(doctorMapper::toResponseDTO)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor no encontrado con userId: " + userId));

            // Si ms-security falla lanza SecurityServiceException, que GlobalExceptionHandler traduce a 503
            doctor.setUserInfo(identityProvider.getUserInfo(doctor.getUserId()));

            return ApiResponse.success(doctor, "Doctor encontrado exitosamente");
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    /**
     * Crear un nuevo doctor
     * @param doctorCreateDTO DTO con datos de entrada
     * @return ApiResponse<Doctor> con el resultado de la operación
     */
    // Todo o nada (bug #9): se guarda y, como último paso, se asigna el rol en ms-security.
    // Si la asignación falla, SecurityServiceException hace rollback del guardado (503, ADR-009).
    @Transactional
    public ApiResponse<DoctorSummaryDTO> create(DoctorCreateDTO doctorCreateDTO) {
        if (doctorCreateDTO == null) {
            return ApiResponse.error("El DTO no puede ser nulo");
        }

        // Validar que no exista doctor con el mismo código
        if(this.doctorRepository.existsByCode(doctorCreateDTO.getCode())){
            return ApiResponse.error("Ya existe un doctor con el código: " + doctorCreateDTO.getCode() + ". El código debe ser único.");
        }

        // Validar con ms-security que exista ese usuario
        if(!identityProvider.existsUser(doctorCreateDTO.getUserId())){
            return ApiResponse.error("No existe un usuario con el userId: " + doctorCreateDTO.getUserId() + ". No se puede crear el doctor sin un usuario asociado.");
        }

        // Validar que no exista doctor con el mismo userId
        if(this.doctorRepository.existsByUserId(doctorCreateDTO.getUserId())){
            return ApiResponse.error("Ya existe un doctor asociado al userId: " + doctorCreateDTO.getUserId() + ". Un usuario solo puede estar asociado a un doctor.");
        }

        Doctor saved = doctorRepository.save(doctorMapper.toEntity(doctorCreateDTO));

        // El usuario pasa a ser doctor: su Actor en caché ya no sirve (ADR-014)

        actorDirectory.evict(doctorCreateDTO.getUserId());

        // Último paso: si falla, lanza SecurityServiceException y se revierte el guardado
        this.identityProvider.assignDefaultRole(doctorCreateDTO.getUserId(), "doctor");

        return ApiResponse.success(doctorMapper.toSummaryDTO(saved), "Doctor creado exitosamente. Rol 'doctor' asignado correctamente al usuario.");
    }

    /**
     * Actualizar un doctor existente
     * @param id ID del doctor a actualizar
     * @param doctorUpdateDTO DTO con datos a actualizar
     * @return ApiResponse<Doctor> con el resultado de la operación
     */
    @Transactional
    public ApiResponse<DoctorSummaryDTO> update(Integer id, DoctorUpdateDTO doctorUpdateDTO) {
        try {
            if (doctorUpdateDTO == null) {
                return ApiResponse.error("El DTO no puede ser nulo");
            }

            Doctor doctor = doctorRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor no encontrado con ID: " + id));

            // Código único, excluyendo al propio doctor; mismo mensaje que create (bug #19)
            String code = doctorUpdateDTO.getCode();
            if (code != null && doctorRepository.findByCode(code).filter(otro -> !otro.getId().equals(id)).isPresent()) {
                return ApiResponse.error("Ya existe un doctor con el código: " + code + ". El código debe ser único.");
            }

            // Actualizar solo los campos que vienen en el DTO
            // Si están disponibles en DoctorUpdateDTO, se actualizan aquí
            doctor.setCode(doctorUpdateDTO.getCode() != null ? doctorUpdateDTO.getCode() : doctor.getCode());

            return ApiResponse.success(doctorMapper.toSummaryDTO(doctorRepository.save(doctor)), "Doctor actualizado exitosamente");

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    /**
     * Eliminar un doctor por ID
     * @param id ID del doctor a eliminar
     * @throws IllegalArgumentException si el doctor no existe
     */
    @Transactional
    public ApiResponse<Void> delete(Integer id) {
        try {
            Doctor doctor = doctorRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Doctor no encontrado con ID: " + id));

            // Validamos que el medico no tenga diagnosticos de imagenes asociados.
            if (imageDiagnosticRepository.existsByDoctorId(doctor.getId())) {
                return ApiResponse.error("No se puede eliminar el doctor porque tiene diagnosticos asociados");
            }

            // La cascada borra sus asignaciones a áreas: se descuenta el contador de cada área,
            // igual que DoctorAreaService al quitar una asignación (bug #20)
            if (doctor.getDoctorAreas() != null) {
                doctor.getDoctorAreas().forEach(asignacion -> {
                    EvaluationArea area = asignacion.getEvaluationArea();
                    area.setDoctorsCount(area.getDoctorsCount() - 1);
                });
            }

            doctorRepository.delete(doctor);

            actorDirectory.evict(doctor.getUserId());
            return ApiResponse.success("Doctor eliminado exitosamente");

        }catch (DataIntegrityViolationException ex) {
            return ApiResponse.error("Violacion de integridad en la base de datos: " + ex.getMessage());
        }catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        } catch (Exception ex) {
            return ApiResponse.error("Error al eliminar doctor: " + ex.getMessage());
        }
    }


}
