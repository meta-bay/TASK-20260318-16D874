package com.petplatform.auth.service;

import com.petplatform.auth.domain.AccessTokenBlacklistEntry;
import com.petplatform.auth.domain.RefreshToken;
import com.petplatform.auth.domain.UserAccount;
import com.petplatform.auth.dto.AuthTokenResponse;
import com.petplatform.auth.dto.CurrentUserResponse;
import com.petplatform.auth.dto.RefreshTokenResponse;
import com.petplatform.auth.repository.AccessTokenBlacklistRepository;
import com.petplatform.auth.repository.RefreshTokenRepository;
import com.petplatform.auth.repository.UserAccountRepository;
import com.petplatform.auth.security.AuthProperties;
import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.auth.security.JwtTokenService;
import com.petplatform.common.exception.ApiBusinessException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserAccountRepository userAccountRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AccessTokenBlacklistRepository accessTokenBlacklistRepository;
    private final JwtTokenService jwtTokenService;
    private final PasswordEncoder passwordEncoder;
    private final LockoutPolicyService lockoutPolicyService;
    private final AuthProperties authProperties;
    private final Clock clock;

    public AuthService(UserAccountRepository userAccountRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       AccessTokenBlacklistRepository accessTokenBlacklistRepository,
                       JwtTokenService jwtTokenService,
                       PasswordEncoder passwordEncoder,
                       LockoutPolicyService lockoutPolicyService,
                       AuthProperties authProperties,
                       Clock clock) {
        this.userAccountRepository = userAccountRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.accessTokenBlacklistRepository = accessTokenBlacklistRepository;
        this.jwtTokenService = jwtTokenService;
        this.passwordEncoder = passwordEncoder;
        this.lockoutPolicyService = lockoutPolicyService;
        this.authProperties = authProperties;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = ApiBusinessException.class)
    public AuthTokenResponse login(String username, String password) {
        log.info("Attempting login for user: {}", username);
        UserAccount user = userAccountRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> {
                log.warn("Login failed: User not found: {}", username);
                return new ApiBusinessException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
            });

        if (lockoutPolicyService.isLocked(user)) {
            log.warn("Login failed: Account locked for user: {}", username);
            throw new ApiBusinessException(
                HttpStatus.LOCKED,
                "Account locked",
                Map.of("lockout_expires_at", user.getLockoutUntil().toString())
            );
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            log.warn("Login failed: Invalid password for user: {}", username);
            boolean lockedNow = lockoutPolicyService.registerFailedAttempt(user);
            userAccountRepository.save(user);
            if (lockedNow) {
                log.warn("Account newly locked for user: {}", username);
                throw new ApiBusinessException(
                    HttpStatus.LOCKED,
                    "Account locked",
                    Map.of("lockout_expires_at", user.getLockoutUntil().toString())
                );
            }
            throw new ApiBusinessException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }

        lockoutPolicyService.resetOnSuccess(user);
        userAccountRepository.save(user);

        JwtTokenService.TokenPayload accessToken = jwtTokenService.generateAccessToken(user.getId(), user.getUsername(), user.getRoleCode());
        String refreshToken = UUID.randomUUID().toString();
        saveRefreshToken(user.getId(), refreshToken);

        log.info("User logged in successfully: {}", username);
        return new AuthTokenResponse(
            accessToken.token(),
            refreshToken,
            authProperties.getAccessTokenExpirationSeconds(),
            "Bearer"
        );
    }

    @Transactional
    public RefreshTokenResponse refresh(String refreshTokenValue) {
        log.info("Refreshing access token");
        String tokenHash = sha256(refreshTokenValue);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(tokenHash)
            .orElseThrow(() -> {
                log.warn("Token refresh failed: Refresh token not found");
                return new ApiBusinessException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
            });

        if (Boolean.TRUE.equals(refreshToken.getRevoked()) || refreshToken.getExpiresAt().isBefore(clock.instant())) {
            log.warn("Token refresh failed: Token revoked or expired");
            throw new ApiBusinessException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
        }

        UserAccount user = userAccountRepository.findById(refreshToken.getUserId())
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.UNAUTHORIZED, "Invalid refresh token user"));

        JwtTokenService.TokenPayload accessToken = jwtTokenService.generateAccessToken(user.getId(), user.getUsername(), user.getRoleCode());
        log.info("Access token refreshed for user: {}", user.getUsername());
        return new RefreshTokenResponse(accessToken.token(), authProperties.getAccessTokenExpirationSeconds(), "Bearer");
    }

    @Transactional
    public void logout(String accessJti, Instant accessExpiresAt, String refreshTokenValue) {
        log.info("Logging out");
        if (accessJti != null && accessExpiresAt != null) {
            AccessTokenBlacklistEntry entry = new AccessTokenBlacklistEntry();
            entry.setJti(accessJti);
            entry.setExpiresAt(accessExpiresAt);
            accessTokenBlacklistRepository.save(entry);
            log.info("Access token blacklisted: {}", accessJti);
        }

        if (refreshTokenValue != null && !refreshTokenValue.isBlank()) {
            refreshTokenRepository.findByTokenHash(sha256(refreshTokenValue)).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
                log.info("Refresh token revoked");
            });
        }
    }

    public CurrentUserResponse me(AuthUserPrincipal principal) {
        return new CurrentUserResponse(principal.getUserId(), principal.getUsername(), principal.getRoleCode());
    }

    private void saveRefreshToken(Long userId, String refreshTokenValue) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(userId);
        refreshToken.setTokenHash(sha256(refreshTokenValue));
        refreshToken.setExpiresAt(clock.instant().plusSeconds(authProperties.getRefreshTokenExpirationSeconds()));
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }
}
