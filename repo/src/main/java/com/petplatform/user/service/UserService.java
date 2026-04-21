package com.petplatform.user.service;

import com.petplatform.auth.domain.UserAccount;
import com.petplatform.auth.repository.UserAccountRepository;
import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.auth.service.PasswordPolicyValidator;
import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.security.service.EncryptionService;
import com.petplatform.user.domain.UserRole;
import com.petplatform.user.dto.CreateUserRequest;
import com.petplatform.user.dto.RoleListResponse;
import com.petplatform.user.dto.UpdateUserRequest;
import com.petplatform.user.dto.UserListResponse;
import com.petplatform.user.dto.UserProfileResponse;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicyValidator passwordPolicyValidator;
    private final EncryptionService encryptionService;

    public UserService(UserAccountRepository userAccountRepository,
                       PasswordEncoder passwordEncoder,
                       PasswordPolicyValidator passwordPolicyValidator,
                       EncryptionService encryptionService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordPolicyValidator = passwordPolicyValidator;
        this.encryptionService = encryptionService;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getSelfProfile(AuthUserPrincipal principal) {
        log.info("Fetching self profile for user ID: {}", principal.getUserId());
        UserAccount user = userAccountRepository.findById(principal.getUserId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "User not found"));
        return toProfile(user);
    }

    @Transactional(readOnly = true)
    public UserListResponse searchUsers(String role, String usernameKeyword, int page, int size) {
        log.info("Searching users with role: {}, keyword: {}", role, usernameKeyword);
        String roleCode = role == null || role.isBlank() ? null : UserRole.parse(role).name();
        String keyword = usernameKeyword == null || usernameKeyword.isBlank() ? null : usernameKeyword.trim();
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        Page<UserAccount> userPage = userAccountRepository.search(roleCode, keyword, pageable);
        List<UserProfileResponse> items = userPage.getContent().stream().map(this::toProfile).toList();
        return new UserListResponse(items, userPage.getTotalElements(), userPage.getNumber(), userPage.getSize());
    }

    @Transactional
    public UserProfileResponse createUser(CreateUserRequest request) {
        log.info("Creating new user: {}", request.getUsername());
        String normalizedUsername = request.getUsername().trim();
        if (userAccountRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Username already exists");
        }
        if (!passwordPolicyValidator.isValid(request.getPassword())) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters and contain both letters and numbers");
        }
        UserRole role = UserRole.parse(request.getRole());

        UserAccount user = new UserAccount();
        user.setUsername(normalizedUsername);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRoleCode(role.name());
        user.setFailedAttempts(0);
        user.setLockoutUntil(null);

        if (request.getPhone() != null && !request.getPhone().isBlank()) {
            user.setPhoneEncrypted(encryptionService.encrypt(request.getPhone()));
        }
        if (request.getIdNumber() != null && !request.getIdNumber().isBlank()) {
            user.setIdNumberEncrypted(encryptionService.encrypt(request.getIdNumber()));
        }

        UserAccount saved = userAccountRepository.save(user);
        log.info("User created with ID: {}", saved.getId());
        return toProfile(saved);
    }

    @Transactional
    public UserProfileResponse updateUser(Long userId, UpdateUserRequest request) {
        log.info("Updating user with ID: {}", userId);
        UserAccount user = userAccountRepository.findById(userId)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "User not found"));

        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            String normalizedUsername = request.getUsername().trim();
            if (!normalizedUsername.equalsIgnoreCase(user.getUsername())
                && userAccountRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
                throw new ApiBusinessException(HttpStatus.CONFLICT, "Username already exists");
            }
            user.setUsername(normalizedUsername);
        }

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            if (!passwordPolicyValidator.isValid(request.getPassword())) {
                throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters and contain both letters and numbers");
            }
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }

        if (request.getRole() != null && !request.getRole().isBlank()) {
            user.setRoleCode(UserRole.parse(request.getRole()).name());
        }

        if (request.getPhone() != null) {
            user.setPhoneEncrypted(request.getPhone().isBlank() ? null : encryptionService.encrypt(request.getPhone()));
        }
        if (request.getIdNumber() != null) {
            user.setIdNumberEncrypted(request.getIdNumber().isBlank() ? null : encryptionService.encrypt(request.getIdNumber()));
        }

        UserAccount saved = userAccountRepository.save(user);
        log.info("User updated with ID: {}", saved.getId());
        return toProfile(saved);
    }

    @Transactional
    public void deleteUser(Long userId) {
        log.info("Deleting user with ID: {}", userId);
        UserAccount user = userAccountRepository.findById(userId)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "User not found"));
        userAccountRepository.delete(user);
        log.info("User deleted with ID: {}", userId);
    }

    @Transactional(readOnly = true)
    public RoleListResponse listRoles() {
        return new RoleListResponse(Arrays.stream(UserRole.values()).map(Enum::name).toList());
    }

    private UserProfileResponse toProfile(UserAccount user) {
        String phone = user.getPhoneEncrypted() != null ? encryptionService.decrypt(user.getPhoneEncrypted()) : null;
        String idNumber = user.getIdNumberEncrypted() != null ? encryptionService.decrypt(user.getIdNumberEncrypted()) : null;
        return new UserProfileResponse(user.getId(), user.getUsername(), user.getRoleCode(), phone, idNumber, user.getCreatedAt());
    }
}
