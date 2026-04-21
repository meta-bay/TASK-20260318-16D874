package com.petplatform.cooking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public class CookingDtos {

    public record CreateProcessRequest(@NotBlank(message = "title is required") String title, String description) {}
    public record ProcessResponse(Long id, String title, String description, Long creatorId, Instant createdAt) {}

    public record StartExecutionRequest(@NotNull(message = "processId is required") Long processId) {}
    public record CheckpointRequest(@NotNull(message = "currentStepOrder is required") Integer currentStepOrder, String checkpointData) {}
    public record ExecutionResponse(Long id, Long processId, Long userId, String status, Integer currentStepOrder, String checkpointData, Instant lastCheckpointAt, Instant startedAt, Instant completedAt) {}

    public record CreateTechniqueCardRequest(@NotBlank(message = "title is required") String title,
                                             @NotBlank(message = "body is required") String body,
                                             List<String> tags) {}
    public record TechniqueCardResponse(Long id, String title, String body, String tags, Long creatorId, Instant createdAt) {}
}
