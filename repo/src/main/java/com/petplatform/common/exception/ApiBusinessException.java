package com.petplatform.common.exception;

import org.springframework.http.HttpStatus;

public class ApiBusinessException extends RuntimeException {

    private final HttpStatus status;
    private final Object data;

    public ApiBusinessException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public ApiBusinessException(HttpStatus status, String message, Object data) {
        super(message);
        this.status = status;
        this.data = data;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Object getData() {
        return data;
    }
}
