package com.pragma.capability.application.config;

import com.pragma.capability.domain.api.CapabilityServicePort;
import com.pragma.capability.domain.spi.CapabilityPersistencePort;
import com.pragma.capability.domain.spi.TechnologyGatewayPort;
import com.pragma.capability.domain.usecase.CapabilityUseCase;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.CapabilityPersistenceAdapter;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.mapper.CapabilityEntityMapper;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.repository.CapabilityBootcampRepository;
import com.pragma.capability.infrastructure.adapters.persistenceadapter.repository.CapabilityRepository;
import com.pragma.capability.infrastructure.adapters.technologyadapter.TechnologyGatewayAdapter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
@RequiredArgsConstructor
public class UseCasesConfig {

    private final CapabilityRepository capabilityRepository;
    private final CapabilityBootcampRepository capabilityBootcampRepository;
    private final CapabilityEntityMapper capabilityEntityMapper;

    @Bean
    public CapabilityPersistencePort capabilityPersistencePort() {
        return new CapabilityPersistenceAdapter(capabilityRepository, capabilityBootcampRepository, capabilityEntityMapper);
    }

    @Bean
    public TechnologyGatewayPort technologyGatewayPort(WebClient technologyWebClient) {
        return new TechnologyGatewayAdapter(technologyWebClient);
    }

    @Bean
    public CapabilityServicePort capabilityServicePort(CapabilityPersistencePort capabilityPersistencePort,
                                                       TechnologyGatewayPort technologyGatewayPort) {
        return new CapabilityUseCase(capabilityPersistencePort, technologyGatewayPort);
    }
}
