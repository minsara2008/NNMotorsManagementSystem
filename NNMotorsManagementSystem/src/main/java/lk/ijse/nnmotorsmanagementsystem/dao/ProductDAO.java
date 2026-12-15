package lk.ijse.nnmotorsmanagementsystem.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.model.CategoryOption;
import lk.ijse.nnmotorsmanagementsystem.model.LowStockProduct;
import lk.ijse.nnmotorsmanagementsystem.model.Product;
import lk.ijse.nnmotorsmanagementsystem.model.SellableProduct;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseSchema;
import lk.ijse.nnmotorsmanagementsystem.util.SessionContext;

public class ProductDAO {

    public List<CategoryOption> findCategories() throws SQLException {
        return new CategoryDAO().findAll();
    }

    public List<Product> searchProducts(String searchText, int categoryId, String vehicleType) throws SQLException {
        String term = searchText == null ? "" : searchText.trim();
        String pattern = "%" + term + "%";
        List<Product> products = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "products");
            String sku = DatabaseSchema.productSkuExpression(columns, "p");
            String description = columns.contains("description") ? "p.description" : "NULL";
            String categoryName = DatabaseSchema.categoryNameExpression(
                    DatabaseSchema.columns(connection, "categories"), "c");
            String sql = "SELECT p.product_id, " + sku + " AS sku, p.product_name, "
                    + description + " AS description, " + categoryName + " AS category_name, "
                    + "c.category_id, p.vehicle_type, p.cost_price, p.selling_price, p.stock_qty "
                    + "FROM products p JOIN categories c ON c.category_id = p.category_id "
                    + "WHERE (? = '' OR p.product_name LIKE ? OR " + sku + " LIKE ?) "
                    + "AND (? = 0 OR p.category_id = ?) AND (? = 'ALL' OR p.vehicle_type = ?)";
            if (columns.contains("active")) {
                sql += " AND p.active = TRUE";
            }
            sql += " ORDER BY p.product_name";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, term);
                statement.setString(2, pattern);
                statement.setString(3, pattern);
                statement.setInt(4, categoryId);
                statement.setInt(5, categoryId);
                statement.setString(6, vehicleType);
                statement.setString(7, vehicleType);
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        products.add(new Product(
                                results.getInt("product_id"),
                                results.getString("sku"),
                                results.getString("product_name"),
                                results.getString("description"),
                                results.getString("category_name"),
                                results.getInt("category_id"),
                                results.getString("vehicle_type"),
                                results.getBigDecimal("cost_price"),
                                results.getBigDecimal("selling_price"),
                                results.getInt("stock_qty")));
                    }
                }
            }
        }
        return products;
    }

    public int createProduct(String sku, String name, int categoryId, String vehicleType,
            String description, BigDecimal costPrice, BigDecimal sellingPrice, int openingQty) throws SQLException {
        int userId = SessionContext.current().getUserId();
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "products");
            List<String> insertColumns = new ArrayList<>();
            List<Object> values = new ArrayList<>();
            addIfPresent(columns, insertColumns, values, "sku", sku);
            insertColumns.add("product_name");
            values.add(name);
            insertColumns.add("category_id");
            values.add(categoryId);
            insertColumns.add("vehicle_type");
            values.add(vehicleType);
            addIfPresent(columns, insertColumns, values, "description", description);
            insertColumns.add("cost_price");
            values.add(costPrice);
            insertColumns.add("selling_price");
            values.add(sellingPrice);
            insertColumns.add("stock_qty");
            values.add(openingQty);
            addIfPresent(columns, insertColumns, values, "active", true);

            String sql = "INSERT INTO products (" + String.join(", ", insertColumns) + ") VALUES ("
                    + String.join(", ", java.util.Collections.nCopies(insertColumns.size(), "?")) + ")";
            connection.setAutoCommit(false);
            try {
                int productId;
                try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    bind(statement, values);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("The spare part could not be created.");
                        }
                        productId = keys.getInt(1);
                    }
                }
                if (openingQty > 0 && DatabaseSchema.tableExists(connection, "stock_movements")) {
                    DatabaseSchema.insertStockMovement(connection, productId, userId,
                            "OPENING", openingQty, null, null, "Initial stock");
                }
                connection.commit();
                return productId;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void updateProduct(int productId, String sku, String name, int categoryId,
            String vehicleType, String description, BigDecimal costPrice, BigDecimal sellingPrice) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "products");
            List<String> updates = new ArrayList<>();
            List<Object> values = new ArrayList<>();
            addUpdateIfPresent(columns, updates, values, "sku", sku);
            updates.add("product_name = ?");
            values.add(name);
            updates.add("category_id = ?");
            values.add(categoryId);
            updates.add("vehicle_type = ?");
            values.add(vehicleType);
            addUpdateIfPresent(columns, updates, values, "description", description);
            updates.add("cost_price = ?");
            values.add(costPrice);
            updates.add("selling_price = ?");
            values.add(sellingPrice);
            String sql = "UPDATE products SET " + String.join(", ", updates) + " WHERE product_id = ?";
            if (columns.contains("active")) {
                sql += " AND active = TRUE";
            }
            values.add(productId);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                bind(statement, values);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("The selected spare part no longer exists.");
                }
            }
        }
    }

    public void deactivateProduct(int productId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "products");
            String activeColumn;
            if (columns.contains("active")) {
                activeColumn = "active";
            } else {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate(
                            "ALTER TABLE products ADD COLUMN active TINYINT(1) NOT NULL DEFAULT 1");
                } catch (SQLException exception) {
                    if (exception.getErrorCode() != 1060
                            || !DatabaseSchema.columns(connection, "products").contains("active")) {
                        throw exception;
                    }
                }
                activeColumn = "active";
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE products SET " + activeColumn + " = 0 WHERE product_id = ?")) {
                statement.setInt(1, productId);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("The selected spare part no longer exists.");
                }
            }
        }
    }

    public List<SellableProduct> findSellableProducts() throws SQLException {
        List<SellableProduct> products = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "products");
            String sku = DatabaseSchema.productSkuExpression(columns, "p");
            String sql = "SELECT p.product_id, " + sku + " AS sku, p.product_name, "
                    + "p.selling_price, p.stock_qty FROM products p WHERE p.stock_qty > 0";
            if (columns.contains("active")) {
                sql += " AND p.active = TRUE";
            }
            sql += " ORDER BY p.product_name";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    products.add(new SellableProduct(
                            results.getInt("product_id"),
                            results.getString("sku"),
                            results.getString("product_name"),
                            results.getBigDecimal("selling_price"),
                            results.getInt("stock_qty")));
                }
            }
        }
        return products;
    }

    public List<LowStockProduct> findLowStockProducts() throws SQLException {
        List<LowStockProduct> products = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "products");
            String sku = DatabaseSchema.productSkuExpression(columns, "p");
            String sql = "SELECT " + sku + " AS sku, p.product_name, p.stock_qty, s.threshold_qty "
                    + "FROM products p JOIN low_stock_setting s ON s.setting_id = 1 "
                    + "WHERE p.stock_qty <= s.threshold_qty";
            if (columns.contains("active")) {
                sql += " AND p.active = TRUE";
            }
            sql += " ORDER BY p.stock_qty ASC, p.product_name ASC";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    products.add(new LowStockProduct(
                            results.getString("sku"),
                            results.getString("product_name"),
                            results.getInt("stock_qty"),
                            results.getInt("threshold_qty")));
                }
            }
        }
        return products;
    }

    private void addIfPresent(Set<String> columns, List<String> names, List<Object> values,
            String column, Object value) {
        if (columns.contains(column)) {
            names.add(column);
            values.add(value);
        }
    }

    private void addUpdateIfPresent(Set<String> columns, List<String> updates, List<Object> values,
            String column, Object value) {
        if (columns.contains(column)) {
            updates.add(column + " = ?");
            values.add(value);
        }
    }

    private void bind(PreparedStatement statement, List<Object> values) throws SQLException {
        for (int index = 0; index < values.size(); index++) {
            statement.setObject(index + 1, values.get(index));
        }
    }
}
