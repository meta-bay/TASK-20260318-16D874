package com.petplatform.auth.repository;

import com.petplatform.auth.domain.AccessTokenBlacklistEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccessTokenBlacklistRepository extends JpaRepository<AccessTokenBlacklistEntry, Long> {

    boolean existsByJti(String jti);
}
