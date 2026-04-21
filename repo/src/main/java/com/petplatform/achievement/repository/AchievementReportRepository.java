package com.petplatform.achievement.repository;

import com.petplatform.achievement.domain.AchievementReport;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AchievementReportRepository extends JpaRepository<AchievementReport, Long> {
    List<AchievementReport> findBySubmitterId(Long submitterId);
}
