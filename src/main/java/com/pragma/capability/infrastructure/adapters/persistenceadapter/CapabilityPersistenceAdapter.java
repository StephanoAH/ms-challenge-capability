package com.pragma.capability.infrastructure.adapters.persistenceadapter;

import com.pragma.capability.domain.enums.TechnicalMessage;
import com.pragma.capability.domain.exceptions.BusinessException;
import com.pragma.capability.domain.exceptions.TechnicalException;
import com.pragma.capability.domain.model.Capability;
import com.pragma.capability.domain.spi.CapabilityPersistencePort;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.entity.CapabilityBootcampEntity;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.entity.CapabilityEntity;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.mapper.CapabilityEntityMapper;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.repository.CapabilityBootcampRepository;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.repository.CapabilityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Slf4j
public class CapabilityPersistenceAdapter implements CapabilityPersistencePort {

    private final CapabilityRepository capabilityRepository;
    private final CapabilityBootcampRepository capabilityBootcampRepository;
    private final CapabilityEntityMapper capabilityEntityMapper;

    @Override
    public Mono<Capability> save(Capability capability) {
        return capabilityRepository.save(capabilityEntityMapper.toEntity(capability))
                .map(capabilityEntityMapper::toModel)
                .onErrorMap(DataIntegrityViolationException.class, ex -> {
                    log.warn("Duplicate capability constraint violation for name={}", capability.name());
                    return new BusinessException(TechnicalMessage.CAPABILITY_ALREADY_EXISTS);
                })
                .onErrorMap(ex -> !(ex instanceof BusinessException), ex -> {
                    log.error("Unexpected database error while saving capability", ex);
                    return new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS);
                });
    }

    @Override
    public Mono<Boolean> existsByName(String name) {
        return capabilityRepository.findByName(name)
                .map(entity -> true)
                .defaultIfEmpty(false)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Void> deleteById(Long id) {
        return capabilityRepository.deleteById(id)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Flux<Capability> findAll() {
        return capabilityRepository.findAll()
                .map(capabilityEntityMapper::toModel)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Flux<Capability> findAllByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Flux.empty();
        }
        return capabilityRepository.findByIdIn(ids)
                .map(capabilityEntityMapper::toModel)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Flux<Capability> findAllPagedOrderByName(int page, int size, boolean ascending) {
        long offset = (long) page * size;
        Flux<CapabilityEntity> source = ascending
                ? capabilityRepository.findAllOrderByNameAsc(size, offset)
                : capabilityRepository.findAllOrderByNameDesc(size, offset);
        return source
                .map(capabilityEntityMapper::toModel)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Long> count() {
        return capabilityRepository.count()
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Void> saveBootcampCapabilities(Long bootcampId, List<Long> capabilityIds) {
        List<CapabilityBootcampEntity> entities = capabilityIds.stream()
                .map(capId -> new CapabilityBootcampEntity(null, capId, bootcampId))
                .toList();
        return capabilityBootcampRepository.saveAll(entities)
                .then()
                .onErrorMap(DataIntegrityViolationException.class, ex -> new BusinessException(TechnicalMessage.DUPLICATE_CAPABILITY_IDS))
                .onErrorMap(ex -> !(ex instanceof BusinessException),
                        ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Flux<Capability> findByBootcampId(Long bootcampId) {
        return capabilityBootcampRepository.findByIdBootcamp(bootcampId)
                .map(CapabilityBootcampEntity::getIdCapability)
                .collectList()
                .flatMapMany(capIds -> capIds.isEmpty() ? Flux.empty() : capabilityRepository.findByIdIn(capIds))
                .map(capabilityEntityMapper::toModel)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Map<Long, List<Capability>>> findByBootcampIds(List<Long> bootcampIds) {
        if (bootcampIds == null || bootcampIds.isEmpty()) {
            return Mono.just(Collections.emptyMap());
        }
        return capabilityBootcampRepository.findByIdBootcampIn(bootcampIds)
                .collectList()
                .flatMap(links -> {
                    if (links.isEmpty()) {
                        return Mono.just(Collections.<Long, List<Capability>>emptyMap());
                    }
                    Set<Long> capIds = links.stream()
                            .map(CapabilityBootcampEntity::getIdCapability)
                            .collect(Collectors.toSet());
                    return capabilityRepository.findByIdIn(capIds)
                            .map(capabilityEntityMapper::toModel)
                            .collectMap(Capability::id)
                            .map(capById -> links.stream().collect(Collectors.groupingBy(
                                    CapabilityBootcampEntity::getIdBootcamp,
                                    Collectors.mapping(
                                            link -> capById.get(link.getIdCapability()),
                                            Collectors.filtering(Objects::nonNull, Collectors.toList())
                                    )
                            )));
                })
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    @Transactional
    public Mono<List<Long>> detachBootcampAndFindOrphanCapabilityIds(Long bootcampId) {
        return capabilityBootcampRepository.findByIdBootcamp(bootcampId)
                .map(CapabilityBootcampEntity::getIdCapability)
                .distinct()
                .collectList()
                .flatMap(linkedCapIds -> capabilityBootcampRepository.deleteByIdBootcamp(bootcampId)
                        .thenMany(Flux.fromIterable(linkedCapIds))
                        .concatMap(capId -> capabilityBootcampRepository.countByIdCapability(capId)
                                .filter(count -> count == 0)
                                .map(zero -> capId))
                        .collectList())
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }
}
