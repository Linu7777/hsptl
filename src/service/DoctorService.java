package service;

import model.Doctor;
import repository.DoctorRepository;

import java.util.List;
import java.util.Optional;

public class DoctorService {

    private final DoctorRepository doctorRepository;

    public DoctorService() {
        this.doctorRepository = new DoctorRepository();
    }

    public void addDoctor(Doctor doctor) {
        if (doctor.getName() == null || doctor.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Doctor name is required");
        }
        doctorRepository.save(doctor);
    }

    public void deleteDoctor(int doctorId) {
        doctorRepository.delete(doctorId);
    }

    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAll();
    }

    public Optional<Doctor> getDoctorById(int id) {
        return doctorRepository.findById(id);
    }

    public Optional<Doctor> getDoctorByUserId(int userId) {
        return doctorRepository.findByUserId(userId);
    }
}
