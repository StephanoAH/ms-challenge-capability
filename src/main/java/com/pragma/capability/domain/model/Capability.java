package com.pragma.capability.domain.model;

import java.util.List;

public record Capability(
        Long id,
        String name,
        String description,
        List<Long> technologyIds,
        List<TechnologySummary> technologies
) {
}
