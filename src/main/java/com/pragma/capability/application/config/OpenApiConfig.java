package com.pragma.capability.application.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI capabilityOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("On-Class — Microservicio de Capacidades")
                        .description("Microservicio reactivo para la gestión y consulta paginada de capacidades tecnológicas (HU 2 y HU 3).")
                        .version("1.0.0"));
    }
}
