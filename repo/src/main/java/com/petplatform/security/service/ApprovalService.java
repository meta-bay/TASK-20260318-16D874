package com.petplatform.security.service;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.security.domain.ApprovalRequest;
import com.petplatform.security.dto.SecurityDtos.ApprovalResponse;
import com.petplatform.security.dto.SecurityDtos.SubmitApprovalRequest;
import com.petplatform.security.repository.ApprovalRequestRepository;
import com.petplatform.user.domain.UserRole;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApprovalService {

    private static final Logger log = LoggerFactory.getLogger(ApprovalService.class);

    private final ApprovalRequestRepository approvalRequestRepository;

    public ApprovalService(ApprovalRequestRepository approvalRequestRepository) {
        this.approvalRequestRepository = approvalRequestRepository;
    }

    @Transactional
    public ApprovalResponse submit(AuthUserPrincipal principal, SubmitApprovalRequest request) {
        log.info("Submitting approval request for operation: {} by user: {}", request.operationType(), principal.getUsername());
        ApprovalRequest approval = new ApprovalRequest();
        approval.setInitiatorId(principal.getUserId());
        approval.setOperationType(request.operationType().trim());
        approval.setOperationPayload(request.operationPayload());
        ApprovalRequest saved = approvalRequestRepository.save(approval);
        log.info("Approval request submitted with ID: {}", saved.getId());
        return map(saved);
    }

    @Transactional(readOnly = true)
    public List<ApprovalResponse> listPending(AuthUserPrincipal principal) {
        log.info("Listing pending approval requests for user: {}", principal.getUsername());
        if (UserRole.parse(principal.getRoleCode()) != UserRole.ADMIN) {
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return approvalRequestRepository.findByStatus("PENDING").stream().map(this::map).toList();
    }

    @Transactional
    public ApprovalResponse approve(AuthUserPrincipal principal, Long id) {
        log.info("Approving request ID: {} by user: {}", id, principal.getUsername());
        ApprovalRequest approval = approvalRequestRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Approval request not found"));
        if (approval.getInitiatorId().equals(principal.getUserId())) {
            log.warn("Initiator and approver must be different for request ID: {}", id);
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Initiator and approver must be different users");
        }
        if (!"PENDING".equals(approval.getStatus())) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Request already resolved");
        }
        approval.setApproverId(principal.getUserId());
        approval.setStatus("APPROVED");
        approval.setResolvedAt(Instant.now());
        ApprovalRequest saved = approvalRequestRepository.save(approval);
        log.info("Approval request ID: {} approved", saved.getId());
        return map(saved);
    }

    @Transactional
    public ApprovalResponse reject(AuthUserPrincipal principal, Long id) {
        log.info("Rejecting request ID: {} by user: {}", id, principal.getUsername());
        ApprovalRequest approval = approvalRequestRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Approval request not found"));
        if (approval.getInitiatorId().equals(principal.getUserId())) {
            log.warn("Initiator and approver must be different for request ID: {}", id);
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Initiator and approver must be different users");
        }
        if (!"PENDING".equals(approval.getStatus())) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Request already resolved");
        }
        approval.setApproverId(principal.getUserId());
        approval.setStatus("REJECTED");
        approval.setResolvedAt(Instant.now());
        ApprovalRequest saved = approvalRequestRepository.save(approval);
        log.info("Approval request ID: {} rejected", saved.getId());
        return map(saved);
    }

    @Transactional
    public void cancel(Long id) {
        log.info("Cancelling approval request ID: {}", id);
        ApprovalRequest approval = approvalRequestRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Approval request not found"));
        if (!"PENDING".equals(approval.getStatus())) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Request already resolved");
        }
        approval.setStatus("CANCELLED");
        approval.setResolvedAt(Instant.now());
        approvalRequestRepository.save(approval);
        log.info("Approval request ID: {} cancelled", id);
    }

    private ApprovalResponse map(ApprovalRequest a) {
        return new ApprovalResponse(a.getId(), a.getInitiatorId(), a.getApproverId(), a.getOperationType(), a.getOperationPayload(), a.getStatus(), a.getCreatedAt(), a.getResolvedAt());
    }
}
