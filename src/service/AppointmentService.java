package service;

import model.Appointment;
import model.AppointmentView;
import repository.AppointmentRepository;
import repository.WorkflowRepository;
import util.SessionManager;

import java.util.List;

public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final WorkflowRepository workflowRepository;

    public AppointmentService() {
        this.appointmentRepository = new AppointmentRepository();
        this.workflowRepository = new WorkflowRepository();
    }

    public void createAppointment(Appointment appointment) {
        if (appointment.getPatientId() <= 0) {
            throw new IllegalArgumentException("Valid patient is required");
        }
        if (appointment.getDoctorId() <= 0) {
            throw new IllegalArgumentException("Valid doctor is required");
        }
        if (appointment.getAppointmentDate() == null) {
            throw new IllegalArgumentException("Appointment date is required");
        }

        int appointmentId = appointmentRepository.save(appointment);
        if (appointmentId > 0) {
            Integer createdBy = SessionManager.getCurrentUser() != null
                ? SessionManager.getCurrentUser().getId()
                : null;
            workflowRepository.bootstrapVisitForAppointment(appointmentId, createdBy);
        }
    }

    public void updateStatus(int appointmentId, String status) {
        appointmentRepository.updateStatus(appointmentId, status);
    }

    public void deleteAppointment(int appointmentId) {
        appointmentRepository.delete(appointmentId);
    }

    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAll();
    }

    public List<AppointmentView> getAllAppointmentsWithNames() {
        return appointmentRepository.findAllWithNames();
    }

    public List<AppointmentView> searchAppointments(String searchTerm) {
        return appointmentRepository.searchWithNames(searchTerm);
    }

    public List<Appointment> getAppointmentsByDoctor(int doctorId) {
        return appointmentRepository.findByDoctorId(doctorId);
    }

    public List<AppointmentView> getAppointmentsByDoctorWithNames(int doctorId) {
        return appointmentRepository.findByDoctorIdWithNames(doctorId);
    }
}
