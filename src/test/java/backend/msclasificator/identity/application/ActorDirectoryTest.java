package backend.msclasificator.identity.application;

import backend.msclasificator.doctor.application.port.out.DoctorRepository;
import backend.msclasificator.doctor.domain.Doctor;
import backend.msclasificator.identity.domain.Actor;
import backend.msclasificator.patient.application.port.out.PatientRepository;
import backend.msclasificator.patient.domain.Patient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// ADR-014 fase 1: doctorId y patientId por userId, en caché de 5 minutos
@ExtendWith(MockitoExtension.class)
class ActorDirectoryTest {

    @Mock private DoctorRepository doctorRepository;
    @Mock private PatientRepository patientRepository;

    private MutableClock clock;
    private ActorDirectory directory;

    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-06T10:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @BeforeEach
    void setUp() {
        clock = new MutableClock();
        directory = new ActorDirectory(doctorRepository, patientRepository, clock);
    }

    @Test
    @DisplayName("arma el actor con roles de ms-security y los vínculos clínicos del usuario")
    void resuelve() {
        when(doctorRepository.findByUserId("u1")).thenReturn(Optional.of(Doctor.builder().id(3).build()));
        when(patientRepository.findByUserId("u1")).thenReturn(Optional.empty());

        Actor actor = directory.resolve("u1", Set.of("Doctor"));

        assertThat(actor.userId()).isEqualTo("u1");
        assertThat(actor.doctorId()).isEqualTo(3);
        assertThat(actor.patientId()).isNull();
        assertThat(actor.roles()).containsExactly("doctor");
        assertThat(actor.system()).isFalse();
    }

    @Test
    @DisplayName("dentro de los 5 minutos usa la caché; al vencer vuelve a consultar")
    void cache() {
        when(doctorRepository.findByUserId("u1")).thenReturn(Optional.empty());
        when(patientRepository.findByUserId("u1")).thenReturn(Optional.of(Patient.builder().id(7).build()));

        directory.resolve("u1", Set.of());
        clock.now = clock.now.plus(Duration.ofMinutes(4));
        assertThat(directory.resolve("u1", Set.of()).patientId()).isEqualTo(7);
        verify(patientRepository, times(1)).findByUserId("u1");

        clock.now = clock.now.plus(Duration.ofMinutes(2));
        directory.resolve("u1", Set.of());
        verify(patientRepository, times(2)).findByUserId("u1");
    }

    @Test
    @DisplayName("evict: el alta de un paciente se ve en la siguiente petición")
    void evict() {
        when(doctorRepository.findByUserId("u1")).thenReturn(Optional.empty());
        when(patientRepository.findByUserId("u1"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(Patient.builder().id(7).build()));

        assertThat(directory.resolve("u1", Set.of()).patientId()).isNull();
        directory.evict("u1");
        assertThat(directory.resolve("u1", Set.of()).patientId()).isEqualTo(7);
    }
}
