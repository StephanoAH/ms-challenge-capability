package com.pragma.capability.infrastructure.entrypoints.handler;

import com.pragma.capability.domain.api.CapabilityServicePort;
import com.pragma.capability.domain.enums.TechnicalMessage;
import com.pragma.capability.domain.exceptions.BusinessException;
import com.pragma.capability.domain.exceptions.TechnicalException;
import com.pragma.capability.infrastructure.entrypoints.dto.AssociateCapabilitiesRequestDTO;
import com.pragma.capability.infrastructure.entrypoints.dto.CapabilityRequestDTO;
import com.pragma.capability.infrastructure.entrypoints.mapper.CapabilityMapper;
import com.pragma.capability.infrastructure.entrypoints.util.APIResponse;
import com.pragma.capability.infrastructure.entrypoints.util.Constants;
import com.pragma.capability.infrastructure.entrypoints.util.ErrorDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static com.pragma.capability.infrastructure.entrypoints.util.Constants.CAPABILITY_ERROR;
import static com.pragma.capability.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;

@Component
@RequiredArgsConstructor
@Slf4j
public class CapabilityHandlerImpl {

    private final CapabilityServicePort capabilityServicePort;
    private final CapabilityMapper capabilityMapper;

    public Mono<ServerResponse> registerCapability(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return request.bodyToMono(CapabilityRequestDTO.class)
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .flatMap(dto -> capabilityServicePort.registerCapability(capabilityMapper.toDomain(dto), messageId)
                        .doOnSuccess(saved -> log.info("Capability created id={} name={} messageId={}",
                                saved.id(), saved.name(), messageId)))
                .map(capabilityMapper::toResponseDTO)
                .flatMap(responseDTO -> buildSuccessResponse(HttpStatus.CREATED, messageId,
                        TechnicalMessage.CAPABILITY_CREATED, responseDTO))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> listCapabilities(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return Mono.zip(
                        parseIntQueryParam(request, "page", Constants.DEFAULT_PAGE),
                        parseIntQueryParam(request, "size", Constants.DEFAULT_SIZE)
                )
                .flatMap(tuple -> {
                    int page = tuple.getT1();
                    int size = tuple.getT2();
                    String sortBy = request.queryParam("sortBy").orElse(Constants.DEFAULT_SORT_BY);
                    String sortDirection = request.queryParam("sortDirection").orElse(Constants.DEFAULT_SORT_DIRECTION);
                    return capabilityServicePort.listCapabilities(page, size, sortBy, sortDirection, messageId);
                })
                .map(capabilityMapper::toPageResponseDTO)
                .flatMap(pageDTO -> buildSuccessResponse(HttpStatus.OK, messageId,
                        TechnicalMessage.CAPABILITIES_FOUND, pageDTO))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> getCapabilitiesByIds(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return parseIdListParam(request, "ids")
                .flatMapMany(ids -> capabilityServicePort.getCapabilitiesByIds(ids, messageId))
                .map(capabilityMapper::toResponseDTO)
                .collectList()
                .flatMap(list -> buildSuccessResponse(HttpStatus.OK, messageId,
                        TechnicalMessage.CAPABILITIES_FOUND, list))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> associateCapabilitiesToBootcamp(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return parsePathLong(request, "bootcampId", TechnicalMessage.INVALID_BOOTCAMP_ID)
                .flatMap(bootcampId -> request.bodyToMono(AssociateCapabilitiesRequestDTO.class)
                        .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                        .flatMap(body -> capabilityServicePort.associateCapabilitiesToBootcamp(
                                bootcampId, body.getCapabilityIds(), messageId)))
                .then(Mono.defer(() -> buildSuccessResponse(HttpStatus.CREATED, messageId,
                        TechnicalMessage.BOOTCAMP_CAPABILITIES_ASSOCIATED, null)))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> getCapabilitiesByBootcampId(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return parsePathLong(request, "bootcampId", TechnicalMessage.INVALID_BOOTCAMP_ID)
                .flatMapMany(bootcampId -> capabilityServicePort.getCapabilitiesByBootcampId(bootcampId, messageId))
                .map(capabilityMapper::toResponseDTO)
                .collectList()
                .flatMap(list -> buildSuccessResponse(HttpStatus.OK, messageId,
                        TechnicalMessage.CAPABILITIES_FOUND, list))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> getCapabilitiesByBootcampIds(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return parseIdListParam(request, "bootcampIds")
                .flatMapMany(ids -> capabilityServicePort.getCapabilitiesByBootcampIds(ids, messageId))
                .map(capabilityMapper::toBootcampCapabilitiesDTO)
                .collectList()
                .flatMap(list -> buildSuccessResponse(HttpStatus.OK, messageId,
                        TechnicalMessage.CAPABILITIES_FOUND, list))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> deleteCapabilitiesByBootcampId(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return parsePathLong(request, "bootcampId", TechnicalMessage.INVALID_BOOTCAMP_ID)
                .flatMap(bootcampId -> capabilityServicePort.deleteCapabilitiesByBootcampId(bootcampId, messageId))
                .then(Mono.defer(() -> buildSuccessResponse(HttpStatus.OK, messageId,
                        TechnicalMessage.BOOTCAMP_CAPABILITIES_DELETED, null)))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    private Mono<Long> parsePathLong(ServerRequest request, String name, TechnicalMessage errorMessage) {
        try {
            return Mono.just(Long.parseLong(request.pathVariable(name)));
        } catch (NumberFormatException ex) {
            return Mono.error(new BusinessException(errorMessage));
        }
    }

    private Mono<List<Long>> parseIdListParam(ServerRequest request, String paramName) {
        List<String> rawValues = request.queryParams().get(paramName);
        if (rawValues == null || rawValues.isEmpty()) {
            return Mono.just(Collections.emptyList());
        }
        try {
            List<Long> ids = rawValues.stream()
                    .flatMap(rawValue -> Arrays.stream(rawValue.split(",")))
                    .map(String::trim)
                    .filter(token -> !token.isEmpty())
                    .map(Long::parseLong)
                    .toList();
            return Mono.just(ids);
        } catch (NumberFormatException ex) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_PARAMETERS));
        }
    }

    private Mono<Integer> parseIntQueryParam(ServerRequest request, String paramName, int defaultValue) {
        return request.queryParam(paramName)
                .map(raw -> {
                    try {
                        return Mono.just(Integer.parseInt(raw.trim()));
                    } catch (NumberFormatException ex) {
                        return Mono.<Integer>error(new BusinessException(TechnicalMessage.INVALID_PAGINATION));
                    }
                })
                .orElseGet(() -> Mono.just(defaultValue));
    }

    private Mono<ServerResponse> handleErrors(Mono<ServerResponse> responseMono, String messageId) {
        return responseMono
                .doOnError(ex -> log.error("{} messageId={}", CAPABILITY_ERROR, messageId, ex))
                .onErrorResume(ServerWebInputException.class, ex -> buildErrorResponse(
                        HttpStatus.BAD_REQUEST,
                        messageId,
                        TechnicalMessage.INVALID_REQUEST,
                        List.of(ErrorDTO.builder()
                                .code(TechnicalMessage.INVALID_REQUEST.getCode())
                                .message(TechnicalMessage.INVALID_REQUEST.getMessage())
                                .build())))
                .onErrorResume(BusinessException.class, ex -> {
                    HttpStatus status = resolveHttpStatus(ex.getTechnicalMessage());
                    return buildErrorResponse(
                            status,
                            messageId,
                            ex.getTechnicalMessage(),
                            List.of(ErrorDTO.builder()
                                    .code(ex.getTechnicalMessage().getCode())
                                    .param(ex.getTechnicalMessage().getParam())
                                    .message(ex.getTechnicalMessage().getMessage())
                                    .build()));
                })
                .onErrorResume(TechnicalException.class, ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        messageId,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(ex.getTechnicalMessage().getCode())
                                .param(ex.getTechnicalMessage().getParam())
                                .message(ex.getTechnicalMessage().getMessage())
                                .build())))
                .onErrorResume(ex -> buildErrorResponse(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        messageId,
                        TechnicalMessage.INTERNAL_ERROR,
                        List.of(ErrorDTO.builder()
                                .code(TechnicalMessage.INTERNAL_ERROR.getCode())
                                .message(TechnicalMessage.INTERNAL_ERROR.getMessage())
                                .build())));
    }

    private <T> Mono<ServerResponse> buildSuccessResponse(HttpStatus status, String identifier,
                                                          TechnicalMessage technicalMessage,
                                                          T data) {
        APIResponse<T> body = APIResponse.<T>builder()
                .code(technicalMessage.getCode())
                .message(technicalMessage.getMessage())
                .identifier(identifier)
                .date(Instant.now().toString())
                .data(data)
                .build();
        return ServerResponse.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body);
    }

    private Mono<ServerResponse> buildErrorResponse(HttpStatus status, String identifier,
                                                    TechnicalMessage technicalMessage,
                                                    List<ErrorDTO> errors) {
        APIResponse<Void> body = APIResponse.<Void>builder()
                .code(technicalMessage.getCode())
                .message(technicalMessage.getMessage())
                .identifier(identifier)
                .date(Instant.now().toString())
                .errors(errors)
                .build();
        return ServerResponse.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body);
    }

    private HttpStatus resolveHttpStatus(TechnicalMessage technicalMessage) {
        return switch (technicalMessage) {
            case CAPABILITY_ALREADY_EXISTS -> HttpStatus.CONFLICT;
            case TECHNOLOGIES_NOT_FOUND, CAPABILITIES_NOT_FOUND -> HttpStatus.NOT_FOUND;
            default -> HttpStatus.BAD_REQUEST;
        };
    }

    private String resolveMessageId(ServerRequest request) {
        String header = request.headers().firstHeader(X_MESSAGE_ID);
        return (header != null && !header.isBlank()) ? header : UUID.randomUUID().toString();
    }
}
