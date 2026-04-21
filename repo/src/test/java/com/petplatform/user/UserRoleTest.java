package com.petplatform.user;

import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.user.domain.UserRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserRoleTest {

    @Test
    void shouldParseValidRoleIgnoringCase() {
        assertEquals(UserRole.ADMIN, UserRole.parse("admin"));
        assertEquals(UserRole.MERCHANT, UserRole.parse("MERCHANT"));
    }

    @Test
    void shouldThrowOnInvalidRole() {
        assertThrows(ApiBusinessException.class, () -> UserRole.parse("INVALID"));
    }
}
