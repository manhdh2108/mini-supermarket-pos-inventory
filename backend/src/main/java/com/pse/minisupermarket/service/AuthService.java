package com.pse.minisupermarket.service;

import com.pse.minisupermarket.dto.auth.LoginRequest;
import com.pse.minisupermarket.dto.auth.LoginResponse;
import com.pse.minisupermarket.dto.auth.UserInfoResponse;
import com.pse.minisupermarket.entity.User;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.repository.UserRepository;
import com.pse.minisupermarket.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.AUTH_INVALID_CREDENTIALS);
        }

        if (!user.isActive()) {
            throw new BusinessException(ErrorCode.AUTH_USER_INACTIVE);
        }

        String token = jwtService.generateToken(user);
        auditLogService.record(user, "LOGIN", "USER", user.getId(), "Đăng nhập thành công: " + user.getUsername());
        return new LoginResponse(token, "Bearer", jwtService.getTtlSeconds(), toUserInfo(user));
    }

    @Transactional(readOnly = true)
    public UserInfoResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AUTH_UNAUTHORIZED));
        return toUserInfo(user);
    }

    private UserInfoResponse toUserInfo(User user) {
        return new UserInfoResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().name()
        );
    }
}
