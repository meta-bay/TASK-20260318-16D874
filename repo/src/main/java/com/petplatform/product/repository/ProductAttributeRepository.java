package com.petplatform.product.repository;

import com.petplatform.product.domain.ProductAttribute;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductAttributeRepository extends JpaRepository<ProductAttribute, Long> {
    List<ProductAttribute> findAllByOrderByIdAsc();
}
