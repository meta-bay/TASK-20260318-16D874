package com.petplatform.user.dto;

import java.util.List;

public record UserListResponse(
    List<UserProfileResponse> items,
    long total,
    int page,
    int size
) {
}
