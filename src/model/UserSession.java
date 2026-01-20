package model;

import database.UserDAO.User;

public class UserSession {
    private static UserSession instance;
    
    private User currentUser;
    private String sessionToken;
    private boolean isLoggedIn;
    
    private UserSession() {
        this.currentUser = null;
        this.sessionToken = null;
        this.isLoggedIn = false;
    }
    
    public static UserSession getInstance() {
        if (instance == null) {
            instance = new UserSession();
        }
        return instance;
    }
    
    public void setCurrentUser(User user) {
        this.currentUser = user;
        this.isLoggedIn = (user != null);
        if (user != null) {
            System.out.println("User session created: " + user.getUsername());
        }
    }
    
    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }
    
    public void logout() {
        if (currentUser != null) {
            System.out.println("User logged out: " + currentUser.getUsername());
        }
        this.currentUser = null;
        this.sessionToken = null;
        this.isLoggedIn = false;
    }
    
    public boolean isLoggedIn() {
        return isLoggedIn && currentUser != null;
    }
    
    // Getters for current user
    public User getCurrentUser() { 
        return currentUser; 
    }
    
    public String getSessionToken() { 
        return sessionToken; 
    }
    
    public int getUserId() { 
        return currentUser != null ? currentUser.getId() : 0; 
    }
    
    public String getUsername() { 
        return currentUser != null ? currentUser.getUsername() : ""; 
    }
    
    public String getFullName() { 
        return currentUser != null ? currentUser.getFullName() : ""; 
    }
    
    public String getEmail() { 
        return currentUser != null ? currentUser.getEmail() : ""; 
    }
    
    public boolean isAdmin() { 
        return currentUser != null ? currentUser.isAdmin() : false; 
    }
    
    public String getStatus() { 
        return currentUser != null ? currentUser.getStatus() : "offline"; 
    }
    
    public void setStatus(String status) {
        if (currentUser != null) {
            currentUser.setStatus(status);
        }
    }
    
    // Legacy methods for backward compatibility
    public void login(int userId, String username, String fullName, String email, boolean isAdmin, String status) {
        User user = new User();
        user.setId(userId);
        user.setUsername(username);
        user.setFullName(fullName);
        user.setEmail(email);
        user.setAdmin(isAdmin);
        user.setStatus(status);
        setCurrentUser(user);
    }
    
    public void login(int userId, String username, boolean isAdmin) {
        login(userId, username, "", "", isAdmin, "online");
    }
    
    // For testing - create a dummy user
    public void createTestSession() {
        login(1, "testuser", "Test User", "test@example.com", false, "online");
        System.out.println("Test session created for: testuser");
    }
}