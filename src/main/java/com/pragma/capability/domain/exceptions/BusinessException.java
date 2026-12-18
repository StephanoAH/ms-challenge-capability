package com.pragma.capability.domain.exceptions;

import com.pragma.capability.domain.enums.TechnicalMessage;

public class BusinessException extends ProcessorException {

    public BusinessException(TechnicalMessage technicalMessage) {
        super(technicalMessage.getMessage(), technicalMessage);
    }
}
