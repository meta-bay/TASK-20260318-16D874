package com.petplatform.auth;

import com.petplatform.auth.domain.UserAccount;
import com.petplatform.auth.service.LockoutPolicyService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LockoutPolicyServiceTest {

    private final Instant fixedNow = Instant.parse("2026-04-21T00:00:00Z");
    private final Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
    private final LockoutPolicyService lockoutPolicyService = new LockoutPolicyService(fixedClock);

    @Test
    void shouldLockOnFifthConsecutiveFailure() {
        UserAccount user = new UserAccount();
        user.setFailedAttempts(0);

        for (int i = 0; i < 4; i++) {
            assertFalse(lockoutPolicyService.registerFailedAttempt(user));
        }

        assertEquals(4, user.getFailedAttempts());
        assertNull(user.getLockoutUntil());

        assertTrue(lockoutPolicyService.registerFailedAttempt(user));
        assertEquals(5, user.getFailedAttempts());
        assertEquals(fixedNow.plusSeconds(15 * 60), user.getLockoutUntil());
        assertTrue(lockoutPolicyService.isLocked(user));
    }

    @Test
    void shouldResetFailureCounterAfterSuccessfulLogin() {
        UserAccount user = new UserAccount();
        user.setFailedAttempts(4);
        user.setLockoutUntil(fixedNow.plusSeconds(300));

        lockoutPolicyService.resetOnSuccess(user);

        assertEquals(0, user.getFailedAttempts());
        assertNull(user.getLockoutUntil());
        assertFalse(lockoutPolicyService.isLocked(user));
    }
}
