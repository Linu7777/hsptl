package controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.cell.PropertyValueFactory;
import model.CareTaskView;
import model.User;
import model.VisitSummaryView;
import service.WorkflowService;
import util.NavigationHelper;
import util.SessionManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class OperationsDashboardController {

    @FXML private Label userNameLabel;
    @FXML private Label roleLabel;

    @FXML private Label pendingCountLabel;
    @FXML private Label inProgressCountLabel;
    @FXML private Label completedTodayCountLabel;

    @FXML private Label taskCountLabel;
    @FXML private Label visitCountLabel;
    @FXML private Label messageLabel;

    @FXML private TableView<CareTaskView> taskTable;
    @FXML private TableColumn<CareTaskView, Integer> taskIdColumn;
    @FXML private TableColumn<CareTaskView, String> taskPatientColumn;
    @FXML private TableColumn<CareTaskView, String> taskTypeColumn;
    @FXML private TableColumn<CareTaskView, String> taskPriorityColumn;
    @FXML private TableColumn<CareTaskView, String> taskStatusColumn;
    @FXML private TableColumn<CareTaskView, String> taskAssignedColumn;
    @FXML private TableColumn<CareTaskView, String> taskCreatedColumn;

    @FXML private TableView<VisitSummaryView> visitTable;
    @FXML private TableColumn<VisitSummaryView, Integer> visitIdColumn;
    @FXML private TableColumn<VisitSummaryView, String> visitPatientColumn;
    @FXML private TableColumn<VisitSummaryView, String> visitStageColumn;
    @FXML private TableColumn<VisitSummaryView, String> visitStatusColumn;
    @FXML private TableColumn<VisitSummaryView, String> visitAppointmentStatusColumn;
    @FXML private TableColumn<VisitSummaryView, String> visitUpdatedColumn;

    @FXML private TextArea completionNotesArea;

    @FXML private Button claimTaskButton;
    @FXML private Button startTaskButton;
    @FXML private Button completeTaskButton;
    @FXML private Button refreshButton;
    @FXML private Button logoutBtn;

    private final WorkflowService workflowService = new WorkflowService();
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private User currentUser;

    @FXML
    public void initialize() {
        currentUser = SessionManager.getCurrentUser();
        if (currentUser == null) {
            return;
        }

        setupTaskTable();
        setupVisitTable();
        updateUserHeader();

        taskTable.getSelectionModel().selectedItemProperty().addListener((obs, oldTask, newTask) -> updateActionButtons(newTask));
        updateActionButtons(null);
        loadDataAsync();
    }

    private void setupTaskTable() {
        taskIdColumn.setCellValueFactory(new PropertyValueFactory<>("taskId"));
        taskPatientColumn.setCellValueFactory(new PropertyValueFactory<>("patientName"));
        taskTypeColumn.setCellValueFactory(new PropertyValueFactory<>("taskType"));
        taskPriorityColumn.setCellValueFactory(new PropertyValueFactory<>("priority"));
        taskStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        taskAssignedColumn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getAssignmentDisplay()));
        taskCreatedColumn.setCellValueFactory(cellData -> new SimpleStringProperty(formatDateTime(cellData.getValue().getCreatedAt())));
    }

    private void setupVisitTable() {
        visitIdColumn.setCellValueFactory(new PropertyValueFactory<>("visitId"));
        visitPatientColumn.setCellValueFactory(new PropertyValueFactory<>("patientName"));
        visitStageColumn.setCellValueFactory(new PropertyValueFactory<>("currentStage"));
        visitStatusColumn.setCellValueFactory(new PropertyValueFactory<>("visitStatus"));
        visitAppointmentStatusColumn.setCellValueFactory(new PropertyValueFactory<>("appointmentStatus"));
        visitUpdatedColumn.setCellValueFactory(cellData -> new SimpleStringProperty(formatDateTime(cellData.getValue().getUpdatedAt())));
    }

    private void updateUserHeader() {
        userNameLabel.setText(currentUser.getUsername());
        roleLabel.setText(formatRole(currentUser.getRole()));
    }

    private void loadDataAsync() {
        Task<Void> loadTask = new Task<>() {
            private List<CareTaskView> tasks;
            private List<VisitSummaryView> visits;
            private int pending;
            private int inProgress;
            private int completedToday;

            @Override
            protected Void call() {
                tasks = workflowService.getOpenTasksForRole(currentUser);
                visits = workflowService.getRecentVisits(40);
                pending = workflowService.getPendingCount(currentUser);
                inProgress = workflowService.getInProgressCount(currentUser);
                completedToday = workflowService.getCompletedTodayCount(currentUser);
                return null;
            }

            @Override
            protected void succeeded() {
                Platform.runLater(() -> {
                    taskTable.setItems(FXCollections.observableArrayList(tasks));
                    visitTable.setItems(FXCollections.observableArrayList(visits));
                    taskCountLabel.setText("(" + tasks.size() + ")");
                    visitCountLabel.setText("(" + visits.size() + ")");
                    pendingCountLabel.setText(String.valueOf(pending));
                    inProgressCountLabel.setText(String.valueOf(inProgress));
                    completedTodayCountLabel.setText(String.valueOf(completedToday));
                    clearMessage();
                    updateActionButtons(taskTable.getSelectionModel().getSelectedItem());
                });
            }

            @Override
            protected void failed() {
                Platform.runLater(() -> showMessage("Failed to load synchronized workflow queue.", true));
            }
        };

        new Thread(loadTask).start();
    }

    @FXML
    private void handleClaimTask() {
        CareTaskView selected = taskTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMessage("Select a task to claim.", true);
            return;
        }

        boolean claimed = workflowService.claimTask(selected.getTaskId(), currentUser);
        if (claimed) {
            showMessage("Task claimed successfully.", false);
            loadDataAsync();
        } else {
            showMessage("Unable to claim task. It may already be assigned.", true);
        }
    }

    @FXML
    private void handleStartTask() {
        CareTaskView selected = taskTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMessage("Select a task to start.", true);
            return;
        }

        boolean started = workflowService.startTask(selected.getTaskId(), currentUser);
        if (started) {
            showMessage("Task is now in progress.", false);
            loadDataAsync();
        } else {
            showMessage("Unable to start task. Ensure it is assigned to you.", true);
        }
    }

    @FXML
    private void handleCompleteTask() {
        CareTaskView selected = taskTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showMessage("Select a task to complete.", true);
            return;
        }

        String notes = completionNotesArea.getText() != null ? completionNotesArea.getText().trim() : "";
        if (notes.isEmpty()) {
            notes = "Completed by " + currentUser.getUsername();
        }

        boolean completed = workflowService.completeTask(selected.getTaskId(), currentUser, notes);
        if (completed) {
            completionNotesArea.clear();
            showMessage("Task completed. Next role has been synchronized.", false);
            loadDataAsync();
        } else {
            showMessage("Unable to complete task. Make sure it is in progress under your account.", true);
        }
    }

    @FXML
    private void handleRefresh() {
        loadDataAsync();
    }

    @FXML
    private void handleLogout() {
        NavigationHelper.logout(logoutBtn);
    }

    private void updateActionButtons(CareTaskView task) {
        if (task == null) {
            claimTaskButton.setDisable(true);
            startTaskButton.setDisable(true);
            completeTaskButton.setDisable(true);
            return;
        }

        boolean isMine = task.getAssignedUserId() != null && task.getAssignedUserId() == currentUser.getId();
        boolean isUnassigned = task.getAssignedUserId() == null;
        boolean pending = "PENDING".equals(task.getStatus());
        boolean inProgress = "IN_PROGRESS".equals(task.getStatus());

        claimTaskButton.setDisable(!(isUnassigned && pending));
        startTaskButton.setDisable(!(isMine && pending));
        completeTaskButton.setDisable(!(isMine && inProgress));
    }

    private void showMessage(String message, boolean error) {
        messageLabel.setText(message);
        messageLabel.getStyleClass().removeAll("error-label", "success-label");
        messageLabel.getStyleClass().add(error ? "error-label" : "success-label");
    }

    private void clearMessage() {
        messageLabel.setText("");
        messageLabel.getStyleClass().removeAll("error-label", "success-label");
    }

    private String formatRole(User.Role role) {
        return switch (role) {
            case DOCTOR -> "Doctor";
            case NURSE -> "Nurse";
            case LAB_TECHNICIAN -> "Lab Technician";
            case PHARMACIST -> "Pharmacist";
            case BILLING_OFFICER -> "Billing Officer";
            case RECEPTIONIST -> "Reception";
            case ADMIN -> "Administrator";
        };
    }

    private String formatDateTime(LocalDateTime value) {
        return value != null ? value.format(dateTimeFormatter) : "-";
    }
}
