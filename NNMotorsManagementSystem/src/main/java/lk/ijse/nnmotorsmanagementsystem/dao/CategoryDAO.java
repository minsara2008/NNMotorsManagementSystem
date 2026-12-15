package lk.ijse.nnmotorsmanagementsystem.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.model.CategoryOption;
import lk.ijse.nnmotorsmanagementsystem.util.DatabaseSchema;

public class CategoryDAO {

    public List<CategoryOption> findAll() throws SQLException {
        List<CategoryOption> categories = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection()) {
            var columns = DatabaseSchema.columns(connection, "categories");
            String name = DatabaseSchema.categoryNameExpression(columns, "c");
            String description = columns.contains("description") ? "c.description" : "''";
            String sql = "SELECT c.category_id, " + name + " AS category_name, "
                    + description + " AS description FROM categories c ORDER BY category_name";
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    categories.add(new CategoryOption(results.getInt("category_id"),
                            results.getString("category_name"), results.getString("description")));
                }
            }
        }
        return categories;
    }

    public List<CategoryOption> findActiveCategories() throws SQLException {
        return findAll();
    }

    public void createCategory(String name, String description) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            var columns = DatabaseSchema.columns(connection, "categories");
            List<String> insertColumns = new ArrayList<>();
            if (columns.contains("category_name")) {
                insertColumns.add("category_name");
            }
            if (columns.contains("name")) {
                insertColumns.add("name");
            }
            if (columns.contains("description")) {
                insertColumns.add("description");
            }
            if (insertColumns.isEmpty()) {
                throw new SQLException("The categories table has no supported name column.");
            }
            String sql = "INSERT INTO categories (" + String.join(", ", insertColumns) + ") VALUES ("
                    + String.join(", ", java.util.Collections.nCopies(insertColumns.size(), "?")) + ")";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                for (String column : insertColumns) {
                    statement.setString(index++, "description".equals(column)
                            ? nullableTrimmed(description) : name.trim());
                }
                statement.executeUpdate();
            }
        }
    }

    public void renameCategory(int categoryId, String name, String description) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            var columns = DatabaseSchema.columns(connection, "categories");
            List<String> updates = new ArrayList<>();
            if (columns.contains("category_name")) {
                updates.add("category_name = ?");
            }
            if (columns.contains("name")) {
                updates.add("name = ?");
            }
            if (columns.contains("description")) {
                updates.add("description = ?");
            }
            if (updates.isEmpty()) {
                throw new SQLException("The categories table has no supported columns to update.");
            }
            String sql = "UPDATE categories SET " + String.join(", ", updates) + " WHERE category_id = ?";
            if (columns.contains("active")) {
                sql += " AND active = TRUE";
            }
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                int index = 1;
                if (columns.contains("category_name")) {
                    statement.setString(index++, name.trim());
                }
                if (columns.contains("name")) {
                    statement.setString(index++, name.trim());
                }
                if (columns.contains("description")) {
                    statement.setString(index++, nullableTrimmed(description));
                }
                statement.setInt(index, categoryId);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("The category no longer exists.");
                }
            }
        }
    }

    public void deactivateCategory(int categoryId) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            if (!DatabaseSchema.columns(connection, "categories").contains("active")) {
                throw new SQLException("The categories table does not support deactivation; add an active column first.");
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE categories SET active = FALSE WHERE category_id = ? AND active = TRUE")) {
            statement.setInt(1, categoryId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("The category no longer exists.");
            }
            }
        }
    }

    private String nullableTrimmed(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
