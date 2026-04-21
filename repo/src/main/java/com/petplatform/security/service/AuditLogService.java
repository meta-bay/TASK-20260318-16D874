package com.petplatform.security.service;

import com.petplatform.security.domain.AuditLogEntry;
import com.petplatform.security.dto.SecurityDtos.AuditLogListResponse;
import com.petplatform.security.dto.SecurityDtos.AuditLogResponse;
import com.petplatform.security.repository.AuditLogRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(Long actorId, String action, String entityType, String entityId, String metadataJson) {
        AuditLogEntry entry = new AuditLogEntry();
        entry.setActorId(actorId);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setMetadataJson(metadataJson);
        auditLogRepository.save(entry);
    }

    @Transactional(readOnly = true)
    public AuditLogListResponse list() {
        List<AuditLogResponse> items = auditLogRepository.findAll().stream()
            .map(a -> new AuditLogResponse(a.getId(), a.getActorId(), a.getEntityType(), a.getEntityId(), a.getAction(), a.getMetadataJson(), a.getCreatedAt()))
            .toList();
        return new AuditLogListResponse(items);
    }
}
