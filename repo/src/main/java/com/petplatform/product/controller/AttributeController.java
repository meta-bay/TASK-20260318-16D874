package com.petplatform.product.controller;

import com.petplatform.common.api.ApiResponse;
import com.petplatform.product.dto.AttributeDtos.AddAttributeValueRequest;
import com.petplatform.product.dto.AttributeDtos.AttributeResponse;
import com.petplatform.product.dto.AttributeDtos.AttributeValueResponse;
import com.petplatform.product.dto.AttributeDtos.CreateAttributeRequest;
import com.petplatform.product.service.AttributeService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/attributes")
public class AttributeController {

    private final AttributeService attributeService;

    public AttributeController(AttributeService attributeService) {
        this.attributeService = attributeService;
    }

    @GetMapping
    public ApiResponse<List<AttributeResponse>> list() {
        return ApiResponse.success(attributeService.list());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','MERCHANT')")
    public ResponseEntity<ApiResponse<AttributeResponse>> create(@Valid @RequestBody CreateAttributeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Attribute created", attributeService.create(request)));
    }

    @PostMapping("/{id}/values")
    @PreAuthorize("hasAnyRole('ADMIN','MERCHANT')")
    public ResponseEntity<ApiResponse<AttributeValueResponse>> addValue(@PathVariable Long id,
                                                                        @Valid @RequestBody AddAttributeValueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Attribute value added", attributeService.addValue(id, request)));
    }
}
