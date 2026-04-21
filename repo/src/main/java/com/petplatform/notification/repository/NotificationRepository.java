package com.petplatform.notification.repository;

import com.petplatform.notification.domain.Notification;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByRecipientIdAndReadAtIsNull(Long recipientId, Pageable pageable);
    Page<Notification> findByRecipientId(Long recipientId, Pageable pageable);
    List<Notification> findByRecipientIdAndReadAtIsNull(Long recipientId);
}
