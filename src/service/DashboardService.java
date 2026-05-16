package service;

import config.DatabaseConfig;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DashboardService {

    public int getDoctorCount() {
        return getCount("SELECT COUNT(*) FROM doctors");
    }

    public int getDepartmentCount() {
        return getCount("SELECT COUNT(*) FROM departments");
    }

    public int getPatientCount() {
        return getCount("SELECT COUNT(*) FROM patients");
    }

    public int getAppointmentCount() {
        return getCount("SELECT COUNT(*) FROM appointments");
    }

    public int getTodayAppointmentCount() {
        return getCount("SELECT COUNT(*) FROM appointments WHERE appointment_date = CURDATE()");
    }

    public int getAppointmentCountByDoctor(int doctorId) {
        return getCount("SELECT COUNT(*) FROM appointments WHERE doctor_id = ?", doctorId);
    }

    public int getTodayAppointmentCountByDoctor(int doctorId) {
        return getCount(
            "SELECT COUNT(*) FROM appointments WHERE doctor_id = ? AND appointment_date = CURDATE()",
            doctorId
        );
    }

    public int getPatientCountByDoctor(int doctorId) {
        return getCount(
            "SELECT COUNT(DISTINCT patient_id) FROM appointments WHERE doctor_id = ?",
            doctorId
        );
    }

    public int getActiveVisitCount() {
        return getCount("SELECT COUNT(*) FROM visits WHERE status = 'ACTIVE'");
    }

    public int getPendingTaskCount() {
        return getCount("SELECT COUNT(*) FROM care_tasks WHERE status = 'PENDING'");
    }

    private int getCount(String sql) {
        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    private int getCount(String sql, int param) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, param);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}
