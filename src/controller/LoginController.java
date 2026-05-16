package controller;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import model.User;
import service.AuthService;
import util.SessionManager;

import java.util.Optional;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private HBox errorBox;
    @FXML private Button loginButton;

    private final AuthService authService = new AuthService();

    @FXML
    public void initialize() {
        // Enter key to login
        passwordField.setOnAction(e -> handleLogin());
        usernameField.setOnAction(e -> passwordField.requestFocus());
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        // Validation
        if (username.isEmpty()) {
            showError("Please enter your username");
            usernameField.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            showError("Please enter your password");
            passwordField.requestFocus();
            return;
        }

        // Disable button and show loading
        loginButton.setDisable(true);
        loginButton.setText("Signing in...");
        hideError();

        Task<Optional<User>> loginTask = new Task<>() {
            @Override
            protected Optional<User> call() {
                return authService.login(username, password);
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    Optional<User> userOpt = getValue();
                    if (userOpt.isPresent()) {
                        User user = userOpt.get();
                        SessionManager.setCurrentUser(user);
                        redirectToDashboard(user.getRole());
                    } else {
                        showError("Invalid username or password");
                        resetButton();
                        passwordField.clear();
                        passwordField.requestFocus();
                    }
                });
            }

            @Override
            protected void failed() {
                Platform.runLater(() -> {
                    showError("Connection error. Please try again.");
                    resetButton();
                });
            }
        };

        new Thread(loginTask).start();
    }

    private void redirectToDashboard(User.Role role) {
        try {
            String fxmlFile = switch (role) {
                case ADMIN -> "/view/AdminDashboard.fxml";
                case DOCTOR, NURSE, LAB_TECHNICIAN, PHARMACIST, BILLING_OFFICER -> "/view/OperationsDashboard.fxml";
                case RECEPTIONIST -> "/view/ReceptionDashboard.fxml";
            };
            Parent root = FXMLLoader.load(getClass().getResource(fxmlFile));
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.centerOnScreen();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Failed to load dashboard");
            resetButton();
        }
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorBox.setVisible(true);
        errorBox.setManaged(true);
    }

    private void hideError() {
        errorBox.setVisible(false);
        errorBox.setManaged(false);
    }

    private void resetButton() {
        loginButton.setDisable(false);
        loginButton.setText("Sign In");
    }
}
