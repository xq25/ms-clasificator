package backend.msclasificator.identity.application;

import backend.msclasificator.clinicalrecord.application.port.out.ClinicalRecordRepository;
import backend.msclasificator.clinicalrecord.domain.ClinicalRecord;
import backend.msclasificator.doctor.domain.Doctor;
import backend.msclasificator.identity.application.exception.ForbiddenActionException;
import backend.msclasificator.identity.application.port.out.CurrentActor;
import backend.msclasificator.identity.domain.Actor;
import backend.msclasificator.medicalimage.domain.MedicalImage;
import backend.msclasificator.shared.application.PageQuery;
import backend.msclasificator.shared.application.PageResult;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.ToLongFunction;

/**
 * Reglas de pertenencia de los datos (ADR-014, fase 2). ms-security decide QUÉ acción puede hacer un rol;
 * esta clase decide SOBRE QUÉ datos. La usan los servicios; un dato que no pasa la regla se responde
 * igual que si no existiera ("… no encontrado con ID").
 * <ul>
 *   <li>admin y sistema: todo.</li>
 *   <li>Doctor: todos los pacientes y sus datos clínicos; la cola y las clasificaciones que crea o borra, solo las suyas.</li>
 *   <li>Paciente: solo él, sus historias, datos, diagnósticos e imágenes de sus historias, y solo para consultar.</li>
 *   <li>Usuario sin relación clínica: ningún dato clínico.</li>
 * </ul>
 */
@Component
public class AccessPolicy {

    private final CurrentActor currentActor;
    private final ClinicalRecordRepository clinicalRecordRepository;

    public AccessPolicy(CurrentActor currentActor, ClinicalRecordRepository clinicalRecordRepository) {
        this.currentActor = currentActor;
        this.clinicalRecordRepository = clinicalRecordRepository;
    }

    public Actor actor() {
        return currentActor.get();
    }

    // Acceso total: sistema y admin (si además es doctor o paciente, prevalece admin)
    private boolean fullAccess(Actor actor) {
        return actor.system() || actor.isAdmin();
    }

    public PatientScope patientScope() {
        Actor actor = actor();
        if (fullAccess(actor) || actor.isDoctor()) {
            return PatientScope.ALL;
        }
        return actor.isPatient() ? PatientScope.only(actor.patientId()) : PatientScope.NONE;
    }

    // Listados de datos clínicos según el alcance: todo, los del paciente o una página vacía
    public <T> PageResult<T> scopedPage(PageQuery query, Function<PageQuery, PageResult<T>> all,
                                        BiFunction<Integer, PageQuery, PageResult<T>> ofPatient) {
        PatientScope scope = patientScope();
        if (scope.all()) {
            return all.apply(query);
        }
        return scope.isNone() ? PageResult.empty(query) : ofPatient.apply(scope.patientId(), query);
    }

    public long scopedCount(LongSupplier all, ToLongFunction<Integer> ofPatient) {
        PatientScope scope = patientScope();
        if (scope.all()) {
            return all.getAsLong();
        }
        return scope.isNone() ? 0 : ofPatient.applyAsLong(scope.patientId());
    }

    public boolean canSeePatient(Integer patientId) {
        return patientScope().allows(patientId);
    }

    public boolean canSeeClinicalRecord(ClinicalRecord clinicalRecord) {
        PatientScope scope = patientScope();
        return scope.all() || (clinicalRecord != null && clinicalRecord.getPatient() != null
                && scope.allows(clinicalRecord.getPatient().getId()));
    }

    // Para validaciones que hoy solo preguntan si existe: con acceso total no consulta la BD
    public boolean canSeeClinicalRecordId(Integer clinicalRecordId) {
        return patientScope().all()
                || clinicalRecordRepository.findById(clinicalRecordId).map(this::canSeeClinicalRecord).orElse(false);
    }

    // Una imagen sin historia clínica solo la ven admin y doctores
    public boolean canSeeImage(MedicalImage image) {
        return patientScope().all() || (image != null && image.getClinicalRecord() != null
                && canSeeClinicalRecord(image.getClinicalRecord()));
    }

    static final String CLINICAL_WRITE_DENIED = "No tiene permiso para modificar datos clínicos";

    // Pacientes, historias, datos clínicos, diagnósticos e imágenes: los modifican admin y doctores.
    // Defensa propia: no depende de que ms-security le niegue la ruta al paciente.
    public boolean canWriteClinicalData() {
        Actor actor = actor();
        return fullAccess(actor) || actor.isDoctor();
    }

    public void requireClinicalWrite() {
        if (!canWriteClinicalData()) {
            throw new ForbiddenActionException(CLINICAL_WRITE_DENIED);
        }
    }

    // Clasificaciones y sub-diagnósticos: los consultan admin y doctores
    public boolean canSeeClassifications() {
        Actor actor = actor();
        return fullAccess(actor) || actor.isDoctor();
    }

    public <T> PageResult<T> classificationsPage(PageQuery query, Function<PageQuery, PageResult<T>> all) {
        return canSeeClassifications() ? all.apply(query) : PageResult.empty(query);
    }

    public long classificationsCount(LongSupplier all) {
        return canSeeClassifications() ? all.getAsLong() : 0;
    }

    // Cola, clasificar y borrar clasificaciones: el doctor solo como él mismo; admin como cualquiera
    public boolean canActAsDoctor(Integer doctorId) {
        Actor actor = actor();
        return fullAccess(actor) || (actor.isDoctor() && actor.doctorId().equals(doctorId));
    }

    public boolean canActAs(Doctor doctor) {
        return canActAsDoctor(doctor == null ? null : doctor.getId());
    }

    // Para las rutas doctor/me
    public Optional<Integer> currentDoctorId() {
        return Optional.ofNullable(actor().doctorId());
    }
}
