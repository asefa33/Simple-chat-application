package controllers;

import client.MainApp;
import database.UserDAO;
import database.UserDAO.User;
import database.SessionDAO;
import model.UserSession;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.PasswordField;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

public class LoginController {

    // Login form fields
    @FXML private TextField usernameEmailField;
    @FXML private PasswordField passwordField;
    @FXML private TextField serverField;
    @FXML private CheckBox adminCheckBox;
    
    // Signup form fields
    @FXML private TextField signupUsernameField;
    @FXML private TextField signupFullNameField;
    @FXML private TextField signupEmailField;
    @FXML private PasswordField signupPasswordField;
    @FXML private PasswordField signupConfirmPasswordField;
    
    // UI elements
    @FXML private Label statusLabel;
    @FXML private Label headerSubtitle;
    @FXML private Button loginTabButton;
    @FXML private Button signupTabButton;
    @FXML private VBox loginForm;
    @FXML private VBox signupForm;
    @FXML private VBox quickInfo;

    private MainApp mainApp;
    private boolean isSignupMode = false;

    public void setMainApp(MainApp mainApp) {
        this.mainApp = mainApp;
    }
    
    @FXML
    public void initialize() {
        // Set default server value
        serverField.setText("localhost");
        
        // Initialize admin controls
        if (adminCheckBox != null) {
            adminCheckBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal) {
                    usernameEmailField.setText("Admin");
                    usernameEmailField.setDisable(true);
                    passwordField.setText("admin123");
                } else {
                    usernameEmailField.setText("");
                    usernameEmailField.setDisable(false);
                    passwordField.setText("");
                }
            });
        }
        
        // Show login form by default
        showLoginForm();
    }
    
    @FXML
    private void showLoginForm() {
        isSignupMode = false;
        
        // Update tab buttons
        loginTabButton.setStyle("-fx-background-color: white; -fx-text-fill: #2c3e50; -fx-font-weight: bold; " +
                               "-fx-padding: 10 30; -fx-background-radius: 25 0 0 25; -fx-border-width: 0;");
        signupTabButton.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-font-weight: bold; " +
                                "-fx-padding: 10 30; -fx-background-radius: 0 25 25 0; -fx-border-width: 0;");
        
        // Update header
        headerSubtitle.setText("Welcome Back");
        
        // Show/hide forms
        loginForm.setVisible(true);
        loginForm.setManaged(true);
        signupForm.setVisible(false);
        signupForm.setManaged(false);
        quickInfo.setVisible(true);
        quickInfo.setManaged(true);
        
        // Clear status
        statusLabel.setText("");
    }
    
    @FXML
    private void showSignupForm() {
        isSignupMode = true;
        
        // Update tab buttons
        loginTabButton.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-font-weight: bold; " +
                               "-fx-padding: 10 30; -fx-background-radius: 25 0 0 25; -fx-border-width: 0;");
        signupTabButton.setStyle("-fx-background-color: white; -fx-text-fill: #2c3e50; -fx-font-weight: bold; " +
                                "-fx-padding: 10 30; -fx-background-radius: 0 25 25 0; -fx-border-width: 0;");
        
        // Update header
        headerSubtitle.setText("Join Our Community");
        
        // Show/hide forms
        loginForm.setVisible(false);
        loginForm.setManaged(false);
        signupForm.setVisible(true);
        signupForm.setManaged(true);
        quickInfo.setVisible(false);
        quickInfo.setManaged(false);
        
        // Clear status
        statusLabel.setText("");
    }

    @FXML
    private void handleLogin() {
        String usernameOrEmail = usernameEmailField.getText().trim();
        String password = passwordField.getText(); // Don't trim password - it might be intentional
        String server = serverField.getText().trim();

        System.out.println("🔐 Login attempt from UI:");
        System.out.println("   Username/Email: '" + usernameOrEmail + "'");
        System.out.println("   Password length: " + password.length());
        System.out.println("   Server: '" + server + "'");

        if (usernameOrEmail.isEmpty()) {
            statusLabel.setText("Please enter username or email!");
            statusLabel.setStyle("-fx-text-fill: red;");
            return;
        }

        if (password.isEmpty()) {
            statusLabel.setText("Please enter password!");
            statusLabel.setStyle("-fx-text-fill: red;");
            return;
        }

        if (server.isEmpty()) {
            statusLabel.setText("Server IP is required!");
            statusLabel.setStyle("-fx-text-fill: red;");
            return;
        }

        statusLabel.setText("Authenticating...");
        statusLabel.setStyle("-fx-text-fill: blue;");

        // Run authentication in background thread
        new Thread(() -> {
            try {
                // Authenticate user with database
                User user = UserDAO.authenticateUser(usernameOrEmail, password);
                
                // Update UI on JavaFX Application Thread
                javafx.application.Platform.runLater(() -> {
                    if (user != null) {
                        // Create session
                        String sessionToken = SessionDAO.createSession(user.getId(), "127.0.0.1", "JavaFX Client");
                        
                        if (sessionToken != null) {
                            // Store user session
                            UserSession.getInstance().setCurrentUser(user);
                            UserSession.getInstance().setSessionToken(sessionToken);
                            
                            statusLabel.setText("Login successful!");
                            statusLabel.setStyle("-fx-text-fill: green;");
                            
                            System.out.println("✅ Login successful for: " + user.getUsername());
                            
                            // Determine login type based on user role
                            if (user.isAdmin()) {
                                // Show admin dashboard
                                mainApp.showAdminDashboard(user.getUsername(), server, 12345);
                            } else {
                                // Show regular chat screen
                                mainApp.showChatScreen(user.getUsername(), server, 12345);
                            }
                        } else {
                            statusLabel.setText("Failed to create session!");
                            statusLabel.setStyle("-fx-text-fill: red;");
                            System.out.println("❌ Session creation failed for: " + user.getUsername());
                        }
                    } else {
                        // Check if it's a common issue
                        if (usernameOrEmail.equalsIgnoreCase("admin")) {
                            statusLabel.setText("Try: Username 'Admin' (capital A) with password 'admin123'");
                        } else if (usernameOrEmail.toLowerCase().contains("admin")) {
                            statusLabel.setText("Admin username is 'Admin' (capital A), password 'admin123'");
                        } else {
                            statusLabel.setText("Invalid username/email or password! Check console for available users.");
                        }
                        statusLabel.setStyle("-fx-text-fill: red;");
                        System.out.println("❌ Authentication failed for: " + usernameOrEmail);
                    }
                });
                
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    statusLabel.setText("Login error: " + e.getMessage());
                    statusLabel.setStyle("-fx-text-fill: red;");
                });
                System.out.println("❌ Login exception: " + e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }
    
    @FXML
    private void handleSignup() {
        String username = signupUsernameField.getText().trim();
        String fullName = signupFullNameField.getText().trim();
        String email = signupEmailField.getText().trim();
        String password = signupPasswordField.getText();
        String confirmPassword = signupConfirmPasswordField.getText();
        
        // If fullName is empty, use username
        if (fullName.isEmpty()) {
            fullName = username;
        }
        
        // Validation
        if (username.isEmpty()) {
            showSignupError("Username cannot be empty");
            return;
        }
        
        if (password.isEmpty()) {
            showSignupError("Password cannot be empty");
            return;
        }
        
        if (!password.equals(confirmPassword)) {
            showSignupError("Passwords do not match");
            return;
        }
        
        if (email.isEmpty()) {
            showSignupError("Email cannot be empty");
            return;
        }
        
        if (!isValidEmail(email)) {
            showSignupError("Invalid email format");
            return;
        }
        
        // Check username length (matches database constraint)
        if (username.length() < 3 || username.length() > 20) {
            showSignupError("Username must be 3-20 characters");
            return;
        }
        
        // Check password strength
        if (password.length() < 6) {
            showSignupError("Password must be at least 6 characters");
            return;
        }
        
        // Show processing message
        showSignupInfo("Creating account...");
        
        // Create final copies for lambda expression
        final String finalUsername = username;
        final String finalPassword = password;
        final String finalEmail = email;
        final String finalFullName = fullName;
        
        // Run registration in background thread to avoid blocking UI
        new Thread(() -> {
            try {
                // Register user in database
                boolean success = UserDAO.registerUser(finalUsername, finalPassword, finalEmail, finalFullName);
                
                // Update UI on JavaFX Application Thread
                javafx.application.Platform.runLater(() -> {
                    if (success) {
                        // Show success message
                        showSignupSuccess("Account created successfully! You can now login.");
                        
                        System.out.println("✅ Registration successful for user: " + finalUsername);
                        
                        // Clear signup form
                        clearSignupForm();
                        
                        // Switch to login form after 3 seconds and pre-fill username
                        new Thread(() -> {
                            try {
                                Thread.sleep(3000);
                            } catch (InterruptedException e) {
                                e.printStackTrace();
                            }
                            javafx.application.Platform.runLater(() -> {
                                showLoginForm();
                                // Pre-fill the username/email field
                                usernameEmailField.setText(finalUsername);
                                showSignupSuccess("Welcome! Please login with your new account.");
                            });
                        }).start();
                        
                    } else {
                        showSignupError("Registration failed. Please try again.");
                        System.out.println("❌ Registration failed for user: " + finalUsername);
                    }
                });
                
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    showSignupError("Registration error: " + e.getMessage());
                });
                System.out.println("❌ Registration exception for user: " + finalUsername);
                e.printStackTrace();
            }
        }).start();
    }
    
    @FXML
    private void handleClearSignup() {
        clearSignupForm();
        statusLabel.setText("");
    }
    
    private void clearSignupForm() {
        signupUsernameField.clear();
        signupFullNameField.clear();
        signupEmailField.clear();
        signupPasswordField.clear();
        signupConfirmPasswordField.clear();
    }
    
    private void showSignupError(String message) {
        statusLabel.setText("❌ " + message);
        statusLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
    }
    
    private void showSignupSuccess(String message) {
        statusLabel.setText("✅ " + message);
        statusLabel.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
    }
    
    private void showSignupInfo(String message) {
        statusLabel.setText("ℹ️ " + message);
        statusLabel.setStyle("-fx-text-fill: blue; -fx-font-weight: bold;");
    }
    
    private boolean isValidEmail(String email) {
        // Enhanced email validation
        return email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }
    
    @FXML
    private void handleSignupRedirect() {
        showSignupForm();
    }
    
    @FXML
    private void handleForgotPassword() {
        statusLabel.setText("Forgot password feature coming soon!");
        statusLabel.setStyle("-fx-text-fill: orange;");
    }
}