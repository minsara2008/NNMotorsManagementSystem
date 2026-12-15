package lk.ijse.nnmotorsmanagementsystem.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.model.SaleResult;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseSchema;
import lk.ijse.nnmotorsmanagementsystem.util.SessionContext;

public class SaleService {

    public SaleResult recordSale(int productId, int quantity, String paymentMethod) throws SQLException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if (!"CASH".equals(paymentMethod) && !"CARD".equals(paymentMethod)) {
            throw new IllegalArgumentException("Choose cash or card as the payment method.");
        }

        int userId = SessionContext.current().getUserId();
        try (Connection connection = DBConnection.getConnection()) {
            boolean hasActive = DatabaseSchema.columns(connection, "products").contains("active");
            connection.setAutoCommit(false);
            try {
                String productName;
                BigDecimal unitPrice;
                int currentStock;
                String productQuery = "SELECT product_name, selling_price, stock_qty FROM products "
                        + "WHERE product_id = ?";
                if (hasActive) {
                    productQuery += " AND active = TRUE";
                }
                productQuery += " FOR UPDATE";
                try (PreparedStatement statement = connection.prepareStatement(productQuery)) {
                    statement.setInt(1, productId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("The selected spare part is no longer available.");
                        }
                        productName = result.getString("product_name");
                        unitPrice = result.getBigDecimal("selling_price");
                        currentStock = result.getInt("stock_qty");
                    }
                }
                if (currentStock < quantity) {
                    throw new SQLException("Only " + currentStock + " unit(s) are currently in stock.");
                }

                int remainingStock = currentStock - quantity;
                BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(quantity));
                String receiptNo = "NN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
                long saleId = insertSale(connection, userId, receiptNo, total);
                insertSaleDetail(connection, saleId, productId, quantity, unitPrice);
                updateStock(connection, productId, quantity);
                insertMovement(connection, productId, userId, saleId, quantity);
                insertPayment(connection, saleId, userId, paymentMethod, total);
                int threshold = readThreshold(connection);
                connection.commit();
                return new SaleResult(receiptNo, productName, remainingStock, threshold, total);
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private long insertSale(Connection connection, int userId, String receiptNo, BigDecimal total) throws SQLException {
        Set<String> columns = DatabaseSchema.columns(connection, "sales");
        if (!columns.contains("total_amount")) {
            throw new SQLException("The sales table is missing total_amount.");
        }
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("total_amount", total);
        addFirstPresent(columns, values, userId, "sold_by", "user_id", "created_by");
        addFirstPresent(columns, values, receiptNo, "receipt_no", "reference_no");
        addFirstPresent(columns, values, new Timestamp(System.currentTimeMillis()),
                "sale_date", "created_at");
        if (columns.contains("status")) {
            values.put("status", "COMPLETED");
        }
        return DatabaseSchema.insertAvailableColumns(connection, "sales", values, true);
    }

    private void insertSaleDetail(Connection connection, long saleId, int productId,
            int quantity, BigDecimal unitPrice) throws SQLException {
        String sql = "INSERT INTO sale_details (sale_id, product_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, saleId);
            statement.setInt(2, productId);
            statement.setInt(3, quantity);
            statement.setBigDecimal(4, unitPrice);
            statement.executeUpdate();
        }
    }

    private void updateStock(Connection connection, int productId, int quantity) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE products SET stock_qty = stock_qty - ? WHERE product_id = ? AND stock_qty >= ?")) {
            statement.setInt(1, quantity);
            statement.setInt(2, productId);
            statement.setInt(3, quantity);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Stock changed while recording the sale. Please try again.");
            }
        }
    }

    private void insertMovement(Connection connection, int productId, int userId,
            long saleId, int quantity) throws SQLException {
        DatabaseSchema.insertStockMovement(connection, productId, userId,
                "SALE", -quantity, null, saleId, null);
    }

    private void insertPayment(Connection connection, long saleId, int userId,
            String paymentMethod, BigDecimal total) throws SQLException {
        Set<String> columns = DatabaseSchema.columns(connection, "payments");
        if (!columns.contains("sale_id") || !columns.contains("amount")) {
            throw new SQLException("The payments table is missing sale_id or amount.");
        }
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("sale_id", saleId);
        values.put("amount", total);
        addFirstPresent(columns, values, userId, "received_by", "user_id", "created_by");
        addFirstPresent(columns, values, paymentMethod, "payment_method", "method");
        addFirstPresent(columns, values, new Timestamp(System.currentTimeMillis()),
                "payment_date", "created_at");
        if (columns.contains("reference_no")) {
            values.put("reference_no", null);
        }
        DatabaseSchema.insertAvailableColumns(connection, "payments", values, false);
    }

    private void addFirstPresent(Set<String> columns, Map<String, Object> values,
            Object value, String... candidates) {
        for (String candidate : candidates) {
            if (columns.contains(candidate)) {
                values.put(candidate, value);
                return;
            }
        }
    }

    private int readThreshold(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT threshold_qty FROM low_stock_setting WHERE setting_id = 1");
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new SQLException("Low-stock setting is missing from the database.");
            }
            return result.getInt("threshold_qty");
        }
    }
}
