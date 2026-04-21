package com.petplatform.reporting.repository;

import com.petplatform.reporting.domain.IndicatorDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IndicatorDefinitionRepository extends JpaRepository<IndicatorDefinition, Long> {
    boolean existsByNameIgnoreCase(String name);
    java.util.Optional<IndicatorDefinition> findByNameIgnoreCase(String name);
}
