package com.petplatform.notification.dto;

import java.time.Instant;
import java.util.List;

public class NotificationDtos {
    public record NotificationResponse(Long id, String eventType, String title, String body, Long referenceId, String referenceType, Instant deliveredAt, Instant readAt) {}
    public record NotificationListResponse(List<NotificationResponse> items, long total, int page, int size) {}
}
