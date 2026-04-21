package com.petplatform.inventory.service;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.inventory.domain.InventoryLog;
import com.petplatform.inventory.dto.InventoryDtos.AdjustInventoryRequest;
import com.petplatform.inventory.dto.InventoryDtos.InventoryLogListResponse;
import com.petplatform.inventory.dto.InventoryDtos.InventoryLogResponse;
import com.petplatform.inventory.dto.InventoryDtos.InventoryStateResponse;
import com.petplatform.inventory.dto.InventoryDtos.UpdateThresholdRequest;
import com.petplatform.inventory.repository.InventoryLogRepository;
import com.petplatform.product.domain.Sku;
import com.petplatform.product.service.ProductService;
import com.petplatform.user.domain.UserRole;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final ProductService productService;
    private final InventoryLogRepository inventoryLogRepository;

    public InventoryService(ProductService productService, InventoryLogRepository inventoryLogRepository) {
        this.productService = productService;
        this.inventoryLogRepository = inventoryLogRepository;
    }

    @Transactional(readOnly = true)
    public InventoryStateResponse getInventory(AuthUserPrincipal principal, Long skuId) {
        log.info("Fetching inventory state for SKU ID: {} by user: {}", skuId, principal.getUsername());
        Sku sku = productService.getSkuOrThrow(skuId);
        // For viewing state, we check if merchant/admin/reviewer. 
        // We already have PreAuthorize on controller, but for merchant we might want to check ownership.
        if (UserRole.parse(principal.getRoleCode()) == UserRole.MERCHANT) {
             checkOwnership(principal, sku);
        }
        return new InventoryStateResponse(sku.getId(), sku.getStock(), sku.getAlertThreshold());
    }

    @Transactional
    public InventoryStateResponse adjust(AuthUserPrincipal principal, Long skuId, AdjustInventoryRequest request) {
        log.info("Adjusting inventory for SKU ID: {} by user: {}, delta: {}", skuId, principal.getUsername(), request.delta());
        Sku sku = productService.getSkuOrThrow(skuId);
        checkOwnership(principal, sku);
        
        int after = sku.getStock() + request.delta();
        if (after < 0) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Adjustment would result in negative stock");
        }
        sku.setStock(after);
        productService.saveSku(sku);

        InventoryLog inventoryLog = new InventoryLog();
        inventoryLog.setSkuId(sku.getId());
        inventoryLog.setDelta(request.delta());
        inventoryLog.setStockAfter(after);
        inventoryLog.setReason(request.reason());
        inventoryLog.setOperatorId(principal.getUserId());
        inventoryLogRepository.save(inventoryLog);

        return new InventoryStateResponse(sku.getId(), sku.getStock(), sku.getAlertThreshold());
    }

    @Transactional(readOnly = true)
    public InventoryLogListResponse logs(AuthUserPrincipal principal, Long skuId) {
        log.info("Fetching inventory logs for SKU ID: {} by user: {}", skuId, principal.getUsername());
        Sku sku = productService.getSkuOrThrow(skuId);
        checkOwnership(principal, sku);
        
        List<InventoryLogResponse> items = inventoryLogRepository.findBySkuIdOrderByIdDesc(skuId)
            .stream().map(l -> new InventoryLogResponse(l.getId(), l.getDelta(), l.getStockAfter(), l.getReason(), l.getOperatorId(), l.getCreatedAt()))
            .toList();
        return new InventoryLogListResponse(items);
    }

    @Transactional
    public InventoryStateResponse updateThreshold(AuthUserPrincipal principal, Long skuId, UpdateThresholdRequest request) {
        log.info("Updating alert threshold for SKU ID: {} by user: {}, threshold: {}", skuId, principal.getUsername(), request.threshold());
        if (request.threshold() < 0) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Threshold must be >= 0");
        }
        Sku sku = productService.getSkuOrThrow(skuId);
        checkOwnership(principal, sku);
        
        sku.setAlertThreshold(request.threshold());
        productService.saveSku(sku);
        return new InventoryStateResponse(sku.getId(), sku.getStock(), sku.getAlertThreshold());
    }

    private void checkOwnership(AuthUserPrincipal principal, Sku sku) {
        productService.loadOwnedOrAdmin(principal, sku.getSpuId());
    }
}
