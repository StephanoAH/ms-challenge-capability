package com.pragma.capability.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum TechnicalMessage {

    INTERNAL_ERROR("500", "Ocurrió un error interno, por favor intente nuevamente", ""),
    INTERNAL_ERROR_IN_ADAPTERS("500", "Ocurrió un error al comunicarse con la base de datos o un servicio externo", ""),
    INVALID_REQUEST("400", "Solicitud inválida, por favor verifique los datos enviados", ""),
    INVALID_PARAMETERS("400", "Parámetros inválidos, por favor verifique los datos enviados", ""),
    CAPABILITY_CREATED("201", "Capacidad creada exitosamente", ""),
    CAPABILITIES_FOUND("200", "Capacidades consultadas exitosamente", ""),
    BOOTCAMP_CAPABILITIES_ASSOCIATED("201", "Capacidades asociadas exitosamente al bootcamp", ""),
    BOOTCAMP_CAPABILITIES_DELETED("200", "Asociaciones, capacidades y tecnologías sin referencias eliminadas exitosamente", ""),
    INVALID_BOOTCAMP_ID("400", "El identificador del bootcamp es inválido", "bootcampId"),
    CAPABILITY_IDS_REQUIRED("400", "Debe proporcionar al menos un identificador de capacidad", "capabilityIds"),
    DUPLICATE_CAPABILITY_IDS("400", "No se permiten capacidades repetidas", "capabilityIds"),
    CAPABILITIES_NOT_FOUND("404", "Una o más capacidades no existen en el sistema", "capabilityIds"),
    CAPABILITY_ALREADY_EXISTS("409", "El nombre de la capacidad ya se encuentra registrado", "name"),
    CAPABILITY_NAME_REQUIRED("400", "El nombre de la capacidad es obligatorio", "name"),
    CAPABILITY_NAME_MAX_LENGTH("400", "El nombre de la capacidad no puede superar los 50 caracteres", "name"),
    CAPABILITY_DESCRIPTION_REQUIRED("400", "La descripción de la capacidad es obligatoria", "description"),
    CAPABILITY_DESCRIPTION_MAX_LENGTH("400", "La descripción de la capacidad no puede superar los 90 caracteres", "description"),
    CAPABILITY_MIN_TECHNOLOGIES("400", "Una capacidad debe tener mínimo 3 tecnologías asociadas", "technologyIds"),
    CAPABILITY_MAX_TECHNOLOGIES("400", "Una capacidad puede tener máximo 20 tecnologías asociadas", "technologyIds"),
    CAPABILITY_DUPLICATE_TECHNOLOGIES("400", "Una capacidad no puede tener tecnologías repetidas", "technologyIds"),
    TECHNOLOGIES_NOT_FOUND("404", "Una o más tecnologías asociadas no existen", "technologyIds"),
    INVALID_PAGINATION("400", "Los parámetros de paginación son inválidos (page >= 0, size entre 1 y 100)", "page"),
    INVALID_SORT_FIELD("400", "El campo de ordenamiento debe ser 'name' o 'technologyCount'", "sortBy"),
    INVALID_SORT_DIRECTION("400", "La dirección de ordenamiento debe ser 'asc' o 'desc'", "sortDirection");

    private final String code;
    private final String message;
    private final String param;
}
