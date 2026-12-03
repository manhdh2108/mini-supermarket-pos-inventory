package com.pse.minisupermarket.controller;

import com.pse.minisupermarket.dto.user.CreateUserRequest;
import com.pse.minisupermarket.dto.user.UpdateUserStatusRequest;
import com.pse.minisupermarket.dto.user.UserResponse;
import com.pse.minisupermarket.security.CurrentUser;
import com.pse.minisupermarket.service.UserService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller quản lý tài khoản nhân viên (chỉ dành cho Quản lý).
 */
@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('MANAGER')")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<UserResponse> listUsers() {
        return userService.listUsers();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(
            @RequestBody CreateUserRequest request,
            @AuthenticationPrincipal CurrentUser currentUser
    ) {
        return userService.createUser(request, currentUser != null ? currentUser.id() : null);
    }

    @PatchMapping("/{id}/status")
    public UserResponse updateUserStatus(
            @PathVariable Long id,
            @RequestBody UpdateUserStatusRequest request,
            @AuthenticationPrincipal CurrentUser currentUser
    ) {
        return userService.updateUserStatus(id, request, currentUser != null ? currentUser.id() : null);
    }
}
