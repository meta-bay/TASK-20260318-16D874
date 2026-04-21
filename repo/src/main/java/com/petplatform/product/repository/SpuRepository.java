package com.petplatform.product.repository;

import com.petplatform.product.domain.Spu;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpuRepository extends JpaRepository<Spu, Long> {
    boolean existsByProductCodeIgnoreCase(String productCode);
    long countByCategoryId(Long categoryId);
    long countByBrandId(Long brandId);

    @Query("""
        SELECT s FROM Spu s
        WHERE (:categoryId IS NULL OR s.categoryId = :categoryId)
          AND (:brandId IS NULL OR s.brandId = :brandId)
          AND (:status IS NULL OR s.status = :status)
          AND (:keyword IS NULL OR LOWER(s.name) LIKE LOWER(CONCAT('%', :keyword, '%')))
    """)
    Page<Spu> search(@Param("categoryId") Long categoryId,
                     @Param("brandId") Long brandId,
                     @Param("status") String status,
                     @Param("keyword") String keyword,
                     Pageable pageable);

    Optional<Spu> findByIdAndMerchantId(Long id, Long merchantId);
}
