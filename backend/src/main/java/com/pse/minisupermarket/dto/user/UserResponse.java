package com.pse.minisupermarket.dto.user;

import java.time.OffsetDateTime;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        String role,
        boolean isActive,
        OffsetDateTime createdAt
) {
}
