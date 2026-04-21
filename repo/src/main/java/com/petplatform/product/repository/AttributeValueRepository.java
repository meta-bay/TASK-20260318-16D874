package com.petplatform.product.repository;

import com.petplatform.product.domain.AttributeValue;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttributeValueRepository extends JpaRepository<AttributeValue, Long> {
    List<AttributeValue> findByAttributeIdOrderByIdAsc(Long attributeId);
    boolean existsByAttributeIdAndValueIgnoreCase(Long attributeId, String value);
    Optional<AttributeValue> findByIdAndAttributeId(Long id, Long attributeId);
}
