package com.petplatform.auth.security;

public class JwtValidationException extends RuntimeException {

    private final boolean expired;

    public JwtValidationException(String message, boolean expired) {
        super(message);
        this.expired = expired;
    }

    public boolean isExpired() {
        return expired;
    }
}
