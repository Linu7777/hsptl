package util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;

public class NavigationHelper {

    public static void navigateTo(Button sourceButton, String fxmlPath) {
        try {
            Parent root = FXMLLoader.load(NavigationHelper.class.getResource(fxmlPath));
            Stage stage = (Stage) sourceButton.getScene().getWindow();
            stage.setScene(new Scene(root));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void logout(Button sourceButton) {
        SessionManager.logout();
        navigateTo(sourceButton, "/view/LoginView.fxml");
    }
}
