package controller;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.layout.StackPane;
import service.DashboardService;
import util.NavigationHelper;
import util.SessionManager;

public class AdminDashboardController {

    @FXML private Label doctorCountLabel;
    @FXML private Label departmentCountLabel;
    @FXML private Label appointmentCountLabel;
    @FXML private Label patientCountLabel;
    @FXML private Label userNameLabel;
    
    @FXML private TabPane contentTabPane;
    @FXML private StackPane contentArea;
    
    @FXML private Button dashboardBtn;
    @FXML private Button doctorsBtn;
    @FXML private Button patientsBtn;
    @FXML private Button appointmentsBtn;
    @FXML private Button departmentsBtn;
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
                    dashboardService.getDoctorCount(),
                    dashboardService.getPatientCount(),
                    dashboardService.getAppointmentCount(),
                    dashboardService.getDepartmentCount()
                };
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    int[] stats = getValue();
                    doctorCountLabel.setText(String.valueOf(stats[0]));
                    patientCountLabel.setText(String.valueOf(stats[1]));
                    appointmentCountLabel.setText(String.valueOf(stats[2]));
                    departmentCountLabel.setText(String.valueOf(stats[3]));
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
    private void handleRefreshStats() {
        loadStatsAsync();
    }

    @FXML
    private void handleDashboard() {
        setActiveButton(dashboardBtn);
        contentTabPane.getSelectionModel().select(0);
    }

    @FXML
    private void handleDoctors() {
        setActiveButton(doctorsBtn);
        contentTabPane.getSelectionModel().select(0);
    }

    @FXML
    private void handlePatients() {
        setActiveButton(patientsBtn);
        contentTabPane.getSelectionModel().select(1);
    }

    @FXML
    private void handleAppointments() {
        setActiveButton(appointmentsBtn);
        contentTabPane.getSelectionModel().select(2);
    }

    @FXML
    private void handleDepartments() {
        setActiveButton(departmentsBtn);
    }

    @FXML
    private void handleLogout() {
        NavigationHelper.logout(logoutBtn);
    }

    private void setActiveButton(Button activeBtn) {
        Button[] buttons = {dashboardBtn, doctorsBtn, patientsBtn, appointmentsBtn, departmentsBtn};
        for (Button btn : buttons) {
            btn.getStyleClass().remove("sidebar-button-active");
        }
        if (!activeBtn.getStyleClass().contains("sidebar-button-active")) {
            activeBtn.getStyleClass().add("sidebar-button-active");
        }
    }
}
