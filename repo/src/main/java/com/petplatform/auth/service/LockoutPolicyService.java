package com.petplatform.auth.service;

import com.petplatform.auth.domain.UserAccount;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Service;

@Service
public class LockoutPolicyService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

    private final Clock clock;

    public LockoutPolicyService(Clock clock) {
        this.clock = clock;
    }

    public boolean isLocked(UserAccount userAccount) {
        return userAccount.getLockoutUntil() != null && userAccount.getLockoutUntil().isAfter(clock.instant());
    }

    public boolean registerFailedAttempt(UserAccount userAccount) {
        int current = userAccount.getFailedAttempts() == null ? 0 : userAccount.getFailedAttempts();
        int next = current + 1;
        userAccount.setFailedAttempts(next);

        if (next >= MAX_FAILED_ATTEMPTS) {
            userAccount.setLockoutUntil(clock.instant().plus(LOCKOUT_DURATION));
            return true;
        }
        return false;
    }

    public void resetOnSuccess(UserAccount userAccount) {
        userAccount.setFailedAttempts(0);
        userAccount.setLockoutUntil(null);
    }

    public int getMaxFailedAttempts() {
        return MAX_FAILED_ATTEMPTS;
    }
}
