package com.petplatform.reporting.repository;

import com.petplatform.reporting.domain.SavedReport;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedReportRepository extends JpaRepository<SavedReport, Long> {
    List<SavedReport> findByCreatorId(Long creatorId);
}
