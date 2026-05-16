package util;

import model.User;

public class SessionManager {
    
    private static User currentUser;
    private static Integer doctorId; // For doctor users
    
    public static void setCurrentUser(User user) {
        currentUser = user;
    }
    
    public static User getCurrentUser() {
        return currentUser;
    }
    
    public static void setDoctorId(Integer id) {
        doctorId = id;
    }
    
    public static Integer getDoctorId() {
        return doctorId;
    }
    
    public static void logout() {
        currentUser = null;
        doctorId = null;
    }
    
    public static boolean isLoggedIn() {
        return currentUser != null;
    }
}
