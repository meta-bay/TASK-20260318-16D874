package com.petplatform.security.controller;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.api.ApiResponse;
import com.petplatform.scheduler.service.JobService;
import com.petplatform.security.dto.SecurityDtos.ApprovalResponse;
import com.petplatform.security.dto.SecurityDtos.AuditLogListResponse;
import com.petplatform.security.dto.SecurityDtos.SubmitApprovalRequest;
import com.petplatform.security.service.ApprovalService;
import com.petplatform.security.service.AuditLogService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminSecurityController {

    private final ApprovalService approvalService;
    private final AuditLogService auditLogService;
    private final JobService jobService;

    public AdminSecurityController(ApprovalService approvalService,
                                   AuditLogService auditLogService,
                                   JobService jobService) {
        this.approvalService = approvalService;
        this.auditLogService = auditLogService;
        this.jobService = jobService;
    }

    @PostMapping("/approvals")
    @PreAuthorize("hasAnyRole('ADMIN', 'MERCHANT')")
    public ApiResponse<ApprovalResponse> submit(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                @Valid @RequestBody SubmitApprovalRequest request) {
        return ApiResponse.success(approvalService.submit(principal, request));
    }

    @GetMapping("/approvals")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<ApprovalResponse>> list(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return ApiResponse.success(approvalService.listPending(principal));
    }

    @PostMapping("/approvals/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ApprovalResponse> approve(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                 @PathVariable Long id) {
        return ApiResponse.success(approvalService.approve(principal, id));
    }

    @PostMapping("/approvals/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ApprovalResponse> reject(@AuthenticationPrincipal AuthUserPrincipal principal,
                                                @PathVariable Long id) {
        return ApiResponse.success(approvalService.reject(principal, id));
    }

    @DeleteMapping("/approvals/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> cancel(@PathVariable Long id) {
        approvalService.cancel(id);
        return ApiResponse.success();
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AuditLogListResponse> auditLogs() {
        return ApiResponse.success(auditLogService.list());
    }

    @PostMapping("/jobs/{jobName}/trigger")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> trigger(@PathVariable String jobName) {
        jobService.trigger(jobName);
        return ApiResponse.success();
    }
}
