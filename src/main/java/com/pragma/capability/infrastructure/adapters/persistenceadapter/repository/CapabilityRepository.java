package com.pragma.capability.infrastructure.adapters.persistenceadapter.repository;

import com.pragma.capability.infrastructure.adapters.persistenceadapter.entity.CapabilityEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;

public interface CapabilityRepository extends ReactiveCrudRepository<CapabilityEntity, Long> {

    Mono<CapabilityEntity> findByName(String name);

    Flux<CapabilityEntity> findByIdIn(Collection<Long> ids);

    @Query("SELECT id, name, description FROM capabilities ORDER BY name ASC LIMIT :limit OFFSET :offset")
    Flux<CapabilityEntity> findAllOrderByNameAsc(int limit, long offset);

    @Query("SELECT id, name, description FROM capabilities ORDER BY name DESC LIMIT :limit OFFSET :offset")
    Flux<CapabilityEntity> findAllOrderByNameDesc(int limit, long offset);
}
