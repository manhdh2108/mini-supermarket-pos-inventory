package com.pse.minisupermarket.service;

import com.pse.minisupermarket.entity.AuditLog;
import com.pse.minisupermarket.entity.User;
import com.pse.minisupermarket.repository.AuditLogRepository;
import com.pse.minisupermarket.repository.UserRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dịch vụ ghi nhật ký thao tác hệ thống vào bảng audit_logs (NFR-008).
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @Transactional
    public void record(User actor, String action, String entityType, Long entityId, String detail) {
        AuditLog log = new AuditLog();
        log.setActor(actor);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetail(truncateDetail(detail));
        log.setCreatedAt(LocalDateTime.now(clock));
        auditLogRepository.save(log);
    }

    @Transactional
    public void recordByActorId(Long actorId, String action, String entityType, Long entityId, String detail) {
        User actor = actorId != null ? userRepository.getReferenceById(actorId) : null;
        record(actor, action, entityType, entityId, detail);
    }

    private String truncateDetail(String detail) {
        if (detail == null || detail.length() <= 500) {
            return detail;
        }
        return detail.substring(0, 500);
    }
}
