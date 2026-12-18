package com.pragma.capability.domain.spi;

import com.pragma.capability.domain.model.Capability;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

public interface CapabilityPersistencePort {
    Mono<Capability> save(Capability capability);
    Mono<Boolean> existsByName(String name);
    Mono<Void> deleteById(Long id);
    Flux<Capability> findAll();
    Flux<Capability> findAllByIds(List<Long> ids);
    Flux<Capability> findAllPagedOrderByName(int page, int size, boolean ascending);
    Mono<Long> count();
    Mono<Void> saveBootcampCapabilities(Long bootcampId, List<Long> capabilityIds);
    Flux<Capability> findByBootcampId(Long bootcampId);
    Mono<Map<Long, List<Capability>>> findByBootcampIds(List<Long> bootcampIds);
    Mono<List<Long>> detachBootcampAndFindOrphanCapabilityIds(Long bootcampId);
}
