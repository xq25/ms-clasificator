package backend.msclasificator.identity.domain;

import java.util.Set;

/**
 * Respuesta de ms-security a {@code POST /api/public/security/authorize} (ADR-014).
 * {@code userId == null}: token inválido, vencido o usuario inexistente.
 */
public record Authorization(boolean allowed, String userId, Set<String> roles, String message) {

    public Authorization {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }

    public boolean validToken() {
        return userId != null;
    }
}
