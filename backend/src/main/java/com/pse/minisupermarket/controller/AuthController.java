package com.pse.minisupermarket.controller;

import com.pse.minisupermarket.dto.auth.LoginRequest;
import com.pse.minisupermarket.dto.auth.LoginResponse;
import com.pse.minisupermarket.dto.auth.UserInfoResponse;
import com.pse.minisupermarket.security.CurrentUser;
import com.pse.minisupermarket.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CASHIER','WAREHOUSE','MANAGER')")
    public UserInfoResponse getMe(@AuthenticationPrincipal CurrentUser currentUser) {
        return authService.getCurrentUser(currentUser.id());
    }
}
