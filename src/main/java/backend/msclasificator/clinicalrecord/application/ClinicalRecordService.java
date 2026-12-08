package backend.msclasificator.clinicalrecord.application;

import backend.msclasificator.clinicalrecord.api.dto.ClinicalRecordCreateDTO;
import backend.msclasificator.clinicalrecord.api.dto.ClinicalRecordResponseDTO;
import backend.msclasificator.clinicalrecord.api.dto.ClinicalRecordSummaryDTO;
import backend.msclasificator.clinicalrecord.api.dto.ClinicalRecordUpdateDTO;
import backend.msclasificator.shared.api.PageRequestDTO;
import backend.msclasificator.shared.api.ApiResponse;
import backend.msclasificator.shared.api.PagedResponse;
import backend.msclasificator.shared.application.PageResult;
import backend.msclasificator.clinicalrecord.api.mapper.ClinicalRecordMapper;
import backend.msclasificator.clinicalrecord.domain.ClinicalRecord;
import backend.msclasificator.patient.domain.Patient;
import backend.msclasificator.clinicalrecord.application.port.out.ClinicalRecordRepository;
import backend.msclasificator.patient.application.port.out.PatientRepository;
import backend.msclasificator.medicalimage.application.port.out.MedicalImageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import backend.msclasificator.identity.application.AccessPolicy;

@Service
public class ClinicalRecordService {

    @Autowired
    private AccessPolicy accessPolicy;

    @Autowired
    private ClinicalRecordRepository clinicalRecordRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private MedicalImageRepository medicalImgRepository;

    @Autowired
    private ClinicalRecordMapper clinicalRecordMapper;

    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<ClinicalRecordSummaryDTO>> findAll(PageRequestDTO pageRequest) {
        PageResult<ClinicalRecordSummaryDTO> page = accessPolicy.scopedPage(pageRequest.toPageQuery(), clinicalRecordRepository::findAll, clinicalRecordRepository::findByPatientId)
                .map(clinicalRecordMapper::toSummaryDTO);

        return ApiResponse.success(
                PagedResponse.<ClinicalRecordSummaryDTO>builder()
                        .content(page.content())
                        .page(page.page())
                        .size(page.size())
                        .totalElements(page.totalElements())
                        .totalPages(page.totalPages())
                        .last(page.last())
                        .build(),
                "Registros médicos obtenidos exitosamente"
        );
    }

    @Transactional(readOnly = true)
    public ApiResponse<Long> count() {
        return ApiResponse.success(accessPolicy.scopedCount(clinicalRecordRepository::count, clinicalRecordRepository::countByPatientId), "Total de registros médicos");
    }

    // No cargamos toda la informacion
    @Transactional(readOnly = true)
    public ApiResponse<ClinicalRecordResponseDTO> findById(Integer id) {
        try {
            ClinicalRecord clinicalRecord = clinicalRecordRepository.findById(id).filter(accessPolicy::canSeeClinicalRecord)
                    .orElseThrow(() -> new IllegalArgumentException("Clinical Record no encontrado con ID: " + id));

            return ApiResponse.success(clinicalRecordMapper.toResponseDTO(clinicalRecord), "Registro médico obtenido exitosamente");
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        } catch (Exception ex) {
            return ApiResponse.error("Error al obtener registro médico: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<ClinicalRecordSummaryDTO>> findByPatientId(Integer patientId, PageRequestDTO pageRequest) {
        try {
            if (!this.patientRepository.existsById(patientId) || !accessPolicy.canSeePatient(patientId)) {
                return ApiResponse.error("Paciente no encontrado con ID: " + patientId);
            }

            PageResult<ClinicalRecordSummaryDTO> page = clinicalRecordRepository
                    .findByPatientId(patientId, pageRequest.toPageQuery())
                    .map(clinicalRecordMapper::toSummaryDTO);

            return ApiResponse.success(
                    PagedResponse.<ClinicalRecordSummaryDTO>builder()
                            .content(page.content())
                            .page(page.page())
                            .size(page.size())
                            .totalElements(page.totalElements())
                            .totalPages(page.totalPages())
                            .last(page.last())
                            .build(),
                    "Registros médicos obtenidos exitosamente"
            );

        } catch (Exception ex) {
            return ApiResponse.error("Error al listar registros médicos: " + ex.getMessage());
        }
    }

    public ApiResponse<ClinicalRecordResponseDTO> create(ClinicalRecordCreateDTO dto) {
        // ADR-014: solo admin y doctores modifican datos clínicos (el paciente solo los consulta)
        accessPolicy.requireClinicalWrite();
        try {
            if (dto == null) {
                return ApiResponse.error("El DTO no puede ser nulo");
            }

            Patient patient = patientRepository.findById(dto.getPatientId()).filter(p -> accessPolicy.canSeePatient(p.getId())).orElse(null);
            if (patient == null) {
                return ApiResponse.error("El paciente asignado no existe, con id " + dto.getPatientId());
            }

            if(dto.getVisitDate().after(new Date())){
                return ApiResponse.error("La fecha de la visita no puede ser superior a la fecha actual");
            }

            ClinicalRecord clinicalRecord = clinicalRecordMapper.toEntity(dto);
            clinicalRecord.setPatient(patient);

            ClinicalRecord saved = clinicalRecordRepository.save(clinicalRecord);
            return ApiResponse.success(clinicalRecordMapper.toResponseDTO(saved), "Registro médico creado exitosamente");

        } catch (Exception ex) {
            return ApiResponse.error("Error al crear registro médico: " + ex.getMessage());
        }
    }

    @Transactional
    public ApiResponse<ClinicalRecordResponseDTO> update(Integer id, ClinicalRecordUpdateDTO dto) {
        // ADR-014: solo admin y doctores modifican datos clínicos (el paciente solo los consulta)
        accessPolicy.requireClinicalWrite();
        try {
            if (dto == null) {
                return ApiResponse.error("El DTO no puede ser nulo");
            }

            ClinicalRecord clinicalRecord = clinicalRecordRepository.findById(id).filter(accessPolicy::canSeeClinicalRecord)
                    .orElseThrow(() -> new IllegalArgumentException("Clinical Record no encontrado con ID: " + id));

            // Misma regla que create (bug #12)
            if (dto.getVisitDate().after(new Date())) {
                return ApiResponse.error("La fecha de la visita no puede ser superior a la fecha actual");
            }

            clinicalRecord.setVisitDate(dto.getVisitDate());
            clinicalRecord.setChiefComplaint(dto.getChiefComplaint());

            ClinicalRecord updated = clinicalRecordRepository.save(clinicalRecord);
            return ApiResponse.success(clinicalRecordMapper.toResponseDTO(updated), "Registro médico actualizado exitosamente");

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        } catch (Exception ex) {
            return ApiResponse.error("Error al actualizar registro médico: " + ex.getMessage());
        }
    }

    @Transactional
    public ApiResponse<Void> delete(Integer id) {
        // ADR-014: solo admin y doctores modifican datos clínicos (el paciente solo los consulta)
        accessPolicy.requireClinicalWrite();
        try {
            ClinicalRecord clinicalRecord = clinicalRecordRepository.findById(id).filter(accessPolicy::canSeeClinicalRecord)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Clinical Record no encontrado con ID: " + id
                    ));

            // Al tener transactional al inicio, JPA detecta los cambios sobre las imagenes y las actualiza.
            // Desasociar imágenes - > Composicion debil
            medicalImgRepository.findByClinicalRecordIdIncludingRetired(clinicalRecord.getId())
                    .forEach(img -> img.setClinicalRecord(null));

            // Eliminar registro médico
            clinicalRecordRepository.delete(clinicalRecord);

            return ApiResponse.success("Registro médico eliminado correctamente");
        } catch (DataIntegrityViolationException ex) {
            return ApiResponse.error("Violacion de integridad en la base de datos: " + ex.getMessage());
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        } catch (Exception ex) {
            return ApiResponse.error("Error al eliminar registro médico: " + ex.getMessage());
        }
    }

    @Transactional // Evitamos que si falla algo en la operacion, el clinicalRecord quede sin paciente.
    public ApiResponse<ClinicalRecordResponseDTO> changePatient(Integer clinicalRecordId, Integer newPatientId){
        // ADR-014: solo admin y doctores modifican datos clínicos (el paciente solo los consulta)
        accessPolicy.requireClinicalWrite();
        try {
            // Validar que exista el clinicalRecord
            ClinicalRecord clinicalRecord = this.clinicalRecordRepository.findById(clinicalRecordId).filter(accessPolicy::canSeeClinicalRecord)
                    .orElseThrow(() -> new IllegalArgumentException("Clinical Record no encontrado con ID: " + clinicalRecordId));

            // Validar que exista el paciente nuevo
            Patient newPatient = this.patientRepository.findById(newPatientId).filter(p -> accessPolicy.canSeePatient(p.getId())).orElse(null);
            if (newPatient == null) {
                throw new IllegalArgumentException("Paciente no encontrado con ID: " + newPatientId);
            }
            // Validar que el paciente nuevo, no sea el mismo que el viejo
            if (clinicalRecord.getPatient().getId().equals(newPatientId)) {
                throw new IllegalArgumentException("El paciente nuevo no puede ser el mismo que el paciente actual");
            }

            clinicalRecord.setPatient(newPatient);
            ClinicalRecord updated = this.clinicalRecordRepository.save(clinicalRecord);
            return ApiResponse.success(clinicalRecordMapper.toResponseDTO(updated), "Paciente del registro médico cambiado exitosamente");

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        } catch (Exception ex) {
            return ApiResponse.error("Error al cambiar paciente del registro médico: " + ex.getMessage());
        }

    }

}
