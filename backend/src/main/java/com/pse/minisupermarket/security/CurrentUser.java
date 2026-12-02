package com.pse.minisupermarket.security;

import com.pse.minisupermarket.entity.UserRole;

public record CurrentUser(
        Long id,
        String username,
        UserRole role
) {
}
