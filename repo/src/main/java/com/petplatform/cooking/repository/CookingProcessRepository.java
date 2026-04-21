package com.petplatform.cooking.repository;

import com.petplatform.cooking.domain.CookingProcess;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CookingProcessRepository extends JpaRepository<CookingProcess, Long> {
}
