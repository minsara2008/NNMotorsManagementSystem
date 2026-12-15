-- Run this MySQL client script from the project root:
-- mysql -u root -p < sql/fix_schema.sql
--
-- This compatibility migration only alters products, suppliers and categories.
-- It does not modify users, users.user_id, sales, or any sales foreign key.
USE nn_motors_db;

-- Add optional product fields without rebuilding or dropping the existing table.
SET @migration_sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'products' AND COLUMN_NAME = 'sku') = 0,
    'ALTER TABLE products ADD COLUMN sku VARCHAR(40) NULL', 'SELECT 1');
PREPARE schema_migration FROM @migration_sql;
EXECUTE schema_migration;
DEALLOCATE PREPARE schema_migration;

SET @migration_sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'products' AND COLUMN_NAME = 'description') = 0,
    'ALTER TABLE products ADD COLUMN description VARCHAR(255) NULL', 'SELECT 1');
PREPARE schema_migration FROM @migration_sql;
EXECUTE schema_migration;
DEALLOCATE PREPARE schema_migration;

SET @migration_sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'products' AND COLUMN_NAME = 'active') = 0,
    'ALTER TABLE products ADD COLUMN active TINYINT(1) NOT NULL DEFAULT 1', 'SELECT 1');
PREPARE schema_migration FROM @migration_sql;
EXECUTE schema_migration;
DEALLOCATE PREPARE schema_migration;

-- Give existing rows a stable display SKU without changing product IDs or stock.
UPDATE products
SET sku = CONCAT('PART-', LPAD(product_id, 8, '0'))
WHERE sku IS NULL OR TRIM(sku) = '';

-- Support the existing supplier schema where phone/contact_no naming differs.
SET @migration_sql = IF((SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'suppliers' AND COLUMN_NAME = 'active') = 0,
    'ALTER TABLE suppliers ADD COLUMN active TINYINT(1) NOT NULL DEFAULT 1', 'SELECT 1');
PREPARE schema_migration FROM @migration_sql;
EXECUTE schema_migration;
DEALLOCATE PREPARE schema_migration;

-- Keep both category-name variants aligned where both columns are present.
SET @category_name_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'categories' AND COLUMN_NAME = 'category_name');
SET @category_legacy_name_exists = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'categories' AND COLUMN_NAME = 'name');
SET @migration_sql = IF(@category_name_exists = 0,
    'ALTER TABLE categories ADD COLUMN category_name VARCHAR(100) NULL', 'SELECT 1');
PREPARE schema_migration FROM @migration_sql;
EXECUTE schema_migration;
DEALLOCATE PREPARE schema_migration;
SET @migration_sql = IF(@category_legacy_name_exists = 1,
    'UPDATE categories SET category_name = name WHERE category_name IS NULL OR TRIM(category_name) = ''''',
    'SELECT 1');
PREPARE schema_migration FROM @migration_sql;
EXECUTE schema_migration;
DEALLOCATE PREPARE schema_migration;

-- Read-only checks that the protected user key and sales foreign key remain intact.
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'nn_motors_db'
  AND TABLE_NAME = 'users'
  AND COLUMN_NAME IN ('user_id', 'username', 'password_hash', 'display_name', 'role', 'active');

SELECT TABLE_NAME, CONSTRAINT_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
FROM information_schema.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = 'nn_motors_db'
  AND TABLE_NAME = 'sales'
  AND REFERENCED_TABLE_NAME = 'users';
