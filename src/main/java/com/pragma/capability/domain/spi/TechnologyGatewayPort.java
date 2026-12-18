package com.pragma.capability.domain.spi;

import com.pragma.capability.domain.model.TechnologySummary;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

public interface TechnologyGatewayPort {
    Flux<TechnologySummary> getTechnologiesByIds(List<Long> technologyIds, String messageId);
    Mono<Void> associateTechnologiesToCapability(Long capabilityId, List<Long> technologyIds, String messageId);
    Mono<Map<Long, List<TechnologySummary>>> getTechnologiesByCapabilityIds(List<Long> capabilityIds, String messageId);
    Mono<Void> deleteTechnologiesByCapabilityId(Long capabilityId, String messageId);
}
