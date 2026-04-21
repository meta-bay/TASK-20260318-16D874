package com.petplatform.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;

public class AttributeDtos {

    public record CreateAttributeRequest(
        @NotBlank(message = "name is required") String name,
        @NotBlank(message = "type is required") String type,
        List<String> values
    ) {}

    public record AddAttributeValueRequest(@NotBlank(message = "value is required") String value) {}

    public record AttributeValueResponse(Long id, String value) {}

    public record AttributeResponse(
        Long id,
        String name,
        String type,
        List<AttributeValueResponse> values,
        Instant createdAt
    ) {}
}
