package model;

import java.time.LocalDate;
import java.time.LocalTime;

public class Appointment {
    private int id;
    private int patientId;
    private int doctorId;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private Priority priority;
    private String reason;
    private Status status;
    private String notes;

    public enum Priority {
        LOW, NORMAL, HIGH, CRITICAL
    }

    public enum Status {
        SCHEDULED,
        CHECKED_IN,
        IN_CONSULTATION,
        AWAITING_LAB,
        AWAITING_PHARMACY,
        AWAITING_BILLING,
        READY_FOR_DISCHARGE,
        COMPLETED,
        CANCELLED,
        NO_SHOW
    }

    public Appointment() {
        this.status = Status.SCHEDULED;
        this.priority = Priority.NORMAL;
    }

    public Appointment(int id, int patientId, int doctorId, LocalDate appointmentDate) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.appointmentDate = appointmentDate;
        this.status = Status.SCHEDULED;
        this.priority = Priority.NORMAL;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getPatientId() { return patientId; }
    public void setPatientId(int patientId) { this.patientId = patientId; }

    public int getDoctorId() { return doctorId; }
    public void setDoctorId(int doctorId) { this.doctorId = doctorId; }

    public LocalDate getAppointmentDate() { return appointmentDate; }
    public void setAppointmentDate(LocalDate appointmentDate) { this.appointmentDate = appointmentDate; }

    public LocalTime getAppointmentTime() { return appointmentTime; }
    public void setAppointmentTime(LocalTime appointmentTime) { this.appointmentTime = appointmentTime; }

    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
