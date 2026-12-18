package com.pragma.capability;

import com.pragma.capability.domain.api.CapabilityServicePort;
import com.pragma.capability.domain.model.TechnologySummary;
import com.pragma.capability.domain.spi.CapabilityPersistencePort;
import com.pragma.capability.domain.spi.TechnologyGatewayPort;
import com.pragma.capability.domain.usecase.CapabilityUseCase;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.CapabilityPersistenceAdapter;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.entity.CapabilityBootcampEntity;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.entity.CapabilityEntity;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.mapper.CapabilityEntityMapper;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.repository.CapabilityBootcampRepository;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.repository.CapabilityRepository;
import com.pragma.capability.infrastructure.entrypoints.RouterRest;
import com.pragma.capability.infrastructure.entrypoints.dto.CapabilityRequestDTO;
import com.pragma.capability.infrastructure.entrypoints.handler.CapabilityHandlerImpl;
import com.pragma.capability.infrastructure.entrypoints.mapper.CapabilityMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static com.pragma.capability.infrastructure.entrypoints.util.Constants.CAPABILITIES_PATH;
import static com.pragma.capability.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Full-chain reactive verification for HU 2 and HU 3 using real RouterRest, Handler,
 * real MapStruct mappers, real CapabilityUseCase, and real PersistenceAdapter.
 */
@ExtendWith(MockitoExtension.class)
class CapabilityEndToEndTest {

    @Mock
    private CapabilityRepository capabilityRepository;

    @Mock
    private CapabilityBootcampRepository capabilityBootcampRepository;

    @Mock
    private TechnologyGatewayPort technologyGatewayPort;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        CapabilityEntityMapper entityMapper = Mappers.getMapper(CapabilityEntityMapper.class);
        CapabilityMapper entryMapper = Mappers.getMapper(CapabilityMapper.class);

        CapabilityPersistencePort persistencePort = new CapabilityPersistenceAdapter(
                capabilityRepository, capabilityBootcampRepository, entityMapper);
        CapabilityServicePort servicePort = new CapabilityUseCase(persistencePort, technologyGatewayPort);
        CapabilityHandlerImpl handler = new CapabilityHandlerImpl(servicePort, entryMapper);
        RouterFunction<ServerResponse> router = new RouterRest().routerFunction(handler);

        webTestClient = WebTestClient.bindToRouterFunction(router).build();
    }

    @Test
    @DisplayName("HU 2 - POST /api/v1/capabilities crea capacidad y responde 201 en español")
    void shouldCreateCapabilityEndToEnd() {
        List<Long> techIds = List.of(1L, 2L, 3L);
        when(capabilityRepository.findByName("Backend Java")).thenReturn(Mono.empty());
        when(technologyGatewayPort.getTechnologiesByIds(eq(techIds), eq("cap-001")))
                .thenReturn(Flux.just(
                        new TechnologySummary(1L, "Java"),
                        new TechnologySummary(2L, "WebFlux"),
                        new TechnologySummary(3L, "MySQL")
                ));
        when(capabilityRepository.save(any(CapabilityEntity.class)))
                .thenAnswer(inv -> {
                    CapabilityEntity e = inv.getArgument(0);
                    return Mono.just(new CapabilityEntity(100L, e.getName(), e.getDescription()));
                });
        when(technologyGatewayPort.associateTechnologiesToCapability(100L, techIds, "cap-001"))
                .thenReturn(Mono.empty());

        webTestClient.post()
                .uri(CAPABILITIES_PATH)
                .header(X_MESSAGE_ID, "cap-001")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CapabilityRequestDTO("Backend Java", "Desarrollo reactivo", techIds))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.code").isEqualTo("201")
                .jsonPath("$.message").isEqualTo("Capacidad creada exitosamente")
                .jsonPath("$.data.id").isEqualTo(100)
                .jsonPath("$.data.name").isEqualTo("Backend Java")
                .jsonPath("$.data.technologies.length()").isEqualTo(3)
                .jsonPath("$.data.technologies[0].name").isEqualTo("Java");
    }

    @Test
    @DisplayName("HU 2 - POST /api/v1/capabilities rechaza menos de 3 tecnologías con 400 en español")
    void shouldRejectLessThan3Technologies() {
        webTestClient.post()
                .uri(CAPABILITIES_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CapabilityRequestDTO("Backend", "Desc", List.of(1L, 2L)))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("400")
                .jsonPath("$.message").isEqualTo("Una capacidad debe tener mínimo 3 tecnologías asociadas");
    }

    @Test
    @DisplayName("HU 2 - POST /api/v1/capabilities rechaza tecnologías repetidas con 400 en español")
    void shouldRejectDuplicateTechnologies() {
        webTestClient.post()
                .uri(CAPABILITIES_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CapabilityRequestDTO("Backend", "Desc", List.of(1L, 2L, 2L)))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("400")
                .jsonPath("$.message").isEqualTo("Una capacidad no puede tener tecnologías repetidas");
    }

    @Test
    @DisplayName("HU 3 - GET /api/v1/capabilities lista paginado ordenado por technologyCount desc")
    void shouldListCapabilitiesOrderedByTechnologyCountDesc() {
        when(capabilityRepository.findAll()).thenReturn(Flux.just(
                new CapabilityEntity(1L, "QA", "Pruebas"),
                new CapabilityEntity(2L, "Backend", "Servicios")
        ));
        when(technologyGatewayPort.getTechnologiesByCapabilityIds(eq(List.of(1L, 2L)), any()))
                .thenReturn(Mono.just(Map.of(
                        1L, List.of(new TechnologySummary(1L, "JUnit"), new TechnologySummary(2L, "Mockito"), new TechnologySummary(3L, "Postman")),
                        2L, List.of(new TechnologySummary(4L, "Java"), new TechnologySummary(5L, "Spring"), new TechnologySummary(6L, "MySQL"), new TechnologySummary(7L, "Docker"))
                )));

        webTestClient.get()
                .uri(CAPABILITIES_PATH + "?page=0&size=10&sortBy=technologyCount&sortDirection=desc")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.code").isEqualTo("200")
                .jsonPath("$.message").isEqualTo("Capacidades consultadas exitosamente")
                .jsonPath("$.data.totalElements").isEqualTo(2)
                .jsonPath("$.data.content[0].name").isEqualTo("Backend")
                .jsonPath("$.data.content[0].technologies.length()").isEqualTo(4)
                .jsonPath("$.data.content[1].name").isEqualTo("QA")
                .jsonPath("$.data.content[1].technologies.length()").isEqualTo(3);
    }

    @Test
    @DisplayName("HU 3 - GET /api/v1/capabilities rechaza sortBy inválido con 400 en español")
    void shouldRejectInvalidSortBy() {
        webTestClient.get()
                .uri(CAPABILITIES_PATH + "?sortBy=unknown")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("400")
                .jsonPath("$.message").isEqualTo("El campo de ordenamiento debe ser 'name' o 'technologyCount'");
    }
}
