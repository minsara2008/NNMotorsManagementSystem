package lk.ijse.nnmotorsmanagementsystem.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.model.ReportRow;
import lk.ijse.nnmotorsmanagementsystem.model.ReportType;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseSchema;

public class ReportDAO {

    public List<ReportRow> findReport(ReportType type, LocalDate from, LocalDate to) throws SQLException {
        List<ReportRow> rows = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> productColumns = type == ReportType.CURRENT_STOCK
                    ? DatabaseSchema.columns(connection, "products") : Set.of();
            Set<String> salesColumns = type == ReportType.SALES || type == ReportType.MONTHLY_SALES
                    || type == ReportType.PAYMENTS
                    ? DatabaseSchema.columns(connection, "sales") : Set.of();
            Set<String> paymentColumns = type == ReportType.PAYMENTS
                    ? DatabaseSchema.columns(connection, "payments") : Set.of();
            try (PreparedStatement statement = connection.prepareStatement(
                    sqlFor(type, productColumns, salesColumns, paymentColumns))) {
                if (type != ReportType.CURRENT_STOCK) {
                    statement.setDate(1, Date.valueOf(from));
                    statement.setDate(2, Date.valueOf(to.plusDays(1)));
                }
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        rows.add(new ReportRow(
                                results.getString("report_date"),
                                results.getString("reference"),
                                results.getString("description"),
                                results.getInt("quantity"),
                                results.getBigDecimal("amount")));
                    }
                }
            }
        }
        return rows;
    }

    private String sqlFor(ReportType type, Set<String> productColumns, Set<String> salesColumns,
            Set<String> paymentColumns) {
        return switch (type) {
            case SALES -> {
                String reference = salesColumns.contains("receipt_no")
                        ? "s.receipt_no" : "CONCAT('SALE-', s.sale_id)";
                yield "SELECT DATE_FORMAT(s.sale_date, '%Y-%m-%d') AS report_date, "
                        + reference + " AS reference, "
                        + "GROUP_CONCAT(p.product_name ORDER BY p.product_name SEPARATOR '; ') AS description, "
                        + "SUM(sd.quantity) AS quantity, s.total_amount AS amount "
                        + "FROM sales s JOIN sale_details sd ON sd.sale_id = s.sale_id "
                        + "JOIN products p ON p.product_id = sd.product_id "
                        + "WHERE " + DatabaseSchema.completedSalesCondition(salesColumns, "s")
                        + " AND s.sale_date >= ? AND s.sale_date < ? "
                        + "GROUP BY s.sale_id ORDER BY s.sale_date DESC";
            }
            case CURRENT_STOCK -> {
                String sql = "SELECT 'Current' AS report_date, "
                        + DatabaseSchema.productSkuExpression(productColumns, "p")
                        + " AS reference, p.product_name AS description, "
                        + "p.stock_qty AS quantity, p.selling_price AS amount FROM products p";
                if (productColumns.contains("active")) {
                    sql += " WHERE p.active = TRUE";
                }
                yield sql + " ORDER BY p.product_name";
            }
            case PAYMENTS -> {
                String reference = salesColumns.contains("receipt_no")
                        ? "s.receipt_no" : "CONCAT('SALE-', s.sale_id)";
                String method = paymentColumns.contains("payment_method") ? "pay.payment_method"
                        : paymentColumns.contains("method") ? "pay.method" : "'Payment'";
                String description = paymentColumns.contains("reference_no")
                        ? "CONCAT(COALESCE(" + method + ", 'Payment'), "
                        + "IF(pay.reference_no IS NULL OR pay.reference_no = '', '', "
                        + "CONCAT(' / ', pay.reference_no)))"
                        : "COALESCE(" + method + ", 'Payment')";
                yield "SELECT DATE_FORMAT(pay.payment_date, '%Y-%m-%d') AS report_date, "
                        + reference + " AS reference, " + description + " AS description, "
                        + "1 AS quantity, pay.amount AS amount FROM payments pay "
                        + "JOIN sales s ON s.sale_id = pay.sale_id "
                        + "WHERE pay.payment_date >= ? AND pay.payment_date < ? ORDER BY pay.payment_date DESC";
            }
            case MONTHLY_SALES -> "SELECT DATE_FORMAT(s.sale_date, '%Y-%m') AS report_date, "
                    + "DATE_FORMAT(s.sale_date, '%Y-%m') AS reference, 'Completed sales' AS description, "
                    + "COUNT(*) AS quantity, SUM(s.total_amount) AS amount FROM sales s "
                    + "WHERE " + DatabaseSchema.completedSalesCondition(salesColumns, "s")
                    + " AND s.sale_date >= ? AND s.sale_date < ? "
                    + "GROUP BY DATE_FORMAT(s.sale_date, '%Y-%m') ORDER BY report_date DESC";
        };
    }
}
