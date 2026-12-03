package com.pse.minisupermarket.repository;

import com.pse.minisupermarket.entity.AuditLog;
import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.Repository;

/**
 * Repository nhật ký thao tác hệ thống theo nguyên tắc append-only (chỉ thêm và đọc).
 */
public interface AuditLogRepository extends Repository<AuditLog, Long> {

    AuditLog save(AuditLog entity);

    Optional<AuditLog> findById(Long id);

    List<AuditLog> findAll();

    List<AuditLog> findByActionOrderByCreatedAtDesc(String action);
}
