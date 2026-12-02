package com.pse.minisupermarket.dto.auth;

public record UserInfoResponse(
        Long id,
        String username,
        String fullName,
        String role
) {
}
