package controllers;

import client.MainApp;
import database.UserDAO;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.paint.Color;

public class SignupController {
    
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private TextField emailField;
    @FXML private TextField fullNameField;
    @FXML private Label errorLabel;
    
    private MainApp mainApp;
    
    @FXML
    public void initialize() {
        // Clear error label initially
        errorLabel.setText("");
        errorLabel.setTextFill(Color.RED);
    }
    
    public void setMainApp(MainApp mainApp) {
        this.mainApp = mainApp;
    }
    
    @FXML
    private void handleSignup() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        String email = emailField.getText().trim();
        String fullName = fullNameField != null ? fullNameField.getText().trim() : "";
        
        // If fullName field doesn't exist, use username as fullName
        if (fullName.isEmpty()) {
            fullName = username;
        }
        
        // Validation
        if (username.isEmpty()) {
            showError("Username cannot be empty");
            return;
        }
        
        if (password.isEmpty()) {
            showError("Password cannot be empty");
            return;
        }
        
        if (!password.equals(confirmPassword)) {
            showError("Passwords do not match");
            return;
        }
        
        if (email.isEmpty()) {
            showError("Email cannot be empty");
            return;
        }
        
        if (!isValidEmail(email)) {
            showError("Invalid email format");
            return;
        }
        
        // Check username length (matches database constraint)
        if (username.length() < 3 || username.length() > 20) {
            showError("Username must be 3-20 characters");
            return;
        }
        
        // Check password strength
        if (password.length() < 6) {
            showError("Password must be at least 6 characters");
            return;
        }
        
        // Check if username already exists
        if (UserDAO.usernameExists(username)) {
            showError("Username already exists. Please choose another.");
            return;
        }
        
        // Check if email already exists
        if (UserDAO.emailExists(email)) {
            showError("Email already registered. Please use another email.");
            return;
        }
        
        // Show processing message
        showInfo("Creating account...");
        
        try {
            // Register user in database
            boolean success = UserDAO.registerUser(username, password, email, fullName);
            
            if (success) {
                System.out.println("User registered successfully:");
                System.out.println("Username: " + username);
                System.out.println("Email: " + email);
                System.out.println("Full Name: " + fullName);
                
                // Show success message
                showSuccess("Registration successful! Redirecting to login...");
                
                // Redirect to login after 2 seconds
                new Thread(() -> {
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                    javafx.application.Platform.runLater(() -> {
                        mainApp.showLoginScreen();
                    });
                }).start();
                
            } else {
                showError("Registration failed. Please try again.");
            }
            
        } catch (Exception e) {
            showError("Registration error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    @FXML
    private void handleLoginRedirect() {
        mainApp.showLoginScreen();
    }
    
    @FXML
    private void handleClear() {
        usernameField.clear();
        passwordField.clear();
        confirmPasswordField.clear();
        emailField.clear();
        if (fullNameField != null) {
            fullNameField.clear();
        }
        errorLabel.setText("");
    }
    
    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setTextFill(Color.RED);
    }
    
    private void showSuccess(String message) {
        errorLabel.setText(message);
        errorLabel.setTextFill(Color.GREEN);
    }
    
    private void showInfo(String message) {
        errorLabel.setText(message);
        errorLabel.setTextFill(Color.BLUE);
    }
    
    private boolean isValidEmail(String email) {
        // Enhanced email validation
        return email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }
}