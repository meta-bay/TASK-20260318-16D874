package com.petplatform.achievement.repository;

import com.petplatform.achievement.domain.AttachmentVersion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttachmentVersionRepository extends JpaRepository<AttachmentVersion, Long> {
    List<AttachmentVersion> findByAchievementIdOrderByVersionAsc(Long achievementId);
}
