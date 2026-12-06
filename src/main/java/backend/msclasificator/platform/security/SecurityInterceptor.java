package backend.msclasificator.platform.security;

import backend.msclasificator.identity.application.ActorDirectory;
import backend.msclasificator.identity.application.port.out.IdentityProvider;
import backend.msclasificator.identity.domain.Actor;
import backend.msclasificator.identity.domain.Authorization;
import backend.msclasificator.identity.infrastructure.web.RequestCurrentActor;
import backend.msclasificator.shared.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Valida cada petición contra ms-security ({@code authorize}, ADR-014) y deja el {@link Actor} en la petición.
 * <ul>
 *   <li>Sin header {@code Authorization}: 401.</li>
 *   <li>Token inválido, vencido o usuario inexistente ({@code userId: null}): 401.</li>
 *   <li>Token válido sin permiso para la ruta: 403.</li>
 *   <li>ms-security caído o respuesta ilegible: {@code SecurityServiceException} → 503 (ADR-009, GlobalExceptionHandler).</li>
 * </ul>
 */
@Component
public class SecurityInterceptor implements HandlerInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(SecurityInterceptor.class);

    static final String INVALID_TOKEN = "Token inválido o usuario no encontrado";

    private final IdentityProvider identityProvider;
    private final ActorDirectory actorDirectory;
    // Mismo mapper JSON que usan los controladores: las respuestas del filtro salen con el formato de ApiResponse
    private final ObjectMapper objectMapper;

    public SecurityInterceptor(IdentityProvider identityProvider, ActorDirectory actorDirectory, ObjectMapper objectMapper) {
        this.identityProvider = identityProvider;
        this.actorDirectory = actorDirectory;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String url = request.getRequestURI();
        String method = request.getMethod();
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || authHeader.isBlank()) {
            logger.warn("Token de autorización faltante para: {} {}", method, url);
            writeError(response, HttpStatus.UNAUTHORIZED, "Token de autorización faltante");
            return false;
        }

        // Si ms-security falla lanza SecurityServiceException, que GlobalExceptionHandler traduce a 503
        Authorization authorization = identityProvider.authorize(authHeader, url, method);

        if (!authorization.validToken()) {
            logger.warn("Token inválido para: {} {}", method, url);
            writeError(response, HttpStatus.UNAUTHORIZED, INVALID_TOKEN);
            return false;
        }

        if (!authorization.allowed()) {
            logger.warn("Permiso denegado para: {} {}", method, url);
            String message = authorization.message() != null ? authorization.message() : "Permiso denegado";
            writeError(response, HttpStatus.FORBIDDEN, message);
            return false;
        }

        Actor actor = actorDirectory.resolve(authorization.userId(), authorization.roles());
        RequestCurrentActor.store(request, actor);
        logger.info("Acceso autorizado para: {} {}", method, url);
        return true;
    }

    // Bug #25: UTF-8 explícito (antes salía ISO-8859-1) y formato ApiResponse, igual que el resto de la API
    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(message)));
    }
}
