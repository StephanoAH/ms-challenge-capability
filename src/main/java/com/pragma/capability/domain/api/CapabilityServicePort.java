package com.pragma.capability.domain.api;

import com.pragma.capability.domain.model.BootcampCapabilities;
import com.pragma.capability.domain.model.Capability;
import com.pragma.capability.domain.model.PageResult;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface CapabilityServicePort {
    Mono<Capability> registerCapability(Capability capability, String messageId);
    Mono<PageResult<Capability>> listCapabilities(int page, int size, String sortBy, String sortDirection, String messageId);
    Flux<Capability> getCapabilitiesByIds(List<Long> ids, String messageId);
    Mono<Void> associateCapabilitiesToBootcamp(Long bootcampId, List<Long> capabilityIds, String messageId);
    Flux<Capability> getCapabilitiesByBootcampId(Long bootcampId, String messageId);
    Flux<BootcampCapabilities> getCapabilitiesByBootcampIds(List<Long> bootcampIds, String messageId);
    Mono<Void> deleteCapabilitiesByBootcampId(Long bootcampId, String messageId);
}
