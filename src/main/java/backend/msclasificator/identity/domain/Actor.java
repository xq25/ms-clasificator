package backend.msclasificator.identity.domain;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Quién hace la petición (ADR-014, fase 1). Lo arma el SecurityInterceptor con la respuesta de
 * ms-security (userId y roles) y los vínculos clínicos de ese usuario en este servicio.
 * <ul>
 *   <li>Doctor: tiene fila en {@code doctors} con su userId ({@code doctorId != null}).</li>
 *   <li>Paciente: tiene fila en {@code patients} con su userId ({@code patientId != null}).</li>
 *   <li>De los roles solo se usa {@code admin} (sin distinguir mayúsculas).</li>
 *   <li>{@link #SYSTEM}: peticiones que no pasan por el interceptor (endpoints internos que llama ms-security).</li>
 * </ul>
 */
public record Actor(String userId, Set<String> roles, Integer doctorId, Integer patientId, boolean system) {

    public static final String ADMIN_ROLE = "admin";

    public static final Actor SYSTEM = new Actor(null, Set.of(), null, null, true);

    public Actor {
        roles = roles == null ? Set.of() : roles.stream()
                .filter(r -> r != null && !r.isBlank())
                .map(r -> r.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }

    public static Actor user(String userId, Set<String> roles, Integer doctorId, Integer patientId) {
        return new Actor(userId, roles, doctorId, patientId, false);
    }

    public boolean isAdmin() {
        return roles.contains(ADMIN_ROLE);
    }

    public boolean isDoctor() {
        return doctorId != null;
    }

    public boolean isPatient() {
        return patientId != null;
    }
}
