package com.pragma.capability.infrastructure.adapters.technologyadapter;

import com.pragma.capability.domain.enums.TechnicalMessage;
import com.pragma.capability.domain.exceptions.BusinessException;
import com.pragma.capability.domain.exceptions.TechnicalException;
import com.pragma.capability.domain.model.TechnologySummary;
import com.pragma.capability.domain.spi.TechnologyGatewayPort;
import com.pragma.capability.infrastructure.adapters.technologyadapter.dto.AssociateTechnologiesRequest;
import com.pragma.capability.infrastructure.adapters.technologyadapter.dto.ExternalApiResponse;
import com.pragma.capability.infrastructure.adapters.technologyadapter.dto.ExternalCapabilityTechnologiesDTO;
import com.pragma.capability.infrastructure.adapters.technologyadapter.dto.ExternalTechnologySummaryDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.pragma.capability.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;

@RequiredArgsConstructor
@Slf4j
public class TechnologyGatewayAdapter implements TechnologyGatewayPort {

    private static final ParameterizedTypeReference<ExternalApiResponse<List<ExternalTechnologySummaryDTO>>> TECH_LIST_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<ExternalApiResponse<List<ExternalCapabilityTechnologiesDTO>>> CAP_TECH_BATCH_TYPE =
            new ParameterizedTypeReference<>() {};

    private final WebClient technologyWebClient;

    @Override
    public Flux<TechnologySummary> getTechnologiesByIds(List<Long> technologyIds, String messageId) {
        if (technologyIds == null || technologyIds.isEmpty()) {
            return Flux.empty();
        }
        String idsParam = technologyIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        return technologyWebClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/technologies")
                        .queryParam("ids", idsParam)
                        .build())
                .header(X_MESSAGE_ID, messageId != null ? messageId : "")
                .header("X-Internal-Call", "true")
                .retrieve()
                .bodyToMono(TECH_LIST_TYPE)
                .flatMapMany(response -> {
                    List<ExternalTechnologySummaryDTO> data = response != null && response.getData() != null
                            ? response.getData() : Collections.emptyList();
                    return Flux.fromIterable(data)
                            .map(dto -> new TechnologySummary(dto.getId(), dto.getName()));
                })
                .onErrorMap(ex -> !(ex instanceof BusinessException), ex -> {
                    log.error("Error querying technologies from ms-challenge-technology messageId={}", messageId, ex);
                    return new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS);
                });
    }

    @Override
    public Mono<Void> associateTechnologiesToCapability(Long capabilityId, List<Long> technologyIds, String messageId) {
        return technologyWebClient.post()
                .uri("/api/v1/technologies/capabilities/{capabilityId}", capabilityId)
                .header(X_MESSAGE_ID, messageId != null ? messageId : "")
                .header("X-Internal-Call", "true")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new AssociateTechnologiesRequest(technologyIds))
                .retrieve()
                .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(),
                        resp -> Mono.error(new BusinessException(TechnicalMessage.TECHNOLOGIES_NOT_FOUND)))
                .onStatus(status -> status.is4xxClientError(),
                        resp -> Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .toBodilessEntity()
                .then()
                .onErrorMap(ex -> !(ex instanceof BusinessException), ex -> {
                    log.error("Error associating technologies to capabilityId={} messageId={}", capabilityId, messageId, ex);
                    return new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS);
                });
    }

    @Override
    public Mono<Map<Long, List<TechnologySummary>>> getTechnologiesByCapabilityIds(List<Long> capabilityIds, String messageId) {
        if (capabilityIds == null || capabilityIds.isEmpty()) {
            return Mono.just(Collections.emptyMap());
        }
        String idsParam = capabilityIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        return technologyWebClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/technologies/capabilities")
                        .queryParam("capabilityIds", idsParam)
                        .build())
                .header(X_MESSAGE_ID, messageId != null ? messageId : "")
                .header("X-Internal-Call", "true")
                .retrieve()
                .bodyToMono(CAP_TECH_BATCH_TYPE)
                .map(response -> {
                    List<ExternalCapabilityTechnologiesDTO> items = response != null && response.getData() != null
                            ? response.getData() : Collections.emptyList();
                    return items.stream().collect(Collectors.toMap(
                            ExternalCapabilityTechnologiesDTO::getCapabilityId,
                            item -> item.getTechnologies() == null
                                    ? Collections.<TechnologySummary>emptyList()
                                    : item.getTechnologies().stream()
                                    .map(technology -> new TechnologySummary(technology.getId(), technology.getName()))
                                    .toList()
                    ));
                })
                .onErrorMap(ex -> !(ex instanceof BusinessException), ex -> {
                    log.error("Error fetching batch technologies for capabilities messageId={}", messageId, ex);
                    return new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS);
                });
    }

    @Override
    public Mono<Void> deleteTechnologiesByCapabilityId(Long capabilityId, String messageId) {
        return technologyWebClient.delete()
                .uri("/api/v1/technologies/capabilities/{capabilityId}", capabilityId)
                .header(X_MESSAGE_ID, messageId != null ? messageId : "")
                .header("X-Internal-Call", "true")
                .retrieve()
                .toBodilessEntity()
                .then()
                .onErrorMap(ex -> !(ex instanceof BusinessException), ex -> {
                    log.error("Error deleting orphan technologies for capabilityId={} messageId={}", capabilityId, messageId, ex);
                    return new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS);
                });
    }
}
