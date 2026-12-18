package com.pragma.capability.domain.api;

import com.pragma.capability.domain.model.Capability;
import com.pragma.capability.domain.model.PageResult;
import reactor.core.publisher.Mono;

public interface CapabilityServicePort {
    Mono<Capability> registerCapability(Capability capability, String messageId);
    Mono<PageResult<Capability>> listCapabilities(int page, int size, String sortBy, String sortDirection, String messageId);
}
