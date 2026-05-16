package model;

import java.time.LocalDate;

public class AppointmentView {
    private int id;
    private String patientName;
    private String doctorName;
    private LocalDate appointmentDate;
    private String status;
    private int patientId;
    private int doctorId;

    public AppointmentView() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getPatientName() { return patientName; }
    public void setPatientName(String patientName) { this.patientName = patientName; }

    public String getDoctorName() { return doctorName; }
    public void setDoctorName(String doctorName) { this.doctorName = doctorName; }

    public LocalDate getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDate appointmentDate) { this.appointmentDate = appointmentDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }

    public String getStatusDisplay() {
        if (status == null) {
            return "Unknown";
        }

        return switch (status) {
            case "SCHEDULED" -> "Scheduled";
            case "CHECKED_IN" -> "Checked In";
            case "IN_CONSULTATION" -> "In Consultation";
            case "AWAITING_LAB" -> "Awaiting Lab";
            case "AWAITING_PHARMACY" -> "Awaiting Pharmacy";
            case "AWAITING_BILLING" -> "Awaiting Billing";
            case "READY_FOR_DISCHARGE" -> "Ready For Discharge";
            case "COMPLETED" -> "Completed";
            case "CANCELLED" -> "Cancelled";
            case "NO_SHOW" -> "No Show";
            default -> status;
        };
    }
}
