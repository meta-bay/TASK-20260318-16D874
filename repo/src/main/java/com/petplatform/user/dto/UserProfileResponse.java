package com.petplatform.user.dto;

import java.time.Instant;

public record UserProfileResponse(
    Long id,
    String username,
    String role,
    String phone,
    String idNumber,
    Instant createdAt
) {
}
