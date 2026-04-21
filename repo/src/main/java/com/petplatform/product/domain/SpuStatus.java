package com.petplatform.product.domain;

import com.petplatform.common.exception.ApiBusinessException;
import org.springframework.http.HttpStatus;

public enum SpuStatus {
    DRAFT,
    LISTED,
    DELISTED;

    public static SpuStatus parse(String raw) {
        try {
            return SpuStatus.valueOf(raw.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Invalid product status");
        }
    }
}
