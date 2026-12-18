package com.pragma.capability.domain.spi;

import com.pragma.capability.domain.model.Capability;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface CapabilityPersistencePort {
    Mono<Capability> save(Capability capability);
    Mono<Boolean> existsByName(String name);
    Mono<Void> deleteById(Long id);
    Flux<Capability> findAll();
    Flux<Capability> findAllPagedOrderByName(int page, int size, boolean ascending);
    Mono<Long> count();
}
