package service;

import model.User;
import repository.UserRepository;

import java.util.List;

public class UserService {

    private final UserRepository userRepository;

    public UserService() {
        this.userRepository = new UserRepository();
    }

    public List<User> getDoctorUsers() {
        return userRepository.findByRole(User.Role.DOCTOR);
    }

    public List<User> getUnassignedDoctorUsers() {
        return userRepository.findUnassignedDoctorUsers();
    }
}
