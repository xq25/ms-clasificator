package backend.msclasificator.shared.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bug #24: los errores de formato del cliente responden 4xx con ApiResponse, no 500.
// Controlador de prueba + GlobalExceptionHandler real, sin contexto de Spring ni BD.
class ErroresDeFormatoControllerTest {

    enum Color { ROJO, VERDE }

    record Cuerpo(String name, Color color, Date fecha, Integer numero) { }

    @RestController
    static class ControladorDePrueba {
        @PostMapping("/prueba")
        String crear(@RequestBody Cuerpo cuerpo) { return "ok"; }

        @GetMapping("/prueba/prohibido")
        String prohibido() {
            throw new backend.msclasificator.identity.application.exception.ForbiddenActionException("No tiene permiso para modificar datos clínicos");
        }

        @GetMapping("/prueba/{id}")
        String porId(@PathVariable Integer id) { return "ok"; }

        @GetMapping("/prueba/buscar")
        String buscar(@RequestParam String query) { return "ok"; }

        @PostMapping(value = "/prueba/subir", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        String subir(@RequestPart("file") MultipartFile file) { return "ok"; }
    }

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("JSON mal formado: 400")
    void jsonMalFormado() throws Exception {
        mvc.perform(post("/prueba").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"x\","))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("El cuerpo de la petición no es un JSON válido"));
    }

    @Test
    @DisplayName("cuerpo ausente: 400")
    void cuerpoAusente() throws Exception {
        mvc.perform(post("/prueba").contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Falta el cuerpo de la petición"));
    }

    @Test
    @DisplayName("enum inválido: 400 con los valores permitidos")
    void enumInvalido() throws Exception {
        mvc.perform(post("/prueba").contentType(MediaType.APPLICATION_JSON).content("{\"color\": \"AZUL\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Valor inválido para 'color': 'AZUL'. Valores permitidos: ROJO, VERDE"));
    }

    @Test
    @DisplayName("fecha con formato inválido: 400 indicando yyyy-MM-dd")
    void fechaInvalida() throws Exception {
        mvc.perform(post("/prueba").contentType(MediaType.APPLICATION_JSON).content("{\"fecha\": \"15/03/2024\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Formato inválido para 'fecha': '15/03/2024'. Use yyyy-MM-dd"));
    }

    @Test
    @DisplayName("número inválido en el cuerpo: 400 con el campo")
    void numeroInvalido() throws Exception {
        mvc.perform(post("/prueba").contentType(MediaType.APPLICATION_JSON).content("{\"numero\": \"diez\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Valor inválido para 'numero': 'diez'"));
    }

    @Test
    @DisplayName("id no numérico en la ruta: 400")
    void idNoNumerico() throws Exception {
        mvc.perform(get("/prueba/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El parámetro 'id' debe ser numérico (recibido: 'abc')"));
    }

    @Test
    @DisplayName("query param obligatorio faltante: 400")
    void parametroFaltante() throws Exception {
        mvc.perform(get("/prueba/buscar"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Falta el parámetro obligatorio 'query'"));
    }

    @Test
    @DisplayName("parte multipart faltante: 400")
    void parteFaltante() throws Exception {
        mvc.perform(multipart("/prueba/subir").param("otro", "x"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Falta la parte obligatoria 'file'"));
    }

    @Test
    @DisplayName("método no permitido: 405")
    void metodoNoPermitido() throws Exception {
        mvc.perform(patch("/prueba/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.message").value("Método PATCH no permitido para esta ruta"));
    }

    @Test
    @DisplayName("Content-Type no soportado: 415")
    void contentTypeNoSoportado() throws Exception {
        mvc.perform(post("/prueba").contentType(MediaType.TEXT_PLAIN).content("name=x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Content-Type 'text/plain' no soportado; use ")));
    }

    @Test
    @DisplayName("acción no permitida para el actor (ADR-014): 403 con ApiResponse")
    void accionProhibida() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/prueba/prohibido"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("No tiene permiso para modificar datos clínicos"));
    }
}
