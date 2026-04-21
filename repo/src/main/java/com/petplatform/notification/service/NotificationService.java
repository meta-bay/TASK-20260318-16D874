package com.petplatform.notification.service;

import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.notification.domain.Notification;
import com.petplatform.notification.dto.NotificationDtos.NotificationListResponse;
import com.petplatform.notification.dto.NotificationDtos.NotificationResponse;
import com.petplatform.notification.repository.NotificationRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public Notification create(Long recipientId, String eventType, String title, String body, Long referenceId, String referenceType) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId);
        notification.setEventType(eventType);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setReferenceId(referenceId);
        notification.setReferenceType(referenceType);
        return notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public NotificationListResponse list(AuthUserPrincipal principal, Boolean unread, int page, int size) {
        Page<Notification> p = Boolean.TRUE.equals(unread)
            ? notificationRepository.findByRecipientIdAndReadAtIsNull(principal.getUserId(), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")))
            : notificationRepository.findByRecipientId(principal.getUserId(), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        List<NotificationResponse> items = p.getContent().stream().map(this::toResponse).toList();
        return new NotificationListResponse(items, p.getTotalElements(), p.getNumber(), p.getSize());
    }

    @Transactional
    public void markRead(AuthUserPrincipal principal, Long id) {
        Notification n = notificationRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!n.getRecipientId().equals(principal.getUserId())) {
            throw new ApiBusinessException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (n.getReadAt() == null) {
            n.setReadAt(Instant.now());
            notificationRepository.save(n);
        }
    }

    @Transactional
    public void markAllRead(AuthUserPrincipal principal) {
        List<Notification> items = notificationRepository.findByRecipientIdAndReadAtIsNull(principal.getUserId());
        Instant now = Instant.now();
        items.forEach(item -> item.setReadAt(now));
        notificationRepository.saveAll(items);
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getEventType(), n.getTitle(), n.getBody(), n.getReferenceId(), n.getReferenceType(), n.getDeliveredAt(), n.getReadAt());
    }
}
