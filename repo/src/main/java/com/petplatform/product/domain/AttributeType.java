package com.petplatform.product.domain;

import com.petplatform.common.exception.ApiBusinessException;
import org.springframework.http.HttpStatus;

public enum AttributeType {
    TEXT,
    ENUM,
    NUMBER;

    public static AttributeType parse(String raw) {
        try {
            return AttributeType.valueOf(raw.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Invalid attribute type");
        }
    }
}
