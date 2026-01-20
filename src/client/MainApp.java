package client;

import controllers.ChatController;
import controllers.LoginController;
import controllers.ProfileController;
import controllers.AdminDashboardController;
import controllers.SignupController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    private Stage primaryStage;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        primaryStage.setTitle("JavaFX Chat");
        primaryStage.setOnCloseRequest(e -> System.exit(0));
        showLoginScreen(); // Start with login screen
    }

    public void showLoginScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/login.fxml"));
            Parent root = loader.load();
            
            // Link MainApp to LoginController
            LoginController controller = loader.getController();
            controller.setMainApp(this); 

            Scene scene = new Scene(root, 400, 350);
            if (getClass().getResource("/styles.css") != null) {
                scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
            }
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ADD THIS NEW METHOD FOR SIGNUP SCREEN
    public void showSignupScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/signup.fxml"));
            Parent root = loader.load();
            
            // Link MainApp to SignupController
            SignupController controller = loader.getController();
            controller.setMainApp(this);

            Scene scene = new Scene(root, 450, 600);
            if (getClass().getResource("/styles.css") != null) {
                scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
            }
            primaryStage.setScene(scene);
            primaryStage.setTitle("Sign Up - JavaFX Chat");
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Error loading signup screen: " + e.getMessage());
        }
    }

    public void showChatScreen(String username, String serverAddress, int port) {
        try {
            System.out.println("🚀 Attempting to connect to chat server...");
            System.out.println("   Server: " + serverAddress + ":" + port);
            System.out.println("   Username: " + username);
            
            ChatClient chatClient = new ChatClient(serverAddress, port, username);
            if (!chatClient.connect()) {
                System.out.println("❌ Failed to connect to chat server!");
                
                // Show error dialog and return to login
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Connection Error");
                alert.setHeaderText("Cannot connect to chat server");
                alert.setContentText("Failed to connect to " + serverAddress + ":" + port + 
                                   "\n\nPlease make sure the chat server is running.\n" +
                                   "You can start it by running ChatServer.java");
                alert.showAndWait();
                
                // Return to login screen
                showLoginScreen();
                return;
            }

            System.out.println("✅ Connected to chat server successfully!");

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/chat.fxml"));
            Parent root = loader.load();
            
            ChatController controller = loader.getController();
            controller.setChatClient(chatClient, username, this); 

            Scene scene = new Scene(root, 800, 600);
            if (getClass().getResource("/styles.css") != null) {
                scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
            }
            
            primaryStage.setScene(scene);
            primaryStage.setTitle("Chat Room - " + username);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception e) {
            System.err.println("❌ Error showing chat screen: " + e.getMessage());
            e.printStackTrace();
            
            // Show error and return to login
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText("Failed to load chat screen");
            alert.setContentText("Error: " + e.getMessage());
            alert.showAndWait();
            
            showLoginScreen();
        }
    }

    public void showAdminDashboard(String username, String serverAddress, int port) {
        try {
            ChatClient chatClient = new ChatClient(serverAddress, port, username);
            if (!chatClient.connect()) {
                // Return to login or show error if connection fails
                return;
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/admindashboard.fxml"));
            Parent root = loader.load();
            
            AdminDashboardController controller = loader.getController();
            controller.setChatClient(chatClient); 

            Scene scene = new Scene(root, 800, 600);
            if (getClass().getResource("/styles.css") != null) {
                scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
            }
            
            primaryStage.setScene(scene);
            primaryStage.setTitle("Admin Dashboard - JavaFX Chat");
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void showProfileScreen(String username) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/profile.fxml"));
            Parent root = loader.load();

            ProfileController controller = loader.getController();
            controller.setMainApp(this);
            controller.setUsername(username);

            Scene scene = new Scene(root, 400, 300);
            primaryStage.setScene(scene);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}