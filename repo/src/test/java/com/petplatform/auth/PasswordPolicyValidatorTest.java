package com.petplatform.auth;

import com.petplatform.auth.service.PasswordPolicyValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordPolicyValidatorTest {

    private final PasswordPolicyValidator validator = new PasswordPolicyValidator();

    @Test
    void shouldAcceptPasswordWithLettersAndNumbersAndMinLength() {
        assertTrue(validator.isValid("Password123"));
    }

    @Test
    void shouldRejectTooShortPassword() {
        assertFalse(validator.isValid("Abc123"));
    }

    @Test
    void shouldRejectPasswordWithoutDigits() {
        assertFalse(validator.isValid("PasswordOnly"));
    }

    @Test
    void shouldRejectPasswordWithoutLetters() {
        assertFalse(validator.isValid("12345678"));
    }
}
