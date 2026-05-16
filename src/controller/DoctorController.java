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
import model.Department;
import model.Doctor;
import model.User;
import service.DepartmentService;
import service.DoctorService;
import service.UserService;

import java.util.List;
import java.util.Optional;

public class DoctorController {

    @FXML private VBox formContainer;
    @FXML private ComboBox<User> userComboBox;
    @FXML private TextField nameField;
    @FXML private ComboBox<Department> departmentComboBox;
    @FXML private TextField phoneField;
    @FXML private Label formMessageLabel;

    @FXML private TextField searchField;
    @FXML private Label countLabel;

    @FXML private TableView<Doctor> doctorTable;
    @FXML private TableColumn<Doctor, Integer> idColumn;
    @FXML private TableColumn<Doctor, String> nameColumn;
    @FXML private TableColumn<Doctor, String> departmentColumn;
    @FXML private TableColumn<Doctor, String> phoneColumn;
    @FXML private TableColumn<Doctor, String> userColumn;
    @FXML private TableColumn<Doctor, Void> actionsColumn;

    @FXML private VBox loadingOverlay;
    @FXML private Label loadingLabel;

    private final DoctorService doctorService = new DoctorService();
    private final DepartmentService departmentService = new DepartmentService();
    private final UserService userService = new UserService();

    private ObservableList<Doctor> allDoctors = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTable();
        setupSearch();
        loadDataAsync();
        
        userComboBox.setOnAction(e -> {
            User selected = userComboBox.getValue();
            if (selected != null && (nameField.getText() == null || nameField.getText().isEmpty())) {
                nameField.setText("Dr. " + selected.getUsername().substring(0, 1).toUpperCase() + 
                    selected.getUsername().substring(1));
            }
        });
    }

    private void setupTable() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        departmentColumn.setCellValueFactory(new PropertyValueFactory<>("departmentName"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        userColumn.setCellValueFactory(cellData -> {
            Integer userId = cellData.getValue().getUserId();
            return new SimpleStringProperty(userId != null ? "✓ Linked" : "—");
        });

        actionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button deleteBtn = new Button("🗑");
            private final HBox buttons = new HBox(deleteBtn);

            {
                buttons.setAlignment(Pos.CENTER);
                deleteBtn.getStyleClass().add("button-icon");
                deleteBtn.setTooltip(new Tooltip("Delete Doctor"));

                deleteBtn.setOnAction(e -> {
                    Doctor doctor = getTableView().getItems().get(getIndex());
                    confirmDelete(doctor);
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
        searchField.textProperty().addListener((obs, old, newVal) -> filterDoctors());
    }

    private void filterDoctors() {
        String search = searchField.getText().toLowerCase();
        
        List<Doctor> filtered = allDoctors.stream()
            .filter(d -> search.isEmpty() || d.getName().toLowerCase().contains(search))
            .toList();

        doctorTable.setItems(FXCollections.observableArrayList(filtered));
        countLabel.setText("(" + filtered.size() + ")");
    }

    private void loadDataAsync() {
        showLoading("Loading doctors...");
        
        Task<Void> loadTask = new Task<>() {
            private List<User> unassignedUsers;
            private List<Department> departments;
            private List<Doctor> doctors;

            @Override
            protected Void call() {
                unassignedUsers = userService.getUnassignedDoctorUsers();
                departments = departmentService.getAllDepartments();
                doctors = doctorService.getAllDoctors();
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    userComboBox.setItems(FXCollections.observableArrayList(unassignedUsers));
                    departmentComboBox.setItems(FXCollections.observableArrayList(departments));
                    allDoctors.setAll(doctors);
                    doctorTable.setItems(FXCollections.observableArrayList(doctors));
                    countLabel.setText("(" + doctors.size() + ")");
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
        nameField.requestFocus();
    }

    @FXML
    private void handleHideForm() {
        formContainer.setVisible(false);
        formContainer.setManaged(false);
        clearForm();
    }

    @FXML
    private void handleAddDoctor() {
        String name = nameField.getText();
        Department selectedDept = departmentComboBox.getValue();
        User selectedUser = userComboBox.getValue();
        String phone = phoneField.getText();

        if (name == null || name.trim().isEmpty()) {
            showFormMessage("Please enter doctor name", true);
            nameField.requestFocus();
            return;
        }
        if (selectedDept == null) {
            showFormMessage("Please select a department", true);
            return;
        }

        showLoading("Adding doctor...");

        Task<Void> addTask = new Task<>() {
            @Override
            protected Void call() {
                Doctor doctor = new Doctor();
                doctor.setName(name.trim());
                doctor.setDepartmentId(selectedDept.getId());
                doctor.setPhone(phone);
                if (selectedUser != null) {
                    doctor.setUserId(selectedUser.getId());
                }
                doctorService.addDoctor(doctor);
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    handleHideForm();
                    loadDataAsync();
                });
            }

            @Override
            protected void failed() {
                Platform.runLater(() -> {
                    hideLoading();
                    showFormMessage("Failed to add doctor", true);
                });
            }
        };

        new Thread(addTask).start();
    }

    private void confirmDelete(Doctor doctor) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Doctor");
        alert.setHeaderText("Delete " + doctor.getName() + "?");
        alert.setContentText("This action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            deleteDoctor(doctor.getId());
        }
    }

    private void deleteDoctor(int doctorId) {
        showLoading("Deleting...");
        
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                doctorService.deleteDoctor(doctorId);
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
        loadDataAsync();
    }

    private void clearForm() {
        userComboBox.setValue(null);
        nameField.clear();
        departmentComboBox.setValue(null);
        phoneField.clear();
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
