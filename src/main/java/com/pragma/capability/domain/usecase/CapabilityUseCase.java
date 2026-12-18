package com.pragma.capability.domain.usecase;

import com.pragma.capability.domain.api.CapabilityServicePort;
import com.pragma.capability.domain.constants.Constants;
import com.pragma.capability.domain.enums.TechnicalMessage;
import com.pragma.capability.domain.exceptions.BusinessException;
import com.pragma.capability.domain.model.BootcampCapabilities;
import com.pragma.capability.domain.model.Capability;
import com.pragma.capability.domain.model.PageResult;
import com.pragma.capability.domain.model.TechnologySummary;
import com.pragma.capability.domain.spi.CapabilityPersistencePort;
import com.pragma.capability.domain.spi.TechnologyGatewayPort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CapabilityUseCase implements CapabilityServicePort {

    private final CapabilityPersistencePort capabilityPersistencePort;
    private final TechnologyGatewayPort technologyGatewayPort;

    public CapabilityUseCase(CapabilityPersistencePort capabilityPersistencePort,
                             TechnologyGatewayPort technologyGatewayPort) {
        this.capabilityPersistencePort = capabilityPersistencePort;
        this.technologyGatewayPort = technologyGatewayPort;
    }

    @Override
    public Mono<Capability> registerCapability(Capability capability, String messageId) {
        return validateCapability(capability)
                .flatMap(valid -> capabilityPersistencePort.existsByName(valid.name())
                        .filter(exists -> !exists)
                        .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_ALREADY_EXISTS)))
                        .flatMap(notExists -> verifyTechnologiesExist(valid.technologyIds(), messageId)
                                .flatMap(foundTechnologies -> persistWithCompensation(valid, foundTechnologies, messageId))));
    }

    @Override
    public Mono<PageResult<Capability>> listCapabilities(int page, int size, String sortBy,
                                                         String sortDirection, String messageId) {
        String resolvedSortBy = (sortBy == null || sortBy.isBlank()) ? Constants.SORT_BY_NAME : sortBy.trim();
        String resolvedDirection = (sortDirection == null || sortDirection.isBlank())
                ? Constants.SORT_ASC : sortDirection.trim().toLowerCase();

        if (page < 0 || size < 1 || size > Constants.MAX_PAGE_SIZE) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_PAGINATION));
        }
        if (!Constants.SORT_BY_NAME.equals(resolvedSortBy)
                && !Constants.SORT_BY_TECHNOLOGY_COUNT.equals(resolvedSortBy)) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_SORT_FIELD));
        }
        if (!Constants.SORT_ASC.equals(resolvedDirection) && !Constants.SORT_DESC.equals(resolvedDirection)) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_SORT_DIRECTION));
        }

        boolean ascending = Constants.SORT_ASC.equals(resolvedDirection);
        if (Constants.SORT_BY_NAME.equals(resolvedSortBy)) {
            return listSortedByName(page, size, ascending, messageId);
        }
        return listSortedByTechnologyCount(page, size, ascending, messageId);
    }

    @Override
    public Flux<Capability> getCapabilitiesByIds(List<Long> ids, String messageId) {
        if (ids == null || ids.isEmpty()) {
            return Flux.empty();
        }
        return capabilityPersistencePort.findAllByIds(ids)
                .collectList()
                .flatMapMany(caps -> enrichListWithTechnologies(caps, messageId));
    }

    @Override
    public Mono<Void> associateCapabilitiesToBootcamp(Long bootcampId, List<Long> capabilityIds, String messageId) {
        if (bootcampId == null || bootcampId <= 0) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_BOOTCAMP_ID));
        }
        if (capabilityIds == null || capabilityIds.isEmpty()) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_IDS_REQUIRED));
        }
        Set<Long> uniqueIds = new HashSet<>(capabilityIds);
        if (uniqueIds.size() != capabilityIds.size() || uniqueIds.contains(null)) {
            return Mono.error(new BusinessException(TechnicalMessage.DUPLICATE_CAPABILITY_IDS));
        }
        return capabilityPersistencePort.findAllByIds(capabilityIds)
                .collectList()
                .flatMap(found -> {
                    if (found.size() != uniqueIds.size()) {
                        return Mono.error(new BusinessException(TechnicalMessage.CAPABILITIES_NOT_FOUND));
                    }
                    return capabilityPersistencePort.saveBootcampCapabilities(bootcampId, capabilityIds);
                });
    }

    @Override
    public Flux<Capability> getCapabilitiesByBootcampId(Long bootcampId, String messageId) {
        if (bootcampId == null || bootcampId <= 0) {
            return Flux.error(new BusinessException(TechnicalMessage.INVALID_BOOTCAMP_ID));
        }
        return capabilityPersistencePort.findByBootcampId(bootcampId)
                .collectList()
                .flatMapMany(caps -> enrichListWithTechnologies(caps, messageId));
    }

    @Override
    public Flux<BootcampCapabilities> getCapabilitiesByBootcampIds(List<Long> bootcampIds, String messageId) {
        if (bootcampIds == null || bootcampIds.isEmpty()) {
            return Flux.empty();
        }
        return capabilityPersistencePort.findByBootcampIds(bootcampIds)
                .flatMapMany(capMap -> {
                    List<Long> allCapIds = capMap.values().stream()
                            .flatMap(List::stream)
                            .map(Capability::id)
                            .distinct()
                            .toList();
                    if (allCapIds.isEmpty()) {
                        return Flux.fromIterable(bootcampIds)
                                .map(bId -> new BootcampCapabilities(bId, Collections.emptyList()));
                    }
                    return technologyGatewayPort.getTechnologiesByCapabilityIds(allCapIds, messageId)
                            .flatMapMany(techMap -> Flux.fromIterable(bootcampIds)
                                    .map(bId -> {
                                        List<Capability> caps = capMap.getOrDefault(bId, Collections.emptyList());
                                        return new BootcampCapabilities(bId, enrichWithTechnologies(caps, techMap));
                                    }));
                });
    }

    @Override
    public Mono<Void> deleteCapabilitiesByBootcampId(Long bootcampId, String messageId) {
        if (bootcampId == null || bootcampId <= 0) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_BOOTCAMP_ID));
        }
        return capabilityPersistencePort.detachBootcampAndFindOrphanCapabilityIds(bootcampId)
                .flatMapMany(Flux::fromIterable)
                .concatMap(orphanCapId -> technologyGatewayPort.deleteTechnologiesByCapabilityId(orphanCapId, messageId)
                        .then(capabilityPersistencePort.deleteById(orphanCapId)))
                .then();
    }

    private Flux<Capability> enrichListWithTechnologies(List<Capability> caps, String messageId) {
        if (caps.isEmpty()) {
            return Flux.empty();
        }
        List<Long> capIds = caps.stream().map(Capability::id).toList();
        return technologyGatewayPort.getTechnologiesByCapabilityIds(capIds, messageId)
                .flatMapMany(techMap -> Flux.fromIterable(enrichWithTechnologies(caps, techMap)));
    }

    private Mono<List<TechnologySummary>> verifyTechnologiesExist(List<Long> technologyIds, String messageId) {
        return technologyGatewayPort.getTechnologiesByIds(technologyIds, messageId)
                .collectList()
                .flatMap(found -> {
                    if (found.size() != technologyIds.size()) {
                        return Mono.error(new BusinessException(TechnicalMessage.TECHNOLOGIES_NOT_FOUND));
                    }
                    return Mono.just(found);
                });
    }

    private Mono<Capability> persistWithCompensation(Capability valid, List<TechnologySummary> foundTechnologies,
                                                     String messageId) {
        return capabilityPersistencePort.save(valid)
                .flatMap(saved -> technologyGatewayPort.associateTechnologiesToCapability(
                                saved.id(), valid.technologyIds(), messageId)
                        .thenReturn(new Capability(saved.id(), saved.name(), saved.description(),
                                valid.technologyIds(), foundTechnologies))
                        .onErrorResume(ex -> capabilityPersistencePort.deleteById(saved.id())
                                .onErrorResume(cleanupEx -> Mono.empty())
                                .then(Mono.error(ex))));
    }

    private Mono<PageResult<Capability>> listSortedByName(int page, int size, boolean ascending, String messageId) {
        return Mono.zip(
                        capabilityPersistencePort.count(),
                        capabilityPersistencePort.findAllPagedOrderByName(page, size, ascending).collectList()
                )
                .flatMap(tuple -> {
                    long totalElements = tuple.getT1();
                    List<Capability> pageCapabilities = tuple.getT2();
                    int totalPages = calculateTotalPages(totalElements, size);

                    if (pageCapabilities.isEmpty()) {
                        return Mono.just(new PageResult<>(Collections.emptyList(), page, size, totalElements, totalPages));
                    }

                    List<Long> capIds = pageCapabilities.stream().map(Capability::id).toList();
                    return technologyGatewayPort.getTechnologiesByCapabilityIds(capIds, messageId)
                            .map(techMap -> {
                                List<Capability> enriched = enrichWithTechnologies(pageCapabilities, techMap);
                                return new PageResult<>(enriched, page, size, totalElements, totalPages);
                            });
                });
    }

    private Mono<PageResult<Capability>> listSortedByTechnologyCount(int page, int size, boolean ascending,
                                                                     String messageId) {
        return capabilityPersistencePort.findAll()
                .collectList()
                .flatMap(allCapabilities -> {
                    long totalElements = allCapabilities.size();
                    int totalPages = calculateTotalPages(totalElements, size);

                    if (allCapabilities.isEmpty()) {
                        return Mono.just(new PageResult<>(Collections.emptyList(), page, size, 0, 0));
                    }

                    List<Long> allIds = allCapabilities.stream().map(Capability::id).toList();
                    return technologyGatewayPort.getTechnologiesByCapabilityIds(allIds, messageId)
                            .map(techMap -> {
                                Comparator<Capability> countComparator = Comparator
                                        .comparingInt((Capability c) -> c.technologies().size());
                                if (!ascending) {
                                    countComparator = countComparator.reversed();
                                }
                                Comparator<Capability> finalComparator = countComparator
                                        .thenComparing(Capability::name, String.CASE_INSENSITIVE_ORDER);

                                List<Capability> sorted = enrichWithTechnologies(allCapabilities, techMap)
                                        .stream()
                                        .sorted(finalComparator)
                                        .toList();

                                int fromIndex = page * size;
                                List<Capability> slice = fromIndex >= sorted.size()
                                        ? Collections.emptyList()
                                        : sorted.subList(fromIndex, Math.min(fromIndex + size, sorted.size()));

                                return new PageResult<>(slice, page, size, totalElements, totalPages);
                            });
                });
    }

    private List<Capability> enrichWithTechnologies(List<Capability> capabilities,
                                                    Map<Long, List<TechnologySummary>> techMap) {
        return capabilities.stream()
                .map(cap -> new Capability(
                        cap.id(),
                        cap.name(),
                        cap.description(),
                        null,
                        techMap.getOrDefault(cap.id(), Collections.emptyList())
                ))
                .toList();
    }

    private int calculateTotalPages(long totalElements, int size) {
        return totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
    }

    private Mono<Capability> validateCapability(Capability capability) {
        if (capability == null) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST));
        }

        String name = capability.name() == null ? null : capability.name().trim();
        if (name == null || name.isEmpty()) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_NAME_REQUIRED));
        }
        if (name.length() > Constants.MAX_NAME_LENGTH) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_NAME_MAX_LENGTH));
        }

        String description = capability.description() == null ? null : capability.description().trim();
        if (description == null || description.isEmpty()) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_DESCRIPTION_REQUIRED));
        }
        if (description.length() > Constants.MAX_DESCRIPTION_LENGTH) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_DESCRIPTION_MAX_LENGTH));
        }

        List<Long> techIds = capability.technologyIds();
        if (techIds == null || techIds.size() < Constants.MIN_TECHNOLOGIES) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_MIN_TECHNOLOGIES));
        }
        if (techIds.size() > Constants.MAX_TECHNOLOGIES) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_MAX_TECHNOLOGIES));
        }

        Set<Long> uniqueIds = new HashSet<>(techIds);
        if (uniqueIds.size() != techIds.size() || uniqueIds.contains(null)) {
            return Mono.error(new BusinessException(TechnicalMessage.CAPABILITY_DUPLICATE_TECHNOLOGIES));
        }

        return Mono.just(new Capability(null, name, description, List.copyOf(techIds), Collections.emptyList()));
    }
}
