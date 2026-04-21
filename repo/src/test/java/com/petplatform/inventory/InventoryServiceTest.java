package com.petplatform.inventory;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.inventory.dto.InventoryDtos;
import com.petplatform.inventory.repository.InventoryLogRepository;
import com.petplatform.inventory.service.InventoryService;
import com.petplatform.product.domain.Sku;
import com.petplatform.product.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductService productService;

    @Mock
    private InventoryLogRepository inventoryLogRepository;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(productService, inventoryLogRepository);
    }

    @Test
    void shouldRejectNegativeStockAdjustment() {
        Sku sku = new Sku();
        sku.setSpuId(1L);
        sku.setStock(2);
        when(productService.getSkuOrThrow(10L)).thenReturn(sku);

        assertThatThrownBy(() -> inventoryService.adjust(new AuthUserPrincipal(1L, "m", "x", "MERCHANT"), 10L,
            new InventoryDtos.AdjustInventoryRequest(-3, "test")))
            .isInstanceOf(ApiBusinessException.class);
    }
}
