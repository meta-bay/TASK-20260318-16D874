package com.petplatform.user;

import com.petplatform.auth.domain.UserAccount;
import com.petplatform.auth.repository.UserAccountRepository;
import com.petplatform.auth.service.PasswordPolicyValidator;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.security.service.EncryptionService;
import com.petplatform.user.dto.CreateUserRequest;
import com.petplatform.user.dto.UpdateUserRequest;
import com.petplatform.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PasswordPolicyValidator passwordPolicyValidator;

    @Mock
    private EncryptionService encryptionService;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userAccountRepository, passwordEncoder, passwordPolicyValidator, encryptionService);
    }

    @Test
    void shouldRejectDuplicateUsernameOnCreate() {
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("admin");
        request.setPassword("Admin1234");
        request.setRole("ADMIN");

        when(userAccountRepository.existsByUsernameIgnoreCase("admin")).thenReturn(true);

        assertThrows(ApiBusinessException.class, () -> userService.createUser(request));
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }

    @Test
    void shouldRejectInvalidPasswordOnCreate() {
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("newuser");
        request.setPassword("bad");
        request.setRole("ADMIN");

        when(userAccountRepository.existsByUsernameIgnoreCase("newuser")).thenReturn(false);
        when(passwordPolicyValidator.isValid("bad")).thenReturn(false);

        assertThrows(ApiBusinessException.class, () -> userService.createUser(request));
        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }

    @Test
    void shouldRejectDuplicateUsernameOnUpdate() {
        UserAccount existing = new UserAccount();
        existing.setUsername("alice");

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("bob");

        when(userAccountRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userAccountRepository.existsByUsernameIgnoreCase("bob")).thenReturn(true);

        assertThrows(ApiBusinessException.class, () -> userService.updateUser(1L, request));
    }
}
