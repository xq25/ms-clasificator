package backend.msclasificator.identity.application.port.out;

import backend.msclasificator.identity.domain.Authorization;
import backend.msclasificator.identity.domain.UserInfo;

// Puerto hacia el proveedor de identidad (hoy ms-security, ADR-012).
// Ante fallo o respuesta incompleta del proveedor, los métodos lanzan SecurityServiceException (→ 503, ADR-009).
public interface IdentityProvider {

    // true/false según el proveedor; un fallo del proveedor NO se confunde con "no existe"
    boolean existsUser(String userId);

    // Lanza SecurityServiceException si el proveedor no confirma la asignación
    void assignDefaultRole(String userId, String roleKey);

    // Nunca devuelve null
    UserInfo getUserInfo(String userId);

    // ADR-014: ¿puede el dueño del token usar MÉTODO URL?, con su userId y roles. Nunca devuelve null.
    // Token inválido: allowed=false y userId=null. Caída o respuesta ilegible: SecurityServiceException.
    Authorization authorize(String authorizationHeader, String url, String method);
}
