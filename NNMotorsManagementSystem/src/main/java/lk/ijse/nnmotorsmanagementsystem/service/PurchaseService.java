package lk.ijse.nnmotorsmanagementsystem.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseSchema;
import lk.ijse.nnmotorsmanagementsystem.util.SessionContext;

public class PurchaseService {

    public int receiveStock(int supplierId, int productId, int quantity,
            BigDecimal unitCost, String invoiceNo, String notes) throws SQLException {
        if (quantity <= 0 || unitCost == null || unitCost.signum() < 0) {
            throw new IllegalArgumentException("Quantity must be positive and cost cannot be negative.");
        }
        int userId = SessionContext.current().getUserId();
        BigDecimal total = unitCost.multiply(BigDecimal.valueOf(quantity));
        String invoice = invoiceNo == null || invoiceNo.isBlank() ? null : invoiceNo.trim();
        try (Connection connection = DBConnection.getConnection()) {
            boolean hasActive = DatabaseSchema.columns(connection, "products").contains("active");
            connection.setAutoCommit(false);
            try {
                String productQuery = "SELECT stock_qty FROM products WHERE product_id = ?";
                if (hasActive) {
                    productQuery += " AND active = TRUE";
                }
                productQuery += " FOR UPDATE";
                int currentStock;
                try (PreparedStatement statement = connection.prepareStatement(productQuery)) {
                    statement.setInt(1, productId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new SQLException("The selected spare part is unavailable.");
                        }
                        currentStock = result.getInt("stock_qty");
                    }
                }

                long purchaseId = insertPurchase(connection, supplierId, userId, invoice,
                        notes == null || notes.isBlank() ? null : notes.trim(), total);

                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO purchase_details (purchase_id, product_id, quantity, unit_cost) VALUES (?, ?, ?, ?)")) {
                    statement.setLong(1, purchaseId);
                    statement.setInt(2, productId);
                    statement.setInt(3, quantity);
                    statement.setBigDecimal(4, unitCost);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE products SET stock_qty = stock_qty + ?, cost_price = ? WHERE product_id = ?")) {
                    statement.setInt(1, quantity);
                    statement.setBigDecimal(2, unitCost);
                    statement.setInt(3, productId);
                    statement.executeUpdate();
                }
                DatabaseSchema.insertStockMovement(connection, productId, userId,
                        "PURCHASE", quantity, purchaseId, null, null);
                connection.commit();
                return currentStock + quantity;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private long insertPurchase(Connection connection, int supplierId, int userId,
            String invoice, String notes, BigDecimal total) throws SQLException {
        Set<String> columns = DatabaseSchema.columns(connection, "purchases");
        if (!columns.contains("supplier_id") || !columns.contains("total_amount")) {
            throw new SQLException("The purchases table is missing supplier_id or total_amount.");
        }
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("supplier_id", supplierId);
        values.put("total_amount", total);
        addFirstPresent(columns, values, userId, "received_by", "user_id", "created_by");
        addFirstPresent(columns, values, Date.valueOf(LocalDate.now()), "purchase_date", "created_at");
        addFirstPresent(columns, values, invoice, "invoice_no", "invoice_number");
        if (columns.contains("notes")) {
            values.put("notes", notes);
        }
        return DatabaseSchema.insertAvailableColumns(connection, "purchases", values, true);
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
}
