package com.pse.minisupermarket.exception;

import java.util.Collections;
import java.util.List;

public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final List<?> details;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.getDefaultMessage(), Collections.emptyList());
    }

    public BusinessException(ErrorCode errorCode, List<?> details) {
        this(errorCode, errorCode.getDefaultMessage(), details);
    }

    public BusinessException(ErrorCode errorCode, String message, List<?> details) {
        super(message != null ? message : errorCode.getDefaultMessage());
        this.errorCode = errorCode;
        this.details = details != null ? List.copyOf(details) : Collections.emptyList();
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public List<?> getDetails() {
        return details;
    }
}
