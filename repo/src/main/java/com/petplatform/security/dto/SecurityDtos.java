package com.petplatform.security.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;

public class SecurityDtos {

    public record SubmitApprovalRequest(@NotBlank(message = "operationType is required") String operationType,
                                        @NotBlank(message = "operationPayload is required") String operationPayload) {}

    public record ApprovalResponse(Long id, Long initiatorId, Long approverId, String operationType, String operationPayload, String status, Instant createdAt, Instant resolvedAt) {}

    public record AuditLogResponse(Long id, Long actorId, String entityType, String entityId, String action, String metadataJson, Instant createdAt) {}
    public record AuditLogListResponse(List<AuditLogResponse> items) {}
}
