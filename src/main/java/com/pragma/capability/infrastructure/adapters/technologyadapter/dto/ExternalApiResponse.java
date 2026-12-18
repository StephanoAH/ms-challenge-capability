package com.pragma.capability.infrastructure.adapters.technologyadapter.dto;

import lombok.Data;

@Data
public class ExternalApiResponse<T> {
    private String code;
    private String message;
    private String identifier;
    private String date;
    private T data;
}
