package com.petplatform.messaging.controller;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.api.ApiResponse;
import com.petplatform.messaging.dto.MessagingDtos.CreateSessionRequest;
import com.petplatform.messaging.dto.MessagingDtos.MessageListResponse;
import com.petplatform.messaging.dto.MessagingDtos.MessageResponse;
import com.petplatform.messaging.dto.MessagingDtos.SendMessageRequest;
import com.petplatform.messaging.dto.MessagingDtos.SessionListResponse;
import com.petplatform.messaging.dto.MessagingDtos.SessionResponse;
import com.petplatform.messaging.service.MessagingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/im")
public class MessagingController {

    private final MessagingService messagingService;

    public MessagingController(MessagingService messagingService) {
        this.messagingService = messagingService;
    }

    @MessageMapping("/chat.send")
    public void sendViaWs(@AuthenticationPrincipal AuthUserPrincipal principal,
                          @Payload SendMessageRequest request) {
        if (request.sessionId() == null) {
            return;
        }
        messagingService.send(principal, request.sessionId(), request);
    }

    @MessageMapping("/chat.recall")
    public void recallViaWs(@AuthenticationPrincipal AuthUserPrincipal principal,
                            @Payload Long messageId) {
        messagingService.recall(principal, messageId);
    }

    @PostMapping("/sessions")
    public ResponseEntity<ApiResponse<SessionResponse>> createSession(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                                      @Valid @RequestBody CreateSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Session created", messagingService.createSession(principal, request)));
    }

    @GetMapping("/sessions")
    public ApiResponse<SessionListResponse> listSessions(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return ApiResponse.success(messagingService.listSessions(principal));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ApiResponse<MessageListResponse> listMessages(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                         @PathVariable Long sessionId) {
        return ApiResponse.success(messagingService.listMessages(principal, sessionId));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<ApiResponse<MessageResponse>> send(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                             @PathVariable Long sessionId,
                                                             @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(new ApiResponse<>(HttpStatus.CREATED.value(), "Message sent", messagingService.send(principal, sessionId, request)));
    }

    @PutMapping("/messages/{messageId}/read")
    public ApiResponse<Void> markRead(@AuthenticationPrincipal AuthUserPrincipal principal,
                                      @PathVariable Long messageId) {
        messagingService.markRead(principal, messageId);
        return ApiResponse.success();
    }

    @DeleteMapping("/messages/{messageId}")
    public ApiResponse<Void> recall(@AuthenticationPrincipal AuthUserPrincipal principal,
                                    @PathVariable Long messageId) {
        messagingService.recall(principal, messageId);
        return ApiResponse.success();
    }
}
