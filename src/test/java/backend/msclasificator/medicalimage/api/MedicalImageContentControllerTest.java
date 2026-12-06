package backend.msclasificator.medicalimage.api;

import backend.msclasificator.medicalimage.application.MedicalImageService;
import backend.msclasificator.medicalimage.application.exception.ImageStorageException;
import backend.msclasificator.medicalimage.application.port.out.StoredImage;
import backend.msclasificator.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayInputStream;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// ADR-014: la imagen se entrega por la API con cabeceras que impiden cachearla y adivinar su tipo
class MedicalImageContentControllerTest {

    private MedicalImageService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(MedicalImageService.class);
        mvc = MockMvcBuilders.standaloneSetup(new MedicalImageController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /{id}/content: bytes con no-store, inline y nosniff")
    void contenido() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G'};
        when(service.openContent(5)).thenReturn(new StoredImage(new ByteArrayInputStream(png), "image/png", png.length));

        mvc.perform(get("/api/medical-images/5/content"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Content-Length", "4"))
                .andExpect(header().string("Cache-Control", "no-store, private"))
                .andExpect(header().string("Content-Disposition", "inline"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(png));
    }

    @Test
    @DisplayName("GET /{id}/content: imagen inexistente responde 400 con ApiResponse")
    void inexistente() throws Exception {
        when(service.openContent(9)).thenThrow(new IllegalArgumentException("Imagen médica no encontrada con ID: 9"));

        mvc.perform(get("/api/medical-images/9/content"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Imagen médica no encontrada con ID: 9"));
    }

    @Test
    @DisplayName("GET /{id}/content: fallo del storage responde 503")
    void storageCaido() throws Exception {
        when(service.openContent(5)).thenThrow(new ImageStorageException("No se pudo leer la imagen: k", "minio"));

        mvc.perform(get("/api/medical-images/5/content"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.success").value(false));
    }
}
