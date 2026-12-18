package com.pragma.capability.infrastructure.adapters.persistenceadapter.repository;

import com.pragma.capability.infrastructure.adapters.persistenceadapter.entity.CapabilityBootcampEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;

public interface CapabilityBootcampRepository extends ReactiveCrudRepository<CapabilityBootcampEntity, Long> {
    Flux<CapabilityBootcampEntity> findByIdBootcamp(Long idBootcamp);
    Flux<CapabilityBootcampEntity> findByIdBootcampIn(Collection<Long> bootcampIds);
    Mono<Void> deleteByIdBootcamp(Long idBootcamp);
    Mono<Long> countByIdCapability(Long idCapability);
}
