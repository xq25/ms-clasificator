package backend.msclasificator.identity.application;

import backend.msclasificator.clinicalrecord.application.port.out.ClinicalRecordRepository;
import backend.msclasificator.clinicalrecord.domain.ClinicalRecord;
import backend.msclasificator.doctor.domain.Doctor;
import backend.msclasificator.identity.domain.Actor;
import backend.msclasificator.medicalimage.domain.MedicalImage;
import backend.msclasificator.patient.domain.Patient;
import backend.msclasificator.shared.application.PageQuery;
import backend.msclasificator.shared.application.PageResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// ADR-014 fase 2: una prueba por regla de pertenencia
@ExtendWith(MockitoExtension.class)
class AccessPolicyTest {

    private static final PageQuery QUERY = new PageQuery(0, 10, "id", "asc");
    private static final PageResult<String> TODOS = new PageResult<>(List.of("a", "b"), 0, 10, 2, 1, true);
    private static final PageResult<String> DEL_PACIENTE = new PageResult<>(List.of("a"), 0, 10, 1, 1, true);

    @Mock private ClinicalRecordRepository clinicalRecordRepository;

    private AccessPolicy policyFor(Actor actor) {
        return new AccessPolicy(() -> actor, clinicalRecordRepository);
    }

    private static Actor actorAdmin() { return Actor.user("u-admin", Set.of("ADMIN"), null, null); }
    private static Actor actorDoctor() { return Actor.user("u-doc", Set.of("Doctor"), 3, null); }
    private static Actor actorPaciente() { return Actor.user("u-pac", Set.of("Patient"), null, 7); }
    private static Actor actorSinRelacion() { return Actor.user("u-x", Set.of("Patient"), null, null); }

    private static ClinicalRecord historiaDe(int patientId) {
        return ClinicalRecord.builder().id(100 + patientId).patient(Patient.builder().id(patientId).build()).build();
    }

    @Nested
    @DisplayName("alcance sobre pacientes y datos clínicos")
    class Alcance {

        @Test
        @DisplayName("admin (sin distinguir mayúsculas), doctor y sistema ven todos los pacientes")
        void todos() {
            assertThat(policyFor(actorAdmin()).patientScope()).isEqualTo(PatientScope.ALL);
            assertThat(policyFor(actorDoctor()).patientScope()).isEqualTo(PatientScope.ALL);
            assertThat(policyFor(Actor.SYSTEM).patientScope()).isEqualTo(PatientScope.ALL);
            assertThat(policyFor(actorDoctor()).canSeePatient(99)).isTrue();
        }

        @Test
        @DisplayName("admin que además es paciente: prevalece admin")
        void adminPrevalece() {
            Actor adminPaciente = Actor.user("u", Set.of("admin", "Patient"), null, 7);
            assertThat(policyFor(adminPaciente).canSeePatient(99)).isTrue();
        }

        @Test
        @DisplayName("paciente: solo él mismo")
        void paciente() {
            AccessPolicy policy = policyFor(actorPaciente());
            assertThat(policy.patientScope()).isEqualTo(PatientScope.only(7));
            assertThat(policy.canSeePatient(7)).isTrue();
            assertThat(policy.canSeePatient(8)).isFalse();
        }

        @Test
        @DisplayName("usuario sin relación clínica: ningún paciente, aunque tenga el rol Patient")
        void sinRelacionClinica() {
            AccessPolicy policy = policyFor(actorSinRelacion());
            assertThat(policy.patientScope().isNone()).isTrue();
            assertThat(policy.canSeePatient(7)).isFalse();
        }

        @Test
        @DisplayName("historia clínica: el paciente solo ve las suyas")
        void historias() {
            AccessPolicy policy = policyFor(actorPaciente());
            assertThat(policy.canSeeClinicalRecord(historiaDe(7))).isTrue();
            assertThat(policy.canSeeClinicalRecord(historiaDe(8))).isFalse();
            assertThat(policy.canSeeClinicalRecord(null)).isFalse();
        }

        @Test
        @DisplayName("historia por id: con acceso total no consulta la BD; el paciente la busca y compara")
        void historiaPorId() {
            assertThat(policyFor(actorDoctor()).canSeeClinicalRecordId(15)).isTrue();
            verify(clinicalRecordRepository, never()).findById(anyInt());

            when(clinicalRecordRepository.findById(15)).thenReturn(Optional.of(historiaDe(8)));
            when(clinicalRecordRepository.findById(16)).thenReturn(Optional.of(historiaDe(7)));
            AccessPolicy policy = policyFor(actorPaciente());
            assertThat(policy.canSeeClinicalRecordId(15)).isFalse();
            assertThat(policy.canSeeClinicalRecordId(16)).isTrue();
        }

        @Test
        @DisplayName("imagen: el paciente ve las de sus historias; una sin historia solo admin y doctores")
        void imagenes() {
            MedicalImage suya = MedicalImage.builder().id(1).clinicalRecord(historiaDe(7)).build();
            MedicalImage ajena = MedicalImage.builder().id(2).clinicalRecord(historiaDe(8)).build();
            MedicalImage sinHistoria = MedicalImage.builder().id(3).build();

            AccessPolicy paciente = policyFor(actorPaciente());
            assertThat(paciente.canSeeImage(suya)).isTrue();
            assertThat(paciente.canSeeImage(ajena)).isFalse();
            assertThat(paciente.canSeeImage(sinHistoria)).isFalse();
            assertThat(policyFor(actorDoctor()).canSeeImage(sinHistoria)).isTrue();
        }

        @Test
        @DisplayName("listados: todo, los del paciente o página vacía")
        void listados() {
            assertThat(policyFor(actorDoctor()).scopedPage(QUERY, q -> TODOS, (p, q) -> DEL_PACIENTE)).isSameAs(TODOS);
            assertThat(policyFor(actorPaciente()).scopedPage(QUERY, q -> TODOS, (p, q) -> p == 7 ? DEL_PACIENTE : TODOS)).isSameAs(DEL_PACIENTE);

            PageResult<String> vacia = policyFor(actorSinRelacion()).scopedPage(QUERY, q -> TODOS, (p, q) -> DEL_PACIENTE);
            assertThat(vacia.content()).isEmpty();
            assertThat(vacia.totalElements()).isZero();
            assertThat(vacia.last()).isTrue();
        }

        @Test
        @DisplayName("conteos: todo, los del paciente o 0")
        void conteos() {
            assertThat(policyFor(actorAdmin()).scopedCount(() -> 50, p -> 2)).isEqualTo(50);
            assertThat(policyFor(actorPaciente()).scopedCount(() -> 50, p -> p == 7 ? 2 : 0)).isEqualTo(2);
            assertThat(policyFor(actorSinRelacion()).scopedCount(() -> 50, p -> 2)).isZero();
        }
    }

    @Nested
    @DisplayName("doctor: cola y clasificaciones")
    class Doctores {

        @Test
        @DisplayName("el doctor actúa solo como él mismo; admin y sistema como cualquiera")
        void actuarComoDoctor() {
            assertThat(policyFor(actorDoctor()).canActAsDoctor(3)).isTrue();
            assertThat(policyFor(actorDoctor()).canActAsDoctor(5)).isFalse();
            assertThat(policyFor(actorAdmin()).canActAsDoctor(5)).isTrue();
            assertThat(policyFor(Actor.SYSTEM).canActAsDoctor(5)).isTrue();
            assertThat(policyFor(actorPaciente()).canActAsDoctor(3)).isFalse();
            assertThat(policyFor(actorDoctor()).canActAs(Doctor.builder().id(5).build())).isFalse();
        }

        @Test
        @DisplayName("clasificaciones: las consultan admin y doctores; paciente y sin relación no")
        void consultarClasificaciones() {
            assertThat(policyFor(actorDoctor()).canSeeClassifications()).isTrue();
            assertThat(policyFor(actorAdmin()).canSeeClassifications()).isTrue();
            assertThat(policyFor(actorPaciente()).canSeeClassifications()).isFalse();
            assertThat(policyFor(actorSinRelacion()).classificationsCount(() -> 9)).isZero();
            assertThat(policyFor(actorPaciente()).classificationsPage(QUERY, q -> TODOS).content()).isEmpty();
        }

        @Test
        @DisplayName("doctor/me: el doctorId del actor, o vacío si no es doctor")
        void doctorActual() {
            assertThat(policyFor(actorDoctor()).currentDoctorId()).contains(3);
            assertThat(policyFor(actorAdmin()).currentDoctorId()).isEmpty();
        }
    }

    @Nested
    @DisplayName("escritura de datos clínicos")
    class Escritura {

        @Test
        @DisplayName("admin, doctor y sistema modifican datos clínicos")
        void permitida() {
            assertThat(policyFor(actorAdmin()).canWriteClinicalData()).isTrue();
            assertThat(policyFor(actorDoctor()).canWriteClinicalData()).isTrue();
            assertThat(policyFor(Actor.SYSTEM).canWriteClinicalData()).isTrue();
            policyFor(actorDoctor()).requireClinicalWrite();
        }

        @Test
        @DisplayName("paciente y usuario sin relación clínica: ForbiddenActionException")
        void denegada() {
            assertThat(policyFor(actorPaciente()).canWriteClinicalData()).isFalse();
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> policyFor(actorSinRelacion()).requireClinicalWrite())
                    .isInstanceOf(backend.msclasificator.identity.application.exception.ForbiddenActionException.class)
                    .hasMessage("No tiene permiso para modificar datos clínicos");
        }

        @Test
        @DisplayName("admin que además es paciente: prevalece admin")
        void adminPaciente() {
            assertThat(policyFor(Actor.user("u", Set.of("admin", "Patient"), null, 7)).canWriteClinicalData()).isTrue();
        }
    }
}
