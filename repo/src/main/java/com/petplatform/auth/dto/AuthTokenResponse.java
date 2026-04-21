package com.petplatform.auth.dto;

public record AuthTokenResponse(
    String accessToken,
    String refreshToken,
    long expiresIn,
    String tokenType
) {
}
