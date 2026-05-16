package controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import model.Patient;
import service.PatientService;

import java.util.List;
import java.util.Optional;

public class PatientController {

    @FXML private VBox formContainer;
    @FXML private TextField nameField;
    @FXML private TextField ageField;
    @FXML private ComboBox<String> genderComboBox;
    @FXML private TextField phoneField;
    @FXML private ComboBox<String> bloodGroupComboBox;
    @FXML private Label formMessageLabel;

    @FXML private TextField searchField;
    @FXML private Label countLabel;

    @FXML private TableView<Patient> patientTable;
    @FXML private TableColumn<Patient, Integer> idColumn;
    @FXML private TableColumn<Patient, String> nameColumn;
    @FXML private TableColumn<Patient, Integer> ageColumn;
    @FXML private TableColumn<Patient, String> genderColumn;
    @FXML private TableColumn<Patient, String> phoneColumn;
    @FXML private TableColumn<Patient, String> bloodColumn;
    @FXML private TableColumn<Patient, Void> actionsColumn;

    @FXML private VBox loadingOverlay;
    @FXML private Label loadingLabel;

    private final PatientService patientService = new PatientService();
    private ObservableList<Patient> allPatients = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTable();
        setupSearch();
        setupComboBoxes();
        loadPatientsAsync();
    }

    private void setupComboBoxes() {
        genderComboBox.getItems().addAll("Male", "Female", "Other");
        bloodGroupComboBox.getItems().addAll("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
    }

    private void setupTable() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        ageColumn.setCellValueFactory(new PropertyValueFactory<>("age"));
        genderColumn.setCellValueFactory(new PropertyValueFactory<>("gender"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        bloodColumn.setCellValueFactory(new PropertyValueFactory<>("bloodGroup"));

        // Actions column
        actionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button deleteBtn = new Button("🗑");
            private final HBox buttons = new HBox(deleteBtn);

            {
                buttons.setAlignment(Pos.CENTER);
                deleteBtn.getStyleClass().add("button-icon");
                deleteBtn.setTooltip(new Tooltip("Delete Patient"));

                deleteBtn.setOnAction(e -> {
                    Patient patient = getTableView().getItems().get(getIndex());
                    confirmDelete(patient);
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
        searchField.textProperty().addListener((obs, old, newVal) -> filterPatients());
    }

    private void filterPatients() {
        String search = searchField.getText().toLowerCase();
        
        List<Patient> filtered = allPatients.stream()
            .filter(p -> search.isEmpty() ||
                p.getName().toLowerCase().contains(search) ||
                (p.getPhone() != null && p.getPhone().contains(search)))
            .toList();

        patientTable.setItems(FXCollections.observableArrayList(filtered));
        countLabel.setText("(" + filtered.size() + ")");
    }

    private void loadPatientsAsync() {
        showLoading("Loading patients...");
        
        Task<List<Patient>> loadTask = new Task<>() {
            @Override
            protected List<Patient> call() {
                return patientService.getAllPatients();
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    allPatients.setAll(getValue());
                    patientTable.setItems(FXCollections.observableArrayList(getValue()));
                    countLabel.setText("(" + getValue().size() + ")");
                    hideLoading();
                });
            }

            @Override
            protected void failed() {
                Platform.runLater(() -> {
                    hideLoading();
                    showFormMessage("Failed to load patients", true);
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
    private void handleAddPatient() {
        String name = nameField.getText();
        String ageText = ageField.getText();
        String gender = genderComboBox.getValue();
        String phone = phoneField.getText();
        String bloodGroup = bloodGroupComboBox.getValue();

        if (name == null || name.trim().isEmpty()) {
            showFormMessage("Please enter patient name", true);
            nameField.requestFocus();
            return;
        }

        int age = 0;
        if (ageText != null && !ageText.isEmpty()) {
            try {
                age = Integer.parseInt(ageText);
                if (age < 0 || age > 150) {
                    showFormMessage("Please enter a valid age", true);
                    return;
                }
            } catch (NumberFormatException e) {
                showFormMessage("Please enter a valid age", true);
                return;
            }
        }

        showLoading("Registering patient...");

        final int finalAge = age;
        Task<Void> addTask = new Task<>() {
            @Override
            protected Void call() {
                Patient patient = new Patient();
                patient.setName(name.trim());
                patient.setAge(finalAge);
                patient.setGender(gender);
                patient.setPhone(phone);
                patient.setBloodGroup(bloodGroup);
                patientService.registerPatient(patient);
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    handleHideForm();
                    loadPatientsAsync();
                });
            }

            @Override
            protected void failed() {
                Platform.runLater(() -> {
                    hideLoading();
                    showFormMessage("Failed to register patient", true);
                });
            }
        };

        new Thread(addTask).start();
    }

    private void confirmDelete(Patient patient) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Delete Patient");
        alert.setHeaderText("Delete " + patient.getName() + "?");
        alert.setContentText("This will also delete all associated appointments. This action cannot be undone.");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            deletePatient(patient.getId());
        }
    }

    private void deletePatient(int patientId) {
        showLoading("Deleting...");
        
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                patientService.deletePatient(patientId);
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> loadPatientsAsync());
            }
        };

        new Thread(task).start();
    }

    @FXML
    private void handleRefresh() {
        searchField.clear();
        loadPatientsAsync();
    }

    private void clearForm() {
        nameField.clear();
        ageField.clear();
        genderComboBox.setValue(null);
        phoneField.clear();
        bloodGroupComboBox.setValue(null);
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
