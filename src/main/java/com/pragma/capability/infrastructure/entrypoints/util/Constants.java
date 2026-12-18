package com.pragma.capability.infrastructure.entrypoints.util;

public final class Constants {
    private Constants() {
        throw new IllegalStateException("Utility class");
    }

    public static final String X_MESSAGE_ID = "X-Message-Id";
    public static final String CAPABILITIES_PATH = "/api/v1/capabilities";
    public static final String CAPABILITIES_BY_IDS_PATH = "/api/v1/capabilities/by-ids";
    public static final String BOOTCAMP_CAPABILITIES_BATCH_PATH = "/api/v1/capabilities/bootcamps";
    public static final String BOOTCAMP_CAPABILITIES_PATH = "/api/v1/capabilities/bootcamps/{bootcampId}";
    public static final String CAPABILITY_ERROR = "Error procesando solicitud de capacidades";

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 10;
    public static final String DEFAULT_SORT_BY = "name";
    public static final String DEFAULT_SORT_DIRECTION = "asc";
}
