-- Initial schema based on System Blueprint v3.0. Timestamps are business-local.
-- Business rules spanning rows or transactions must also be enforced by services.
CREATE TABLE users (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 username VARCHAR(50) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL,
 full_name VARCHAR(100) NOT NULL, role ENUM('CASHIER','WAREHOUSE','MANAGER') NOT NULL,
 is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE products (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, sku VARCHAR(50) NOT NULL UNIQUE,
 barcode VARCHAR(50), name VARCHAR(200) NOT NULL, base_unit VARCHAR(30) NOT NULL,
 sale_price DECIMAL(15,2) NOT NULL, tax_rate DECIMAL(5,2) NOT NULL DEFAULT 0,
 is_tax_inclusive BOOLEAN NOT NULL DEFAULT FALSE, has_expiry BOOLEAN NOT NULL DEFAULT FALSE,
 min_stock_threshold DECIMAL(12,3), expiry_warn_days INT, is_active BOOLEAN NOT NULL DEFAULT TRUE,
 INDEX idx_products_barcode (barcode),
 CHECK (sale_price >= 0), CHECK (tax_rate BETWEEN 0 AND 100),
 CHECK (min_stock_threshold IS NULL OR min_stock_threshold >= 0),
 CHECK (expiry_warn_days IS NULL OR expiry_warn_days >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE product_units (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, product_id BIGINT NOT NULL,
 unit_name VARCHAR(30) NOT NULL, barcode VARCHAR(50) UNIQUE,
 conversion_factor DECIMAL(12,3) NOT NULL, sale_price DECIMAL(15,2) NOT NULL,
 CONSTRAINT fk_product_units_product FOREIGN KEY (product_id) REFERENCES products(id),
 CHECK (conversion_factor > 0), CHECK (sale_price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE inventory_batches (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, product_id BIGINT NOT NULL,
 batch_code VARCHAR(50) NOT NULL, mfg_date DATE, expiry_date DATE,
 status ENUM('ACTIVE','QUARANTINED','LOCKED_STOCKTAKE','EXPIRED') NOT NULL DEFAULT 'ACTIVE',
 UNIQUE KEY uq_batch_product_code (product_id,batch_code), INDEX idx_batches_expiry (expiry_date),
 CONSTRAINT fk_batches_product FOREIGN KEY (product_id) REFERENCES products(id),
 CHECK (mfg_date IS NULL OR expiry_date IS NULL OR mfg_date <= expiry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE import_layers (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, batch_id BIGINT NOT NULL,
 receipt_code VARCHAR(50) NOT NULL, supplier_name VARCHAR(150), received_at DATETIME(3) NOT NULL,
 unit_cost DECIMAL(15,2) NOT NULL, initial_qty DECIMAL(12,3) NOT NULL,
 available_qty DECIMAL(12,3) NOT NULL, INDEX idx_layers_received (received_at),
 INDEX idx_layers_batch_received (batch_id,received_at,id),
 CONSTRAINT fk_layers_batch FOREIGN KEY (batch_id) REFERENCES inventory_batches(id),
 CHECK (unit_cost >= 0), CHECK (initial_qty > 0), CHECK (available_qty >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE customers (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, member_code VARCHAR(50) NOT NULL UNIQUE,
 phone VARCHAR(30) NOT NULL UNIQUE, full_name VARCHAR(100) NOT NULL,
 points_balance INT NOT NULL DEFAULT 0, CHECK (points_balance >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE promotions (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, code VARCHAR(50) NOT NULL UNIQUE,
 name VARCHAR(150) NOT NULL, discount_type ENUM('PERCENT','FIXED') NOT NULL,
 discount_value DECIMAL(15,2) NOT NULL, max_discount DECIMAL(15,2),
 min_order_amount DECIMAL(15,2) NOT NULL DEFAULT 0,
 valid_from DATETIME(3) NOT NULL, valid_to DATETIME(3) NOT NULL,
 max_uses INT, used_count INT NOT NULL DEFAULT 0, is_active BOOLEAN NOT NULL DEFAULT TRUE,
 CHECK (discount_value >= 0), CHECK (discount_type <> 'PERCENT' OR discount_value <= 100),
 CHECK (max_discount IS NULL OR max_discount >= 0), CHECK (min_order_amount >= 0),
 CHECK (valid_to >= valid_from), CHECK (max_uses IS NULL OR max_uses >= 0),
 CHECK (used_count >= 0), CHECK (max_uses IS NULL OR used_count <= max_uses)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE orders (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, order_code VARCHAR(50) NOT NULL UNIQUE,
 idempotency_key VARCHAR(64) UNIQUE, cashier_id BIGINT NOT NULL, customer_id BIGINT, promotion_id BIGINT,
 subtotal DECIMAL(15,2) NOT NULL DEFAULT 0, discount_amount DECIMAL(15,2) NOT NULL DEFAULT 0,
 tax_amount DECIMAL(15,2) NOT NULL DEFAULT 0, total_amount DECIMAL(15,2) NOT NULL DEFAULT 0,
 payment_method ENUM('CASH','VIETQR'), cash_received DECIMAL(15,2), change_amount DECIMAL(15,2),
 payment_ref VARCHAR(100), status ENUM('DRAFT','PENDING_PAYMENT','COMPLETED','CANCELLED','REVERSED') NOT NULL DEFAULT 'DRAFT',
 reversed_from_id BIGINT, reprint_count INT NOT NULL DEFAULT 0, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 CONSTRAINT fk_orders_cashier FOREIGN KEY (cashier_id) REFERENCES users(id),
 CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
 CONSTRAINT fk_orders_promotion FOREIGN KEY (promotion_id) REFERENCES promotions(id),
 CONSTRAINT fk_orders_reversed FOREIGN KEY (reversed_from_id) REFERENCES orders(id),
 CHECK (subtotal >= 0 AND discount_amount >= 0 AND tax_amount >= 0 AND total_amount >= 0),
 CHECK (cash_received IS NULL OR cash_received >= 0), CHECK (change_amount IS NULL OR change_amount >= 0), CHECK (reprint_count >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE point_transactions (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, customer_id BIGINT NOT NULL, order_id BIGINT,
 points_change INT NOT NULL, points_before INT NOT NULL, points_after INT NOT NULL,
 rule_applied VARCHAR(255) NOT NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 UNIQUE KEY uq_points_order (order_id),
 CONSTRAINT fk_points_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
 CONSTRAINT fk_points_order FOREIGN KEY (order_id) REFERENCES orders(id),
 CHECK (points_before >= 0 AND points_after >= 0), CHECK (points_after = points_before + points_change)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE order_items (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, order_id BIGINT NOT NULL, product_id BIGINT NOT NULL,
 unit_id BIGINT NOT NULL, quantity DECIMAL(12,3) NOT NULL, base_quantity DECIMAL(12,3) NOT NULL,
 unit_price DECIMAL(15,2) NOT NULL, discount_allocated DECIMAL(15,2) NOT NULL DEFAULT 0,
 tax_rate DECIMAL(15,2) NOT NULL, tax_amount DECIMAL(15,2) NOT NULL DEFAULT 0, line_total DECIMAL(15,2) NOT NULL,
 CONSTRAINT fk_items_order FOREIGN KEY (order_id) REFERENCES orders(id),
 CONSTRAINT fk_items_product FOREIGN KEY (product_id) REFERENCES products(id),
 CONSTRAINT fk_items_unit FOREIGN KEY (unit_id) REFERENCES product_units(id),
 CHECK (quantity > 0 AND base_quantity > 0), CHECK (unit_price >= 0 AND discount_allocated >= 0 AND tax_amount >= 0 AND line_total >= 0),
 CHECK (tax_rate BETWEEN 0 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE order_item_layers (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, order_item_id BIGINT NOT NULL, import_layer_id BIGINT NOT NULL,
 deducted_qty DECIMAL(12,3) NOT NULL, unit_cost DECIMAL(15,2) NOT NULL,
 CONSTRAINT fk_item_layers_item FOREIGN KEY (order_item_id) REFERENCES order_items(id),
 CONSTRAINT fk_item_layers_layer FOREIGN KEY (import_layer_id) REFERENCES import_layers(id),
 CHECK (deducted_qty > 0), CHECK (unit_cost >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE order_returns (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, return_code VARCHAR(50) NOT NULL UNIQUE,
 original_order_id BIGINT NOT NULL, processed_by BIGINT NOT NULL, approved_by BIGINT,
 total_refund DECIMAL(15,2) NOT NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 CONSTRAINT fk_returns_order FOREIGN KEY (original_order_id) REFERENCES orders(id),
 CONSTRAINT fk_returns_processor FOREIGN KEY (processed_by) REFERENCES users(id),
 CONSTRAINT fk_returns_approver FOREIGN KEY (approved_by) REFERENCES users(id), CHECK (total_refund >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE order_return_items (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, return_id BIGINT NOT NULL, order_item_id BIGINT NOT NULL,
 import_layer_id BIGINT NOT NULL, returned_qty DECIMAL(12,3) NOT NULL,
 item_condition ENUM('GOOD','DAMAGED','EXPIRED','UNVERIFIED') NOT NULL, unit_cost DECIMAL(15,2) NOT NULL,
 CONSTRAINT fk_return_items_return FOREIGN KEY (return_id) REFERENCES order_returns(id),
 CONSTRAINT fk_return_items_item FOREIGN KEY (order_item_id) REFERENCES order_items(id),
 CONSTRAINT fk_return_items_layer FOREIGN KEY (import_layer_id) REFERENCES import_layers(id),
 CHECK (returned_qty > 0), CHECK (unit_cost >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE stocktakes (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, stocktake_code VARCHAR(50) NOT NULL UNIQUE,
 created_by BIGINT NOT NULL, approved_by BIGINT,
 status ENUM('DRAFT','PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'DRAFT', reject_reason TEXT,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), approved_at DATETIME(3),
 CONSTRAINT fk_stocktakes_creator FOREIGN KEY (created_by) REFERENCES users(id),
 CONSTRAINT fk_stocktakes_approver FOREIGN KEY (approved_by) REFERENCES users(id),
 CHECK (approved_by IS NULL OR created_by <> approved_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE stocktake_items (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, stocktake_id BIGINT NOT NULL, import_layer_id BIGINT NOT NULL,
 system_qty DECIMAL(12,3) NOT NULL, counted_qty DECIMAL(12,3), diff_qty DECIMAL(12,3), note TEXT,
 UNIQUE KEY uq_stocktake_layer (stocktake_id,import_layer_id),
 CONSTRAINT fk_stocktake_items_stocktake FOREIGN KEY (stocktake_id) REFERENCES stocktakes(id),
 CONSTRAINT fk_stocktake_items_layer FOREIGN KEY (import_layer_id) REFERENCES import_layers(id),
 CHECK (system_qty >= 0), CHECK (counted_qty IS NULL OR counted_qty >= 0),
 CHECK ((counted_qty IS NULL AND diff_qty IS NULL) OR (counted_qty IS NOT NULL AND diff_qty IS NOT NULL AND diff_qty = counted_qty - system_qty))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE inventory_ledgers (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, voucher_code VARCHAR(50) NOT NULL,
 voucher_type ENUM('RECEIPT','SALE','RETURN','ADJUSTMENT','DISPOSAL','REVERSAL') NOT NULL,
 import_layer_id BIGINT NOT NULL, qty_change DECIMAL(12,3) NOT NULL,
 qty_before DECIMAL(12,3) NOT NULL, qty_after DECIMAL(12,3) NOT NULL,
 ref_id BIGINT, reversed_from_id BIGINT, created_by BIGINT NOT NULL,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 INDEX idx_ledgers_layer_created (import_layer_id,created_at), INDEX idx_ledgers_voucher (voucher_code),
 CONSTRAINT fk_ledgers_layer FOREIGN KEY (import_layer_id) REFERENCES import_layers(id),
 CONSTRAINT fk_ledgers_reversed FOREIGN KEY (reversed_from_id) REFERENCES inventory_ledgers(id),
 CONSTRAINT fk_ledgers_creator FOREIGN KEY (created_by) REFERENCES users(id),
 CHECK (qty_before >= 0 AND qty_after >= 0), CHECK (qty_after = qty_before + qty_change)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE audit_logs (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, actor_id BIGINT NOT NULL, action VARCHAR(50) NOT NULL,
 target_table VARCHAR(50) NOT NULL, target_id BIGINT NOT NULL, old_value JSON, new_value JSON,
 reason VARCHAR(255), created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 INDEX idx_audit_target (target_table,target_id), INDEX idx_audit_created (created_at),
 CONSTRAINT fk_audit_actor FOREIGN KEY (actor_id) REFERENCES users(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
