package com.petplatform.product.controller;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.api.ApiResponse;
import com.petplatform.product.dto.ProductDtos.CreateSkuRequest;
import com.petplatform.product.dto.ProductDtos.CreateSpuRequest;
import com.petplatform.product.dto.ProductDtos.SkuResponse;
import com.petplatform.product.dto.ProductDtos.SpuDetailResponse;
import com.petplatform.product.dto.ProductDtos.SpuListResponse;
import com.petplatform.product.dto.ProductDtos.SpuResponse;
import com.petplatform.product.dto.ProductDtos.UpdateSkuRequest;
import com.petplatform.product.dto.ProductDtos.UpdateSpuRequest;
import com.petplatform.product.dto.ProductDtos.UpdateStatusRequest;
import com.petplatform.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ApiResponse<SpuListResponse> list(@RequestParam(required = false) Long categoryId,
                                             @RequestParam(required = false) Long brandId,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(productService.list(categoryId, brandId, status, keyword, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<SpuDetailResponse> detail(@PathVariable Long id) {
        return ApiResponse.success(productService.detail(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SpuResponse>> create(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                           @Valid @RequestBody CreateSpuRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Product created", productService.createSpu(principal, request)));
    }

    @PutMapping("/{id}")
    public ApiResponse<SpuResponse> update(@AuthenticationPrincipal AuthUserPrincipal principal,
                                           @PathVariable Long id,
                                           @Valid @RequestBody UpdateSpuRequest request) {
        return ApiResponse.success(productService.updateSpu(principal, id, request));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<SpuResponse> updateStatus(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                 @PathVariable Long id,
                                                 @Valid @RequestBody UpdateStatusRequest request) {
        return ApiResponse.success(productService.updateStatus(principal, id, request.status()));
    }

    @PostMapping("/{spuId}/skus")
    public ResponseEntity<ApiResponse<SkuResponse>> createSku(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                              @PathVariable Long spuId,
                                                              @Valid @RequestBody CreateSkuRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "SKU created", productService.createSku(principal, spuId, request)));
    }

    @PutMapping("/skus/{skuId}")
    public ApiResponse<SkuResponse> updateSku(@AuthenticationPrincipal AuthUserPrincipal principal,
                                              @PathVariable Long skuId,
                                              @Valid @RequestBody UpdateSkuRequest request) {
        return ApiResponse.success(productService.updateSku(principal, skuId, request));
    }
}
