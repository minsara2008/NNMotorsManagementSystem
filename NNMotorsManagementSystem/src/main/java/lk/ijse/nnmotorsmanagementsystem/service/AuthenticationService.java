package lk.ijse.nnmotorsmanagementsystem.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import java.sql.SQLException;
import java.util.Optional;
import lk.ijse.nnmotorsmanagementsystem.dao.UserDAO;
import lk.ijse.nnmotorsmanagementsystem.model.AuthenticatedUser;
import lk.ijse.nnmotorsmanagementsystem.model.UserAccount;

public class AuthenticationService {

    private final UserDAO userDAO = new UserDAO();

    public Optional<AuthenticatedUser> authenticate(String username, String password) throws SQLException {
        Optional<UserAccount> account = userDAO.findActiveByUsername(username);
        if (account.isEmpty()) {
            return Optional.empty();
        }
        UserAccount user = account.get();
        boolean verified = BCrypt.verifyer()
                .verify(password.toCharArray(), user.getPasswordHash())
                .verified;
        if (!verified) {
            return Optional.empty();
        }
        return Optional.of(new AuthenticatedUser(
                user.getUserId(), user.getUsername(), user.getDisplayName(), user.getRole()));
    }
}
