package com.pragma.capability.infrastructure.adapters.technologyadapter.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class TechnologyWebClientConfig {

    @Bean
    public WebClient technologyWebClient(
            WebClient.Builder builder,
            @Value("${services.technology.base-url:http://localhost:8081}") String baseUrl
    ) {
        return builder.baseUrl(baseUrl).build();
    }
}
