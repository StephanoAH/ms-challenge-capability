package com.pragma.capability.infrastructure.entrypoints;

import com.pragma.capability.infrastructure.entrypoints.dto.CapabilityRequestDTO;
import com.pragma.capability.infrastructure.entrypoints.handler.CapabilityHandlerImpl;
import com.pragma.capability.infrastructure.entrypoints.util.APIResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static com.pragma.capability.infrastructure.entrypoints.util.Constants.BOOTCAMP_CAPABILITIES_BATCH_PATH;
import static com.pragma.capability.infrastructure.entrypoints.util.Constants.BOOTCAMP_CAPABILITIES_PATH;
import static com.pragma.capability.infrastructure.entrypoints.util.Constants.CAPABILITIES_PATH;
import static com.pragma.capability.infrastructure.entrypoints.util.Constants.X_MESSAGE_ID;
import static org.springframework.web.reactive.function.server.RequestPredicates.DELETE;
import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RequestPredicates.queryParam;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class RouterRest {

    @Bean
    @RouterOperations({
            @RouterOperation(
                    path = CAPABILITIES_PATH,
                    produces = {MediaType.APPLICATION_JSON_VALUE},
                    consumes = {MediaType.APPLICATION_JSON_VALUE},
                    method = RequestMethod.POST,
                    beanClass = CapabilityHandlerImpl.class,
                    beanMethod = "registerCapability",
                    operation = @Operation(
                            operationId = "registerCapability",
                            summary = "Registrar una nueva capacidad (HU 2)",
                            description = "Registra una capacidad con nombre único, descripción obligatoria y entre 3 y 20 tecnologías sin repetir.",
                            tags = {"Capacidades"},
                            parameters = {
                                    @Parameter(in = ParameterIn.HEADER, name = X_MESSAGE_ID, description = "Identificador opcional de trazabilidad")
                            },
                            requestBody = @RequestBody(
                                    required = true,
                                    content = @Content(
                                            schema = @Schema(implementation = CapabilityRequestDTO.class),
                                            examples = @ExampleObject(
                                                    name = "Registrar capacidad (solo ADMIN)",
                                                    value = "{\"name\":\"Backend Java\",\"description\":\"Desarrollo de microservicios reactivos en Java\",\"technologyIds\":[1,2,3]}"
                                            )
                                    )
                            ),
                            responses = {
                                    @ApiResponse(responseCode = "201", description = "Capacidad creada exitosamente",
                                            content = @Content(schema = @Schema(implementation = APIResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Error de validación en los datos o tecnologías enviadas",
                                            content = @Content(schema = @Schema(implementation = APIResponse.class))),
                                    @ApiResponse(responseCode = "404", description = "Una o más tecnologías asociadas no existen",
                                            content = @Content(schema = @Schema(implementation = APIResponse.class))),
                                    @ApiResponse(responseCode = "409", description = "El nombre de la capacidad ya se encuentra registrado",
                                            content = @Content(schema = @Schema(implementation = APIResponse.class)))
                            }
                    )
            ),
            @RouterOperation(
                    path = CAPABILITIES_PATH,
                    produces = {MediaType.APPLICATION_JSON_VALUE},
                    method = RequestMethod.GET,
                    beanClass = CapabilityHandlerImpl.class,
                    beanMethod = "listCapabilities",
                    operation = @Operation(
                            operationId = "listCapabilities",
                            summary = "Listar capacidades paginadas y ordenadas (HU 3)",
                            description = "Lista las capacidades de forma paginada permitiendo ordenar ascendente o descendentemente por nombre (`name`) o por cantidad de tecnologías (`technologyCount`), retornando cada tecnología con solo `id` y `name`.",
                            tags = {"Capacidades"},
                            parameters = {
                                    @Parameter(in = ParameterIn.HEADER, name = X_MESSAGE_ID, description = "Identificador opcional de trazabilidad"),
                                    @Parameter(in = ParameterIn.QUERY, name = "page", description = "Número de página (base 0)", example = "0"),
                                    @Parameter(in = ParameterIn.QUERY, name = "size", description = "Tamaño de página (1 a 100)", example = "10"),
                                    @Parameter(in = ParameterIn.QUERY, name = "sortBy", description = "Campo de ordenamiento: name o technologyCount", example = "name"),
                                    @Parameter(in = ParameterIn.QUERY, name = "sortDirection", description = "Dirección: asc o desc", example = "asc")
                            },
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Capacidades consultadas exitosamente",
                                            content = @Content(schema = @Schema(implementation = APIResponse.class))),
                                    @ApiResponse(responseCode = "400", description = "Parámetros de paginación u ordenamiento inválidos",
                                            content = @Content(schema = @Schema(implementation = APIResponse.class)))
                            }
                    )
            )
    })
    public RouterFunction<ServerResponse> routerFunction(CapabilityHandlerImpl capabilityHandler) {
        return route(POST(CAPABILITIES_PATH), capabilityHandler::registerCapability)
                .andRoute(GET(CAPABILITIES_PATH).and(queryParam("ids", value -> true)), capabilityHandler::getCapabilitiesByIds)
                .andRoute(GET(CAPABILITIES_PATH), capabilityHandler::listCapabilities)
                .andRoute(POST(BOOTCAMP_CAPABILITIES_PATH), capabilityHandler::associateCapabilitiesToBootcamp)
                .andRoute(GET(BOOTCAMP_CAPABILITIES_PATH), capabilityHandler::getCapabilitiesByBootcampId)
                .andRoute(GET(BOOTCAMP_CAPABILITIES_BATCH_PATH), capabilityHandler::getCapabilitiesByBootcampIds)
                .andRoute(DELETE(BOOTCAMP_CAPABILITIES_PATH), capabilityHandler::deleteCapabilitiesByBootcampId);
    }
}
