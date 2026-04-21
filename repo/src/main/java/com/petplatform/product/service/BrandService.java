package com.petplatform.product.service;

import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.product.domain.Brand;
import com.petplatform.product.dto.BrandDtos.BrandResponse;
import com.petplatform.product.dto.BrandDtos.SaveBrandRequest;
import com.petplatform.product.repository.BrandRepository;
import com.petplatform.product.repository.SpuRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BrandService {

    private final BrandRepository brandRepository;
    private final SpuRepository spuRepository;

    public BrandService(BrandRepository brandRepository, SpuRepository spuRepository) {
        this.brandRepository = brandRepository;
        this.spuRepository = spuRepository;
    }

    @Transactional(readOnly = true)
    public List<BrandResponse> list() {
        return brandRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public BrandResponse create(SaveBrandRequest request) {
        String name = request.name().trim();
        if (brandRepository.existsByNameIgnoreCase(name)) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Brand name already exists");
        }
        Brand brand = new Brand();
        brand.setName(name);
        brand.setDescription(request.description());
        return toResponse(brandRepository.save(brand));
    }

    @Transactional
    public BrandResponse update(Long id, SaveBrandRequest request) {
        Brand brand = brandRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Brand not found"));
        String newName = request.name().trim();
        if (!newName.equalsIgnoreCase(brand.getName()) && brandRepository.existsByNameIgnoreCase(newName)) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Brand name already exists");
        }
        brand.setName(newName);
        brand.setDescription(request.description());
        return toResponse(brandRepository.save(brand));
    }

    @Transactional
    public void delete(Long id) {
        Brand brand = brandRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Brand not found"));
        if (spuRepository.countByBrandId(id) > 0) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Brand assigned to products");
        }
        brandRepository.delete(brand);
    }

    private BrandResponse toResponse(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName(), brand.getDescription(), brand.getCreatedAt());
    }
}
