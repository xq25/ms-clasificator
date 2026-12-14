package backend.msclasificator.diagnosiscatalog.application;

import backend.msclasificator.dataset.application.port.out.CategoryDiagnosticRepository;
import backend.msclasificator.dataset.application.port.out.DatasetRepository;
import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticCreateDTO;
import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticResponseDTO;
import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticSummaryDTO;
import backend.msclasificator.diagnosiscatalog.api.dto.MedicalDiagnosticUpdateDTO;
import backend.msclasificator.diagnosiscatalog.api.mapper.MedicalDiagnosticMapper;
import backend.msclasificator.diagnosiscatalog.application.port.out.MedicalDiagnosticRepository;
import backend.msclasificator.diagnosiscatalog.domain.MedicalDiagnostic;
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
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicalDiagnosticServiceTest {

    private static final PageQuery QUERY = new PageQuery(0, 10, "id", "asc");

    @Mock private MedicalDiagnosticRepository medicalDiagnosticRepository;
    @Mock private MedicalDiagnosticMapper mapper;
    @Mock private CategoryDiagnosticRepository categoryDiagnosticRepository;
    @Mock private DatasetRepository datasetRepository;

    @InjectMocks private MedicalDiagnosticService service;

    // Jerarquía CIE-10 de ejemplo: I20-I25 (padre) → I21 (hijo)
    private MedicalDiagnostic cardiopatiaIsquemica;
    private MedicalDiagnostic infarto;
    private final MedicalDiagnosticResponseDTO responseDTO = new MedicalDiagnosticResponseDTO();

    @BeforeEach
    void setUp() {
        cardiopatiaIsquemica = MedicalDiagnostic.builder().id(1).diagnosticCode("I20").diagnosticName("Cardiopatía isquémica").build();
        infarto = MedicalDiagnostic.builder().id(2).diagnosticCode("I21").diagnosticName("Infarto agudo de miocardio")
                .parentDiagnostic(cardiopatiaIsquemica).build();
    }

    private static MedicalDiagnosticUpdateDTO updateDTO(String code, String name) {
        MedicalDiagnosticUpdateDTO dto = new MedicalDiagnosticUpdateDTO();
        dto.setDiagnosticCode(code);
        dto.setDiagnosticName(name);
        return dto;
    }

    private static MedicalDiagnosticUpdateDTO updateDTO(String code, String name, Integer parentId) {
        MedicalDiagnosticUpdateDTO dto = updateDTO(code, name);
        dto.setParentDiagnosticId(parentId);
        return dto;
    }

    @Nested
    @DisplayName("findAll / searchByName / searchByCode / count")
    class Listados {

        @Test
        @DisplayName("findAll: página con el DTO de respuesta")
        void findAll() {
            when(medicalDiagnosticRepository.findAll(QUERY)).thenReturn(new PageResult<>(List.of(infarto), 0, 10, 1, 1, true));
            when(mapper.toResponseDTO(infarto)).thenReturn(responseDTO);

            ApiResponse<PagedResponse<MedicalDiagnosticResponseDTO>> r = service.findAll(new PageRequestDTO());

            assertThat(r.getMessage()).isEqualTo("Diagnósticos médicos encontrados exitosamente");
            assertThat(r.getData().getContent()).containsExactly(responseDTO);
        }

        @Test
        @DisplayName("searchByName: página de resúmenes")
        void searchByName() {
            MedicalDiagnosticSummaryDTO summary = new MedicalDiagnosticSummaryDTO();
            when(medicalDiagnosticRepository.searchByName("infarto", QUERY)).thenReturn(new PageResult<>(List.of(infarto), 0, 10, 1, 1, true));
            when(mapper.toSummaryDTO(infarto)).thenReturn(summary);

            ApiResponse<PagedResponse<MedicalDiagnosticSummaryDTO>> r = service.searchByName("infarto", new PageRequestDTO());

            assertThat(r.getMessage()).isEqualTo("Resultados de búsqueda por nombre");
            assertThat(r.getData().getContent()).containsExactly(summary);
        }

        @Test
        @DisplayName("searchByName con error inesperado: ApiResponse.error con prefijo")
        void searchByNameError() {
            when(medicalDiagnosticRepository.searchByName("x", QUERY)).thenThrow(new IllegalStateException("BD caída"));

            assertThat(service.searchByName("x", new PageRequestDTO()).getMessage())
                    .isEqualTo("Error al buscar diagnósticos por nombre: BD caída");
        }

        @Test
        @DisplayName("searchByCode: página de resúmenes")
        void searchByCode() {
            when(medicalDiagnosticRepository.searchByCode("I2", QUERY)).thenReturn(new PageResult<>(List.of(), 0, 10, 0, 0, true));

            ApiResponse<PagedResponse<MedicalDiagnosticSummaryDTO>> r = service.searchByCode("I2", new PageRequestDTO());

            assertThat(r.isSuccess()).isTrue();
            assertThat(r.getMessage()).isEqualTo("Resultados de búsqueda por código");
            assertThat(r.getData().getContent()).isEmpty();
        }

        @Test
        @DisplayName("searchByCode con error inesperado: ApiResponse.error con prefijo")
        void searchByCodeError() {
            when(medicalDiagnosticRepository.searchByCode("x", QUERY)).thenThrow(new IllegalStateException("BD caída"));

            assertThat(service.searchByCode("x", new PageRequestDTO()).getMessage())
                    .isEqualTo("Error al buscar diagnósticos por código: BD caída");
        }

        @Test
        @DisplayName("count: devuelve el total del repositorio")
        void count() {
            when(medicalDiagnosticRepository.count()).thenReturn(292L);

            assertThat(service.count().getData()).isEqualTo(292L);
        }
    }

    @Nested
    @DisplayName("findById / findByParentDiagnosticId")
    class Busquedas {

        @Test
        @DisplayName("findById existente: devuelve el DTO")
        void findByIdExiste() {
            when(medicalDiagnosticRepository.findByIdIncludingRetired(2)).thenReturn(Optional.of(infarto));
            when(mapper.toResponseDTO(infarto)).thenReturn(responseDTO);

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.findById(2);

            assertThat(r.getData()).isSameAs(responseDTO);
            assertThat(r.getMessage()).isEqualTo("Diagnóstico médico encontrado");
        }

        @Test
        @DisplayName("findById inexistente: error con el ID")
        void findByIdNoExiste() {
            when(medicalDiagnosticRepository.findByIdIncludingRetired(2)).thenReturn(Optional.empty());

            assertThat(service.findById(2).getMessage()).isEqualTo("Diagnóstico médico no encontrado con ID: 2");
        }

        @Test
        @DisplayName("findByParentDiagnosticId con padre inexistente: error")
        void hijosPadreInexistente() {
            when(medicalDiagnosticRepository.existsById(1)).thenReturn(false);

            ApiResponse<List<MedicalDiagnosticSummaryDTO>> r = service.findByParentDiagnosticId(1);

            assertThat(r.isSuccess()).isFalse();
            assertThat(r.getMessage()).isEqualTo("No se encontró un diagnóstico padre con ID: 1");
        }

        @Test
        @DisplayName("findByParentDiagnosticId: lista de hijos en resumen")
        void hijos() {
            MedicalDiagnosticSummaryDTO summary = new MedicalDiagnosticSummaryDTO();
            when(medicalDiagnosticRepository.existsById(1)).thenReturn(true);
            when(medicalDiagnosticRepository.findByParentDiagnosticId(1)).thenReturn(List.of(infarto));
            when(mapper.toSummaryDTO(infarto)).thenReturn(summary);

            ApiResponse<List<MedicalDiagnosticSummaryDTO>> r = service.findByParentDiagnosticId(1);

            assertThat(r.getMessage()).isEqualTo("Diagnósticos médicos encontrados para el diagnóstico padre ID: 1");
            assertThat(r.getData()).containsExactly(summary);
        }
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("DTO nulo: error")
        void dtoNulo() {
            assertThat(service.create(null).getMessage()).isEqualTo("El DTO no puede ser nulo");
        }

        @Test
        @DisplayName("código duplicado: error sin guardar")
        void codigoDuplicado() {
            MedicalDiagnosticCreateDTO dto = MedicalDiagnosticCreateDTO.builder().diagnosticCode("I21").diagnosticName("x").build();
            when(medicalDiagnosticRepository.findByDiagnosticCodeIncludingRetired("I21")).thenReturn(Optional.of(infarto));

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.create(dto);

            assertThat(r.getMessage()).isEqualTo("Ya existe un diagnóstico con el código: I21");
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("sin padre: guarda como diagnóstico raíz")
        void sinPadre() {
            MedicalDiagnosticCreateDTO dto = MedicalDiagnosticCreateDTO.builder().diagnosticCode("I50").diagnosticName("Insuficiencia cardíaca").build();
            MedicalDiagnostic nuevo = new MedicalDiagnostic();
            when(medicalDiagnosticRepository.findByDiagnosticCodeIncludingRetired("I50")).thenReturn(Optional.empty());
            when(mapper.toEntity(dto)).thenReturn(nuevo);
            when(medicalDiagnosticRepository.save(nuevo)).thenReturn(nuevo);
            when(mapper.toResponseDTO(nuevo)).thenReturn(responseDTO);

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.create(dto);

            assertThat(r.isSuccess()).isTrue();
            assertThat(r.getMessage()).isEqualTo("Diagnóstico médico creado exitosamente");
            assertThat(nuevo.getParentDiagnostic()).isNull();
        }

        @Test
        @DisplayName("con padre existente: lo asigna y guarda")
        void conPadre() {
            MedicalDiagnosticCreateDTO dto = MedicalDiagnosticCreateDTO.builder().diagnosticCode("I22").diagnosticName("Infarto subsecuente").parentDiagnosticId(1).build();
            MedicalDiagnostic nuevo = new MedicalDiagnostic();
            when(medicalDiagnosticRepository.findByDiagnosticCodeIncludingRetired("I22")).thenReturn(Optional.empty());
            when(mapper.toEntity(dto)).thenReturn(nuevo);
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.of(cardiopatiaIsquemica));
            when(medicalDiagnosticRepository.save(nuevo)).thenReturn(nuevo);

            assertThat(service.create(dto).isSuccess()).isTrue();
            assertThat(nuevo.getParentDiagnostic()).isSameAs(cardiopatiaIsquemica);
        }

        @Test
        @DisplayName("con padre inexistente: error sin guardar")
        void padreInexistente() {
            MedicalDiagnosticCreateDTO dto = MedicalDiagnosticCreateDTO.builder().diagnosticCode("I22").diagnosticName("x").parentDiagnosticId(99).build();
            when(medicalDiagnosticRepository.findByDiagnosticCodeIncludingRetired("I22")).thenReturn(Optional.empty());
            when(mapper.toEntity(dto)).thenReturn(new MedicalDiagnostic());
            when(medicalDiagnosticRepository.findById(99)).thenReturn(Optional.empty());

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.create(dto);

            assertThat(r.getMessage()).isEqualTo("Diagnóstico padre no encontrado con ID: 99");
            verify(medicalDiagnosticRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("DTO nulo: error")
        void dtoNulo() {
            assertThat(service.update(2, null).getMessage()).isEqualTo("El DTO no puede ser nulo");
        }

        @Test
        @DisplayName("no existe: error con el ID")
        void noExiste() {
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.empty());

            assertThat(service.update(2, updateDTO("I21", "x")).getMessage()).isEqualTo("Diagnóstico médico no encontrado con ID: 2");
        }

        @Test
        @DisplayName("código de otro diagnóstico: error sin guardar")
        void codigoDeOtro() {
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(medicalDiagnosticRepository.findByDiagnosticCodeIncludingRetired("I20")).thenReturn(Optional.of(cardiopatiaIsquemica));

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.update(2, updateDTO("I20", "x"));

            assertThat(r.getMessage()).isEqualTo("Ya existe un diagnóstico con el código: I20");
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("válido: cambia código y nombre, conserva el padre enviado")
        void valido() {
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(medicalDiagnosticRepository.findByDiagnosticCodeIncludingRetired("I21")).thenReturn(Optional.of(infarto));
            when(medicalDiagnosticRepository.save(infarto)).thenReturn(infarto);
            when(mapper.toResponseDTO(infarto)).thenReturn(responseDTO);

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.update(2, updateDTO("I21", "IAM", 1));

            assertThat(r.isSuccess()).isTrue();
            assertThat(r.getMessage()).isEqualTo("Diagnóstico médico actualizado exitosamente");
            assertThat(infarto.getDiagnosticName()).isEqualTo("IAM");
            assertThat(infarto.getParentDiagnostic()).isSameAs(cardiopatiaIsquemica);
            // El padre no cambia: no se consulta si está en una categoría
            verifyNoInteractions(categoryDiagnosticRepository);
        }

        @Nested
        @DisplayName("cambio de padre (bug #27)")
        class CambioDePadre {

            private final MedicalDiagnostic angina = MedicalDiagnostic.builder().id(3).diagnosticCode("I24").diagnosticName("Angina").build();

            private void existe(MedicalDiagnostic d) {
                when(medicalDiagnosticRepository.findById(d.getId())).thenReturn(Optional.of(d));
                when(medicalDiagnosticRepository.findByDiagnosticCodeIncludingRetired(d.getDiagnosticCode())).thenReturn(Optional.of(d));
            }

            @Test
            @DisplayName("asigna un padre nuevo")
            void asigna() {
                existe(cardiopatiaIsquemica);
                when(medicalDiagnosticRepository.findById(3)).thenReturn(Optional.of(angina));
                when(medicalDiagnosticRepository.save(cardiopatiaIsquemica)).thenReturn(cardiopatiaIsquemica);
                when(mapper.toResponseDTO(cardiopatiaIsquemica)).thenReturn(responseDTO);

                ApiResponse<MedicalDiagnosticResponseDTO> r = service.update(1, updateDTO("I20", "Cardiopatía isquémica", 3));

                assertThat(r.isSuccess()).isTrue();
                assertThat(cardiopatiaIsquemica.getParentDiagnostic()).isSameAs(angina);
            }

            @Test
            @DisplayName("cambia de un padre a otro directamente")
            void reasigna() {
                existe(infarto);
                when(medicalDiagnosticRepository.findById(3)).thenReturn(Optional.of(angina));
                when(medicalDiagnosticRepository.save(infarto)).thenReturn(infarto);

                assertThat(service.update(2, updateDTO("I21", "IAM", 3)).isSuccess()).isTrue();
                assertThat(infarto.getParentDiagnostic()).isSameAs(angina);
            }

            @Test
            @DisplayName("null: queda como diagnóstico raíz")
            void quitaPadre() {
                existe(infarto);
                when(medicalDiagnosticRepository.save(infarto)).thenReturn(infarto);

                assertThat(service.update(2, updateDTO("I21", "IAM", null)).isSuccess()).isTrue();
                assertThat(infarto.getParentDiagnostic()).isNull();
            }

            @Test
            @DisplayName("su propio hijo como padre: error de ciclo sin guardar (caso reportado)")
            void cicloDirecto() {
                // I20 es padre de I21; se pide que I21 sea padre de I20
                existe(cardiopatiaIsquemica);
                when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));

                ApiResponse<MedicalDiagnosticResponseDTO> r = service.update(1, updateDTO("I20", "Otro nombre", 2));

                assertThat(r.isSuccess()).isFalse();
                assertThat(r.getMessage()).isEqualTo("No se puede asignar I20 como sub-diagnóstico de I21: I20 ya es ancestro de I21 (se formaría un ciclo)");
                assertThat(cardiopatiaIsquemica.getParentDiagnostic()).isNull();
                assertThat(cardiopatiaIsquemica.getDiagnosticName()).isEqualTo("Cardiopatía isquémica");
                verify(medicalDiagnosticRepository, never()).save(any());
            }

            @Test
            @DisplayName("un descendiente lejano como padre: error de ciclo sin guardar")
            void cicloIndirecto() {
                MedicalDiagnostic nieto = MedicalDiagnostic.builder().id(4).diagnosticCode("I21.0").parentDiagnostic(infarto).build();
                existe(cardiopatiaIsquemica);
                when(medicalDiagnosticRepository.findById(4)).thenReturn(Optional.of(nieto));

                ApiResponse<MedicalDiagnosticResponseDTO> r = service.update(1, updateDTO("I20", "x", 4));

                assertThat(r.getMessage()).isEqualTo("No se puede asignar I20 como sub-diagnóstico de I21.0: I20 ya es ancestro de I21.0 (se formaría un ciclo)");
                verify(medicalDiagnosticRepository, never()).save(any());
            }

            @Test
            @DisplayName("sí mismo como padre: error sin guardar")
            void mismoId() {
                existe(cardiopatiaIsquemica);

                assertThat(service.update(1, updateDTO("I20", "x", 1)).getMessage())
                        .isEqualTo("Un diagnóstico no puede ser sub-diagnóstico de sí mismo");
                verify(medicalDiagnosticRepository, never()).save(any());
            }

            @Test
            @DisplayName("padre inexistente o retirado: error sin guardar")
            void padreInexistente() {
                existe(cardiopatiaIsquemica);
                when(medicalDiagnosticRepository.findById(99)).thenReturn(Optional.empty());

                assertThat(service.update(1, updateDTO("I20", "x", 99)).getMessage())
                        .isEqualTo("Diagnóstico padre no encontrado con ID: 99");
                verify(medicalDiagnosticRepository, never()).save(any());
            }

            @Test
            @DisplayName("asignado a una categoría de dataset: no cambia de padre")
            void enCategoria() {
                existe(infarto);
                when(categoryDiagnosticRepository.existsByMedicalDiagnosticIdIncludingRetired(2)).thenReturn(true);

                ApiResponse<MedicalDiagnosticResponseDTO> r = service.update(2, updateDTO("I21", "IAM", null));

                assertThat(r.getMessage()).isEqualTo("No se puede cambiar el diagnóstico padre de I21 porque está asignado a una categoría dentro de un dataset.");
                assertThat(infarto.getParentDiagnostic()).isSameAs(cardiopatiaIsquemica);
                verify(medicalDiagnosticRepository, never()).save(any());
            }
        }
    }

    @Nested
    @DisplayName("delete (soft delete, ADR-013)")
    class Delete {

        private void libre() {
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(medicalDiagnosticRepository.countActiveChildren(2)).thenReturn(0L);
            when(categoryDiagnosticRepository.existsByMedicalDiagnosticId(2)).thenReturn(false);
            when(datasetRepository.existsByMedicalDiagnosticId(2)).thenReturn(false);
        }

        @Test
        @DisplayName("no existe o ya está retirado: error con el ID")
        void noExiste() {
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.empty());

            assertThat(service.delete(1).getMessage()).isEqualTo("Diagnóstico médico no encontrado con ID: 1");
        }

        @Test
        @DisplayName("con sub-diagnósticos activos: error sin retirar")
        void conHijosActivos() {
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.of(cardiopatiaIsquemica));
            when(medicalDiagnosticRepository.countActiveChildren(1)).thenReturn(4L);

            ApiResponse<Void> r = service.delete(1);

            assertThat(r.getMessage()).isEqualTo("No se puede retirar el diagnóstico I20: tiene 4 sub-diagnósticos activos.");
            assertThat(cardiopatiaIsquemica.getActive()).isTrue();
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("con un sub-diagnóstico activo: mensaje en singular")
        void conUnHijo() {
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.of(cardiopatiaIsquemica));
            when(medicalDiagnosticRepository.countActiveChildren(1)).thenReturn(1L);

            assertThat(service.delete(1).getMessage()).isEqualTo("No se puede retirar el diagnóstico I20: tiene 1 sub-diagnóstico activo.");
        }

        @Test
        @DisplayName("define categorías activas: error sin retirar")
        void enCategoriaActiva() {
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(medicalDiagnosticRepository.countActiveChildren(2)).thenReturn(0L);
            when(categoryDiagnosticRepository.existsByMedicalDiagnosticId(2)).thenReturn(true);

            ApiResponse<Void> r = service.delete(2);

            assertThat(r.getMessage()).isEqualTo("No se puede retirar el diagnóstico I21: define categorías activas de datasets. Quítelo primero de esas categorías.");
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("padre de un dataset activo: error sin retirar")
        void padreDeDatasetActivo() {
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(medicalDiagnosticRepository.countActiveChildren(2)).thenReturn(0L);
            when(categoryDiagnosticRepository.existsByMedicalDiagnosticId(2)).thenReturn(false);
            when(datasetRepository.existsByMedicalDiagnosticId(2)).thenReturn(true);

            ApiResponse<Void> r = service.delete(2);

            assertThat(r.getMessage()).isEqualTo("No se puede retirar el diagnóstico I21: es el diagnóstico padre de un dataset activo. Retire primero el dataset.");
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("sin usos vigentes: se retira y no se borra físicamente")
        void retira() {
            libre();

            ApiResponse<Void> r = service.delete(2);

            assertThat(r.isSuccess()).isTrue();
            assertThat(r.getMessage()).isEqualTo("Diagnóstico médico retirado exitosamente");
            assertThat(infarto.getActive()).isFalse();
            assertThat(infarto.getDeletedAt()).isNotNull();
            verify(medicalDiagnosticRepository).save(infarto);
        }

        @Test
        @DisplayName("historias clínicas, clasificaciones y usos retirados no bloquean el retiro")
        void historialNoBloquea() {
            libre();

            assertThat(service.delete(2).isSuccess()).isTrue();
            verify(categoryDiagnosticRepository, never()).existsByMedicalDiagnosticIdIncludingRetired(anyInt());
        }
    }

    @Nested
    @DisplayName("addSubDiagnostic")
    class AddSubDiagnostic {

        @Test
        @DisplayName("IDs nulos: error")
        void idsNulos() {
            assertThat(service.addSubDiagnostic(null, 2).getMessage())
                    .isEqualTo("Los IDs del diagnóstico padre y del sub-diagnóstico no pueden ser nulos");
            assertThat(service.addSubDiagnostic(1, null).getMessage())
                    .isEqualTo("Los IDs del diagnóstico padre y del sub-diagnóstico no pueden ser nulos");
        }

        @Test
        @DisplayName("mismo ID: error")
        void mismoId() {
            assertThat(service.addSubDiagnostic(1, 1).getMessage()).isEqualTo("Un diagnóstico no puede ser sub-diagnóstico de sí mismo");
            verifyNoInteractions(medicalDiagnosticRepository);
        }

        @Test
        @DisplayName("padre inexistente: error")
        void padreInexistente() {
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.empty());

            assertThat(service.addSubDiagnostic(1, 3).getMessage()).isEqualTo("Diagnóstico padre no encontrado con ID: 1");
        }

        @Test
        @DisplayName("sub-diagnóstico inexistente: error")
        void subInexistente() {
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.of(cardiopatiaIsquemica));
            when(medicalDiagnosticRepository.findById(3)).thenReturn(Optional.empty());

            assertThat(service.addSubDiagnostic(1, 3).getMessage()).isEqualTo("Sub-diagnóstico no encontrado con ID: 3");
        }

        @Test
        @DisplayName("sub-diagnóstico con otro padre: error sin guardar")
        void conOtroPadre() {
            MedicalDiagnostic otroPadre = MedicalDiagnostic.builder().id(5).diagnosticCode("I30").build();
            when(medicalDiagnosticRepository.findById(5)).thenReturn(Optional.of(otroPadre));
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.addSubDiagnostic(5, 2);

            assertThat(r.getMessage()).isEqualTo("Este sub-diagnóstico ya está asignado a otro diagnóstico padre");
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("sub-diagnóstico raíz: se asigna al padre")
        void valido() {
            MedicalDiagnostic angina = MedicalDiagnostic.builder().id(3).diagnosticCode("I20.0").build();
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.of(cardiopatiaIsquemica));
            when(medicalDiagnosticRepository.findById(3)).thenReturn(Optional.of(angina));
            when(medicalDiagnosticRepository.save(angina)).thenReturn(angina);
            when(mapper.toResponseDTO(angina)).thenReturn(responseDTO);

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.addSubDiagnostic(1, 3);

            assertThat(r.isSuccess()).isTrue();
            assertThat(r.getMessage()).isEqualTo("Sub-diagnóstico agregado exitosamente al diagnóstico padre");
            assertThat(angina.getParentDiagnostic()).isSameAs(cardiopatiaIsquemica);
        }

        @Test
        @DisplayName("ya es hijo del mismo padre: se vuelve a guardar sin error")
        void yaEsHijo() {
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.of(cardiopatiaIsquemica));
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(medicalDiagnosticRepository.save(infarto)).thenReturn(infarto);

            assertThat(service.addSubDiagnostic(1, 2).isSuccess()).isTrue();
        }

        @Test
        @DisplayName("el sub-diagnóstico es padre directo del padre propuesto: error sin guardar (bug #18)")
        void cicloDirecto() {
            // I20 es padre de I21; se pide que I20 sea hijo de I21
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.of(cardiopatiaIsquemica));

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.addSubDiagnostic(2, 1);

            assertThat(r.isSuccess()).isFalse();
            assertThat(r.getMessage()).isEqualTo("No se puede asignar I20 como sub-diagnóstico de I21: I20 ya es ancestro de I21 (se formaría un ciclo)");
            assertThat(cardiopatiaIsquemica.getParentDiagnostic()).isNull();
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("el sub-diagnóstico es ancestro lejano del padre propuesto: error sin guardar (bug #18)")
        void cicloIndirecto() {
            // I20 → I21 → I21.0; se pide que I20 sea hijo de I21.0
            MedicalDiagnostic nieto = MedicalDiagnostic.builder().id(4).diagnosticCode("I21.0").parentDiagnostic(infarto).build();
            when(medicalDiagnosticRepository.findById(4)).thenReturn(Optional.of(nieto));
            when(medicalDiagnosticRepository.findById(1)).thenReturn(Optional.of(cardiopatiaIsquemica));

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.addSubDiagnostic(4, 1);

            assertThat(r.getMessage()).isEqualTo("No se puede asignar I20 como sub-diagnóstico de I21.0: I20 ya es ancestro de I21.0 (se formaría un ciclo)");
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("ciclo ya existente en los datos: el recorrido termina y la asignación se permite")
        void cicloPrevioNoCuelga() {
            // A ↔ B ya forman un ciclo; se asigna C (raíz, ajeno) como hijo de A
            MedicalDiagnostic a = MedicalDiagnostic.builder().id(10).diagnosticCode("Z10").build();
            MedicalDiagnostic b = MedicalDiagnostic.builder().id(11).diagnosticCode("Z11").parentDiagnostic(a).build();
            a.setParentDiagnostic(b);
            MedicalDiagnostic c = MedicalDiagnostic.builder().id(12).diagnosticCode("Z12").build();
            when(medicalDiagnosticRepository.findById(10)).thenReturn(Optional.of(a));
            when(medicalDiagnosticRepository.findById(12)).thenReturn(Optional.of(c));
            when(medicalDiagnosticRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.addSubDiagnostic(10, 12);

            assertThat(r.isSuccess()).isTrue();
            assertThat(c.getParentDiagnostic() == a).isTrue();
        }
    }

    @Nested
    @DisplayName("removeSubDiagnostic")
    class RemoveSubDiagnostic {

        @Test
        @DisplayName("IDs nulos: error")
        void idsNulos() {
            assertThat(service.removeSubDiagnostic(null, 2).getMessage())
                    .isEqualTo("Los IDs del diagnóstico padre y del sub-diagnóstico no pueden ser nulos");
        }

        @Test
        @DisplayName("padre inexistente: error")
        void padreInexistente() {
            when(medicalDiagnosticRepository.existsById(1)).thenReturn(false);

            assertThat(service.removeSubDiagnostic(1, 2).getMessage()).isEqualTo("No se encontró un diagnóstico padre con ID: 1");
        }

        @Test
        @DisplayName("sub-diagnóstico inexistente: error")
        void subInexistente() {
            when(medicalDiagnosticRepository.existsById(1)).thenReturn(true);
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.empty());

            assertThat(service.removeSubDiagnostic(1, 2).getMessage()).isEqualTo("Sub-diagnóstico no encontrado con ID: 2");
        }

        @Test
        @DisplayName("no es hijo de ese padre: error sin guardar")
        void noEsHijo() {
            when(medicalDiagnosticRepository.existsById(5)).thenReturn(true);
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.removeSubDiagnostic(5, 2);

            assertThat(r.getMessage()).isEqualTo("Este sub-diagnóstico no pertenece al diagnóstico padre indicado");
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("asignado a una categoría de dataset: error sin guardar")
        void enCategoria() {
            when(medicalDiagnosticRepository.existsById(1)).thenReturn(true);
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(categoryDiagnosticRepository.existsByMedicalDiagnosticIdIncludingRetired(2)).thenReturn(true);

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.removeSubDiagnostic(1, 2);

            assertThat(r.getMessage()).isEqualTo("No se puede remover este sub-diagnóstico porque está asignado a una categoría dentro de un dataset.");
            assertThat(infarto.getParentDiagnostic()).isSameAs(cardiopatiaIsquemica);
            verify(medicalDiagnosticRepository, never()).save(any());
        }

        @Test
        @DisplayName("válido: queda como diagnóstico raíz")
        void valido() {
            when(medicalDiagnosticRepository.existsById(1)).thenReturn(true);
            when(medicalDiagnosticRepository.findById(2)).thenReturn(Optional.of(infarto));
            when(categoryDiagnosticRepository.existsByMedicalDiagnosticIdIncludingRetired(anyInt())).thenReturn(false);
            when(medicalDiagnosticRepository.save(infarto)).thenReturn(infarto);
            when(mapper.toResponseDTO(infarto)).thenReturn(responseDTO);

            ApiResponse<MedicalDiagnosticResponseDTO> r = service.removeSubDiagnostic(1, 2);

            assertThat(r.isSuccess()).isTrue();
            assertThat(r.getMessage()).isEqualTo("Sub-diagnóstico removido del diagnóstico padre exitosamente");
            assertThat(infarto.getParentDiagnostic()).isNull();
        }
    }
}
