package com.pragma.capability.infrastructure.adapters.persistenceadapter;

import com.pragma.capability.domain.enums.TechnicalMessage;
import com.pragma.capability.domain.exceptions.BusinessException;
import com.pragma.capability.domain.exceptions.TechnicalException;
import com.pragma.capability.domain.model.Capability;
import com.pragma.capability.domain.spi.CapabilityPersistencePort;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.mapper.CapabilityEntityMapper;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.repository.CapabilityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
@Slf4j
public class CapabilityPersistenceAdapter implements CapabilityPersistencePort {

    private final CapabilityRepository capabilityRepository;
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
                .onErrorMap(ex -> {
                    log.error("Unexpected database error checking capability existence name={}", name, ex);
                    return new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS);
                });
    }

    @Override
    public Mono<Void> deleteById(Long id) {
        return capabilityRepository.deleteById(id)
                .onErrorMap(ex -> {
                    log.error("Unexpected database error deleting capability id={}", id, ex);
                    return new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS);
                });
    }

    @Override
    public Flux<Capability> findAll() {
        return capabilityRepository.findAll()
                .map(capabilityEntityMapper::toModel)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Flux<Capability> findAllPagedOrderByName(int page, int size, boolean ascending) {
        long offset = (long) page * size;
        Flux<com.pragma.capability.infrastructure.adapters.persistenceadapter.entity.CapabilityEntity> source = ascending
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
}
