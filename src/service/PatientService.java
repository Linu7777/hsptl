package service;

import model.Patient;
import repository.PatientRepository;

import java.util.List;
import java.util.Optional;

public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService() {
        this.patientRepository = new PatientRepository();
    }

    public void registerPatient(Patient patient) {
        if (patient.getName() == null || patient.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Patient name is required");
        }
        patientRepository.save(patient);
    }

    public void deletePatient(int patientId) {
        patientRepository.delete(patientId);
    }

    public List<Patient> getAllPatients() {
        return patientRepository.findAll();
    }

    public List<Patient> searchPatients(String searchTerm) {
        return patientRepository.search(searchTerm);
    }

    public Optional<Patient> getPatientById(int id) {
        return patientRepository.findById(id);
    }
}
