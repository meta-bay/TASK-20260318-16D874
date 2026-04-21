package com.petplatform.notification.controller;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.api.ApiResponse;
import com.petplatform.notification.dto.NotificationDtos.NotificationListResponse;
import com.petplatform.notification.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<NotificationListResponse> list(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                      @RequestParam(required = false) Boolean unread,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(notificationService.list(principal, unread, page, size));
    }

    @PutMapping("/{id}/read")
    public ApiResponse<Void> read(@AuthenticationPrincipal AuthUserPrincipal principal, @PathVariable Long id) {
        notificationService.markRead(principal, id);
        return ApiResponse.success();
    }

    @PutMapping("/read-all")
    public ApiResponse<Void> readAll(@AuthenticationPrincipal AuthUserPrincipal principal) {
        notificationService.markAllRead(principal);
        return ApiResponse.success();
    }
}
