package com.petplatform.messaging.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public class MessagingDtos {

    public record CreateSessionRequest(@NotBlank(message = "type is required") String type,
                                       @NotEmpty(message = "participantIds is required") List<Long> participantIds) {}

    public record SessionResponse(Long id, String type, Long creatorId, Instant createdAt) {}

    public record SendMessageRequest(@NotBlank(message = "type is required") String type, String content, Long sessionId) {}

    public record MessageResponse(Long id, Long sessionId, Long senderId, String type, String content, Boolean recalled, Instant sentAt) {}

    public record SessionListResponse(List<SessionResponse> items) {}

    public record MessageListResponse(List<MessageResponse> items) {}
}
