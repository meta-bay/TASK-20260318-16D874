package com.petplatform.inventory.controller;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.api.ApiResponse;
import com.petplatform.inventory.dto.InventoryDtos.AdjustInventoryRequest;
import com.petplatform.inventory.dto.InventoryDtos.InventoryLogListResponse;
import com.petplatform.inventory.dto.InventoryDtos.InventoryStateResponse;
import com.petplatform.inventory.dto.InventoryDtos.UpdateThresholdRequest;
import com.petplatform.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products/skus/{skuId}/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MERCHANT', 'REVIEWER')")
    public ApiResponse<InventoryStateResponse> getState(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                        @PathVariable Long skuId) {
        return ApiResponse.success(inventoryService.getInventory(principal, skuId));
    }

    @PostMapping("/adjust")
    @PreAuthorize("hasAnyRole('ADMIN', 'MERCHANT')")
    public ApiResponse<InventoryStateResponse> adjust(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                      @PathVariable Long skuId,
                                                      @Valid @RequestBody AdjustInventoryRequest request) {
        return ApiResponse.success(inventoryService.adjust(principal, skuId, request));
    }

    @GetMapping("/logs")
    @PreAuthorize("hasAnyRole('ADMIN', 'MERCHANT')")
    public ApiResponse<InventoryLogListResponse> logs(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                      @PathVariable Long skuId) {
        return ApiResponse.success(inventoryService.logs(principal, skuId));
    }

    @PutMapping("/threshold")
    @PreAuthorize("hasAnyRole('ADMIN', 'MERCHANT')")
    public ApiResponse<InventoryStateResponse> threshold(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                         @PathVariable Long skuId,
                                                         @Valid @RequestBody UpdateThresholdRequest request) {
        return ApiResponse.success(inventoryService.updateThreshold(principal, skuId, request));
    }
}
