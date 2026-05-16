package controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import model.AppointmentView;
import model.Doctor;
import service.AppointmentService;
import service.DashboardService;
import service.DoctorService;
import util.NavigationHelper;
import util.SessionManager;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class DoctorDashboardController {

    @FXML private TableView<AppointmentView> appointmentTable;
    @FXML private TableColumn<AppointmentView, Integer> idColumn;
    @FXML private TableColumn<AppointmentView, String> patientColumn;
    @FXML private TableColumn<AppointmentView, LocalDate> dateColumn;
    @FXML private TableColumn<AppointmentView, String> statusColumn;
    @FXML private TableColumn<AppointmentView, Void> actionsColumn;
    
    @FXML private Label todayAppointmentLabel;
    @FXML private Label totalPatientsLabel;
    @FXML private Label totalAppointmentsLabel;
    @FXML private Label userNameLabel;
    @FXML private Label specializationLabel;
    @FXML private Label countLabel;
    
    @FXML private Button dashboardBtn;
    @FXML private Button appointmentsBtn;
    @FXML private Button patientsBtn;
    @FXML private Button logoutBtn;

    private final AppointmentService appointmentService = new AppointmentService();
    private final DashboardService dashboardService = new DashboardService();
    private final DoctorService doctorService = new DoctorService();
    
    private Doctor currentDoctor;

    @FXML
    public void initialize() {
        setupTable();
        loadDoctorInfo();
    }

    private void setupTable() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        patientColumn.setCellValueFactory(new PropertyValueFactory<>("patientName"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("appointmentDate"));
        
        statusColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(cellData.getValue().getStatusDisplay()));
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(item);
                    String status = getTableView().getItems().get(getIndex()).getStatus();
                    String badgeClass = switch (status) {
                        case "COMPLETED" -> "badge-success";
                        case "CANCELLED" -> "badge-danger";
                        case "NO_SHOW" -> "badge-warning";
                        default -> "badge-info";
                    };
                    badge.getStyleClass().addAll("badge", badgeClass);
                    setGraphic(badge);
                }
            }
        });

        actionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button completeBtn = new Button("✓ Complete");
            private final HBox buttons = new HBox(8, completeBtn);

            {
                buttons.setAlignment(Pos.CENTER);
                completeBtn.getStyleClass().add("button-success");
                completeBtn.setStyle("-fx-padding: 6 12; -fx-font-size: 12px;");

                completeBtn.setOnAction(e -> {
                    AppointmentView apt = getTableView().getItems().get(getIndex());
                    if (apt.getStatus().equals("SCHEDULED")) {
                        updateStatus(apt.getId(), "COMPLETED");
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    AppointmentView apt = getTableView().getItems().get(getIndex());
                    completeBtn.setDisable(!apt.getStatus().equals("SCHEDULED"));
                    setGraphic(buttons);
                }
            }
        });
    }

    private void loadDoctorInfo() {
        if (SessionManager.getCurrentUser() != null) {
            int userId = SessionManager.getCurrentUser().getId();
            
            Task<Doctor> task = new Task<>() {
                @Override
                protected Doctor call() {
                    Optional<Doctor> doctorOpt = doctorService.getDoctorByUserId(userId);
                    return doctorOpt.orElse(null);
                }

                @Override
                protected void succeeded() {
                    Platform.runLater(() -> {
                        currentDoctor = getValue();
                        if (currentDoctor != null) {
                            userNameLabel.setText(currentDoctor.getName());
                            specializationLabel.setText(currentDoctor.getDepartmentName() != null ? 
                                currentDoctor.getDepartmentName() : "Doctor");
                            loadDataAsync();
                        } else {
                            userNameLabel.setText(SessionManager.getCurrentUser().getUsername());
                            specializationLabel.setText("Doctor");
                            loadAllAppointments();
                        }
                    });
                }
            };

            new Thread(task).start();
        }
    }

    private void loadDataAsync() {
        if (currentDoctor == null) return;
        
        Task<Void> task = new Task<>() {
            private List<AppointmentView> appointments;
            private int todayCount;
            private int patientCount;
            private int totalCount;

            @Override
            protected Void call() {
                int doctorId = currentDoctor.getId();
                appointments = appointmentService.getAppointmentsByDoctorWithNames(doctorId);
                todayCount = dashboardService.getTodayAppointmentCountByDoctor(doctorId);
                patientCount = dashboardService.getPatientCountByDoctor(doctorId);
                totalCount = appointments.size();
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    appointmentTable.setItems(FXCollections.observableArrayList(appointments));
                    todayAppointmentLabel.setText(String.valueOf(todayCount));
                    totalPatientsLabel.setText(String.valueOf(patientCount));
                    totalAppointmentsLabel.setText(String.valueOf(totalCount));
                    countLabel.setText("(" + totalCount + ")");
                });
            }
        };

        new Thread(task).start();
    }

    private void loadAllAppointments() {
        Task<List<AppointmentView>> task = new Task<>() {
            @Override
            protected List<AppointmentView> call() {
                return appointmentService.getAllAppointmentsWithNames();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    List<AppointmentView> appointments = getValue();
                    appointmentTable.setItems(FXCollections.observableArrayList(appointments));
                    todayAppointmentLabel.setText(String.valueOf(dashboardService.getTodayAppointmentCount()));
                    totalPatientsLabel.setText(String.valueOf(dashboardService.getPatientCount()));
                    totalAppointmentsLabel.setText(String.valueOf(appointments.size()));
                    countLabel.setText("(" + appointments.size() + ")");
                });
            }
        };

        new Thread(task).start();
    }

    private void updateStatus(int appointmentId, String status) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                appointmentService.updateStatus(appointmentId, status);
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    if (currentDoctor != null) {
                        loadDataAsync();
                    } else {
                        loadAllAppointments();
                    }
                });
            }
        };

        new Thread(task).start();
    }

    @FXML
    private void handleRefresh() {
        if (currentDoctor != null) {
            loadDataAsync();
        } else {
            loadAllAppointments();
        }
    }

    @FXML
    private void handleDashboard() {
        setActiveButton(dashboardBtn);
    }

    @FXML
    private void handleAppointments() {
        setActiveButton(appointmentsBtn);
    }

    @FXML
    private void handlePatients() {
        setActiveButton(patientsBtn);
    }

    @FXML
    private void handleLogout() {
        NavigationHelper.logout(logoutBtn);
    }

    private void setActiveButton(Button activeBtn) {
        Button[] buttons = {dashboardBtn, appointmentsBtn, patientsBtn};
        for (Button btn : buttons) {
            btn.getStyleClass().remove("sidebar-button-active");
        }
        if (!activeBtn.getStyleClass().contains("sidebar-button-active")) {
            activeBtn.getStyleClass().add("sidebar-button-active");
        }
    }
}
