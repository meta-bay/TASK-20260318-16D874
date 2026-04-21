package com.petplatform.auth.repository;

import com.petplatform.auth.domain.UserAccount;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    @Query("""
        select u from UserAccount u
        where (:roleCode is null or u.roleCode = :roleCode)
          and (:usernameKeyword is null or lower(u.username) like lower(concat('%', :usernameKeyword, '%')))
        """)
    Page<UserAccount> search(@Param("roleCode") String roleCode,
                             @Param("usernameKeyword") String usernameKeyword,
                             Pageable pageable);
}
