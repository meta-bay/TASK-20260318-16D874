package com.petplatform.auth.dto;

public record CurrentUserResponse(
    Long id,
    String username,
    String role
) {
}
