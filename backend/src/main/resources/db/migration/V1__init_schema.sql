-- V1__init_schema.sql
CREATE TABLE users (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  username      VARCHAR(50)  NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  full_name     VARCHAR(100) NOT NULL,
  role          ENUM('CASHIER','WAREHOUSE','MANAGER') NOT NULL,
  is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_users_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE products (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  sku                 VARCHAR(50)   NOT NULL,
  name                VARCHAR(200)  NOT NULL,
  category            VARCHAR(100)  NULL,
  base_unit           VARCHAR(30)   NOT NULL,
  tax_rate            DECIMAL(5,2)  NOT NULL DEFAULT 0,
  is_tax_inclusive    BOOLEAN       NOT NULL DEFAULT TRUE,
  has_expiry          BOOLEAN       NOT NULL,
  is_discrete         BOOLEAN       NOT NULL DEFAULT TRUE,
  min_stock_threshold DECIMAL(12,3) NULL,          -- NULL = chưa thiết lập, KHÔNG coi là 0
  expiry_warn_days    INT           NULL,          -- NULL = dùng app.store.default-expiry-warn-days
  is_active           BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_products_sku UNIQUE (sku),
  CONSTRAINT ck_products_tax  CHECK (tax_rate >= 0 AND tax_rate <= 100),
  CONSTRAINT ck_products_min  CHECK (min_stock_threshold IS NULL OR min_stock_threshold >= 0),
  CONSTRAINT ck_products_warn CHECK (expiry_warn_days IS NULL OR expiry_warn_days >= 0),
  INDEX idx_products_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE product_units (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id        BIGINT        NOT NULL,
  unit_name         VARCHAR(30)   NOT NULL,
  barcode           VARCHAR(50)   NOT NULL,
  conversion_factor DECIMAL(12,3) NOT NULL,        -- số đơn vị cơ sở trong 1 đơn vị bán
  sale_price        DECIMAL(15,2) NOT NULL,
  is_base           BOOLEAN       NOT NULL DEFAULT FALSE,
  is_active         BOOLEAN       NOT NULL DEFAULT TRUE,
  CONSTRAINT uq_product_units_barcode UNIQUE (barcode),
  CONSTRAINT fk_product_units_product FOREIGN KEY (product_id) REFERENCES products(id),
  CONSTRAINT ck_product_units_factor CHECK (conversion_factor > 0),
  CONSTRAINT ck_product_units_price  CHECK (sale_price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE inventory_batches (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id  BIGINT      NOT NULL,
  batch_code  VARCHAR(50) NOT NULL,
  mfg_date    DATE        NULL,
  expiry_date DATE        NULL,                    -- NULL khi has_expiry = FALSE
  status      ENUM('ACTIVE','QUARANTINED','LOCKED_STOCKTAKE','EXPIRED') NOT NULL DEFAULT 'ACTIVE',
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_batches_product_code UNIQUE (product_id, batch_code),
  CONSTRAINT fk_batches_product FOREIGN KEY (product_id) REFERENCES products(id),
  CONSTRAINT ck_batches_dates CHECK (mfg_date IS NULL OR expiry_date IS NULL OR mfg_date <= expiry_date),
  INDEX idx_batches_expiry (expiry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE import_layers (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  batch_id      BIGINT        NOT NULL,
  receipt_code  VARCHAR(30)   NOT NULL,
  supplier_name VARCHAR(150)  NULL,
  received_at   DATETIME(3)   NOT NULL,
  unit_cost     DECIMAL(15,2) NOT NULL,            -- giá vốn / 1 đơn vị cơ sở, chưa VAT
  initial_qty   DECIMAL(12,3) NOT NULL,            -- đơn vị cơ sở
  available_qty DECIMAL(12,3) NOT NULL,            -- đơn vị cơ sở
  created_by    BIGINT        NOT NULL,
  created_at    DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_layers_batch FOREIGN KEY (batch_id) REFERENCES inventory_batches(id),
  CONSTRAINT fk_layers_user  FOREIGN KEY (created_by) REFERENCES users(id),
  CONSTRAINT ck_layers_cost      CHECK (unit_cost >= 0),
  CONSTRAINT ck_layers_initial   CHECK (initial_qty > 0),
  CONSTRAINT ck_layers_available CHECK (available_qty >= 0),
  INDEX idx_layers_batch (batch_id),
  INDEX idx_layers_receipt (receipt_code),
  INDEX idx_layers_received (received_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE orders (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_code      VARCHAR(30)   NULL,              -- HD-yyyyMMdd-{id 6 chữ số}, gán sau INSERT
  idempotency_key VARCHAR(64)   NOT NULL,
  request_hash    CHAR(64)      NULL,              -- SHA-256 nội dung giỏ
  cashier_id      BIGINT        NOT NULL,
  business_date   DATE          NOT NULL,
  subtotal        DECIMAL(15,2) NOT NULL,          -- tổng tiền hàng chưa VAT
  discount_amount DECIMAL(15,2) NOT NULL DEFAULT 0,-- luôn 0
  tax_amount      DECIMAL(15,2) NOT NULL,
  total_amount    DECIMAL(15,2) NOT NULL,
  payment_method  ENUM('CASH','VIETQR') NOT NULL,  -- code chỉ ghi CASH
  cash_received   DECIMAL(15,2) NULL,
  change_amount   DECIMAL(15,2) NULL,
  status          ENUM('DRAFT','PENDING_PAYMENT','COMPLETED','CANCELLED','REVERSED') NOT NULL, -- code chỉ ghi COMPLETED
  created_at      DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT uq_orders_code UNIQUE (order_code),
  CONSTRAINT uq_orders_idem UNIQUE (idempotency_key),
  CONSTRAINT fk_orders_cashier FOREIGN KEY (cashier_id) REFERENCES users(id),
  INDEX idx_orders_business_date (business_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE order_items (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id         BIGINT        NOT NULL,
  line_no          INT           NOT NULL,
  product_id       BIGINT        NOT NULL,
  unit_id          BIGINT        NOT NULL,
  quantity         DECIMAL(12,3) NOT NULL,         -- theo đơn vị bán
  base_quantity    DECIMAL(12,3) NOT NULL,         -- quantity × conversion_factor
  unit_price       DECIMAL(15,2) NOT NULL,
  tax_rate         DECIMAL(5,2)  NOT NULL,
  is_tax_inclusive BOOLEAN       NOT NULL,
  line_net         DECIMAL(15,2) NOT NULL,
  tax_amount       DECIMAL(15,2) NOT NULL,
  line_total       DECIMAL(15,2) NOT NULL,
  cost_amount      DECIMAL(15,2) NOT NULL,
  CONSTRAINT uq_items_order_line UNIQUE (order_id, line_no),
  CONSTRAINT fk_items_order   FOREIGN KEY (order_id)   REFERENCES orders(id),
  CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES products(id),
  CONSTRAINT fk_items_unit    FOREIGN KEY (unit_id)    REFERENCES product_units(id),
  CONSTRAINT ck_items_qty CHECK (quantity > 0 AND base_quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE order_item_layers (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_item_id   BIGINT        NOT NULL,
  import_layer_id BIGINT        NOT NULL,
  deducted_qty    DECIMAL(12,3) NOT NULL,
  unit_cost       DECIMAL(15,2) NOT NULL,
  CONSTRAINT fk_oil_item  FOREIGN KEY (order_item_id)   REFERENCES order_items(id),
  CONSTRAINT fk_oil_layer FOREIGN KEY (import_layer_id) REFERENCES import_layers(id),
  CONSTRAINT ck_oil_qty CHECK (deducted_qty > 0),
  INDEX idx_oil_layer (import_layer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE inventory_ledgers (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  voucher_type    ENUM('RECEIPT','SALE','RETURN','ADJUSTMENT','DISPOSAL','REVERSAL') NOT NULL, -- code chỉ ghi RECEIPT, SALE, ADJUSTMENT
  voucher_code    VARCHAR(30)   NOT NULL,
  import_layer_id BIGINT        NOT NULL,
  qty_change      DECIMAL(12,3) NOT NULL,          -- dương: tăng, âm: giảm
  qty_before      DECIMAL(12,3) NOT NULL,
  qty_after       DECIMAL(12,3) NOT NULL,
  reason          VARCHAR(255)  NULL,              -- bắt buộc với ADJUSTMENT
  created_by      BIGINT        NOT NULL,
  created_at      DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  CONSTRAINT fk_ledgers_layer FOREIGN KEY (import_layer_id) REFERENCES import_layers(id),
  CONSTRAINT fk_ledgers_user  FOREIGN KEY (created_by) REFERENCES users(id),
  CONSTRAINT ck_ledgers_balance CHECK (qty_after = qty_before + qty_change),
  CONSTRAINT ck_ledgers_adjust_reason CHECK (voucher_type <> 'ADJUSTMENT' OR (reason IS NOT NULL AND CHAR_LENGTH(TRIM(reason)) >= 5)),
  INDEX idx_ledgers_layer_time (import_layer_id, created_at),
  INDEX idx_ledgers_voucher (voucher_code),
  INDEX idx_ledgers_type_time (voucher_type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
