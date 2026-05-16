package controller;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import service.DashboardService;
import util.NavigationHelper;
import util.SessionManager;

public class ReceptionDashboardController {

    @FXML private Label patientCountLabel;
    @FXML private Label todayAppointmentLabel;
    @FXML private Label totalAppointmentLabel;
    @FXML private Label userNameLabel;
    @FXML private TabPane contentTabPane;
    
    @FXML private Button dashboardBtn;
    @FXML private Button patientsBtn;
    @FXML private Button appointmentsBtn;
    @FXML private Button logoutBtn;

    private final DashboardService dashboardService = new DashboardService();

    @FXML
    public void initialize() {
        loadStatsAsync();
        updateUserLabel();
    }

    private void loadStatsAsync() {
        Task<int[]> task = new Task<>() {
            @Override
            protected int[] call() {
                return new int[] {
                    dashboardService.getPatientCount(),
                    dashboardService.getTodayAppointmentCount(),
                    dashboardService.getAppointmentCount()
                };
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    int[] stats = getValue();
                    patientCountLabel.setText(String.valueOf(stats[0]));
                    todayAppointmentLabel.setText(String.valueOf(stats[1]));
                    totalAppointmentLabel.setText(String.valueOf(stats[2]));
                });
            }
        };

        new Thread(task).start();
    }

    private void updateUserLabel() {
        if (SessionManager.getCurrentUser() != null) {
            String username = SessionManager.getCurrentUser().getUsername();
            userNameLabel.setText(username.substring(0, 1).toUpperCase() + username.substring(1));
        }
    }

    @FXML
    private void handleDashboard() {
        setActiveButton(dashboardBtn);
    }

    @FXML
    private void handlePatients() {
        setActiveButton(patientsBtn);
        contentTabPane.getSelectionModel().select(0);
    }

    @FXML
    private void handleAppointments() {
        setActiveButton(appointmentsBtn);
        contentTabPane.getSelectionModel().select(1);
    }

    @FXML
    private void handleLogout() {
        NavigationHelper.logout(logoutBtn);
    }

    private void setActiveButton(Button activeBtn) {
        Button[] buttons = {dashboardBtn, patientsBtn, appointmentsBtn};
        for (Button btn : buttons) {
            btn.getStyleClass().remove("sidebar-button-active");
        }
        if (!activeBtn.getStyleClass().contains("sidebar-button-active")) {
            activeBtn.getStyleClass().add("sidebar-button-active");
        }
    }
}
