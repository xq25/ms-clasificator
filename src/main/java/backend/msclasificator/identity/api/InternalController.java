package backend.msclasificator.identity.api;

import backend.msclasificator.identity.application.InternalService;
import backend.msclasificator.patient.api.dto.PatientCreateDTO;
import backend.msclasificator.patient.api.dto.PatientSummaryDTO;
import backend.msclasificator.patient.application.PatientService;
import backend.msclasificator.shared.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Rutas internas entre microservicios (ADR-016).
 * <ul>
 *   <li>Las que llama ms-security exigen la cabecera secretKey: exist-relation (C-3) y patients (alta desde el registro).</li>
 *   <li>exist-relation-doctor, exist-relation-patient y exists-doctor-in-area las llama el front sin secreto: siguen igual
 *       hasta que el front pase por una ruta protegida (mejora futura).</li>
 *   <li>register/doctor y register/patient se quitaron: eran públicas y creaban doctores o pacientes para cualquier
 *       usuario. El doctor lo crea admin con POST /api/doctors; el paciente, ms-security al registrar.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/public/internal")
public class InternalController {
    @Autowired
    private InternalService internalService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private InternalSecret internalSecret;

    @GetMapping("exist-relation/{userId}")
    public boolean existRelationWithDoctorOrPatient(@RequestHeader(value = "secretKey", required = false) String secretKey,
                                                    @PathVariable String userId){
        this.internalSecret.require(secretKey);
        return this.internalService.existRelation(userId);
    }

    @GetMapping("exist-relation-doctor/{userId}")
    public boolean existRelationWithDoctor(@PathVariable String userId){
        return this.internalService.existRelationWithDoctor(userId);
    }

    @GetMapping("exist-relation-patient/{userId}")
    public boolean existRelationWithPatient(@PathVariable String userId){
        return this.internalService.existRelationWithPatient(userId);
    }

    @GetMapping("exists-doctor-in-area/{doctorId}/{evaluationAreaId}")
    public boolean existsDoctorInArea(@PathVariable Integer doctorId, @PathVariable Integer evaluationAreaId){
        return this.internalService.existsDoctorInArea(doctorId, evaluationAreaId);
    }

    /**
     * Alta del paciente de un usuario recién registrado en ms-security (ADR-016): 201, o 400 con el motivo (documento
     * repetido o con formato inválido, fecha futura…), que ms-security le muestra a la persona. 401 sin secretKey.
     */
    @PostMapping("patients")
    public ResponseEntity<ApiResponse<PatientSummaryDTO>> registerPatient(
            @RequestHeader(value = "secretKey", required = false) String secretKey,
            @Valid @RequestBody PatientCreateDTO patientCreateDTO){
        this.internalSecret.require(secretKey);
        ApiResponse<PatientSummaryDTO> response = this.patientService.createForRegistration(patientCreateDTO);
        return ResponseEntity.status(response.isSuccess() ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST).body(response);
    }
}
