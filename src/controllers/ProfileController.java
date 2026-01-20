package controllers;

import client.MainApp;
import database.UserDAO;
import database.UserDAO.User;
import model.UserSession;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;
import java.time.format.DateTimeFormatter;
import java.time.LocalDateTime;

public class ProfileController {

    @FXML private Label usernameLabel;
    @FXML private Label fullNameLabel;
    @FXML private Label emailLabel;
    @FXML private Label bioLabel;
    @FXML private Label statusLabel;
    @FXML private Label memberSinceLabel;
    @FXML private Label lastLoginLabel;
    @FXML private Label loginCountLabel;
    @FXML private Label avatarLabel;
    @FXML private Circle statusDot;
    @FXML private Circle avatarCircle;
    
    private MainApp mainApp;
    private User currentUser;

    public void setMainApp(MainApp mainApp) {
        this.mainApp = mainApp;
    }

    @FXML
    public void initialize() {
        // Load current user data
        loadUserProfile();
    }
    
    private void loadUserProfile() {
        // Get current user from session
        UserSession session = UserSession.getInstance();
        if (session.isLoggedIn()) {
            currentUser = session.getCurrentUser();
            if (currentUser != null) {
                displayUserInfo();
            }
        }
    }
    
    private void displayUserInfo() {
        if (currentUser == null) return;
        
        // Basic info
        usernameLabel.setText(currentUser.getUsername());
        fullNameLabel.setText(currentUser.getFullName() != null ? currentUser.getFullName() : "Not specified");
        emailLabel.setText(currentUser.getEmail());
        bioLabel.setText(currentUser.getBio() != null ? currentUser.getBio() : "No bio available");
        
        // Status
        String status = currentUser.getStatus();
        statusLabel.setText(status != null ? capitalizeFirst(status) : "Offline");
        updateStatusDot(status);
        
        // Avatar (first letter of username)
        String firstLetter = currentUser.getUsername().substring(0, 1).toUpperCase();
        avatarLabel.setText(firstLetter);
        
        // Statistics
        if (currentUser.getCreatedAt() != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM yyyy");
            memberSinceLabel.setText(currentUser.getCreatedAt().format(formatter));
        } else {
            memberSinceLabel.setText("Unknown");
        }
        
        if (currentUser.getLastLogin() != null) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm");
            lastLoginLabel.setText(currentUser.getLastLogin().format(formatter));
        } else {
            lastLoginLabel.setText("Never");
        }
        
        loginCountLabel.setText(String.valueOf(currentUser.getLoginCount()));
    }
    
    private void updateStatusDot(String status) {
        if (statusDot == null) return;
        
        switch (status != null ? status.toLowerCase() : "offline") {
            case "online":
                statusDot.setFill(Color.web("#2ecc71")); // Green
                break;
            case "away":
                statusDot.setFill(Color.web("#f39c12")); // Orange
                break;
            case "busy":
                statusDot.setFill(Color.web("#e74c3c")); // Red
                break;
            default:
                statusDot.setFill(Color.web("#95a5a6")); // Gray
                break;
        }
    }
    
    private String capitalizeFirst(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    @FXML
    private void handleBack() {
        // Go back to chat screen
        if (mainApp != null && currentUser != null) {
            mainApp.showChatScreen(currentUser.getUsername(), "localhost", 12345);
        }
    }
    
    @FXML
    private void handleEditProfile() {
        // Create edit profile dialog
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Profile");
        dialog.setHeaderText("Update your profile information");
        
        // Create form
        VBox content = new VBox(15);
        content.setPrefWidth(400);
        
        // Full Name
        TextField fullNameField = new TextField(currentUser.getFullName());
        fullNameField.setPromptText("Enter your full name");
        
        // Bio
        TextArea bioField = new TextArea(currentUser.getBio());
        bioField.setPromptText("Tell us about yourself...");
        bioField.setPrefRowCount(3);
        bioField.setWrapText(true);
        
        content.getChildren().addAll(
            new Label("Full Name:"),
            fullNameField,
            new Label("Bio:"),
            bioField
        );
        
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                // Update user profile
                String newFullName = fullNameField.getText().trim();
                String newBio = bioField.getText().trim();
                
                if (newFullName.isEmpty()) newFullName = currentUser.getUsername();
                if (newBio.isEmpty()) newBio = null;
                
                boolean updated = UserDAO.updateUserProfile(currentUser.getId(), newFullName, newBio, null);
                
                if (updated) {
                    // Update current user object
                    currentUser.setFullName(newFullName);
                    currentUser.setBio(newBio);
                    
                    // Refresh display
                    displayUserInfo();
                    
                    showAlert("Success", "Profile updated successfully!", Alert.AlertType.INFORMATION);
                } else {
                    showAlert("Error", "Failed to update profile. Please try again.", Alert.AlertType.ERROR);
                }
            }
        });
    }
    
    @FXML
    private void handleChangePassword() {
        // Create change password dialog
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Change Password");
        dialog.setHeaderText("Enter your new password");
        
        VBox content = new VBox(15);
        content.setPrefWidth(350);
        
        PasswordField currentPasswordField = new PasswordField();
        currentPasswordField.setPromptText("Current password");
        
        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("New password");
        
        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Confirm new password");
        
        content.getChildren().addAll(
            new Label("Current Password:"),
            currentPasswordField,
            new Label("New Password:"),
            newPasswordField,
            new Label("Confirm Password:"),
            confirmPasswordField
        );
        
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                String currentPassword = currentPasswordField.getText();
                String newPassword = newPasswordField.getText();
                String confirmPassword = confirmPasswordField.getText();
                
                // Validate
                if (currentPassword.isEmpty() || newPassword.isEmpty()) {
                    showAlert("Error", "Please fill in all fields.", Alert.AlertType.ERROR);
                    return;
                }
                
                if (!newPassword.equals(confirmPassword)) {
                    showAlert("Error", "New passwords don't match.", Alert.AlertType.ERROR);
                    return;
                }
                
                if (newPassword.length() < 6) {
                    showAlert("Error", "New password must be at least 6 characters.", Alert.AlertType.ERROR);
                    return;
                }
                
                // Verify current password
                User verifyUser = UserDAO.authenticateUser(currentUser.getUsername(), currentPassword);
                if (verifyUser == null) {
                    showAlert("Error", "Current password is incorrect.", Alert.AlertType.ERROR);
                    return;
                }
                
                // TODO: Implement password change in UserDAO
                showAlert("Info", "Password change feature will be implemented soon.", Alert.AlertType.INFORMATION);
            }
        });
    }
    
    @FXML
    private void handleUpdateStatus() {
        // Create status selection dialog
        ChoiceDialog<String> dialog = new ChoiceDialog<>("Online", "Online", "Away", "Busy", "Offline");
        dialog.setTitle("Update Status");
        dialog.setHeaderText("Choose your status");
        dialog.setContentText("Status:");
        
        dialog.showAndWait().ifPresent(status -> {
            boolean updated = UserDAO.updateUserStatus(currentUser.getId(), status.toLowerCase());
            
            if (updated) {
                currentUser.setStatus(status.toLowerCase());
                displayUserInfo();
                showAlert("Success", "Status updated to " + status, Alert.AlertType.INFORMATION);
            } else {
                showAlert("Error", "Failed to update status.", Alert.AlertType.ERROR);
            }
        });
    }
    
    @FXML
    private void handleLogout() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Logout");
        alert.setHeaderText("Are you sure you want to logout?");
        alert.setContentText("You will be returned to the login screen.");
        
        alert.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                // Update user status to offline
                if (currentUser != null) {
                    UserDAO.updateUserStatus(currentUser.getId(), "offline");
                }
                
                // Clear session
                UserSession.getInstance().logout();
                
                // Return to login screen
                if (mainApp != null) {
                    mainApp.showLoginScreen();
                }
            }
        });
    }
    
    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    // Legacy method for backward compatibility
    public void setUsername(String username) {
        if (usernameLabel != null) {
            usernameLabel.setText(username);
        }
    }
}