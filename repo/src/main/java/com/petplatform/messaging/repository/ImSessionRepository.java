package com.petplatform.messaging.repository;

import com.petplatform.messaging.domain.ImSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImSessionRepository extends JpaRepository<ImSession, Long> {
}
