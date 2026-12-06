package backend.msclasificator.platform.security;

import backend.msclasificator.identity.application.ActorDirectory;
import backend.msclasificator.identity.application.exception.SecurityServiceException;
import backend.msclasificator.identity.application.port.out.IdentityProvider;
import backend.msclasificator.identity.domain.Actor;
import backend.msclasificator.identity.domain.Authorization;
import backend.msclasificator.identity.infrastructure.web.RequestCurrentActor;
import backend.msclasificator.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// ADR-014 fase 1: el interceptor usa authorize y deja el Actor en la petición
class SecurityInterceptorTest {

    private static final String TOKEN = "Bearer t";

    // Devuelve lo que ven los servicios a través del puerto CurrentActor
    @RestController
    static class Eco {
        private final RequestCurrentActor currentActor = new RequestCurrentActor();

        @GetMapping("/api/eco")
        String eco() {
            Actor a = currentActor.get();
            return a.userId() + "|" + a.doctorId() + "|" + a.patientId() + "|" + a.isAdmin();
        }
    }

    private IdentityProvider identityProvider;
    private ActorDirectory actorDirectory;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        identityProvider = mock(IdentityProvider.class);
        actorDirectory = mock(ActorDirectory.class);
        mvc = MockMvcBuilders.standaloneSetup(new Eco())
                .addInterceptors(new SecurityInterceptor(identityProvider, actorDirectory, new ObjectMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("permitido: arma el Actor y los servicios lo leen por CurrentActor")
    void permitido() throws Exception {
        when(identityProvider.authorize(TOKEN, "/api/eco", "GET"))
                .thenReturn(new Authorization(true, "u1", Set.of("admin"), "Permiso concedido"));
        when(actorDirectory.resolve("u1", Set.of("admin"))).thenReturn(Actor.user("u1", Set.of("admin"), 3, null));

        mvc.perform(get("/api/eco").header("Authorization", TOKEN))
                .andExpect(status().isOk())
                .andExpect(content().string("u1|3|null|true"));
    }

    @Test
    @DisplayName("sin header Authorization: 401 sin llamar a ms-security")
    void sinToken() throws Exception {
        mvc.perform(get("/api/eco"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Token de autorización faltante"));
        verify(identityProvider, never()).authorize(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("token inválido (userId null): 401")
    void tokenInvalido() throws Exception {
        when(identityProvider.authorize(TOKEN, "/api/eco", "GET"))
                .thenReturn(new Authorization(false, null, Set.of(), "Token inválido o usuario no encontrado"));

        mvc.perform(get("/api/eco").header("Authorization", TOKEN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Token inválido o usuario no encontrado"));
    }

    @Test
    @DisplayName("token válido sin permiso de ruta: 403 con el mensaje de ms-security")
    void sinPermiso() throws Exception {
        when(identityProvider.authorize(TOKEN, "/api/eco", "GET"))
                .thenReturn(new Authorization(false, "u1", Set.of("Patient"), "Permiso denegado"));

        mvc.perform(get("/api/eco").header("Authorization", TOKEN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Permiso denegado"));
        verify(actorDirectory, never()).resolve(anyString(), org.mockito.ArgumentMatchers.anySet());
    }

    @Test
    @DisplayName("ms-security caído: 503 (ADR-009)")
    void msSecurityCaido() throws Exception {
        when(identityProvider.authorize(TOKEN, "/api/eco", "GET"))
                .thenThrow(new SecurityServiceException("No se pudo validar el permiso en ms-security"));

        mvc.perform(get("/api/eco").header("Authorization", TOKEN))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("sin petición (endpoints internos, tareas): el actor es SYSTEM")
    void sinPeticion() {
        org.assertj.core.api.Assertions.assertThat(new RequestCurrentActor().get()).isSameAs(Actor.SYSTEM);
    }
}
