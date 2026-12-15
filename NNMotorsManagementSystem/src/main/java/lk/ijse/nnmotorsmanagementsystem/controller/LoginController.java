package lk.ijse.nnmotorsmanagementsystem.controller;

import java.sql.SQLException;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import lk.ijse.nnmotorsmanagementsystem.model.AuthenticatedUser;
import lk.ijse.nnmotorsmanagementsystem.service.AuthenticationService;
import lk.ijse.nnmotorsmanagementsystem.util.SceneNavigator;
import lk.ijse.nnmotorsmanagementsystem.util.SessionContext;
import lk.ijse.nnmotorsmanagementsystem.util.ThemeManager;

public class LoginController {

    private static final Logger logger = Logger.getLogger(LoginController.class.getName());
    private final AuthenticationService authenticationService = new AuthenticationService();

    @FXML
    private TextField txtUsername;

    @FXML
    private PasswordField txtPassword;

    @FXML
    private void handleLogin(ActionEvent event) {

        String username = txtUsername.getText().trim();
        String password = txtPassword.getText();

        if (username.isEmpty() || password.isEmpty()) {
            show(Alert.AlertType.WARNING, "Please enter username and password.");
            return;
        }

        try {
            Optional<AuthenticatedUser> authenticated = authenticationService.authenticate(username, password);
            if (authenticated.isPresent()) {
                AuthenticatedUser user = authenticated.get();
                SessionContext.start(user.getUserId(), user.getUsername(), user.getDisplayName(), user.getRole());
                SceneNavigator.show(event, "/Dashboard.fxml");
            } else {
                show(Alert.AlertType.ERROR, "Invalid username or password.");
            }

        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Database error during login", e);
            show(Alert.AlertType.ERROR, "A database error occurred. Please try again later.");
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Unexpected error during login", e);
            show(Alert.AlertType.ERROR, "An unexpected error occurred.");
        } finally {
            txtPassword.clear();
        }
    }

    @FXML
    private void toggleTheme(ActionEvent event) {
        Node source = (Node) event.getSource();
        Scene scene = source.getScene();
        ThemeManager.toggle(scene);
    }

    private void show(Alert.AlertType type, String message) {
        new Alert(type, message).showAndWait();
    }
}