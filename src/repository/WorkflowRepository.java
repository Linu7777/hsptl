package repository;

import config.DatabaseConfig;
import model.CareTaskView;
import model.VisitSummaryView;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class WorkflowRepository {

    public void bootstrapVisitForAppointment(int appointmentId, Integer createdByUserId) {
        String findVisitSql = "SELECT id FROM visits WHERE appointment_id = ?";
        String appointmentSql = "SELECT patient_id FROM appointments WHERE id = ?";
        String insertVisitSql = "INSERT INTO visits (patient_id, appointment_id, current_stage, status, created_by) VALUES (?, ?, 'TRIAGE', 'ACTIVE', ?)";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer visitId = null;

                try (PreparedStatement stmt = conn.prepareStatement(findVisitSql)) {
                    stmt.setInt(1, appointmentId);
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        visitId = rs.getInt("id");
                    }
                }

                if (visitId == null) {
                    int patientId;
                    try (PreparedStatement stmt = conn.prepareStatement(appointmentSql)) {
                        stmt.setInt(1, appointmentId);
                        ResultSet rs = stmt.executeQuery();
                        if (!rs.next()) {
                            conn.rollback();
                            return;
                        }
                        patientId = rs.getInt("patient_id");
                    }

                    try (PreparedStatement stmt = conn.prepareStatement(insertVisitSql, Statement.RETURN_GENERATED_KEYS)) {
                        stmt.setInt(1, patientId);
                        stmt.setInt(2, appointmentId);
                        setNullableInt(stmt, 3, createdByUserId);
                        stmt.executeUpdate();

                        try (ResultSet keys = stmt.getGeneratedKeys()) {
                            if (keys.next()) {
                                visitId = keys.getInt(1);
                            }
                        }
                    }

                    if (visitId != null) {
                        createTaskIfMissing(
                            conn,
                            visitId,
                            "TRIAGE",
                            "NURSE",
                            "HIGH",
                            "Initial triage and vitals assessment",
                            createdByUserId
                        );
                        updateAppointmentStatusForVisit(conn, visitId, "CHECKED_IN");
                    }
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<CareTaskView> findOpenTasksForRole(String role) {
        List<CareTaskView> tasks = new ArrayList<>();
        String sql = "SELECT t.id AS task_id, t.visit_id, v.appointment_id, p.id AS patient_id, p.name AS patient_name, " +
                     "t.task_type, t.assigned_role, t.assigned_user_id, au.username AS assigned_user_name, " +
                     "t.status, t.priority, t.details, t.completion_notes, t.created_at, t.started_at, t.completed_at " +
                     "FROM care_tasks t " +
                     "JOIN visits v ON v.id = t.visit_id " +
                     "JOIN patients p ON p.id = v.patient_id " +
                     "LEFT JOIN users au ON au.id = t.assigned_user_id " +
                     "WHERE t.assigned_role = ? AND t.status IN ('PENDING', 'IN_PROGRESS') " +
                     "ORDER BY " +
                     "CASE t.priority " +
                     "  WHEN 'CRITICAL' THEN 1 " +
                     "  WHEN 'HIGH' THEN 2 " +
                     "  WHEN 'NORMAL' THEN 3 " +
                     "  ELSE 4 " +
                     "END, t.created_at ASC";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, role);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                tasks.add(mapTask(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return tasks;
    }

    public List<VisitSummaryView> findRecentVisits(int limit) {
        List<VisitSummaryView> visits = new ArrayList<>();
        String sql = "SELECT v.id AS visit_id, v.appointment_id, v.patient_id, p.name AS patient_name, " +
                     "v.current_stage, v.status AS visit_status, COALESCE(a.status, 'N/A') AS appointment_status, " +
                     "v.created_at, v.updated_at " +
                     "FROM visits v " +
                     "JOIN patients p ON p.id = v.patient_id " +
                     "LEFT JOIN appointments a ON a.id = v.appointment_id " +
                     "ORDER BY v.updated_at DESC LIMIT ?";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                visits.add(mapVisit(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return visits;
    }

    public int countPendingByRole(String role) {
        return getCountByRole("SELECT COUNT(*) FROM care_tasks WHERE assigned_role = ? AND status = 'PENDING'", role);
    }

    public int countInProgressByRole(String role) {
        return getCountByRole("SELECT COUNT(*) FROM care_tasks WHERE assigned_role = ? AND status = 'IN_PROGRESS'", role);
    }

    public int countCompletedTodayForUser(String role, int userId) {
        String sql = "SELECT COUNT(*) FROM care_tasks WHERE assigned_role = ? AND completed_by = ? AND status = 'COMPLETED' AND DATE(completed_at) = CURDATE()";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, role);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public boolean claimTask(int taskId, String role, int userId) {
        String sql = "UPDATE care_tasks SET assigned_user_id = ? WHERE id = ? AND assigned_role = ? AND status = 'PENDING' AND assigned_user_id IS NULL";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, taskId);
            stmt.setString(3, role);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean startTask(int taskId, int userId) {
        String sql = "UPDATE care_tasks SET status = 'IN_PROGRESS', started_at = COALESCE(started_at, CURRENT_TIMESTAMP) " +
                     "WHERE id = ? AND status = 'PENDING' AND assigned_user_id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, taskId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean completeTask(int taskId, int userId, String completionNotes) {
        String fetchSql = "SELECT visit_id, task_type FROM care_tasks WHERE id = ? AND status = 'IN_PROGRESS' AND assigned_user_id = ?";
        String completeSql = "UPDATE care_tasks SET status = 'COMPLETED', completion_notes = ?, completed_by = ?, completed_at = CURRENT_TIMESTAMP " +
                             "WHERE id = ? AND status = 'IN_PROGRESS' AND assigned_user_id = ?";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer visitId = null;
                String taskType = null;

                try (PreparedStatement stmt = conn.prepareStatement(fetchSql)) {
                    stmt.setInt(1, taskId);
                    stmt.setInt(2, userId);
                    ResultSet rs = stmt.executeQuery();
                    if (rs.next()) {
                        visitId = rs.getInt("visit_id");
                        taskType = rs.getString("task_type");
                    }
                }

                if (visitId == null || taskType == null) {
                    conn.rollback();
                    return false;
                }

                int updated;
                try (PreparedStatement stmt = conn.prepareStatement(completeSql)) {
                    stmt.setString(1, completionNotes);
                    stmt.setInt(2, userId);
                    stmt.setInt(3, taskId);
                    stmt.setInt(4, userId);
                    updated = stmt.executeUpdate();
                }

                if (updated == 0) {
                    conn.rollback();
                    return false;
                }

                advanceWorkflow(conn, visitId, taskType, userId);
                conn.commit();
                return true;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private void advanceWorkflow(Connection conn, int visitId, String taskType, int userId) throws SQLException {
        switch (taskType) {
            case "TRIAGE" -> {
                createTaskIfMissing(conn, visitId, "CONSULTATION", "DOCTOR", "HIGH", "Doctor consultation and diagnosis", userId);
                updateVisitStage(conn, visitId, "CONSULTATION", "ACTIVE");
                updateAppointmentStatusForVisit(conn, visitId, "IN_CONSULTATION");
            }
            case "CONSULTATION" -> {
                ensureLabOrder(conn, visitId, userId);
                createTaskIfMissing(conn, visitId, "LAB_TEST", "LAB_TECHNICIAN", "NORMAL", "Perform ordered lab investigations", userId);
                updateVisitStage(conn, visitId, "LAB_TEST", "ACTIVE");
                updateAppointmentStatusForVisit(conn, visitId, "AWAITING_LAB");
            }
            case "LAB_TEST" -> {
                markLabOrderReady(conn, visitId);
                ensurePrescription(conn, visitId, userId);
                createTaskIfMissing(conn, visitId, "PHARMACY_REVIEW", "PHARMACIST", "NORMAL", "Review and dispense prescribed medication", userId);
                updateVisitStage(conn, visitId, "PHARMACY_REVIEW", "ACTIVE");
                updateAppointmentStatusForVisit(conn, visitId, "AWAITING_PHARMACY");
            }
            case "PHARMACY_REVIEW" -> {
                markPrescriptionDispensed(conn, visitId);
                ensureInvoice(conn, visitId);
                createTaskIfMissing(conn, visitId, "BILLING", "BILLING_OFFICER", "HIGH", "Finalize billing and collect payment", userId);
                updateVisitStage(conn, visitId, "BILLING", "ACTIVE");
                updateAppointmentStatusForVisit(conn, visitId, "AWAITING_BILLING");
            }
            case "BILLING" -> {
                settleInvoiceAndRecordPayment(conn, visitId, userId);
                createTaskIfMissing(conn, visitId, "DISCHARGE", "NURSE", "NORMAL", "Discharge counseling and final clearance", userId);
                updateVisitStage(conn, visitId, "DISCHARGE", "ACTIVE");
                updateAppointmentStatusForVisit(conn, visitId, "READY_FOR_DISCHARGE");
            }
            case "DISCHARGE" -> {
                updateVisitStage(conn, visitId, "DISCHARGED", "DISCHARGED");
                updateAppointmentStatusForVisit(conn, visitId, "COMPLETED");
            }
            default -> {
                // No-op for unknown types.
            }
        }
    }

    private void createTaskIfMissing(
        Connection conn,
        int visitId,
        String taskType,
        String assignedRole,
        String priority,
        String details,
        Integer createdBy
    ) throws SQLException {
        String existsSql = "SELECT COUNT(*) FROM care_tasks WHERE visit_id = ? AND task_type = ? AND status IN ('PENDING', 'IN_PROGRESS')";
        try (PreparedStatement stmt = conn.prepareStatement(existsSql)) {
            stmt.setInt(1, visitId);
            stmt.setString(2, taskType);
            ResultSet rs = stmt.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String insertSql = "INSERT INTO care_tasks (visit_id, task_type, assigned_role, status, priority, details, created_by) " +
                           "VALUES (?, ?, ?, 'PENDING', ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
            stmt.setInt(1, visitId);
            stmt.setString(2, taskType);
            stmt.setString(3, assignedRole);
            stmt.setString(4, priority);
            stmt.setString(5, details);
            setNullableInt(stmt, 6, createdBy);
            stmt.executeUpdate();
        }
    }

    private void updateVisitStage(Connection conn, int visitId, String stage, String status) throws SQLException {
        String sql = "UPDATE visits SET current_stage = ?, status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, stage);
            stmt.setString(2, status);
            stmt.setInt(3, visitId);
            stmt.executeUpdate();
        }
    }

    private void updateAppointmentStatusForVisit(Connection conn, int visitId, String status) throws SQLException {
        String sql = "UPDATE appointments a JOIN visits v ON v.appointment_id = a.id SET a.status = ? WHERE v.id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, visitId);
            stmt.executeUpdate();
        }
    }

    private void ensureLabOrder(Connection conn, int visitId, int orderedByUserId) throws SQLException {
        String existsSql = "SELECT COUNT(*) FROM lab_orders WHERE visit_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(existsSql)) {
            stmt.setInt(1, visitId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String insertSql = "INSERT INTO lab_orders (visit_id, ordered_by_user_id, test_name, status) VALUES (?, ?, ?, 'ORDERED')";
        try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
            stmt.setInt(1, visitId);
            stmt.setInt(2, orderedByUserId);
            stmt.setString(3, "Standard Diagnostic Panel");
            stmt.executeUpdate();
        }
    }

    private void markLabOrderReady(Connection conn, int visitId) throws SQLException {
        String updateSql = "UPDATE lab_orders SET status = 'RESULT_READY', " +
                           "result_summary = COALESCE(result_summary, 'Lab results available for clinician review'), " +
                           "updated_at = CURRENT_TIMESTAMP WHERE visit_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(updateSql)) {
            stmt.setInt(1, visitId);
            stmt.executeUpdate();
        }
    }

    private void ensurePrescription(Connection conn, int visitId, int prescribedByUserId) throws SQLException {
        String existsSql = "SELECT COUNT(*) FROM prescriptions WHERE visit_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(existsSql)) {
            stmt.setInt(1, visitId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String insertSql = "INSERT INTO prescriptions (visit_id, prescribed_by_user_id, medication_name, dosage, duration_days, instructions, status) " +
                           "VALUES (?, ?, ?, ?, ?, ?, 'PRESCRIBED')";
        try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
            stmt.setInt(1, visitId);
            stmt.setInt(2, prescribedByUserId);
            stmt.setString(3, "Standard Discharge Medication");
            stmt.setString(4, "1 tablet twice daily");
            stmt.setInt(5, 5);
            stmt.setString(6, "Take after meals and maintain hydration.");
            stmt.executeUpdate();
        }
    }

    private void markPrescriptionDispensed(Connection conn, int visitId) throws SQLException {
        String sql = "UPDATE prescriptions SET status = 'DISPENSED', dispensed_at = CURRENT_TIMESTAMP WHERE visit_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, visitId);
            stmt.executeUpdate();
        }
    }

    private void ensureInvoice(Connection conn, int visitId) throws SQLException {
        String existsSql = "SELECT COUNT(*) FROM invoices WHERE visit_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(existsSql)) {
            stmt.setInt(1, visitId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        String patientSql = "SELECT patient_id FROM visits WHERE id = ?";
        Integer patientId = null;
        try (PreparedStatement stmt = conn.prepareStatement(patientSql)) {
            stmt.setInt(1, visitId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                patientId = rs.getInt("patient_id");
            }
        }

        if (patientId == null) {
            return;
        }

        String insertSql = "INSERT INTO invoices (visit_id, patient_id, total_amount, paid_amount, status) VALUES (?, ?, 250.00, 0.00, 'UNPAID')";
        try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {
            stmt.setInt(1, visitId);
            stmt.setInt(2, patientId);
            stmt.executeUpdate();
        }
    }

    private void settleInvoiceAndRecordPayment(Connection conn, int visitId, int paidByUserId) throws SQLException {
        String fetchSql = "SELECT id, total_amount, paid_amount FROM invoices WHERE visit_id = ?";
        Integer invoiceId = null;
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;

        try (PreparedStatement stmt = conn.prepareStatement(fetchSql)) {
            stmt.setInt(1, visitId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                invoiceId = rs.getInt("id");
                total = rs.getBigDecimal("total_amount");
                paid = rs.getBigDecimal("paid_amount");
            }
        }

        if (invoiceId == null) {
            return;
        }

        BigDecimal remaining = total.subtract(paid);
        if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        String updateInvoiceSql = "UPDATE invoices SET paid_amount = total_amount, status = 'PAID', settled_at = CURRENT_TIMESTAMP WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(updateInvoiceSql)) {
            stmt.setInt(1, invoiceId);
            stmt.executeUpdate();
        }

        String insertPaymentSql = "INSERT INTO payments (invoice_id, amount, payment_method, paid_by_user_id, reference_no) VALUES (?, ?, 'CASH', ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(insertPaymentSql)) {
            stmt.setInt(1, invoiceId);
            stmt.setBigDecimal(2, remaining);
            stmt.setInt(3, paidByUserId);
            stmt.setString(4, "AUTO-VISIT-" + visitId + "-" + System.currentTimeMillis());
            stmt.executeUpdate();
        }
    }

    private int getCountByRole(String sql, String role) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, role);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private CareTaskView mapTask(ResultSet rs) throws SQLException {
        CareTaskView task = new CareTaskView();
        task.setTaskId(rs.getInt("task_id"));
        task.setVisitId(rs.getInt("visit_id"));

        int appointmentId = rs.getInt("appointment_id");
        task.setAppointmentId(rs.wasNull() ? null : appointmentId);

        task.setPatientId(rs.getInt("patient_id"));
        task.setPatientName(rs.getString("patient_name"));
        task.setTaskType(rs.getString("task_type"));
        task.setAssignedRole(rs.getString("assigned_role"));

        int assignedUserId = rs.getInt("assigned_user_id");
        task.setAssignedUserId(rs.wasNull() ? null : assignedUserId);

        task.setAssignedUserName(rs.getString("assigned_user_name"));
        task.setStatus(rs.getString("status"));
        task.setPriority(rs.getString("priority"));
        task.setDetails(rs.getString("details"));
        task.setCompletionNotes(rs.getString("completion_notes"));
        task.setCreatedAt(toLocalDateTime(rs.getTimestamp("created_at")));
        task.setStartedAt(toLocalDateTime(rs.getTimestamp("started_at")));
        task.setCompletedAt(toLocalDateTime(rs.getTimestamp("completed_at")));
        return task;
    }

    private VisitSummaryView mapVisit(ResultSet rs) throws SQLException {
        VisitSummaryView visit = new VisitSummaryView();
        visit.setVisitId(rs.getInt("visit_id"));

        int appointmentId = rs.getInt("appointment_id");
        visit.setAppointmentId(rs.wasNull() ? null : appointmentId);

        visit.setPatientId(rs.getInt("patient_id"));
        visit.setPatientName(rs.getString("patient_name"));
        visit.setCurrentStage(rs.getString("current_stage"));
        visit.setVisitStatus(rs.getString("visit_status"));
        visit.setAppointmentStatus(rs.getString("appointment_status"));
        visit.setCreatedAt(toLocalDateTime(rs.getTimestamp("created_at")));
        visit.setUpdatedAt(toLocalDateTime(rs.getTimestamp("updated_at")));
        return visit;
    }

    private LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp != null ? timestamp.toLocalDateTime() : null;
    }

    private void setNullableInt(PreparedStatement stmt, int index, Integer value) throws SQLException {
        if (value == null) {
            stmt.setNull(index, Types.INTEGER);
        } else {
            stmt.setInt(index, value);
        }
    }
}
