package com.petplatform.inventory.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public class InventoryDtos {

    public record AdjustInventoryRequest(@NotNull(message = "delta is required") Integer delta, String reason) {}

    public record UpdateThresholdRequest(@NotNull(message = "threshold is required") Integer threshold) {}

    public record InventoryStateResponse(Long skuId, Integer stock, Integer alertThreshold) {}

    public record InventoryLogResponse(Long id, Integer delta, Integer stockAfter, String reason, Long operatorId, Instant createdAt) {}

    public record InventoryLogListResponse(List<InventoryLogResponse> items) {}
}
