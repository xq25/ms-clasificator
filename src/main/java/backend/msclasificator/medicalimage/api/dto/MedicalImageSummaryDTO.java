package backend.msclasificator.medicalimage.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicalImageSummaryDTO {

    private Integer id;
    private String imageKey;
    private String provider;
    private String contentType;
    private String medicalImageTypeName;

    // false si el tipo de la imagen está retirado (soft delete, ADR-013)
    private Boolean medicalImageTypeActive;
    private Long fileSize;
    private LocalDateTime createdAt;

    // false si la imagen está retirada (soft delete, ADR-013)
    private Boolean active;

}
