package backend.msclasificator.medicalimage.api.dto;

// URL firmada de corta duración para acceso directo a una imagen (ADR-014, GET /api/medical-images/{id}/url)
public record MedicalImageUrlDTO(String url, long expiresInSeconds) {
}
