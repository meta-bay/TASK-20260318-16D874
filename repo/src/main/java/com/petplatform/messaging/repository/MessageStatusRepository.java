package com.petplatform.messaging.repository;

import com.petplatform.messaging.domain.MessageStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageStatusRepository extends JpaRepository<MessageStatus, Long> {
    Optional<MessageStatus> findByMessageIdAndRecipientId(Long messageId, Long recipientId);
}
