package com.pse.minisupermarket.dto.user;

public record CreateUserRequest(
        String username,
        String password,
        String fullName,
        String role
) {
}
