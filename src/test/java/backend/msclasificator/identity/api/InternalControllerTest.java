package backend.msclasificator.identity.api;

import backend.msclasificator.identity.application.InternalService;
import backend.msclasificator.patient.api.dto.PatientCreateDTO;
import backend.msclasificator.patient.application.PatientService;
import backend.msclasificator.shared.api.ApiResponse;
import backend.msclasificator.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// ADR-016: rutas internas que llama ms-security con secretKey; register/doctor y register/patient ya no existen.
@ExtendWith(MockitoExtension.class)
class InternalControllerTest {

    private static final String SECRET = "secreto-de-prueba";
    private static final String BASE = "/api/public/internal";
    private static final String PATIENT = "{\"userId\":\"u1\",\"document\":\"CC10203040\",\"dob\":\"2000-01-31\",\"sex\":\"F\"}";

    @Mock private InternalService internalService;
    @Mock private PatientService patientService;
    @Spy private InternalSecret internalSecret = new InternalSecret(SECRET);

    @InjectMocks private InternalController controller;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    @DisplayName("patients con secretKey: 201 y crea el paciente sin pedir el rol")
    void registraPaciente() throws Exception {
        when(patientService.createForRegistration(any(PatientCreateDTO.class))).thenReturn(ApiResponse.success("Paciente registrado exitosamente."));

        mvc.perform(post(BASE + "/patients").header("secretKey", SECRET).contentType(MediaType.APPLICATION_JSON).content(PATIENT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("patients rechazado por el servicio: 400 con su motivo")
    void pacienteRechazado() throws Exception {
        when(patientService.createForRegistration(any(PatientCreateDTO.class)))
                .thenReturn(ApiResponse.error("Ya existe un paciente con el documento: CC10203040"));

        mvc.perform(post(BASE + "/patients").header("secretKey", SECRET).contentType(MediaType.APPLICATION_JSON).content(PATIENT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Ya existe un paciente con el documento: CC10203040"));
    }

    @Test
    @DisplayName("patients con documento de formato inválido: 400 de validación sin llegar al servicio")
    void documentoInvalido() throws Exception {
        mvc.perform(post(BASE + "/patients").header("secretKey", SECRET).contentType(MediaType.APPLICATION_JSON)
                        .content(PATIENT.replace("CC10203040", "X1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
        verifyNoInteractions(patientService);
    }

    @Test
    @DisplayName("patients sin secretKey o con una distinta: 401 y no crea nada")
    void pacienteSinSecreto() throws Exception {
        mvc.perform(post(BASE + "/patients").contentType(MediaType.APPLICATION_JSON).content(PATIENT))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Acceso interno no autorizado"));
        mvc.perform(post(BASE + "/patients").header("secretKey", "otra").contentType(MediaType.APPLICATION_JSON).content(PATIENT))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(patientService);
    }

    @Test
    @DisplayName("C-3: exist-relation exige secretKey; con ella responde el boolean")
    void existRelation() throws Exception {
        when(internalService.existRelation("u1")).thenReturn(true);

        mvc.perform(get(BASE + "/exist-relation/u1").header("secretKey", SECRET))
                .andExpect(status().isOk()).andExpect(content().string("true"));
        mvc.perform(get(BASE + "/exist-relation/u1")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("las rutas que usa el front siguen sin secreto")
    void rutasDelFront() throws Exception {
        when(internalService.existRelationWithPatient("u1")).thenReturn(false);

        mvc.perform(get(BASE + "/exist-relation-patient/u1")).andExpect(status().isOk()).andExpect(content().string("false"));
    }

    @Test
    @DisplayName("register/doctor y register/patient ya no existen: ningún método las mapea")
    void registrosPublicosCerrados() {
        java.util.List<String> rutas = java.util.Arrays.stream(InternalController.class.getDeclaredMethods())
                .flatMap(m -> java.util.stream.Stream.concat(
                        java.util.Optional.ofNullable(m.getAnnotation(org.springframework.web.bind.annotation.PostMapping.class))
                                .stream().flatMap(a -> java.util.Arrays.stream(a.value())),
                        java.util.Optional.ofNullable(m.getAnnotation(org.springframework.web.bind.annotation.GetMapping.class))
                                .stream().flatMap(a -> java.util.Arrays.stream(a.value()))))
                .toList();
        org.assertj.core.api.Assertions.assertThat(rutas).noneMatch(r -> r.startsWith("register"));
    }

    @Test
    @DisplayName("sin ms.secret.key el servicio no arranca")
    void sinClave() {
        assertThatThrownBy(() -> new InternalSecret(" "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MS_SECRET_KEY");
    }
}
