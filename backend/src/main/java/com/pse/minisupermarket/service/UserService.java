package com.pse.minisupermarket.service;

import com.pse.minisupermarket.dto.user.CreateUserRequest;
import com.pse.minisupermarket.dto.user.UpdateUserStatusRequest;
import com.pse.minisupermarket.dto.user.UserResponse;
import com.pse.minisupermarket.entity.User;
import com.pse.minisupermarket.entity.UserRole;
import com.pse.minisupermarket.exception.BusinessException;
import com.pse.minisupermarket.exception.ErrorCode;
import com.pse.minisupermarket.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ quản lý tài khoản nhân viên nội bộ (chỉ Quản lý được phép thao tác).
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{3,50}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAllByOrderByIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public UserResponse createUser(CreateUserRequest request, Long actorId) {
        List<Map<String, String>> errors = new ArrayList<>();
        String username = request != null && request.username() != null ? request.username().trim() : "";
        String password = request != null && request.password() != null ? request.password() : "";
        String fullName = request != null && request.fullName() != null ? request.fullName().trim() : "";
        String roleStr = request != null && request.role() != null ? request.role().trim().toUpperCase() : "";

        if (!USERNAME_PATTERN.matcher(username).matches()) {
            errors.add(Map.of(
                    "field", "username",
                    "reason", "Tên đăng nhập từ 3–50 ký tự, chỉ gồm chữ, số, dấu chấm, gạch dưới hoặc gạch ngang"
            ));
        }
        if (password.length() < 6 || password.length() > 100) {
            errors.add(Map.of("field", "password", "reason", "Mật khẩu phải từ 6 đến 100 ký tự"));
        }
        if (fullName.isEmpty() || fullName.length() > 100) {
            errors.add(Map.of("field", "fullName", "reason", "Họ tên bắt buộc và tối đa 100 ký tự"));
        }

        UserRole parsedRole = null;
        try {
            parsedRole = UserRole.valueOf(roleStr);
        } catch (IllegalArgumentException ex) {
            errors.add(Map.of("field", "role", "reason", "Vai trò phải là CASHIER, WAREHOUSE hoặc MANAGER"));
        }

        if (!errors.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, errors);
        }

        if (userRepository.existsByUsername(username)) {
            throw new BusinessException(ErrorCode.USERNAME_DUPLICATE);
        }

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setRole(parsedRole);
        user.setActive(true);
        user.setCreatedAt(LocalDateTime.now(clock));

        User saved = userRepository.save(user);
        auditLogService.recordByActorId(
                actorId,
                "USER_CREATE",
                "USER",
                saved.getId(),
                "username=" + saved.getUsername() + ", role=" + saved.getRole().name()
        );
        return toResponse(saved);
    }

    @Transactional(rollbackFor = Exception.class)
    public UserResponse updateUserStatus(Long targetUserId, UpdateUserStatusRequest request, Long actorId) {
        if (request == null || request.isActive() == null) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    List.of(Map.of("field", "isActive", "reason", "Trạng thái không được để trống"))
            );
        }

        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (target.getId().equals(actorId) && !request.isActive()) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    List.of(Map.of("field", "isActive", "reason", "Không thể tự khóa tài khoản đang đăng nhập"))
            );
        }

        target.setActive(request.isActive());
        User saved = userRepository.save(target);
        auditLogService.recordByActorId(
                actorId,
                "USER_STATUS_UPDATE",
                "USER",
                saved.getId(),
                "username=" + saved.getUsername() + ", active=" + saved.isActive()
        );
        return toResponse(saved);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                user.isActive(),
                user.getCreatedAt().atZone(clock.getZone()).toOffsetDateTime()
        );
    }
}
