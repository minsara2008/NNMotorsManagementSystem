package lk.ijse.nnmotorsmanagementsystem.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.model.SupplierOption;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseSchema;

public class SupplierDAO {

    public List<SupplierOption> findActiveSuppliers() throws SQLException {
        List<SupplierOption> suppliers = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "suppliers");
            String phone = phoneExpression(columns, "s");
            String sql = "SELECT s.supplier_id, s.supplier_name, " + phone + " AS phone FROM suppliers s";
            String activeColumn = activeColumn(columns);
            if (activeColumn != null) {
                sql += activeColumn.equals("status")
                        ? " WHERE UPPER(s.status) = 'ACTIVE'"
                        : " WHERE s." + activeColumn + " = TRUE";
            }
            sql += " ORDER BY s.supplier_name";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    suppliers.add(new SupplierOption(results.getInt("supplier_id"),
                            results.getString("supplier_name"), results.getString("phone")));
                }
            }
        }
        return suppliers;
    }

    public void createSupplier(String supplierName, String phone) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "suppliers");
            List<String> insertColumns = new ArrayList<>();
            List<String> values = new ArrayList<>();
            insertColumns.add("supplier_name");
            values.add("?");
            if (columns.contains("contact_no")) {
                insertColumns.add("contact_no");
                values.add("?");
            }
            if (columns.contains("phone")) {
                insertColumns.add("phone");
                values.add("?");
            }
            if (columns.contains("active")) {
                insertColumns.add("active");
                values.add("TRUE");
            } else if (columns.contains("is_active")) {
                insertColumns.add("is_active");
                values.add("TRUE");
            } else if (columns.contains("status")) {
                insertColumns.add("status");
                values.add("'ACTIVE'");
            }
            String sql = "INSERT INTO suppliers (" + String.join(", ", insertColumns) + ") VALUES ("
                    + String.join(", ", values) + ")";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                statement.setString(index++, supplierName.trim());
                String normalizedPhone = nullableTrimmed(phone);
                if (columns.contains("contact_no")) {
                    statement.setString(index++, normalizedPhone);
                }
                if (columns.contains("phone")) {
                    statement.setString(index, normalizedPhone);
                }
                statement.executeUpdate();
            }
        }
    }

    public void updateSupplier(int supplierId, String supplierName, String phone) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "suppliers");
            List<String> updates = new ArrayList<>();
            updates.add("supplier_name = ?");
            if (columns.contains("contact_no")) {
                updates.add("contact_no = ?");
            }
            if (columns.contains("phone")) {
                updates.add("phone = ?");
            }
            String sql = "UPDATE suppliers SET " + String.join(", ", updates) + " WHERE supplier_id = ?";
            String activeColumn = activeColumn(columns);
            if (activeColumn != null) {
                sql += activeColumn.equals("status")
                        ? " AND UPPER(status) = 'ACTIVE'"
                        : " AND " + activeColumn + " = TRUE";
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                statement.setString(index++, supplierName.trim());
                String normalizedPhone = nullableTrimmed(phone);
                if (columns.contains("contact_no")) {
                    statement.setString(index++, normalizedPhone);
                }
                if (columns.contains("phone")) {
                    statement.setString(index++, normalizedPhone);
                }
                statement.setInt(index, supplierId);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("The supplier no longer exists.");
                }
            }
        }
    }

    public void deactivateSupplier(int supplierId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "suppliers");
            String activeColumn = activeColumn(columns);
            if (activeColumn == null) {
                try (java.sql.Statement statement = connection.createStatement()) {
                    statement.executeUpdate(
                            "ALTER TABLE suppliers ADD COLUMN active TINYINT(1) NOT NULL DEFAULT 1");
                } catch (SQLException exception) {
                    if (exception.getErrorCode() != 1060
                            || !DatabaseSchema.columns(connection, "suppliers").contains("active")) {
                        throw exception;
                    }
                }
                activeColumn = "active";
            }
            if (!DatabaseSchema.tableExists(connection, "purchases")
                    || !DatabaseSchema.columns(connection, "purchases").contains("supplier_id")) {
                throw new SQLException("Cannot check supplier purchase history: purchases.supplier_id is unavailable.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "SELECT COUNT(*) FROM purchases WHERE supplier_id = ?")) {
                statement.setInt(1, supplierId);
                try (ResultSet result = statement.executeQuery()) {
                    if (!result.next()) {
                        throw new SQLException("Supplier purchase history count was not returned.");
                    }
                    if (result.getLong(1) > 0) {
                        throw new SQLException("The supplier has purchase history and cannot be deactivated.");
                    }
                }
            }
            String inactiveValue = activeColumn.equals("status") ? "'INACTIVE'" : "FALSE";
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE suppliers SET " + activeColumn + " = " + inactiveValue
                            + " WHERE supplier_id = ? AND "
                            + (activeColumn.equals("status")
                                    ? "UPPER(status) = 'ACTIVE'" : activeColumn + " = TRUE"))) {
                statement.setInt(1, supplierId);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("The supplier no longer exists.");
                }
            }
        }
    }

    public void reactivateSupplier(int supplierId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            Set<String> columns = DatabaseSchema.columns(connection, "suppliers");
            String activeColumn = activeColumn(columns);
            if (activeColumn == null) {
                throw new SQLException("The suppliers table has no active/status column to reactivate.");
            }
            String activeValue = activeColumn.equals("status") ? "'ACTIVE'" : "TRUE";
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE suppliers SET " + activeColumn + " = " + activeValue
                            + " WHERE supplier_id = ?")) {
                statement.setInt(1, supplierId);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("The supplier no longer exists.");
                }
            }
        }
    }

    private String activeColumn(Set<String> columns) {
        if (columns.contains("active")) {
            return "active";
        }
        if (columns.contains("is_active")) {
            return "is_active";
        }
        return columns.contains("status") ? "status" : null;
    }

    private String phoneExpression(Set<String> columns, String alias) {
        boolean hasPhone = columns.contains("phone");
        boolean hasContactNo = columns.contains("contact_no");
        if (hasPhone && hasContactNo) {
            return "COALESCE(NULLIF(" + alias + ".phone, ''), " + alias + ".contact_no)";
        }
        if (hasPhone) {
            return alias + ".phone";
        }
        if (hasContactNo) {
            return alias + ".contact_no";
        }
        return "''";
    }

    private String nullableTrimmed(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
