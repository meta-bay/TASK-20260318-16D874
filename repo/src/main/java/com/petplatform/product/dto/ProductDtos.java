package com.petplatform.product.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class ProductDtos {

    public record CreateSpuRequest(
        @NotBlank(message = "productCode is required") String productCode,
        @NotBlank(message = "name is required") String name,
        String description,
        @NotNull(message = "categoryId is required") Long categoryId,
        @NotNull(message = "brandId is required") Long brandId
    ) {}

    public record UpdateSpuRequest(String name, String description, Long categoryId, Long brandId) {}

    public record UpdateStatusRequest(@NotBlank(message = "status is required") String status) {}

    public record CreateSkuRequest(
        @NotBlank(message = "barcode is required") String barcode,
        @NotNull(message = "price is required") @DecimalMin(value = "0.0", inclusive = false, message = "price must be > 0") BigDecimal price,
        @NotNull(message = "stock is required") @Min(value = 0, message = "stock must be >= 0") Integer stock,
        @Min(value = 0, message = "alertThreshold must be >= 0") Integer alertThreshold
    ) {}

    public record UpdateSkuRequest(BigDecimal price, Integer stock, Integer alertThreshold) {}

    public record SpuResponse(
        Long id,
        String productCode,
        String name,
        String description,
        Long categoryId,
        Long brandId,
        Long merchantId,
        String status,
        Instant createdAt
    ) {}

    public record SkuResponse(
        Long id,
        Long spuId,
        String barcode,
        BigDecimal price,
        Integer stock,
        Integer alertThreshold
    ) {}

    public record SpuListResponse(List<SpuResponse> items, long total, int page, int size) {}

    public record SpuDetailResponse(SpuResponse spu, List<SkuResponse> skus) {}
}
