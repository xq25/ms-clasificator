package backend.msclasificator.diagnosiscatalog.application;

import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticCreateDTO;
import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticResponseDTO;
import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticSummaryDTO;
import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticUpdateDTO;
import backend.msclasificator.shared.api.PageRequestDTO;
import backend.msclasificator.shared.api.ApiResponse;
import backend.msclasificator.shared.api.PagedResponse;
import backend.msclasificator.shared.application.PageResult;
import backend.msclasificator.diagnosiscatalog.api.mapper.MedicalDiagnosticMapper;
import backend.msclasificator.diagnosiscatalog.domain.MedicalDiagnostic;
import backend.msclasificator.dataset.application.port.out.CategoryDiagnosticRepository;
import backend.msclasificator.dataset.application.port.out.DatasetRepository;
import backend.msclasificator.diagnosiscatalog.application.port.out.MedicalDiagnosticRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class MedicalDiagnosticService {

    @Autowired
    private MedicalDiagnosticRepository medicalDiagnosticRepository;

    @Autowired
    private MedicalDiagnosticMapper medicalDiagnosticMapper;

    @Autowired
    private CategoryDiagnosticRepository diagnosticCategoryDatasetRepository;

    @Autowired
    private DatasetRepository datasetRepository;



    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<MedicalDiagnosticResponseDTO>> findAll(PageRequestDTO pageRequest) {
        PageResult<MedicalDiagnosticResponseDTO> page = medicalDiagnosticRepository.findAll(pageRequest.toPageQuery())
                .map(medicalDiagnosticMapper::toResponseDTO);

        return ApiResponse.success(
                PagedResponse.<MedicalDiagnosticResponseDTO>builder()
                        .content(page.content())
                        .page(page.page())
                        .size(page.size())
                        .totalElements(page.totalElements())
                        .totalPages(page.totalPages())
                        .last(page.last())
                        .build(),
                "Diagnósticos médicos encontrados exitosamente"
        );
    }

    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<MedicalDiagnosticSummaryDTO>> searchByName(String query, PageRequestDTO pageRequest) {
        try {
            PageResult<MedicalDiagnosticSummaryDTO> page = medicalDiagnosticRepository
                    .searchByName(query, pageRequest.toPageQuery())
                    .map(medicalDiagnosticMapper::toSummaryDTO);

            return ApiResponse.success(
                    PagedResponse.<MedicalDiagnosticSummaryDTO>builder()
                            .content(page.content())
                            .page(page.page())
                            .size(page.size())
                            .totalElements(page.totalElements())
                            .totalPages(page.totalPages())
                            .last(page.last())
                            .build(),
                    "Resultados de búsqueda por nombre"
            );
        } catch (Exception ex) {
            return ApiResponse.error("Error al buscar diagnósticos por nombre: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<PagedResponse<MedicalDiagnosticSummaryDTO>> searchByCode(String query, PageRequestDTO pageRequest) {
        try {
            PageResult<MedicalDiagnosticSummaryDTO> page = medicalDiagnosticRepository
                    .searchByCode(query, pageRequest.toPageQuery())
                    .map(medicalDiagnosticMapper::toSummaryDTO);

            return ApiResponse.success(
                    PagedResponse.<MedicalDiagnosticSummaryDTO>builder()
                            .content(page.content())
                            .page(page.page())
                            .size(page.size())
                            .totalElements(page.totalElements())
                            .totalPages(page.totalPages())
                            .last(page.last())
                            .build(),
                    "Resultados de búsqueda por código"
            );
        } catch (Exception ex) {
            return ApiResponse.error("Error al buscar diagnósticos por código: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<Long> count() {
        return ApiResponse.success(medicalDiagnosticRepository.count(), "Total de diagnósticos médicos");
    }

    @Transactional(readOnly = true)
    public ApiResponse<MedicalDiagnosticResponseDTO> findById(Integer id) {
        try {
            // Por id también se ve un diagnóstico retirado, marcado con active=false (ADR-013)
            MedicalDiagnostic medicalDiagnostic = medicalDiagnosticRepository.findByIdIncludingRetired(id)
                    .orElseThrow(() -> new IllegalArgumentException("Diagnóstico médico no encontrado con ID: " + id));
            return ApiResponse.success(medicalDiagnosticMapper.toResponseDTO(medicalDiagnostic), "Diagnóstico médico encontrado");
        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        } catch (Exception ex) {
            return ApiResponse.error("Error al buscar diagnóstico por ID: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public ApiResponse<List<MedicalDiagnosticSummaryDTO>> findByParentDiagnosticId(Integer parentDiagnosticId) {
        try {
            if(!this.medicalDiagnosticRepository.existsById(parentDiagnosticId)){
                return ApiResponse.error("No se encontró un diagnóstico padre con ID: " + parentDiagnosticId);
            }

            List<MedicalDiagnosticSummaryDTO> diagnostics = medicalDiagnosticRepository
                    .findByParentDiagnosticId(parentDiagnosticId)
                    .stream()
                    .map(medicalDiagnosticMapper::toSummaryDTO)
                    .toList();
            return ApiResponse.success(diagnostics, "Diagnósticos médicos encontrados para el diagnóstico padre ID: " + parentDiagnosticId);
        } catch (Exception ex) {
            return ApiResponse.error("Error al buscar diagnósticos por ID de diagnóstico padre: " + ex.getMessage());
        }
    }

    @Transactional
    public ApiResponse<MedicalDiagnosticResponseDTO> create(MedicalDiagnosticCreateDTO medicalDiagnosticCreateDTO) {
        try {
            if (medicalDiagnosticCreateDTO == null) {
                return ApiResponse.error("El DTO no puede ser nulo");
            }

            // Validamos que el codigo sea unico
            if (medicalDiagnosticRepository.findByDiagnosticCodeIncludingRetired(medicalDiagnosticCreateDTO.getDiagnosticCode()).isPresent()) {
                return ApiResponse.error("Ya existe un diagnóstico con el código: " + medicalDiagnosticCreateDTO.getDiagnosticCode());
            }

            MedicalDiagnostic medicalDiagnostic = medicalDiagnosticMapper.toEntity(medicalDiagnosticCreateDTO);
            if (medicalDiagnosticCreateDTO.getParentDiagnosticId() != null) {
                MedicalDiagnostic parentDiagnostic = medicalDiagnosticRepository
                        .findById(medicalDiagnosticCreateDTO.getParentDiagnosticId())
                        .orElseThrow(() -> new IllegalArgumentException("Diagnóstico padre no encontrado con ID: "
                                + medicalDiagnosticCreateDTO.getParentDiagnosticId()));
                // Si encuentra el diagnostico padre, se lo asignamos.
                medicalDiagnostic.setParentDiagnostic(parentDiagnostic);
            }

            MedicalDiagnostic saved = medicalDiagnosticRepository.save(medicalDiagnostic);
            return ApiResponse.success(medicalDiagnosticMapper.toResponseDTO(saved), "Diagnóstico médico creado exitosamente");

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    @Transactional
    public ApiResponse<MedicalDiagnosticResponseDTO> update(Integer id, MedicalDiagnosticUpdateDTO medicalDiagnosticUpdateDTO) {
        try {
            if (medicalDiagnosticUpdateDTO == null) {
                throw new IllegalArgumentException("El DTO no puede ser nulo");
            }

            MedicalDiagnostic medicalDiagnostic = medicalDiagnosticRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Diagnóstico médico no encontrado con ID: " + id));

            // Validamos el codigo de diagnostico
            MedicalDiagnostic existingByCode = medicalDiagnosticRepository
                    .findByDiagnosticCodeIncludingRetired(medicalDiagnosticUpdateDTO.getDiagnosticCode()).orElse(null);
            if (existingByCode != null && !existingByCode.getId().equals(id)) {
                throw new IllegalArgumentException("Ya existe un diagnóstico con el código: "
                        + medicalDiagnosticUpdateDTO.getDiagnosticCode());
            }

            // Bug #27: el padre también se actualiza, con las reglas de add/remove-sub-diagnostic
            Integer newParentId = medicalDiagnosticUpdateDTO.getParentDiagnosticId();
            MedicalDiagnostic currentParent = medicalDiagnostic.getParentDiagnostic();
            Integer currentParentId = currentParent == null ? null : currentParent.getId();
            MedicalDiagnostic newParent = currentParent;
            if (!Objects.equals(newParentId, currentParentId)) {
                newParent = resolveNewParent(medicalDiagnostic, newParentId);
            }

            medicalDiagnostic.setDiagnosticCode(medicalDiagnosticUpdateDTO.getDiagnosticCode());
            medicalDiagnostic.setDiagnosticName(medicalDiagnosticUpdateDTO.getDiagnosticName());
            medicalDiagnostic.setParentDiagnostic(newParent);

            MedicalDiagnostic updated = medicalDiagnosticRepository.save(medicalDiagnostic);
            return ApiResponse.success(medicalDiagnosticMapper.toResponseDTO(updated), "Diagnóstico médico actualizado exitosamente");

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    @Transactional
    // Soft delete (ADR-013): retira el diagnóstico del catálogo. Lo histórico que lo referencia se conserva.
    public ApiResponse<Void> delete(Integer id) {
        try {
            MedicalDiagnostic medicalDiagnostic = medicalDiagnosticRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Diagnóstico médico no encontrado con ID: " + id));
            String code = medicalDiagnostic.getDiagnosticCode();

            long hijosActivos = medicalDiagnosticRepository.countActiveChildren(id);
            if (hijosActivos > 0) {
                return ApiResponse.error("No se puede retirar el diagnóstico " + code + ": tiene " + hijosActivos
                        + (hijosActivos == 1 ? " sub-diagnóstico activo." : " sub-diagnósticos activos."));
            }

            // En uso vigente: lo retirado (categorías y datasets viejos) no bloquea
            if (diagnosticCategoryDatasetRepository.existsByMedicalDiagnosticId(id)) {
                return ApiResponse.error("No se puede retirar el diagnóstico " + code
                        + ": define categorías activas de datasets. Quítelo primero de esas categorías.");
            }

            if (datasetRepository.existsByMedicalDiagnosticId(id)) {
                return ApiResponse.error("No se puede retirar el diagnóstico " + code
                        + ": es el diagnóstico padre de un dataset activo. Retire primero el dataset.");
            }

            medicalDiagnostic.retire();
            medicalDiagnosticRepository.save(medicalDiagnostic);
            return ApiResponse.success("Diagnóstico médico retirado exitosamente");

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    @Transactional
    public ApiResponse<MedicalDiagnosticResponseDTO> addSubDiagnostic(Integer parentDiagnosticId, Integer subDiagnosticId) {
        try {
            if (parentDiagnosticId == null || subDiagnosticId == null) {
                return ApiResponse.error("Los IDs del diagnóstico padre y del sub-diagnóstico no pueden ser nulos");
            }

            if (parentDiagnosticId.equals(subDiagnosticId)) {
                return ApiResponse.error("Un diagnóstico no puede ser sub-diagnóstico de sí mismo");
            }

            MedicalDiagnostic parentDiagnostic = medicalDiagnosticRepository.findById(parentDiagnosticId)
                    .orElseThrow(() -> new IllegalArgumentException("Diagnóstico padre no encontrado con ID: " + parentDiagnosticId));

            MedicalDiagnostic subDiagnostic = medicalDiagnosticRepository.findById(subDiagnosticId)
                    .orElseThrow(() -> new IllegalArgumentException("Sub-diagnóstico no encontrado con ID: " + subDiagnosticId));

            if (subDiagnostic.getParentDiagnostic() != null
                    && !subDiagnostic.getParentDiagnostic().getId().equals(parentDiagnosticId)) {
                throw new IllegalArgumentException("Este sub-diagnóstico ya está asignado a otro diagnóstico padre");
            }

            // Bug #18: el sub-diagnóstico no puede ser ancestro del padre propuesto
            if (isAncestor(subDiagnostic, parentDiagnostic)) {
                return ApiResponse.error(cycleMessage(subDiagnostic, parentDiagnostic));
            }

            subDiagnostic.setParentDiagnostic(parentDiagnostic);
            MedicalDiagnostic updated = medicalDiagnosticRepository.save(subDiagnostic);

            return ApiResponse.success(medicalDiagnosticMapper.toResponseDTO(updated), "Sub-diagnóstico agregado exitosamente al diagnóstico padre");

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    @Transactional
    public ApiResponse<MedicalDiagnosticResponseDTO> removeSubDiagnostic(Integer parentDiagnosticId, Integer subDiagnosticId) {
        try {
            if (parentDiagnosticId == null || subDiagnosticId == null) {
                return ApiResponse.error("Los IDs del diagnóstico padre y del sub-diagnóstico no pueden ser nulos");
            }

            if (!this.medicalDiagnosticRepository.existsById(parentDiagnosticId)) {
                return ApiResponse.error("No se encontró un diagnóstico padre con ID: " + parentDiagnosticId);
            }

            MedicalDiagnostic subDiagnostic = medicalDiagnosticRepository.findById(subDiagnosticId)
                    .orElseThrow(() -> new IllegalArgumentException("Sub-diagnóstico no encontrado con ID: " + subDiagnosticId));

            if (subDiagnostic.getParentDiagnostic() == null
                    || !subDiagnostic.getParentDiagnostic().getId().equals(parentDiagnosticId)) {
                return ApiResponse.error("Este sub-diagnóstico no pertenece al diagnóstico padre indicado");
            }

            // Validar que el subdiagnostico que se va a remover no este dentro de una configuracion.
            if (this.diagnosticCategoryDatasetRepository.existsByMedicalDiagnosticIdIncludingRetired(subDiagnosticId)) {
                return ApiResponse.error("No se puede remover este sub-diagnóstico porque está asignado a una categoría dentro de un dataset.");
            }

            subDiagnostic.setParentDiagnostic(null);
            MedicalDiagnostic updated = medicalDiagnosticRepository.save(subDiagnostic);

            return ApiResponse.success(medicalDiagnosticMapper.toResponseDTO(updated), "Sub-diagnóstico removido del diagnóstico padre exitosamente");

        } catch (IllegalArgumentException ex) {
            return ApiResponse.error(ex.getMessage());
        }
    }

    // Bug #27: valida el cambio de padre desde update. Devuelve el padre nuevo (null = raíz).
    // Un diagnóstico en una categoría de dataset no cambia de padre: la categoría exige que sea
    // sub-diagnóstico del diagnóstico padre del dataset (misma regla que removeSubDiagnostic).
    private MedicalDiagnostic resolveNewParent(MedicalDiagnostic diagnostic, Integer newParentId) {
        if (diagnosticCategoryDatasetRepository.existsByMedicalDiagnosticIdIncludingRetired(diagnostic.getId())) {
            throw new IllegalArgumentException("No se puede cambiar el diagnóstico padre de " + diagnostic.getDiagnosticCode()
                    + " porque está asignado a una categoría dentro de un dataset.");
        }
        if (newParentId == null) {
            return null;
        }
        if (newParentId.equals(diagnostic.getId())) {
            throw new IllegalArgumentException("Un diagnóstico no puede ser sub-diagnóstico de sí mismo");
        }
        MedicalDiagnostic newParent = medicalDiagnosticRepository.findById(newParentId)
                .orElseThrow(() -> new IllegalArgumentException("Diagnóstico padre no encontrado con ID: " + newParentId));
        if (isAncestor(diagnostic, newParent)) {
            throw new IllegalArgumentException(cycleMessage(diagnostic, newParent));
        }
        return newParent;
    }

    private static String cycleMessage(MedicalDiagnostic child, MedicalDiagnostic parent) {
        return "No se puede asignar " + child.getDiagnosticCode() + " como sub-diagnóstico de " + parent.getDiagnosticCode()
                + ": " + child.getDiagnosticCode() + " ya es ancestro de " + parent.getDiagnosticCode() + " (se formaría un ciclo)";
    }

    // true si "candidate" aparece en la cadena de ancestros de "diagnostic".
    // El set de visitados evita un bucle infinito si ya existiera un ciclo en los datos.
    private boolean isAncestor(MedicalDiagnostic candidate, MedicalDiagnostic diagnostic) {
        Set<Integer> visitados = new HashSet<>();
        MedicalDiagnostic actual = diagnostic.getParentDiagnostic();
        while (actual != null && visitados.add(actual.getId())) {
            if (actual.getId().equals(candidate.getId())) {
                return true;
            }
            actual = actual.getParentDiagnostic();
        }
        return false;
    }
}
