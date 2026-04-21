package com.petplatform.product.service;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.product.domain.Brand;
import com.petplatform.product.domain.Category;
import com.petplatform.product.domain.Sku;
import com.petplatform.product.domain.Spu;
import com.petplatform.product.domain.SpuStatus;
import com.petplatform.product.dto.ProductDtos.CreateSkuRequest;
import com.petplatform.product.dto.ProductDtos.CreateSpuRequest;
import com.petplatform.product.dto.ProductDtos.SkuResponse;
import com.petplatform.product.dto.ProductDtos.SpuDetailResponse;
import com.petplatform.product.dto.ProductDtos.SpuListResponse;
import com.petplatform.product.dto.ProductDtos.SpuResponse;
import com.petplatform.product.dto.ProductDtos.UpdateSkuRequest;
import com.petplatform.product.dto.ProductDtos.UpdateSpuRequest;
import com.petplatform.product.repository.BrandRepository;
import com.petplatform.product.repository.CategoryRepository;
import com.petplatform.product.repository.SkuRepository;
import com.petplatform.product.repository.SpuRepository;
import com.petplatform.user.domain.UserRole;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final SpuRepository spuRepository;
    private final SkuRepository skuRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;

    public ProductService(SpuRepository spuRepository,
                          SkuRepository skuRepository,
                          CategoryRepository categoryRepository,
                          BrandRepository brandRepository) {
        this.spuRepository = spuRepository;
        this.skuRepository = skuRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
    }

    @Transactional
    public SpuResponse createSpu(AuthUserPrincipal principal, CreateSpuRequest request) {
        log.info("Creating SPU: {} by user: {}", request.name(), principal.getUsername());
        requireMerchantOrAdmin(principal);
        if (spuRepository.existsByProductCodeIgnoreCase(request.productCode().trim())) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Product code already exists");
        }
        Category category = categoryRepository.findById(request.categoryId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.BAD_REQUEST, "Invalid category"));
        Brand brand = brandRepository.findById(request.brandId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.BAD_REQUEST, "Invalid brand"));

        Spu spu = new Spu();
        spu.setProductCode(request.productCode().trim());
        spu.setName(request.name().trim());
        spu.setDescription(request.description());
        spu.setCategoryId(category.getId());
        spu.setBrandId(brand.getId());
        spu.setMerchantId(principal.getUserId());
        spu.setStatus(SpuStatus.DRAFT.name());
        Spu saved = spuRepository.save(spu);
        log.info("SPU created with ID: {}", saved.getId());
        return toSpuResponse(saved);
    }

    @Transactional(readOnly = true)
    public SpuListResponse list(Long categoryId, Long brandId, String status, String keyword, int page, int size) {
        log.info("Listing SPUs - category: {}, brand: {}, status: {}, keyword: {}", categoryId, brandId, status, keyword);
        String normalizedStatus = status == null || status.isBlank() ? null : SpuStatus.parse(status).name();
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        Page<Spu> p = spuRepository.search(categoryId, brandId, normalizedStatus, normalizedKeyword,
            PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id")));
        return new SpuListResponse(p.getContent().stream().map(this::toSpuResponse).toList(), p.getTotalElements(), p.getNumber(), p.getSize());
    }

    @Transactional(readOnly = true)
    public SpuDetailResponse detail(Long id) {
        log.info("Fetching SPU detail for ID: {}", id);
        Spu spu = spuRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Product not found"));
        List<SkuResponse> skus = skuRepository.findBySpuIdOrderByIdAsc(spu.getId()).stream().map(this::toSkuResponse).toList();
        return new SpuDetailResponse(toSpuResponse(spu), skus);
    }

    @Transactional
    public SpuResponse updateSpu(AuthUserPrincipal principal, Long id, UpdateSpuRequest request) {
        log.info("Updating SPU ID: {} by user: {}", id, principal.getUsername());
        Spu spu = loadOwnedOrAdmin(principal, id);
        if (request.name() != null && !request.name().isBlank()) {
            spu.setName(request.name().trim());
        }
        if (request.description() != null) {
            spu.setDescription(request.description());
        }
        if (request.categoryId() != null) {
            categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ApiBusinessException(HttpStatus.BAD_REQUEST, "Invalid category"));
            spu.setCategoryId(request.categoryId());
        }
        if (request.brandId() != null) {
            brandRepository.findById(request.brandId())
                .orElseThrow(() -> new ApiBusinessException(HttpStatus.BAD_REQUEST, "Invalid brand"));
            spu.setBrandId(request.brandId());
        }
        Spu saved = spuRepository.save(spu);
        log.info("SPU updated with ID: {}", saved.getId());
        return toSpuResponse(saved);
    }

    @Transactional
    public SpuResponse updateStatus(AuthUserPrincipal principal, Long id, String status) {
        log.info("Updating SPU ID: {} status to: {} by user: {}", id, status, principal.getUsername());
        Spu spu = loadOwnedOrAdmin(principal, id);
        spu.setStatus(SpuStatus.parse(status).name());
        Spu saved = spuRepository.save(spu);
        log.info("SPU status updated with ID: {}", saved.getId());
        return toSpuResponse(saved);
    }

    @Transactional
    public SkuResponse createSku(AuthUserPrincipal principal, Long spuId, CreateSkuRequest request) {
        log.info("Creating SKU for SPU ID: {} by user: {}", spuId, principal.getUsername());
        Spu spu = loadOwnedOrAdmin(principal, spuId);
        if (skuRepository.existsByBarcodeIgnoreCase(request.barcode().trim())) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Barcode already exists");
        }
        Sku sku = new Sku();
        sku.setSpuId(spu.getId());
        sku.setBarcode(request.barcode().trim());
        sku.setPrice(request.price());
        sku.setStock(request.stock());
        sku.setAlertThreshold(request.alertThreshold() == null ? 10 : request.alertThreshold());
        Sku saved = skuRepository.save(sku);
        log.info("SKU created with ID: {}", saved.getId());
        return toSkuResponse(saved);
    }

    @Transactional
    public SkuResponse updateSku(AuthUserPrincipal principal, Long skuId, UpdateSkuRequest request) {
        log.info("Updating SKU ID: {} by user: {}", skuId, principal.getUsername());
        Sku sku = skuRepository.findById(skuId)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "SKU not found"));
        loadOwnedOrAdmin(principal, sku.getSpuId());
        if (request.price() != null) {
            sku.setPrice(request.price());
        }
        if (request.stock() != null && request.stock() >= 0) {
            sku.setStock(request.stock());
        }
        if (request.alertThreshold() != null && request.alertThreshold() >= 0) {
            sku.setAlertThreshold(request.alertThreshold());
        }
        Sku saved = skuRepository.save(sku);
        log.info("SKU updated with ID: {}", saved.getId());
        return toSkuResponse(saved);
    }

    @Transactional(readOnly = true)
    public Sku getSkuOrThrow(Long skuId) {
        return skuRepository.findById(skuId)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "SKU not found"));
    }

    @Transactional
    public Sku saveSku(Sku sku) {
        return skuRepository.save(sku);
    }

    public Spu loadOwnedOrAdmin(AuthUserPrincipal principal, Long spuId) {
        UserRole role = UserRole.parse(principal.getRoleCode());
        if (role == UserRole.ADMIN) {
            return spuRepository.findById(spuId)
                .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Product not found"));
        }
        if (role != UserRole.MERCHANT) {
            log.warn("Access denied for user: {} trying to access SPU ID: {}", principal.getUsername(), spuId);
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return spuRepository.findByIdAndMerchantId(spuId, principal.getUserId())
            .orElseThrow(() -> {
                log.warn("User: {} is not the owner of SPU ID: {}", principal.getUsername(), spuId);
                return new ApiBusinessException(HttpStatus.FORBIDDEN, "Not the product owner");
            });
    }

    private void requireMerchantOrAdmin(AuthUserPrincipal principal) {
        UserRole role = UserRole.parse(principal.getRoleCode());
        if (role != UserRole.ADMIN && role != UserRole.MERCHANT) {
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    private SpuResponse toSpuResponse(Spu s) {
        return new SpuResponse(s.getId(), s.getProductCode(), s.getName(), s.getDescription(), s.getCategoryId(), s.getBrandId(), s.getMerchantId(), s.getStatus(), s.getCreatedAt());
    }

    private SkuResponse toSkuResponse(Sku s) {
        return new SkuResponse(s.getId(), s.getSpuId(), s.getBarcode(), s.getPrice(), s.getStock(), s.getAlertThreshold());
    }
}
