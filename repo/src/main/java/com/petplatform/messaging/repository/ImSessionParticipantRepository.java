package com.petplatform.messaging.repository;

import com.petplatform.messaging.domain.ImSessionParticipant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImSessionParticipantRepository extends JpaRepository<ImSessionParticipant, ImSessionParticipant.Key> {
    List<ImSessionParticipant> findByUserId(Long userId);
    List<ImSessionParticipant> findBySessionId(Long sessionId);
    boolean existsBySessionIdAndUserId(Long sessionId, Long userId);
}
