package lk.ijse.nnmotorsmanagementsystem.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.model.WeekdayStockReportRow;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseSchema;

public class StockReportDAO {

    public List<WeekdayStockReportRow> findMondayToFriday(LocalDate monday) throws SQLException {
        if (monday.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new IllegalArgumentException("The report period must start on a Monday.");
        }
        LocalDate saturday = monday.plusDays(5);
        Date start = Date.valueOf(monday);
        Date end = Date.valueOf(saturday);
        List<WeekdayStockReportRow> rows = new ArrayList<>();

        try (Connection connection = DBConnection.getConnection()) {
            Set<String> productColumns = DatabaseSchema.columns(connection, "products");
            Set<String> movementColumns = DatabaseSchema.columns(connection, "stock_movements");
            String sql = weekdayReportSql(productColumns, movementColumns);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setDate(1, start);
                statement.setDate(2, start);
                statement.setDate(3, end);
                statement.setDate(4, start);
                statement.setDate(5, end);
                statement.setDate(6, end);
                try (ResultSet results = statement.executeQuery()) {
                    while (results.next()) {
                        rows.add(new WeekdayStockReportRow(
                                results.getString("sku"),
                                results.getString("product_name"),
                                results.getInt("starting_qty"),
                                results.getInt("purchased_qty"),
                                results.getInt("sold_qty"),
                                results.getInt("remaining_qty"),
                                results.getInt("threshold_qty")));
                    }
                }
            }
        }
        return rows;
    }

    private String weekdayReportSql(Set<String> productColumns, Set<String> movementColumns) {
        String movementType = movementColumns.contains("movement_type")
                ? "movement_type" : "type";
        String quantity = movementColumns.contains("quantity_change")
                ? "quantity_change" : "quantity";
        String movementDate = movementColumns.contains("movement_date")
                ? "movement_date" : "created_at";
        String sql = "WITH movement_summary AS ("
                + "SELECT product_id, "
                + "SUM(CASE WHEN " + movementDate + " < ? THEN " + quantity + " ELSE 0 END) AS starting_qty, "
                + "SUM(CASE WHEN " + movementType + " = 'PURCHASE' AND " + movementDate + " >= ? "
                + "AND " + movementDate + " < ? THEN " + quantity + " ELSE 0 END) AS purchased_qty, "
                + "SUM(CASE WHEN " + movementType + " = 'SALE' AND " + movementDate + " >= ? "
                + "AND " + movementDate + " < ? THEN -" + quantity + " ELSE 0 END) AS sold_qty, "
                + "SUM(CASE WHEN " + movementDate + " < ? THEN " + quantity + " ELSE 0 END) AS remaining_qty "
                + "FROM stock_movements GROUP BY product_id) "
                + "SELECT " + DatabaseSchema.productSkuExpression(productColumns, "p")
                + " AS sku, p.product_name, COALESCE(m.starting_qty, 0) AS starting_qty, "
                + "COALESCE(m.purchased_qty, 0) AS purchased_qty, COALESCE(m.sold_qty, 0) AS sold_qty, "
                + "COALESCE(m.remaining_qty, 0) AS remaining_qty, s.threshold_qty "
                + "FROM products p LEFT JOIN movement_summary m ON m.product_id = p.product_id "
                + "CROSS JOIN low_stock_setting s";
        if (productColumns.contains("active")) {
            sql += " WHERE p.active = TRUE";
        }
        return sql + " ORDER BY sold_qty DESC, remaining_qty ASC, p.product_name ASC";
    }
}
