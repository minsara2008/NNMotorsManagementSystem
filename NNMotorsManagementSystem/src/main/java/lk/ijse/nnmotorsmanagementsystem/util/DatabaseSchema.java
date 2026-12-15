package lk.ijse.nnmotorsmanagementsystem.util;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class DatabaseSchema {

    private DatabaseSchema() {
    }

    public static Set<String> columns(Connection connection, String table) throws SQLException {
        Set<String> columns = new HashSet<>();
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet results = metadata.getColumns(connection.getCatalog(), null, table, null)) {
            while (results.next()) {
                columns.add(results.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
            }
        }
        return columns;
    }

    public static boolean tableExists(Connection connection, String table) throws SQLException {
        DatabaseMetaData metadata = connection.getMetaData();
        try (ResultSet results = metadata.getTables(connection.getCatalog(), null, table, new String[]{"TABLE"})) {
            return results.next();
        }
    }

    public static String categoryNameExpression(Set<String> columns, String alias) {
        boolean categoryName = columns.contains("category_name");
        boolean name = columns.contains("name");
        if (categoryName && name) {
            return "COALESCE(NULLIF(" + alias + ".category_name, ''), " + alias + ".name)";
        }
        if (categoryName) {
            return alias + ".category_name";
        }
        if (name) {
            return alias + ".name";
        }
        return "'(Unnamed category)'";
    }

    public static String productSkuExpression(Set<String> columns, String alias) {
        return columns.contains("sku")
                ? "COALESCE(NULLIF(" + alias + ".sku, ''), CONCAT('PART-', " + alias + ".product_id))"
                : "CONCAT('PART-', " + alias + ".product_id)";
    }

    public static String completedSalesCondition(Set<String> columns, String alias) {
        return columns.contains("status") ? alias + ".status = 'COMPLETED'" : "1 = 1";
    }

    public static void insertStockMovement(Connection connection, int productId, int userId,
            String movementType, int quantityChange, Long purchaseId, Long saleId, String note)
            throws SQLException {
        Set<String> columns = columns(connection, "stock_movements");
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("product_id", productId);
        putFirstPresent(columns, values, movementType, "movement_type", "type");
        putFirstPresent(columns, values, quantityChange, "quantity_change", "quantity");
        putFirstPresent(columns, values, userId, "changed_by", "user_id", "actor_id", "created_by");
        if (purchaseId != null && columns.contains("purchase_id")) {
            values.put("purchase_id", purchaseId);
        }
        if (saleId != null && columns.contains("sale_id")) {
            values.put("sale_id", saleId);
        }
        if (columns.contains("note")) {
            values.put("note", note);
        }
        putFirstPresent(columns, values, new Timestamp(System.currentTimeMillis()),
                "movement_date", "created_at");
        insertAvailableColumns(connection, "stock_movements", values, false);
    }

    private static void putFirstPresent(Set<String> columns, Map<String, Object> values,
            Object value, String... candidates) {
        for (String candidate : candidates) {
            if (columns.contains(candidate)) {
                values.put(candidate, value);
                return;
            }
        }
    }

    public static long insertAvailableColumns(Connection connection, String table,
            Map<String, Object> requestedValues, boolean generatedKey) throws SQLException {
        Set<String> columns = columns(connection, table);
        List<String> names = new ArrayList<>();
        List<Object> values = new ArrayList<>();
        for (Map.Entry<String, Object> entry : requestedValues.entrySet()) {
            if (columns.contains(entry.getKey())) {
                names.add(entry.getKey());
                values.add(entry.getValue());
            }
        }
        if (names.isEmpty()) {
            throw new SQLException("No compatible columns were found for inserting into " + table + ".");
        }
        String placeholders = String.join(", ", java.util.Collections.nCopies(names.size(), "?"));
        String sql = "INSERT INTO " + table + " (" + String.join(", ", names)
                + ") VALUES (" + placeholders + ")";
        int flags = generatedKey ? java.sql.Statement.RETURN_GENERATED_KEYS : java.sql.Statement.NO_GENERATED_KEYS;
        try (PreparedStatement statement = connection.prepareStatement(sql, flags)) {
            for (int index = 0; index < values.size(); index++) {
                statement.setObject(index + 1, values.get(index));
            }
            statement.executeUpdate();
            if (generatedKey) {
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getLong(1);
                    }
                    throw new SQLException("The " + table + " record could not be created.");
                }
            }
        }
        return -1;
    }
}
