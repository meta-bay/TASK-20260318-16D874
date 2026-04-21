package com.petplatform.achievement.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;

public class AchievementDtos {

    public record CreateAchievementRequest(
        @NotBlank(message = "title is required") String title,
        @NotBlank(message = "period is required") String period,
        @NotBlank(message = "responsiblePerson is required") String responsiblePerson,
        @NotBlank(message = "conclusion is required") String conclusion
    ) {}

    public record ReviewRequest(@NotBlank(message = "status is required") String status, String comment) {}

    public record AchievementResponse(Long id, String title, String period, String responsiblePerson, String conclusion, String status, Long submitterId, Long reviewerId, Instant reviewedAt, Instant createdAt) {}

    public record AttachmentResponse(Long id, Integer version, String filename, Long fileSize, String mimeType, Instant uploadedAt) {}

    public record AchievementDetailResponse(AchievementResponse report, List<AttachmentResponse> attachments) {}
}
