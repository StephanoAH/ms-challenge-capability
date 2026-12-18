package com.pragma.capability.domain.usecase;

import com.pragma.capability.domain.enums.TechnicalMessage;
import com.pragma.capability.domain.exceptions.BusinessException;
import com.pragma.capability.domain.exceptions.TechnicalException;
import com.pragma.capability.domain.model.Capability;
import com.pragma.capability.domain.model.TechnologySummary;
import com.pragma.capability.domain.spi.CapabilityPersistencePort;
import com.pragma.capability.domain.spi.TechnologyGatewayPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CapabilityUseCaseTest {

    @Mock
    private CapabilityPersistencePort capabilityPersistencePort;

    @Mock
    private TechnologyGatewayPort technologyGatewayPort;

    private CapabilityUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CapabilityUseCase(capabilityPersistencePort, technologyGatewayPort);
    }

    @Test
    @DisplayName("HU 2 - Registra capacidad exitosamente con 3 tecnologías válidas y sin repetir")
    void shouldRegisterCapabilitySuccessfully() {
        List<Long> techIds = List.of(1L, 2L, 3L);
        Capability input = new Capability(null, "  Backend Java  ", "  Microservicios reactivos  ", techIds, null);
        Capability saved = new Capability(10L, "Backend Java", "Microservicios reactivos", null, null);
        List<TechnologySummary> summaries = List.of(
                new TechnologySummary(1L, "Java"),
                new TechnologySummary(2L, "Spring WebFlux"),
                new TechnologySummary(3L, "MySQL")
        );

        when(capabilityPersistencePort.existsByName("Backend Java")).thenReturn(Mono.just(false));
        when(technologyGatewayPort.getTechnologiesByIds(techIds, "msg-1")).thenReturn(Flux.fromIterable(summaries));
        when(capabilityPersistencePort.save(any(Capability.class))).thenReturn(Mono.just(saved));
        when(technologyGatewayPort.associateTechnologiesToCapability(10L, techIds, "msg-1")).thenReturn(Mono.empty());

        StepVerifier.create(useCase.registerCapability(input, "msg-1"))
                .assertNext(result -> {
                    assertThat(result.id()).isEqualTo(10L);
                    assertThat(result.name()).isEqualTo("Backend Java");
                    assertThat(result.description()).isEqualTo("Microservicios reactivos");
                    assertThat(result.technologies()).hasSize(3);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("HU 2 - Permite registrar capacidad en el límite superior de 20 tecnologías")
    void shouldAllowMaximum20Technologies() {
        List<Long> techIds = LongStream.rangeClosed(1, 20).boxed().toList();
        List<TechnologySummary> summaries = techIds.stream()
                .map(id -> new TechnologySummary(id, "Tech-" + id))
                .toList();
        Capability input = new Capability(null, "FullStack", "Todas las capas", techIds, null);
        Capability saved = new Capability(11L, "FullStack", "Todas las capas", null, null);

        when(capabilityPersistencePort.existsByName("FullStack")).thenReturn(Mono.just(false));
        when(technologyGatewayPort.getTechnologiesByIds(techIds, "msg-20")).thenReturn(Flux.fromIterable(summaries));
        when(capabilityPersistencePort.save(any(Capability.class))).thenReturn(Mono.just(saved));
        when(technologyGatewayPort.associateTechnologiesToCapability(11L, techIds, "msg-20")).thenReturn(Mono.empty());

        StepVerifier.create(useCase.registerCapability(input, "msg-20"))
                .assertNext(result -> assertThat(result.technologies()).hasSize(20))
                .verifyComplete();
    }

    @Test
    @DisplayName("HU 2 - Falla cuando tiene menos de 3 tecnologías asociadas")
    void shouldFailWhenLessThan3Technologies() {
        Capability input = new Capability(null, "Backend", "Desc", List.of(1L, 2L), null);

        StepVerifier.create(useCase.registerCapability(input, "msg-2"))
                .expectErrorSatisfies(ex -> {
                    assertThat(ex).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) ex).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.CAPABILITY_MIN_TECHNOLOGIES);
                })
                .verify();

        verify(capabilityPersistencePort, never()).save(any());
    }

    @Test
    @DisplayName("HU 2 - Falla cuando supera el máximo de 20 tecnologías asociadas")
    void shouldFailWhenMoreThan20Technologies() {
        List<Long> techIds = LongStream.rangeClosed(1, 21).boxed().toList();
        Capability input = new Capability(null, "Backend", "Desc", techIds, null);

        StepVerifier.create(useCase.registerCapability(input, "msg-3"))
                .expectErrorSatisfies(ex -> {
                    assertThat(ex).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) ex).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.CAPABILITY_MAX_TECHNOLOGIES);
                })
                .verify();
    }

    @Test
    @DisplayName("HU 2 - Falla cuando existen tecnologías repetidas")
    void shouldFailWhenDuplicateTechnologies() {
        Capability input = new Capability(null, "Backend", "Desc", List.of(1L, 2L, 1L), null);

        StepVerifier.create(useCase.registerCapability(input, "msg-4"))
                .expectErrorSatisfies(ex -> {
                    assertThat(ex).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) ex).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.CAPABILITY_DUPLICATE_TECHNOLOGIES);
                })
                .verify();
    }

    @Test
    @DisplayName("HU 2 - Falla cuando el nombre de la capacidad ya existe")
    void shouldFailWhenCapabilityNameAlreadyExists() {
        Capability input = new Capability(null, "Backend", "Desc", List.of(1L, 2L, 3L), null);
        when(capabilityPersistencePort.existsByName("Backend")).thenReturn(Mono.just(true));

        StepVerifier.create(useCase.registerCapability(input, "msg-5"))
                .expectErrorSatisfies(ex -> {
                    assertThat(ex).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) ex).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.CAPABILITY_ALREADY_EXISTS);
                })
                .verify();
    }

    @Test
    @DisplayName("HU 2 - Falla con TECHNOLOGIES_NOT_FOUND si alguna tecnología no existe")
    void shouldFailWhenAnyTechnologyDoesNotExist() {
        List<Long> techIds = List.of(1L, 2L, 999L);
        Capability input = new Capability(null, "Backend", "Desc", techIds, null);

        when(capabilityPersistencePort.existsByName("Backend")).thenReturn(Mono.just(false));
        when(technologyGatewayPort.getTechnologiesByIds(techIds, "msg-6"))
                .thenReturn(Flux.just(new TechnologySummary(1L, "Java"), new TechnologySummary(2L, "Spring")));

        StepVerifier.create(useCase.registerCapability(input, "msg-6"))
                .expectErrorSatisfies(ex -> {
                    assertThat(ex).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) ex).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.TECHNOLOGIES_NOT_FOUND);
                })
                .verify();
    }

    @Test
    @DisplayName("HU 2 - Compensa eliminando la capacidad si falla la asociación en ms-challenge-technology")
    void shouldCompensateCapabilitySaveWhenAssociationFails() {
        List<Long> techIds = List.of(1L, 2L, 3L);
        Capability input = new Capability(null, "DevOps", "CI/CD", techIds, null);
        Capability saved = new Capability(50L, "DevOps", "CI/CD", null, null);

        when(capabilityPersistencePort.existsByName("DevOps")).thenReturn(Mono.just(false));
        when(technologyGatewayPort.getTechnologiesByIds(techIds, "msg-comp"))
                .thenReturn(Flux.just(
                        new TechnologySummary(1L, "Docker"),
                        new TechnologySummary(2L, "Kubernetes"),
                        new TechnologySummary(3L, "Git")
                ));
        when(capabilityPersistencePort.save(any(Capability.class))).thenReturn(Mono.just(saved));
        when(technologyGatewayPort.associateTechnologiesToCapability(50L, techIds, "msg-comp"))
                .thenReturn(Mono.error(new TechnicalException(TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS)));
        when(capabilityPersistencePort.deleteById(50L)).thenReturn(Mono.empty());

        StepVerifier.create(useCase.registerCapability(input, "msg-comp"))
                .expectError(TechnicalException.class)
                .verify();

        verify(capabilityPersistencePort).deleteById(50L);
    }

    @Test
    @DisplayName("HU 3 - Lista capacidades paginadas ordenadas por nombre ascendente con tecnologías (id y nombre)")
    void shouldListCapabilitiesSortedByNameAsc() {
        Capability capA = new Capability(1L, "Backend", "Desc A", null, null);
        Capability capB = new Capability(2L, "Frontend", "Desc B", null, null);

        when(capabilityPersistencePort.count()).thenReturn(Mono.just(2L));
        when(capabilityPersistencePort.findAllPagedOrderByName(0, 10, true))
                .thenReturn(Flux.just(capA, capB));
        when(technologyGatewayPort.getTechnologiesByCapabilityIds(eq(List.of(1L, 2L)), eq("msg-list")))
                .thenReturn(Mono.just(Map.of(
                        1L, List.of(new TechnologySummary(1L, "Java"), new TechnologySummary(2L, "Spring"), new TechnologySummary(3L, "MySQL")),
                        2L, List.of(new TechnologySummary(4L, "Angular"), new TechnologySummary(5L, "TypeScript"), new TechnologySummary(6L, "CSS"))
                )));

        StepVerifier.create(useCase.listCapabilities(0, 10, "name", "asc", "msg-list"))
                .assertNext(page -> {
                    assertThat(page.totalElements()).isEqualTo(2);
                    assertThat(page.totalPages()).isEqualTo(1);
                    assertThat(page.content()).hasSize(2);
                    assertThat(page.content().get(0).name()).isEqualTo("Backend");
                    assertThat(page.content().get(0).technologies()).hasSize(3);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("HU 3 - Lista capacidades ordenadas por cantidad de tecnologías descendente con paginación")
    void shouldListCapabilitiesSortedByTechnologyCountDescAndPaginated() {
        Capability capSmall = new Capability(1L, "QA", "Desc", null, null);
        Capability capBig = new Capability(2L, "Backend", "Desc", null, null);
        Capability capMid = new Capability(3L, "Frontend", "Desc", null, null);

        when(capabilityPersistencePort.findAll()).thenReturn(Flux.just(capSmall, capBig, capMid));
        when(technologyGatewayPort.getTechnologiesByCapabilityIds(eq(List.of(1L, 2L, 3L)), eq("msg-cnt")))
                .thenReturn(Mono.just(Map.of(
                        1L, List.of(new TechnologySummary(1L, "JUnit"), new TechnologySummary(2L, "Mockito"), new TechnologySummary(3L, "Selenium")),
                        2L, List.of(
                                new TechnologySummary(4L, "Java"), new TechnologySummary(5L, "Spring"),
                                new TechnologySummary(6L, "MySQL"), new TechnologySummary(7L, "Docker"),
                                new TechnologySummary(8L, "Kafka")),
                        3L, List.of(
                                new TechnologySummary(9L, "Angular"), new TechnologySummary(10L, "TS"),
                                new TechnologySummary(11L, "RxJS"), new TechnologySummary(12L, "SCSS"))
                )));

        StepVerifier.create(useCase.listCapabilities(0, 2, "technologyCount", "desc", "msg-cnt"))
                .assertNext(page -> {
                    assertThat(page.totalElements()).isEqualTo(3);
                    assertThat(page.totalPages()).isEqualTo(2);
                    assertThat(page.content()).hasSize(2);
                    assertThat(page.content().get(0).name()).isEqualTo("Backend");
                    assertThat(page.content().get(0).technologies()).hasSize(5);
                    assertThat(page.content().get(1).name()).isEqualTo("Frontend");
                    assertThat(page.content().get(1).technologies()).hasSize(4);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("HU 3 - Valida parámetros inválidos de paginación y ordenamiento")
    void shouldValidateInvalidPaginationAndSortParams() {
        StepVerifier.create(useCase.listCapabilities(-1, 10, "name", "asc", "m"))
                .expectErrorSatisfies(ex -> assertThat(((BusinessException) ex).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.INVALID_PAGINATION))
                .verify();

        StepVerifier.create(useCase.listCapabilities(0, 10, "invalidField", "asc", "m"))
                .expectErrorSatisfies(ex -> assertThat(((BusinessException) ex).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.INVALID_SORT_FIELD))
                .verify();

        StepVerifier.create(useCase.listCapabilities(0, 10, "name", "sideways", "m"))
                .expectErrorSatisfies(ex -> assertThat(((BusinessException) ex).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.INVALID_SORT_DIRECTION))
                .verify();
    }
}
