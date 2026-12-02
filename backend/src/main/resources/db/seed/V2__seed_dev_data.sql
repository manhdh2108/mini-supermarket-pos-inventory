-- V2__seed_dev_data.sql
-- Chỉ chạy ở profile dev và test (spring.flyway.locations: classpath:db/migration,classpath:db/seed)
-- Mật khẩu chung của các tài khoản seed: Dev@12345 (băm bằng Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8())

INSERT INTO users (id, username, password_hash, full_name, role, is_active) VALUES
  (1, 'thungan01',  '$argon2id$v=19$m=16384,t=2,p=1$D+M1XU3Z2Jk82fRvX/yXiA$A682/+DDkb/62pFMTeRe60Qqy9B8zKqkFh6xold/LOs', 'Thu ngân 01',      'CASHIER',   TRUE),
  (2, 'thungan02',  '$argon2id$v=19$m=16384,t=2,p=1$D+M1XU3Z2Jk82fRvX/yXiA$A682/+DDkb/62pFMTeRe60Qqy9B8zKqkFh6xold/LOs', 'Thu ngân 02',      'CASHIER',   TRUE),
  (3, 'kho01',      '$argon2id$v=19$m=16384,t=2,p=1$D+M1XU3Z2Jk82fRvX/yXiA$A682/+DDkb/62pFMTeRe60Qqy9B8zKqkFh6xold/LOs', 'Nhân viên kho 01', 'WAREHOUSE', TRUE),
  (4, 'quanly01',   '$argon2id$v=19$m=16384,t=2,p=1$D+M1XU3Z2Jk82fRvX/yXiA$A682/+DDkb/62pFMTeRe60Qqy9B8zKqkFh6xold/LOs', 'Quản lý 01',       'MANAGER',   TRUE),
  (5, 'nghiviec01', '$argon2id$v=19$m=16384,t=2,p=1$D+M1XU3Z2Jk82fRvX/yXiA$A682/+DDkb/62pFMTeRe60Qqy9B8zKqkFh6xold/LOs', 'Nghỉ việc 01',     'CASHIER',   FALSE);

INSERT INTO products (id, sku, name, category, base_unit, tax_rate, is_tax_inclusive, has_expiry, is_discrete, min_stock_threshold, expiry_warn_days, is_active) VALUES
  (1, 'SP001', 'Sữa tươi tiệt trùng 180ml', 'Sữa & chế phẩm', 'hộp',  8.00,  TRUE,  TRUE,  TRUE,  20.000, NULL, TRUE),
  (2, 'SP002', 'Nước khoáng 500ml',         'Đồ uống',        'chai', 10.00, FALSE, FALSE, TRUE,  12.000, NULL, TRUE),
  (3, 'SP003', 'Bánh mì gói',               'Bánh kẹo',       'gói',  8.00,  TRUE,  TRUE,  TRUE,  10.000, NULL, TRUE),
  (4, 'SP004', 'Gạo tẻ',                    'Lương thực',     'kg',   5.00,  TRUE,  FALSE, FALSE, NULL,   NULL, TRUE),
  (5, 'SP005', 'Kẹo bạc hà',                'Bánh kẹo',       'gói',  8.00,  TRUE,  FALSE, TRUE,  NULL,   NULL, FALSE),
  (6, 'SP006', 'Sữa chua hộp',              'Sữa & chế phẩm', 'hộp',  8.00,  TRUE,  TRUE,  TRUE,  6.000,  NULL, TRUE);

INSERT INTO product_units (id, product_id, unit_name, barcode, conversion_factor, sale_price, is_base, is_active) VALUES
  (1, 1, 'hộp',      '2000000000011',  1.000,   8000.00, TRUE,  TRUE),
  (2, 1, 'lốc 4',    '2000000000028',  4.000,  30000.00, FALSE, TRUE),
  (3, 1, 'thùng 48', '2000000000035', 48.000, 340000.00, FALSE, TRUE),
  (4, 2, 'chai',     '2000000000042',  1.000,   5000.00, TRUE,  TRUE),
  (5, 2, 'thùng 24', '2000000000059', 24.000, 110000.00, FALSE, TRUE),
  (6, 3, 'gói',      '2000000000066',  1.000,  15000.00, TRUE,  TRUE),
  (7, 4, 'kg',       '2000000000073',  1.000,  22000.00, TRUE,  TRUE),
  (8, 5, 'gói',      '2000000000080',  1.000,   2000.00, TRUE,  TRUE),
  (9, 6, 'hộp',      '2000000000097',  1.000,   7000.00, TRUE,  TRUE);

-- 10 lô (lớp 3 và 4 dùng chung lô L-CANHAN; SP006 không có lô)
INSERT INTO inventory_batches (id, product_id, batch_code, mfg_date, expiry_date, status) VALUES
  (1,  1, 'L-HETHAN',   NULL, DATE_SUB(CURDATE(), INTERVAL 1 DAY),  'ACTIVE'),
  (2,  1, 'L-HOMNAY',   NULL, CURDATE(),                            'ACTIVE'),
  (3,  1, 'L-CANHAN',   NULL, DATE_ADD(CURDATE(), INTERVAL 3 DAY),  'ACTIVE'),
  (4,  1, 'L-XA-A',     NULL, DATE_ADD(CURDATE(), INTERVAL 60 DAY), 'ACTIVE'),
  (5,  1, 'L-XA-B',     NULL, DATE_ADD(CURDATE(), INTERVAL 60 DAY), 'ACTIVE'),
  (6,  2, 'PN-SEED-01', NULL, NULL,                                 'ACTIVE'),
  (7,  2, 'PN-SEED-02', NULL, NULL,                                 'ACTIVE'),
  (8,  3, 'L-BM01',     NULL, DATE_ADD(CURDATE(), INTERVAL 2 DAY),  'ACTIVE'),
  (9,  4, 'PN-SEED-03', NULL, NULL,                                 'ACTIVE'),
  (10, 5, 'PN-SEED-04', NULL, NULL,                                 'ACTIVE');

-- 11 lớp nhập (created_by = 3, received_at lúc 08:00:00)
INSERT INTO import_layers (id, batch_id, receipt_code, supplier_name, received_at, unit_cost, initial_qty, available_qty, created_by) VALUES
  (1,  1,  'PN-SEED-H1', 'NCC Sữa Việt',            TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 40 DAY), '08:00:00'),  6000.00, 10.000, 10.000, 3),
  (2,  2,  'PN-SEED-H2', 'NCC Sữa Việt',            TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 30 DAY), '08:00:00'),  6000.00,  5.000,  5.000, 3),
  (3,  3,  'PN-SEED-H3', 'NCC Sữa Việt',            TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 20 DAY), '08:00:00'),  6200.00, 12.000, 12.000, 3),
  (4,  3,  'PN-SEED-H4', 'NCC Sữa Việt',            TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 15 DAY), '08:00:00'),  6250.00,  8.000,  8.000, 3),
  (5,  4,  'PN-SEED-H5', 'NCC Sữa Việt',            TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'),  6100.00, 48.000, 48.000, 3),
  (6,  5,  'PN-SEED-H6', 'NCC Sữa Việt',            TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY),  '08:00:00'),  6300.00, 24.000, 24.000, 3),
  (7,  6,  'PN-SEED-01', 'NCC Đồ Uống Xanh',        TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 30 DAY), '08:00:00'),  3500.00, 30.000, 30.000, 3),
  (8,  7,  'PN-SEED-02', 'NCC Đồ Uống Xanh',        TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY),  '08:00:00'),  3800.00, 24.000, 24.000, 3),
  (9,  8,  'PN-SEED-H9', 'Lò Bánh Tươi',            TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY),  '08:00:00'), 11000.00,  8.000,  8.000, 3),
  (10, 9,  'PN-SEED-03', 'NCC Lương Thực Miền Tây', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 7 DAY),  '08:00:00'), 17000.00, 50.500, 50.500, 3),
  (11, 10, 'PN-SEED-04', 'NCC Bánh Kẹo',            TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 7 DAY),  '08:00:00'),  1200.00, 10.000, 10.000, 3);

-- Mỗi lớp nhập có đúng 1 dòng sổ cái RECEIPT với created_at = received_at
INSERT INTO inventory_ledgers (voucher_type, voucher_code, import_layer_id, qty_change, qty_before, qty_after, reason, created_by, created_at)
SELECT 'RECEIPT', receipt_code, id, initial_qty, 0.000, initial_qty, NULL, created_by, received_at
FROM import_layers
ORDER BY id;
