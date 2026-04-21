package com.petplatform.product.repository;

import com.petplatform.product.domain.Sku;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkuRepository extends JpaRepository<Sku, Long> {
    boolean existsByBarcodeIgnoreCase(String barcode);
    List<Sku> findBySpuIdOrderByIdAsc(Long spuId);
}
