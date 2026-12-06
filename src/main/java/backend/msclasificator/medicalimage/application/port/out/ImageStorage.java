package backend.msclasificator.medicalimage.application.port.out;

import java.time.Duration;

// Puerto hacia el almacenamiento de imágenes (MinIO hoy; S3/R2 preparado, ADR-012).
// Desde ADR-014 no entrega URLs largas: las imágenes se sirven por la API con open().
// No valida tipo ni tamaño: eso lo hace MedicalImageService antes de subir.
// Ante fallo del proveedor, los métodos lanzan ImageStorageException.
public interface ImageStorage {

    // Devuelve el imageKey generado ({folder}/{uuid}.{extensión})
    String upload(ImageFile file, String folder);

    // Contenido del archivo para servirlo a través de la API (ADR-014, GET /api/medical-images/{id}/content)
    StoredImage open(String imageKey);

    // URL firmada de corta duración, solo para casos que necesitan acceso directo (ADR-014: 60 s)
    String presignedUrl(String imageKey, Duration ttl);

    void delete(String imageKey);

    boolean exists(String imageKey);

    String providerName();
}
