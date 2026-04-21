package com.petplatform.reporting.repository;

import com.petplatform.reporting.domain.ReportMetric;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportMetricRepository extends JpaRepository<ReportMetric, Long> {
    List<ReportMetric> findByIndicatorId(Long indicatorId);
}
