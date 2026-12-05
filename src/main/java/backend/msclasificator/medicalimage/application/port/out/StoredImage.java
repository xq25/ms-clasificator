package backend.msclasificator.medicalimage.application.port.out;

import java.io.InputStream;

// Contenido de una imagen leído del almacenamiento (ADR-014): se sirve a través de la API, sin URLs.
// Quien lo recibe es responsable de cerrar el stream.
public record StoredImage(InputStream content, String contentType, long size) {
}
