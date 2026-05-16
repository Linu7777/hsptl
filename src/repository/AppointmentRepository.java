package repository;

import config.DatabaseConfig;
import model.Appointment;
import model.AppointmentView;

import java.sql.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentRepository {

    public int save(Appointment appointment) {
        String sql = "INSERT INTO appointments (patient_id, doctor_id, appointment_date, appointment_time, priority, reason, status, notes) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, appointment.getPatientId());
            stmt.setInt(2, appointment.getDoctorId());
            stmt.setDate(3, Date.valueOf(appointment.getAppointmentDate()));

            if (appointment.getAppointmentTime() != null) {
                stmt.setTime(4, Time.valueOf(appointment.getAppointmentTime()));
            } else {
                stmt.setNull(4, Types.TIME);
            }

            String priority = appointment.getPriority() != null
                ? appointment.getPriority().name()
                : Appointment.Priority.NORMAL.name();
            stmt.setString(5, priority);
            stmt.setString(6, appointment.getReason());
            stmt.setString(7, appointment.getStatus().name());
            stmt.setString(8, appointment.getNotes());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return -1;
    }

    public void updateStatus(int id, String status) {
        String sql = "UPDATE appointments SET status = ? WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status);
            stmt.setInt(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void delete(int id) {
        String sql = "DELETE FROM appointments WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Appointment> findAll() {
        List<Appointment> appointments = new ArrayList<>();
        String sql = "SELECT * FROM appointments ORDER BY appointment_date DESC, appointment_time DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                appointments.add(mapResultSetToAppointment(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return appointments;
    }

    public List<AppointmentView> findAllWithNames() {
        List<AppointmentView> appointments = new ArrayList<>();
        String sql = "SELECT a.id, a.patient_id, a.doctor_id, p.name AS patient_name, " +
                     "COALESCE(d.name, 'Unassigned Doctor') AS doctor_name, a.appointment_date, a.status " +
                     "FROM appointments a " +
                     "JOIN patients p ON a.patient_id = p.id " +
                     "LEFT JOIN doctors d ON a.doctor_id = d.id " +
                     "ORDER BY a.appointment_date DESC, a.id DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                appointments.add(mapResultSetToAppointmentView(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return appointments;
    }

    public List<AppointmentView> searchWithNames(String searchTerm) {
        List<AppointmentView> appointments = new ArrayList<>();
        String sql = "SELECT a.id, a.patient_id, a.doctor_id, p.name AS patient_name, " +
                     "COALESCE(d.name, 'Unassigned Doctor') AS doctor_name, a.appointment_date, a.status " +
                     "FROM appointments a " +
                     "JOIN patients p ON a.patient_id = p.id " +
                     "LEFT JOIN doctors d ON a.doctor_id = d.id " +
                     "WHERE p.name LIKE ? OR d.name LIKE ? " +
                     "ORDER BY a.appointment_date DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            String pattern = "%" + searchTerm + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                appointments.add(mapResultSetToAppointmentView(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return appointments;
    }

    public List<Appointment> findByDoctorId(int doctorId) {
        List<Appointment> appointments = new ArrayList<>();
        String sql = "SELECT * FROM appointments WHERE doctor_id = ? ORDER BY appointment_date DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, doctorId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                appointments.add(mapResultSetToAppointment(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return appointments;
    }

    public List<AppointmentView> findByDoctorIdWithNames(int doctorId) {
        List<AppointmentView> appointments = new ArrayList<>();
        String sql = "SELECT a.id, a.patient_id, a.doctor_id, p.name AS patient_name, " +
                     "COALESCE(d.name, 'Unassigned Doctor') AS doctor_name, a.appointment_date, a.status " +
                     "FROM appointments a " +
                     "JOIN patients p ON a.patient_id = p.id " +
                     "LEFT JOIN doctors d ON a.doctor_id = d.id " +
                     "WHERE a.doctor_id = ? " +
                     "ORDER BY a.appointment_date DESC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, doctorId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                appointments.add(mapResultSetToAppointmentView(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return appointments;
    }

    private Appointment mapResultSetToAppointment(ResultSet rs) throws SQLException {
        Appointment appointment = new Appointment();
        appointment.setId(rs.getInt("id"));
        appointment.setPatientId(rs.getInt("patient_id"));
        appointment.setDoctorId(rs.getInt("doctor_id"));
        appointment.setAppointmentDate(rs.getDate("appointment_date").toLocalDate());

        Time appointmentTime = rs.getTime("appointment_time");
        if (appointmentTime != null) {
            appointment.setAppointmentTime(appointmentTime.toLocalTime());
        }

        String priority = rs.getString("priority");
        if (priority != null) {
            appointment.setPriority(Appointment.Priority.valueOf(priority));
        }

        appointment.setReason(rs.getString("reason"));
        appointment.setNotes(rs.getString("notes"));

        String status = rs.getString("status");
        if (status != null) {
            appointment.setStatus(Appointment.Status.valueOf(status));
        }
        return appointment;
    }

    private AppointmentView mapResultSetToAppointmentView(ResultSet rs) throws SQLException {
        AppointmentView av = new AppointmentView();
        av.setId(rs.getInt("id"));
        av.setPatientId(rs.getInt("patient_id"));
        av.setDoctorId(rs.getInt("doctor_id"));
        av.setPatientName(rs.getString("patient_name"));
        av.setDoctorName(rs.getString("doctor_name"));
        av.setAppointmentDate(rs.getDate("appointment_date").toLocalDate());
        av.setStatus(rs.getString("status"));
        return av;
    }
}
