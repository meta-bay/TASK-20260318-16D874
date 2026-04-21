package com.petplatform.cooking.repository;

import com.petplatform.cooking.domain.ProcessExecution;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessExecutionRepository extends JpaRepository<ProcessExecution, Long> {
    Optional<ProcessExecution> findByIdAndUserId(Long id, Long userId);
}
