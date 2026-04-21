package com.petplatform.auth.dto;

public record RefreshTokenResponse(
    String accessToken,
    long expiresIn,
    String tokenType
) {
}
