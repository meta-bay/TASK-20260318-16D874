package com.petplatform.auth.controller;

import com.petplatform.auth.dto.AuthTokenResponse;
import com.petplatform.auth.dto.CurrentUserResponse;
import com.petplatform.auth.dto.LoginRequest;
import com.petplatform.auth.dto.LogoutRequest;
import com.petplatform.auth.dto.RefreshRequest;
import com.petplatform.auth.dto.RefreshTokenResponse;
import com.petplatform.auth.security.AuthUserPrincipal;
import com.petplatform.auth.security.JwtTokenService;
import com.petplatform.auth.service.AuthService;
import com.petplatform.common.api.ApiResponse;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtTokenService jwtTokenService;

    public AuthController(AuthService authService, JwtTokenService jwtTokenService) {
        this.authService = authService;
        this.jwtTokenService = jwtTokenService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request.getUsername(), request.getPassword()));
    }

    @PostMapping("/refresh")
    public ApiResponse<RefreshTokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.success(authService.refresh(request.getRefreshToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestHeader("Authorization") String authorization,
                                    @RequestBody(required = false) LogoutRequest request) {
        String token = jwtTokenService.extractBearerToken(authorization).orElse(null);
        String jti = null;
        Instant expiresAt = null;
        if (token != null) {
            Claims claims = jwtTokenService.parseClaims(token);
            jti = claims.getId();
            expiresAt = claims.getExpiration().toInstant();
        }
        authService.logout(jti, expiresAt, request == null ? null : request.getRefreshToken());
        return ApiResponse.success();
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return ApiResponse.success(authService.me(principal));
    }
}
