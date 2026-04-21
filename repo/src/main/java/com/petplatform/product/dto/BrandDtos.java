package com.petplatform.product.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class BrandDtos {

    public record SaveBrandRequest(
        @NotBlank(message = "name is required") String name,
        String description
    ) {}

    public record BrandResponse(Long id, String name, String description, Instant createdAt) {}
}
