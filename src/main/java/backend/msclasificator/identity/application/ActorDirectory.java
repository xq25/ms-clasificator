package backend.msclasificator.identity.application;

import backend.msclasificator.doctor.application.port.out.DoctorRepository;
import backend.msclasificator.doctor.domain.Doctor;
import backend.msclasificator.identity.domain.Actor;
import backend.msclasificator.patient.application.port.out.PatientRepository;
import backend.msclasificator.patient.domain.Patient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Arma el {@link Actor} de una petición: userId y roles vienen de ms-security; doctorId y patientId
 * se buscan por {@code user_id} y se guardan en caché en memoria por 5 minutos (ADR-014), sin dependencias nuevas.
 * Las altas, cambios y bajas de doctores y pacientes invalidan la entrada del usuario ({@link #evict}).
 */
@Component
public class ActorDirectory {

    static final Duration TTL = Duration.ofMinutes(5);

    private record Links(Integer doctorId, Integer patientId, Instant expiresAt) { }

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final Clock clock;
    private final Map<String, Links> cache = new ConcurrentHashMap<>();

    @Autowired
    public ActorDirectory(DoctorRepository doctorRepository, PatientRepository patientRepository) {
        this(doctorRepository, patientRepository, Clock.systemUTC());
    }

    ActorDirectory(DoctorRepository doctorRepository, PatientRepository patientRepository, Clock clock) {
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.clock = clock;
    }

    public Actor resolve(String userId, Set<String> roles) {
        Links links = links(userId);
        return Actor.user(userId, roles, links.doctorId(), links.patientId());
    }

    public void evict(String userId) {
        if (userId != null) {
            cache.remove(userId);
        }
    }

    private Links links(String userId) {
        Instant now = clock.instant();
        Links cached = cache.get(userId);
        if (cached != null && now.isBefore(cached.expiresAt())) {
            return cached;
        }
        Integer doctorId = doctorRepository.findByUserId(userId).map(Doctor::getId).orElse(null);
        Integer patientId = patientRepository.findByUserId(userId).map(Patient::getId).orElse(null);
        Links fresh = new Links(doctorId, patientId, now.plus(TTL));
        cache.put(userId, fresh);
        return fresh;
    }
}
