package controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import model.Appointment;
import model.AppointmentView;
import model.Doctor;
import model.Patient;
import service.AppointmentService;
import service.DoctorService;
import service.PatientService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class AppointmentController {

    @FXML private VBox formContainer;
    @FXML private ComboBox<Patient> patientComboBox;
    @FXML private ComboBox<Doctor> doctorComboBox;
    @FXML private DatePicker appointmentDatePicker;
    @FXML private Label formMessageLabel;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilterComboBox;
    @FXML private Label countLabel;

    @FXML private TableView<AppointmentView> appointmentTable;
    @FXML private TableColumn<AppointmentView, Integer> idColumn;
    @FXML private TableColumn<AppointmentView, String> patientColumn;
    @FXML private TableColumn<AppointmentView, String> doctorColumn;
    @FXML private TableColumn<AppointmentView, LocalDate> dateColumn;
    @FXML private TableColumn<AppointmentView, String> statusColumn;
    @FXML private TableColumn<AppointmentView, Void> actionsColumn;

    @FXML private VBox loadingOverlay;
    @FXML private Label loadingLabel;

    private final AppointmentService appointmentService = new AppointmentService();
    private final PatientService patientService = new PatientService();
    private final DoctorService doctorService = new DoctorService();

    private ObservableList<AppointmentView> allAppointments = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTable();
        setupSearch();
        setupStatusFilter();
        loadDataAsync();
    }

    private void setupStatusFilter() {
        statusFilterComboBox.getItems().add("All Status");
        for (Appointment.Status status : Appointment.Status.values()) {
            statusFilterComboBox.getItems().add(status.name());
        }
        statusFilterComboBox.setValue("All Status");
    }

    private void setupTable() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        patientColumn.setCellValueFactory(new PropertyValueFactory<>("patientName"));
        doctorColumn.setCellValueFactory(new PropertyValueFactory<>("doctorName"));
        dateColumn.setCellValueFactory(new PropertyValueFactory<>("appointmentDate"));
        
        // Status column with badge styling
        statusColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(cellData.getValue().getStatusDisplay()));
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label badge = new Label(item);
                    String status = getTableView().getItems().get(getIndex()).getStatus();
                    String badgeClass = switch (status) {
                        case "COMPLETED" -> "badge-success";
                        case "CANCELLED" -> "badge-danger";
                        case "NO_SHOW" -> "badge-warning";
                        case "IN_CONSULTATION" -> "badge-warning";
                        case "AWAITING_LAB", "AWAITING_PHARMACY", "AWAITING_BILLING", "READY_FOR_DISCHARGE" -> "badge-info";
                        default -> "badge-info";
                    };
                    badge.getStyleClass().addAll("badge", badgeClass);
                    setGraphic(badge);
                }
            }
        });

        // Actions column
        actionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button completeBtn = new Button("✓");
            private final Button cancelBtn = new Button("✕");
            private final Button deleteBtn = new Button("🗑");
            private final HBox buttons = new HBox(6, completeBtn, cancelBtn, deleteBtn);

            {
                buttons.setAlignment(Pos.CENTER);
                completeBtn.getStyleClass().addAll("button-icon");
                completeBtn.setTooltip(new Tooltip("Mark as Completed"));
                cancelBtn.getStyleClass().addAll("button-icon");
                cancelBtn.setTooltip(new Tooltip("Cancel Appointment"));
                deleteBtn.getStyleClass().addAll("button-icon");
                deleteBtn.setTooltip(new Tooltip("Delete"));

                completeBtn.setOnAction(e -> {
                    AppointmentView apt = getTableView().getItems().get(getIndex());
                    updateStatus(apt.getId(), "COMPLETED");
                });
                cancelBtn.setOnAction(e -> {
                    AppointmentView apt = getTableView().getItems().get(getIndex());
                    updateStatus(apt.getId(), "CANCELLED");
                });
                deleteBtn.setOnAction(e -> {
                    AppointmentView apt = getTableView().getItems().get(getIndex());
                    confirmDelete(apt);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : buttons);
            }
        });
    }

    private void setupSearch() {
        searchField.textProperty().addListener((obs, old, newVal) -> filterAppointments());
        statusFilterComboBox.setOnAction(e -> filterAppointments());
    }

    private void filterAppointments() {
        String search = searchField.getText().toLowerCase();
        String statusFilter = statusFilterComboBox.getValue();

        List<AppointmentView> filtered = allAppointments.stream()
            .filter(apt -> {
                boolean matchesSearch = search.isEmpty() ||
                    apt.getPatientName().toLowerCase().contains(search) ||
                    apt.getDoctorName().toLowerCase().contains(search);
                boolean matchesStatus = statusFilter == null || 
                    statusFilter.equals("All Status") ||
                    apt.getStatus().equals(statusFilter);
                return matchesSearch && matchesStatus;
            })
            .toList();

        appointmentTable.setItems(FXCollections.observableArrayList(filtered));
        countLabel.setText("(" + filtered.size() + ")");
    }

    private void loadDataAsync() {
        showLoading("Loading appointments...");
        
        Task<Void> loadTask = new Task<>() {
            private List<Patient> patients;
            private List<Doctor> doctors;
            private List<AppointmentView> appointments;

            @Override
            protected Void call() {
                patients = patientService.getAllPatients();
                doctors = doctorService.getAllDoctors();
                appointments = appointmentService.getAllAppointmentsWithNames();
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    patientComboBox.setItems(FXCollections.observableArrayList(patients));
                    doctorComboBox.setItems(FXCollections.observableArrayList(doctors));
                    allAppointments.setAll(appointments);
                    appointmentTable.setItems(FXCollections.observableArrayList(appointments));
                    countLabel.setText("(" + appointments.size() + ")");
                    hideLoading();
                });
            }

            @Override
            protected void failed() {
                Platform.runLater(() -> {
                    hideLoading();
                    showFormMessage("Failed to load data", true);
                });
            }
        };

        new Thread(loadTask).start();
    }

    @FXML
    private void handleShowForm() {
        formContainer.setVisible(true);
        formContainer.setManaged(true);
    }

    @FXML
    private void handleHideForm() {
        formContainer.setVisible(false);
        formContainer.setManaged(false);
        clearForm();
    }

    @FXML
    private void handleCreateAppointment() {
        Patient selectedPatient = patientComboBox.getValue();
        Doctor selectedDoctor = doctorComboBox.getValue();
        LocalDate date = appointmentDatePicker.getValue();

        if (selectedPatient == null) {
            showFormMessage("Please select a patient", true);
            return;
        }
        if (selectedDoctor == null) {
            showFormMessage("Please select a doctor", true);
            return;
        }
        if (date == null) {
            showFormMessage("Please select a date", true);
            return;
        }

        showLoading("Creating appointment...");

        Task<Void> createTask = new Task<>() {
            @Override
            protected Void call() {
                Appointment appointment = new Appointment();
                appointment.setPatientId(selectedPatient.getId());
                appointment.setDoctorId(selectedDoctor.getId());
                appointment.setAppointmentDate(date);
                appointment.setStatus(Appointment.Status.SCHEDULED);
                appointmentService.createAppointment(appointment);
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    clearForm();
                    handleHideForm();
                    loadDataAsync();
                });
            }

            @Override
            protected void failed() {
                Platform.runLater(() -> {
                    hideLoading();
                    showFormMessage("Failed to create appointment", true);
                });
            }
        };

        new Thread(createTask).start();
    }

    private void updateStatus(int appointmentId, String status) {
        showLoading("Updating status...");
        
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                appointmentService.updateStatus(appointmentId, status);
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> loadDataAsync());
            }
        };

        new Thread(task).start();
    }

    private void confirmDelete(AppointmentView apt) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Appointment");
        alert.setHeaderText("Delete appointment #" + apt.getId() + "?");
        alert.setContentText("This action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            deleteAppointment(apt.getId());
        }
    }

    private void deleteAppointment(int appointmentId) {
        showLoading("Deleting...");
        
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                appointmentService.deleteAppointment(appointmentId);
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> loadDataAsync());
            }
        };

        new Thread(task).start();
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        statusFilterComboBox.setValue("All Status");
        loadDataAsync();
    }

    private void clearForm() {
        patientComboBox.setValue(null);
        doctorComboBox.setValue(null);
        appointmentDatePicker.setValue(null);
        formMessageLabel.setText("");
    }

    private void showLoading(String message) {
        if (loadingOverlay != null) {
            loadingLabel.setText(message);
            loadingOverlay.setVisible(true);
        }
    }

    private void hideLoading() {
        if (loadingOverlay != null) {
            loadingOverlay.setVisible(false);
        }
    }

    private void showFormMessage(String message, boolean isError) {
        formMessageLabel.setText(message);
        formMessageLabel.getStyleClass().removeAll("error-label", "success-label");
        formMessageLabel.getStyleClass().add(isError ? "error-label" : "success-label");
    }
}
