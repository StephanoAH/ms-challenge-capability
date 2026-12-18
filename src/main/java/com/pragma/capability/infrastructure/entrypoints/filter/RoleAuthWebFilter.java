package com.pragma.capability.infrastructure.entrypoints.filter;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Component
public class RoleAuthWebFilter implements WebFilter {

    public static final String X_USER_NAME = "X-User-Name";
    public static final String X_INTERNAL_CALL = "X-Internal-Call";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final ParameterizedTypeReference<PersonRoleResponse> RESPONSE_TYPE =
            new ParameterizedTypeReference<>() {};

    private final WebClient personWebClient;

    public RoleAuthWebFilter(@Value("${services.person.url:http://localhost:8084}") String personServiceUrl) {
        this.personWebClient = WebClient.builder().baseUrl(personServiceUrl).build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        if (isPublicPath(path) || isInternalCall(exchange)) {
            return chain.filter(exchange);
        }

        String userName = exchange.getRequest().getHeaders().getFirst(X_USER_NAME);
        if (userName == null || userName.isBlank()) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "Header X-User-Name es obligatorio");
        }

        return personWebClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/persons/role").queryParam("name", userName.trim()).build())
                .retrieve()
                .bodyToMono(RESPONSE_TYPE)
                .flatMap(response -> {
                    String role = response != null && response.getData() != null ? response.getData().getRole() : null;
                    if (ROLE_ADMIN.equalsIgnoreCase(role)) {
                        return chain.filter(exchange);
                    }
                    return writeError(exchange, HttpStatus.FORBIDDEN, "Solo usuarios ADMIN pueden acceder a este recurso");
                })
                .onErrorResume(WebClientResponseException.NotFound.class,
                        ex -> writeError(exchange, HttpStatus.UNAUTHORIZED, "Usuario no encontrado: " + userName))
                .onErrorResume(ex -> writeError(exchange, HttpStatus.UNAUTHORIZED, "No se pudo validar el usuario: " + userName));
    }

    private boolean isPublicPath(String path) {
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs")
                || path.startsWith("/webjars") || path.startsWith("/actuator");
    }

    private boolean isInternalCall(ServerWebExchange exchange) {
        String internalHeader = exchange.getRequest().getHeaders().getFirst(X_INTERNAL_CALL);
        return "true".equalsIgnoreCase(internalHeader);
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = String.format("{\"code\":\"%d\",\"message\":\"%s\"}", status.value(), message);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    @Data
    private static class PersonRoleResponse {
        private PersonRoleData data;
    }

    @Data
    private static class PersonRoleData {
        private Long id;
        private String name;
        private String role;
    }
}
