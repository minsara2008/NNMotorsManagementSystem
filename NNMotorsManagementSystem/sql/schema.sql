CREATE DATABASE IF NOT EXISTS nn_motors_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE nn_motors_db;

CREATE TABLE IF NOT EXISTS users (
    user_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    role ENUM('OWNER', 'ADMIN', 'CASHIER') NOT NULL DEFAULT 'ADMIN',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uq_users_username (username)
) ENGINE=InnoDB;

-- Upgrade the starter project's original users(id, username, password_hash) table in place.
SET @legacy_user_id = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'id'
);
SET @current_user_id = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'user_id'
);
SET @migration_sql = IF(@legacy_user_id = 1 AND @current_user_id = 0,
    'ALTER TABLE users CHANGE COLUMN id user_id INT UNSIGNED NOT NULL AUTO_INCREMENT', 'SELECT 1');
PREPARE user_migration FROM @migration_sql;
EXECUTE user_migration;
DEALLOCATE PREPARE user_migration;

SET @migration_sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'display_name') = 0,
    'ALTER TABLE users ADD COLUMN display_name VARCHAR(100) NULL', 'SELECT 1');
PREPARE user_migration FROM @migration_sql;
EXECUTE user_migration;
DEALLOCATE PREPARE user_migration;

SET @migration_sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'role') = 0,
    'ALTER TABLE users ADD COLUMN role ENUM(''OWNER'', ''ADMIN'', ''CASHIER'') NOT NULL DEFAULT ''ADMIN''', 'SELECT 1');
PREPARE user_migration FROM @migration_sql;
EXECUTE user_migration;
DEALLOCATE PREPARE user_migration;

SET @migration_sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'active') = 0,
    'ALTER TABLE users ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE', 'SELECT 1');
PREPARE user_migration FROM @migration_sql;
EXECUTE user_migration;
DEALLOCATE PREPARE user_migration;

SET @migration_sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'created_at') = 0,
    'ALTER TABLE users ADD COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP', 'SELECT 1');
PREPARE user_migration FROM @migration_sql;
EXECUTE user_migration;
DEALLOCATE PREPARE user_migration;

UPDATE users SET display_name = username WHERE display_name IS NULL OR display_name = '';

CREATE TABLE IF NOT EXISTS categories (
    category_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    category_name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (category_id),
    UNIQUE KEY uq_categories_name (category_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS suppliers (
    supplier_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    supplier_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(150),
    address VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (supplier_id),
    UNIQUE KEY uq_suppliers_name (supplier_name)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS products (
    product_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    sku VARCHAR(40) NOT NULL,
    product_name VARCHAR(150) NOT NULL,
    category_id INT UNSIGNED NOT NULL,
    vehicle_type ENUM('MOTORCYCLE', 'THREE_WHEELER', 'UNIVERSAL') NOT NULL,
    description VARCHAR(255),
    unit VARCHAR(30) NOT NULL DEFAULT 'piece',
    cost_price DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    selling_price DECIMAL(12, 2) NOT NULL,
    stock_qty INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (product_id),
    UNIQUE KEY uq_products_sku (sku),
    KEY ix_products_name (product_name),
    KEY ix_products_category_vehicle (category_id, vehicle_type),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id)
        REFERENCES categories (category_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_products_prices CHECK (cost_price >= 0 AND selling_price >= 0),
    CONSTRAINT chk_products_stock CHECK (stock_qty >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS purchases (
    purchase_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    supplier_id INT UNSIGNED NOT NULL,
    received_by INT UNSIGNED NOT NULL,
    purchase_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    invoice_no VARCHAR(60),
    notes VARCHAR(255),
    total_amount DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (purchase_id),
    UNIQUE KEY uq_purchases_supplier_invoice (supplier_id, invoice_no),
    KEY ix_purchases_date (purchase_date),
    CONSTRAINT fk_purchases_supplier FOREIGN KEY (supplier_id)
        REFERENCES suppliers (supplier_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_purchases_user FOREIGN KEY (received_by)
        REFERENCES users (user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_purchases_total CHECK (total_amount >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS purchase_details (
    purchase_detail_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    purchase_id BIGINT UNSIGNED NOT NULL,
    product_id INT UNSIGNED NOT NULL,
    quantity INT UNSIGNED NOT NULL,
    unit_cost DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (purchase_detail_id),
    UNIQUE KEY uq_purchase_product (purchase_id, product_id),
    CONSTRAINT fk_purchase_details_purchase FOREIGN KEY (purchase_id)
        REFERENCES purchases (purchase_id) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_purchase_details_product FOREIGN KEY (product_id)
        REFERENCES products (product_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_purchase_details_quantity CHECK (quantity > 0),
    CONSTRAINT chk_purchase_details_cost CHECK (unit_cost >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sales (
    sale_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    sold_by INT UNSIGNED NOT NULL,
    sale_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    receipt_no VARCHAR(40) NOT NULL,
    status ENUM('COMPLETED', 'VOID') NOT NULL DEFAULT 'COMPLETED',
    total_amount DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    PRIMARY KEY (sale_id),
    UNIQUE KEY uq_sales_receipt (receipt_no),
    KEY ix_sales_date_status (sale_date, status),
    CONSTRAINT fk_sales_user FOREIGN KEY (sold_by)
        REFERENCES users (user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_sales_total CHECK (total_amount >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sale_details (
    sale_detail_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    sale_id BIGINT UNSIGNED NOT NULL,
    product_id INT UNSIGNED NOT NULL,
    quantity INT UNSIGNED NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    PRIMARY KEY (sale_detail_id),
    UNIQUE KEY uq_sale_product (sale_id, product_id),
    CONSTRAINT fk_sale_details_sale FOREIGN KEY (sale_id)
        REFERENCES sales (sale_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_sale_details_product FOREIGN KEY (product_id)
        REFERENCES products (product_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_sale_details_quantity CHECK (quantity > 0),
    CONSTRAINT chk_sale_details_price CHECK (unit_price >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payments (
    payment_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    sale_id BIGINT UNSIGNED NOT NULL,
    received_by INT UNSIGNED NOT NULL,
    payment_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payment_method ENUM('CASH', 'CARD') NOT NULL,
    amount DECIMAL(14, 2) NOT NULL,
    reference_no VARCHAR(80),
    PRIMARY KEY (payment_id),
    KEY ix_payments_date (payment_date),
    CONSTRAINT fk_payments_sale FOREIGN KEY (sale_id)
        REFERENCES sales (sale_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_payments_user FOREIGN KEY (received_by)
        REFERENCES users (user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_payments_amount CHECK (amount > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS stock_movements (
    movement_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    product_id INT UNSIGNED NOT NULL,
    changed_by INT UNSIGNED NOT NULL,
    movement_type ENUM('OPENING', 'PURCHASE', 'SALE', 'ADJUSTMENT') NOT NULL,
    quantity_change INT NOT NULL,
    purchase_id BIGINT UNSIGNED,
    sale_id BIGINT UNSIGNED,
    movement_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    note VARCHAR(255),
    PRIMARY KEY (movement_id),
    KEY ix_stock_movements_product_date (product_id, movement_date),
    KEY ix_stock_movements_date_type (movement_date, movement_type),
    CONSTRAINT fk_stock_movements_product FOREIGN KEY (product_id)
        REFERENCES products (product_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_stock_movements_user FOREIGN KEY (changed_by)
        REFERENCES users (user_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_stock_movements_purchase FOREIGN KEY (purchase_id)
        REFERENCES purchases (purchase_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_stock_movements_sale FOREIGN KEY (sale_id)
        REFERENCES sales (sale_id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_stock_movements_quantity CHECK (quantity_change <> 0),
    CONSTRAINT chk_stock_movements_reference CHECK (
        (movement_type = 'PURCHASE' AND quantity_change > 0 AND purchase_id IS NOT NULL AND sale_id IS NULL)
        OR (movement_type = 'SALE' AND quantity_change < 0 AND sale_id IS NOT NULL AND purchase_id IS NULL)
        OR (movement_type IN ('OPENING', 'ADJUSTMENT') AND purchase_id IS NULL AND sale_id IS NULL)
    )
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS low_stock_setting (
    setting_id TINYINT UNSIGNED NOT NULL,
    threshold_qty INT UNSIGNED NOT NULL DEFAULT 3,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (setting_id),
    CONSTRAINT chk_low_stock_singleton CHECK (setting_id = 1),
    CONSTRAINT chk_low_stock_threshold CHECK (threshold_qty > 0)
) ENGINE=InnoDB;

INSERT IGNORE INTO low_stock_setting (setting_id, threshold_qty) VALUES (1, 3);

INSERT IGNORE INTO categories (category_name, description) VALUES
    ('Engine Parts', 'Engine components and service parts'),
    ('Electrical', 'Electrical and ignition components'),
    ('Brakes and Cables', 'Brake parts, cables, and controls'),
    ('Body and Fittings', 'Vehicle body fittings and accessories');

INSERT IGNORE INTO suppliers (supplier_name, phone, address) VALUES
    ('Colombo Parts Supply', '+94 11 234 5678', 'Colombo, Sri Lanka'),
    ('Island Motorcycle Spares', '+94 11 345 6789', 'Colombo, Sri Lanka');

-- Create an owner account by inserting a BCrypt hash generated for your own password.
-- INSERT INTO users (username, password_hash, display_name, role)
-- VALUES ('owner', '$2a$10$REPLACE_WITH_A_REAL_BCRYPT_HASH', 'N.N Motors Owner', 'OWNER');

-- Give the application account only the permissions it needs; set DB_PASSWORD in the environment.
-- CREATE USER 'nn_motors_app'@'localhost' IDENTIFIED BY 'choose_a_password';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON nn_motors_db.* TO 'nn_motors_app'@'localhost';
