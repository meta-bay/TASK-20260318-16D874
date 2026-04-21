package com.petplatform.messaging.repository;

import com.petplatform.messaging.domain.Message;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findBySessionIdOrderByIdDesc(Long sessionId);
    Optional<Message> findTopBySessionIdAndSenderIdAndTypeAndContentAndSentAtAfterOrderByIdDesc(Long sessionId, Long senderId, String type, String content, Instant sentAt);
    void deleteBySentAtBefore(Instant threshold);
}
