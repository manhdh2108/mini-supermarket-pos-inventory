-- Bổ sung bảng audit_logs đáp ứng NFR-008: ghi nhật ký thao tác hệ thống (append-only)

CREATE TABLE audit_logs (
  id          BIGINT        AUTO_INCREMENT PRIMARY KEY,
  actor_id    BIGINT        NULL,
  action      VARCHAR(50)   NOT NULL,
  entity_type VARCHAR(50)   NOT NULL,
  entity_id   BIGINT        NULL,
  detail      VARCHAR(500)  NULL,
  created_at  DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_id) REFERENCES users(id),
  INDEX idx_audit_logs_created_at (created_at),
  INDEX idx_audit_logs_actor_action (actor_id, action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
