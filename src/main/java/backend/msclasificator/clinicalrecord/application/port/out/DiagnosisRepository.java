package backend.msclasificator.clinicalrecord.application.port.out;

import backend.msclasificator.clinicalrecord.domain.Diagnosis;
import backend.msclasificator.shared.application.PageQuery;
import backend.msclasificator.shared.application.PageResult;

import java.util.Optional;

public interface DiagnosisRepository {

    PageResult<Diagnosis> findAll(PageQuery query);

    PageResult<Diagnosis> findByClinicalRecordId(Integer clinicalRecordId, PageQuery query);

    Optional<Diagnosis> findById(Integer id);

    long count();


    Diagnosis save(Diagnosis diagnosis);

    void delete(Diagnosis diagnosis);

    // ADR-014: los de las historias de un paciente (alcance del actor paciente)
    PageResult<Diagnosis> findByPatientId(Integer patientId, PageQuery query);

    long countByPatientId(Integer patientId);
}
