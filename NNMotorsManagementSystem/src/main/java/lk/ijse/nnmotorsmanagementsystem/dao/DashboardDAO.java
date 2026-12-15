package lk.ijse.nnmotorsmanagementsystem.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.model.DashboardSnapshot;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseSchema;

public class DashboardDAO {

    public DashboardSnapshot loadSnapshot() throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            var productColumns = DatabaseSchema.columns(connection, "products");
            var salesColumns = DatabaseSchema.columns(connection, "sales");
            boolean hasActive = productColumns.contains("active");
            String productFilter = hasActive ? " WHERE active = TRUE" : "";
            String salesToday = "0";
            String revenueToday = "0";
            if (salesColumns.contains("sale_date")) {
                String salesFilter = DatabaseSchema.completedSalesCondition(salesColumns, "s")
                        + " AND s.sale_date >= CURRENT_DATE "
                        + "AND s.sale_date < CURRENT_DATE + INTERVAL 1 DAY";
                salesToday = "(SELECT COUNT(*) FROM sales s WHERE " + salesFilter + ")";
                if (salesColumns.contains("total_amount")) {
                    revenueToday = "(SELECT COALESCE(SUM(s.total_amount), 0) FROM sales s WHERE "
                            + salesFilter + ")";
                }
            }
            String sql = "SELECT "
                    + "(SELECT COUNT(*) FROM products" + productFilter + ") AS active_products, "
                    + salesToday + " AS sales_today, "
                    + revenueToday + " AS revenue_today";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Dashboard totals were not returned.");
                }
                return new DashboardSnapshot(
                        result.getInt("active_products"),
                        result.getInt("sales_today"),
                        result.getBigDecimal("revenue_today"));
            }
        }
    }
}
