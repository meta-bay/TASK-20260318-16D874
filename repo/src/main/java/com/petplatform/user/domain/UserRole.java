package com.petplatform.user.domain;

import com.petplatform.common.exception.ApiBusinessException;
import org.springframework.http.HttpStatus;

public enum UserRole {
    ADMIN,
    MERCHANT,
    BUYER,
    REVIEWER;

    public static UserRole parse(String role) {
        if (role == null || role.isBlank()) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Role not found");
        }
        try {
            return UserRole.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Role not found");
        }
    }
}
