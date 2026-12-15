package lk.ijse.nnmotorsmanagementsystem.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import lk.ijse.nnmotorsmanagementsystem.db.DBConnection;
import lk.ijse.nnmotorsmanagementsystem.model.UserAccount;

public class UserDAO {

    public Optional<UserAccount> findActiveByUsername(String username) throws SQLException {
        String sql = "SELECT user_id, username, password_hash, display_name, role "
                + "FROM users WHERE username = ? AND active = TRUE";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return Optional.empty();
                }
                return Optional.of(new UserAccount(
                        result.getInt("user_id"),
                        result.getString("username"),
                        result.getString("password_hash"),
                        result.getString("display_name"),
                        result.getString("role")));
            }
        }
    }
}
