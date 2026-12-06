package backend.msclasificator.identity.application;

/**
 * De qué pacientes puede ver datos clínicos el actor (ADR-014):
 * todos (admin, doctor, sistema), solo uno (el paciente mismo) o ninguno (usuario sin relación clínica).
 */
public record PatientScope(boolean all, Integer patientId) {

    public static final PatientScope ALL = new PatientScope(true, null);
    public static final PatientScope NONE = new PatientScope(false, null);

    public static PatientScope only(Integer patientId) {
        return new PatientScope(false, patientId);
    }

    public boolean isNone() {
        return !all && patientId == null;
    }

    public boolean allows(Integer otherPatientId) {
        return all || (patientId != null && patientId.equals(otherPatientId));
    }
}
