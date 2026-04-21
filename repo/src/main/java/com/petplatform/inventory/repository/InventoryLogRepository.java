package com.petplatform.inventory.repository;

import com.petplatform.inventory.domain.InventoryLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryLogRepository extends JpaRepository<InventoryLog, Long> {
    List<InventoryLog> findBySkuIdOrderByIdDesc(Long skuId);
}
