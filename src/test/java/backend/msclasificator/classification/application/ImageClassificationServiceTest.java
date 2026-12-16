package backend.msclasificator.classification.application;

import backend.msclasificator.classification.api.dto.ImageClassificationCreateDTO;
import backend.msclasificator.classification.api.dto.ImageClassificationResponseDTO;
import backend.msclasificator.classification.api.dto.ImageClassificationSummaryDTO;
import backend.msclasificator.classification.api.mapper.ImageClassificationMapper;
import backend.msclasificator.classification.application.port.out.ImageClassificationRepository;
import backend.msclasificator.classification.domain.ImageClassification;
import backend.msclasificator.dataset.application.port.out.CategoryDiagnosticRepository;
import backend.msclasificator.dataset.application.port.out.DatasetCategoryRepository;
import backend.msclasificator.dataset.application.port.out.DatasetRepository;
import backend.msclasificator.dataset.domain.CategoryDiagnostic;
import backend.msclasificator.dataset.domain.Dataset;
import backend.msclasificator.dataset.domain.DatasetCategory;
import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticSummaryDTO;
import backend.msclasificator.diagnosiscatalog.api.mapper.MedicalDiagnosticMapper;
import backend.msclasificator.diagnosiscatalog.domain.MedicalDiagnostic;
import backend.msclasificator.doctor.application.port.out.DoctorAreaRepository;
import backend.msclasificator.doctor.application.port.out.DoctorRepository;
import backend.msclasificator.doctor.domain.Doctor;
import backend.msclasificator.doctor.domain.EvaluationArea;
import backend.msclasificator.medicalimage.application.port.out.MedicalImageRepository;
import backend.msclasificator.medicalimage.domain.MedicalImage;
import backend.msclasificator.medicalimage.domain.MedicalImageType;
import backend.msclasificator.shared.api.ApiResponse;
import backend.msclasificator.shared.api.PageRequestDTO;
import backend.msclasificator.shared.api.PagedResponse;
import backend.msclasificator.shared.application.PageQuery;
import backend.msclasificator.shared.application.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import backend.msclasificator.identity.application.AccessPolicy;
import backend.msclasificator.identity.domain.Actor;
import org.mockito.Spy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageClassificationServiceTest {

    @Mock private ImageClassificationRepository imageClassificationRepository;
    @Mock private ImageClassificationMapper mapper;
    @Mock private DoctorRepository doctorRepository;
    @Mock private MedicalImageRepository medicalImageRepository;
    @Mock private DoctorAreaRepository doctorAreaRepository;
    @Mock private DatasetRepository datasetRepository;
    @Mock private DatasetCategoryRepository datasetCategoryRepository;
    @Mock private CategoryDiagnosticRepository categoryDiagnosticRepository;
    @Mock private MedicalDiagnosticMapper medicalDiagnosticMapper;

    // ADR-014: actor de sistema (sin reglas de pertenencia); las reglas se prueban en AccessPolicyTest
    private Actor actor = Actor.SYSTEM;
    @Spy private AccessPolicy accessPolicy = new AccessPolicy(() -> actor, null);
    @InjectMocks private ImageClassificationService service;

    private Doctor doctor;
    private MedicalImage imagen;
    private Dataset dataset;
    private DatasetCategory positivo;
    private final ImageClassificationCreateDTO dto = ImageClassificationCreateDTO.builder()
            .doctorId(2).medicalImgId(50).datasetCategoryId(31).build();

    @BeforeEach
    void setUp() {
        doctor = Doctor.builder().id(2).code("MED-01").build();
        EvaluationArea cardio = EvaluationArea.builder().id(1).codeArea("CARDIO").build();
        MedicalImageType ecg = MedicalImageType.builder().id(1).name("Electrocardiograma").evaluationArea(cardio).build();
        imagen = MedicalImage.builder().id(50).medicalImageType(ecg).build();
        dataset = Dataset.builder().id(9).name("Arritmias").build();
        positivo = DatasetCategory.builder().id(31).name("Positivo").numValue(3).dataset(dataset).build();
    }

    private void stubHastaAutorizacion() {
        when(doctorRepository.findById(2)).thenReturn(Optional.of(doctor));
        when(medicalImageRepository.findByIdIncludingRetired(50)).thenReturn(Optional.of(imagen));
        when(datasetRepository.findByMedicalImageTypeId(1)).thenReturn(Optional.of(dataset));
        when(doctorAreaRepository.existsByDoctorIdAndEvaluationAreaId(2, 1)).thenReturn(true);
    }

    @Nested
    @DisplayName("create (deslizamiento)")
    class Create {

        @Test
        @DisplayName("DTO nulo: error")
        void dtoNulo() {
            assertThat(service.create(null).getMessage()).isEqualTo("El DTO no puede ser nulo");
        }

        @Test
        @DisplayName("imagen retirada: error sin clasificar (ADR-013)")
        void imagenRetirada() {
            imagen.retire();
            when(doctorRepository.findById(2)).thenReturn(Optional.of(doctor));
            when(medicalImageRepository.findByIdIncludingRetired(50)).thenReturn(Optional.of(imagen));

            ApiResponse<ImageClassificationResponseDTO> response = service.create(dto);

            assertThat(response.isSuccess()).isFalse();
            assertThat(response.getMessage()).isEqualTo("La imagen médica 50 está retirada");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("imagen inexistente: error")
        void imagenInexistente() {
            when(doctorRepository.findById(2)).thenReturn(Optional.of(doctor));
            when(medicalImageRepository.findByIdIncludingRetired(50)).thenReturn(Optional.empty());

            assertThat(service.create(dto).getMessage()).isEqualTo("Imagen médica no encontrada con ID: 50");
        }

        @Test
        @DisplayName("doctor inexistente: error")
        void doctorInexistente() {
            when(doctorRepository.findById(2)).thenReturn(Optional.empty());

            assertThat(service.create(dto).getMessage()).isEqualTo("Doctor no encontrado con ID: 2");
        }

        @Test
        @DisplayName("tipo de imagen sin dataset: error y no guarda")
        void sinDataset() {
            when(doctorRepository.findById(2)).thenReturn(Optional.of(doctor));
            when(medicalImageRepository.findByIdIncludingRetired(50)).thenReturn(Optional.of(imagen));
            when(datasetRepository.findByMedicalImageTypeId(1)).thenReturn(Optional.empty());

            ApiResponse<ImageClassificationResponseDTO> response = service.create(dto);

            assertThat(response.isSuccess()).isFalse();
            assertThat(response.getMessage()).isEqualTo("El tipo de imagen médica no tiene un dataset configurado; no se puede clasificar");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("tipo de imagen sin área de evaluación: error")
        void sinArea() {
            imagen.getMedicalImageType().setEvaluationArea(null);
            when(doctorRepository.findById(2)).thenReturn(Optional.of(doctor));
            when(medicalImageRepository.findByIdIncludingRetired(50)).thenReturn(Optional.of(imagen));
            when(datasetRepository.findByMedicalImageTypeId(1)).thenReturn(Optional.of(dataset));

            assertThat(service.create(dto).getMessage())
                    .startsWith("El tipo de imagen médica no tiene un área de evaluación asignada");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("doctor fuera del área del tipo de imagen: error")
        void doctorSinAutorizacion() {
            when(doctorRepository.findById(2)).thenReturn(Optional.of(doctor));
            when(medicalImageRepository.findByIdIncludingRetired(50)).thenReturn(Optional.of(imagen));
            when(datasetRepository.findByMedicalImageTypeId(1)).thenReturn(Optional.of(dataset));
            when(doctorAreaRepository.existsByDoctorIdAndEvaluationAreaId(2, 1)).thenReturn(false);

            assertThat(service.create(dto).getMessage()).isEqualTo("El doctor no tiene autorización para diagnosticar ese tipo de imagen médica");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("categoría inexistente: error")
        void categoriaInexistente() {
            stubHastaAutorizacion();
            when(datasetCategoryRepository.findById(31)).thenReturn(Optional.empty());

            assertThat(service.create(dto).getMessage()).isEqualTo("Categoría no encontrada con ID: 31");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("categoría de otro dataset: error y no guarda")
        void categoriaDeOtroDataset() {
            DatasetCategory ajena = DatasetCategory.builder().id(31).name("Maligno")
                    .dataset(Dataset.builder().id(99).name("Pulmón").build()).build();
            stubHastaAutorizacion();
            when(datasetCategoryRepository.findById(31)).thenReturn(Optional.of(ajena));

            assertThat(service.create(dto).getMessage())
                    .isEqualTo("La categoría no pertenece al dataset 'Arritmias' del tipo de imagen");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("el doctor ya clasificó esa imagen: error")
        void duplicado() {
            stubHastaAutorizacion();
            when(datasetCategoryRepository.findById(31)).thenReturn(Optional.of(positivo));
            when(imageClassificationRepository.findByDoctorIdAndMedicalImageId(2, 50))
                    .thenReturn(Optional.of(new ImageClassification()));

            assertThat(service.create(dto).getMessage()).isEqualTo("Ya existe un diagnóstico dado por ese doctor a esa imagen médica");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("categoría sin sub-diagnósticos vigentes: error y no guarda")
        void categoriaVacia() {
            stubHastaAutorizacion();
            when(datasetCategoryRepository.findById(31)).thenReturn(Optional.of(positivo));
            when(imageClassificationRepository.findByDoctorIdAndMedicalImageId(2, 50)).thenReturn(Optional.empty());
            when(categoryDiagnosticRepository.findDefinitionAt(eq(31), any(LocalDateTime.class))).thenReturn(List.of());

            ApiResponse<ImageClassificationResponseDTO> response = service.create(dto);

            assertThat(response.isSuccess()).isFalse();
            assertThat(response.getMessage())
                    .isEqualTo("La categoría \"Positivo\" no tiene sub-diagnósticos; no se puede clasificar en ella");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("válido: guarda doctor, imagen, fecha y categoría; responde con los diagnósticos de la categoría")
        void valido() {
            MedicalDiagnostic i204 = MedicalDiagnostic.builder().id(301).diagnosticCode("I20.4").build();
            MedicalDiagnosticSummaryDTO i204Dto = MedicalDiagnosticSummaryDTO.builder().id(301).diagnosticCode("I20.4").build();
            ImageClassification nueva = new ImageClassification();
            stubHastaAutorizacion();
            when(datasetCategoryRepository.findById(31)).thenReturn(Optional.of(positivo));
            when(imageClassificationRepository.findByDoctorIdAndMedicalImageId(2, 50)).thenReturn(Optional.empty());
            when(mapper.toEntity(dto)).thenReturn(nueva);
            when(imageClassificationRepository.save(nueva)).thenReturn(nueva);
            when(mapper.toResponseDTO(nueva)).thenReturn(new ImageClassificationResponseDTO());
            when(categoryDiagnosticRepository.findDefinitionAt(eq(31), any(LocalDateTime.class)))
                    .thenReturn(List.of(CategoryDiagnostic.builder().medicalDiagnostic(i204).build()));
            when(medicalDiagnosticMapper.toSummaryDTO(i204)).thenReturn(i204Dto);

            ApiResponse<ImageClassificationResponseDTO> response = service.create(dto);

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getMessage()).isEqualTo("Diagnóstico de imagen creado exitosamente");
            assertThat(nueva.getDoctor()).isSameAs(doctor);
            assertThat(nueva.getMedicalImg()).isSameAs(imagen);
            assertThat(nueva.getDatasetCategory()).isSameAs(positivo);
            assertThat(nueva.getDiagnosticDate()).isNotNull();
            assertThat(response.getData().getDiagnostics()).containsExactly(i204Dto);
        }
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        @DisplayName("clasificación previa sin categoría: responde sin diagnósticos derivados")
        void sinCategoria() {
            ImageClassification previa = ImageClassification.builder().id(3).build();
            when(imageClassificationRepository.findById(3)).thenReturn(Optional.of(previa));
            when(mapper.toResponseDTO(previa)).thenReturn(new ImageClassificationResponseDTO());

            ApiResponse<ImageClassificationResponseDTO> response = service.findById(3);

            assertThat(response.isSuccess()).isTrue();
            assertThat(response.getData().getDiagnostics()).isNull();
            verify(categoryDiagnosticRepository, never()).findDefinitionAt(any(), any());
        }
    }

    @Nested
    @DisplayName("findAll / count / findByDoctorId / findByMedicalImgId")
    class Lecturas {

        private final PageQuery query = new PageQuery(0, 10, "id", "asc");
        private final ImageClassification clasificacion = ImageClassification.builder().id(3).build();
        private final ImageClassificationSummaryDTO summary = new ImageClassificationSummaryDTO();

        @Test
        @DisplayName("findAll: página de resúmenes")
        void findAll() {
            when(imageClassificationRepository.findAll(query)).thenReturn(new PageResult<>(List.of(clasificacion), 0, 10, 1, 1, true));
            when(mapper.toSummaryDTO(clasificacion)).thenReturn(summary);

            ApiResponse<PagedResponse<ImageClassificationSummaryDTO>> r = service.findAll(new PageRequestDTO());

            assertThat(r.getMessage()).isEqualTo("Diagnósticos de imagen obtenidos exitosamente");
            assertThat(r.getData().getContent()).containsExactly(summary);
        }

        @Test
        @DisplayName("count: devuelve el total")
        void count() {
            when(imageClassificationRepository.count()).thenReturn(8L);

            assertThat(service.count().getData()).isEqualTo(8L);
        }

        @Test
        @DisplayName("findByDoctorId con clasificaciones: mensaje de encontradas")
        void porDoctor() {
            when(imageClassificationRepository.findByDoctorId(2, query)).thenReturn(new PageResult<>(List.of(clasificacion), 0, 10, 1, 1, true));
            when(mapper.toSummaryDTO(clasificacion)).thenReturn(summary);

            ApiResponse<PagedResponse<ImageClassificationSummaryDTO>> r = service.findByDoctorId(2, new PageRequestDTO());

            assertThat(r.getMessage()).isEqualTo("Diagnósticos de imagen encontrados exitosamente para el doctor con ID: 2");
            assertThat(r.getData().getContent()).containsExactly(summary);
        }

        @Test
        @DisplayName("findByDoctorId sin clasificaciones: éxito con mensaje de vacío (no valida que el doctor exista)")
        void porDoctorVacio() {
            when(imageClassificationRepository.findByDoctorId(99, query)).thenReturn(new PageResult<>(List.of(), 0, 10, 0, 0, true));

            ApiResponse<PagedResponse<ImageClassificationSummaryDTO>> r = service.findByDoctorId(99, new PageRequestDTO());

            assertThat(r.isSuccess()).isTrue();
            assertThat(r.getMessage()).isEqualTo("No se encontraron diagnósticos de imagen para el doctor con ID: 99");
        }

        @Test
        @DisplayName("findByMedicalImgId con clasificaciones (también de imágenes retiradas): mensaje de encontradas")
        void porImagen() {
            when(imageClassificationRepository.findByMedicalImageId(50, query)).thenReturn(new PageResult<>(List.of(clasificacion), 0, 10, 1, 1, true));
            when(mapper.toSummaryDTO(clasificacion)).thenReturn(summary);

            ApiResponse<PagedResponse<ImageClassificationSummaryDTO>> r = service.findByMedicalImgId(50, new PageRequestDTO());

            assertThat(r.getMessage()).isEqualTo("Diagnósticos de imagen encontrados exitosamente para la imagen médica con ID: 50");
        }

        @Test
        @DisplayName("findByMedicalImgId sin clasificaciones: éxito con mensaje de vacío")
        void porImagenVacia() {
            when(imageClassificationRepository.findByMedicalImageId(50, query)).thenReturn(new PageResult<>(List.of(), 0, 10, 0, 0, true));

            assertThat(service.findByMedicalImgId(50, new PageRequestDTO()).getMessage())
                    .isEqualTo("No se encontraron diagnósticos de imagen para la imagen médica con ID: 50");
        }

        @Test
        @DisplayName("findById inexistente: error con el ID")
        void findByIdInexistente() {
            when(imageClassificationRepository.findById(3)).thenReturn(Optional.empty());

            assertThat(service.findById(3).getMessage()).isEqualTo("Diagnóstico de imagen no encontrado con ID: 3");
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        @DisplayName("no existe: error con el ID")
        void noExiste() {
            when(imageClassificationRepository.findById(3)).thenReturn(Optional.empty());

            assertThat(service.delete(3).getMessage()).isEqualTo("Diagnóstico de imagen no encontrado con ID: 3");
        }

        @Test
        @DisplayName("válido: borra la clasificación (y en BD, en cascada, su detalle)")
        void valido() {
            ImageClassification clasificacion = ImageClassification.builder().id(3).medicalImg(imagen).build();
            when(imageClassificationRepository.findById(3)).thenReturn(Optional.of(clasificacion));

            ApiResponse<Void> r = service.delete(3);

            assertThat(r.isSuccess()).isTrue();
            assertThat(r.getMessage()).isEqualTo("Diagnóstico de imagen eliminado exitosamente");
            verify(imageClassificationRepository).delete(clasificacion);
        }

        @Test
        @DisplayName("imagen retirada: la clasificación está congelada y no se borra (ADR-013)")
        void imagenRetirada() {
            imagen.retire();
            ImageClassification clasificacion = ImageClassification.builder().id(3).medicalImg(imagen).build();
            when(imageClassificationRepository.findById(3)).thenReturn(Optional.of(clasificacion));

            ApiResponse<Void> r = service.delete(3);

            assertThat(r.isSuccess()).isFalse();
            assertThat(r.getMessage()).isEqualTo("La imagen médica 50 está retirada");
            verify(imageClassificationRepository, never()).delete(any());
        }
    }

    @Nested
    @DisplayName("pertenencia (ADR-014)")
    class Pertenencia {

        @Test
        @DisplayName("doctor: clasificar como otro doctor responde doctor no encontrado")
        void clasificarComoOtro() {
            actor = Actor.user("u-doc", java.util.Set.of("Doctor"), 3, null);
            when(doctorRepository.findById(2)).thenReturn(Optional.of(doctor));

            assertThat(service.create(dto).getMessage()).isEqualTo("Doctor no encontrado con ID: 2");
            verify(imageClassificationRepository, never()).save(any());
        }

        @Test
        @DisplayName("doctor: borrar la clasificación de otro doctor responde no encontrada")
        void borrarAjena() {
            actor = Actor.user("u-doc", java.util.Set.of("Doctor"), 3, null);
            when(imageClassificationRepository.findById(7)).thenReturn(Optional.of(
                    ImageClassification.builder().id(7).doctor(doctor).medicalImg(imagen).build()));

            assertThat(service.delete(7).getMessage()).isEqualTo("Diagnóstico de imagen no encontrado con ID: 7");
            verify(imageClassificationRepository, never()).delete(any());
        }

        @Test
        @DisplayName("paciente: no consulta clasificaciones (listado vacío)")
        void pacienteNoConsulta() {
            actor = Actor.user("u-pac", java.util.Set.of("Patient"), null, 7);

            assertThat(service.findAll(new PageRequestDTO()).getData().getContent()).isEmpty();
            verify(imageClassificationRepository, never()).findAll(any());
        }
    }
}
