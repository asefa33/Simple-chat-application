package controllers;

import client.ChatClient;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import java.util.Timer;
import java.util.TimerTask;

public class AdminDashboardController {

    @FXML private TableView<UserSession> userTable;
    @FXML private TableColumn<UserSession, String> colUsername;
    @FXML private TableColumn<UserSession, String> colStatus;
    @FXML private Label totalUsersLabel;
    @FXML private TextArea serverLog;

    private ChatClient chatClient;
    private ObservableList<UserSession> userList = FXCollections.observableArrayList();

    // Inner class for UserSession
    public static class UserSession {
        private final StringProperty username;
        private final StringProperty status;
        
        public UserSession(String username, String status) {
            this.username = new SimpleStringProperty(username);
            this.status = new SimpleStringProperty(status);
        }
        
        // Getters
        public String getUsername() {
            return username.get();
        }
        
        public String getStatus() {
            return status.get();
        }
        
        // Property getters (for TableView binding)
        public StringProperty usernameProperty() {
            return username;
        }
        
        public StringProperty statusProperty() {
            return status;
        }
        
        // Setters
        public void setUsername(String username) {
            this.username.set(username);
        }
        
        public void setStatus(String status) {
            this.status.set(status);
        }
    }

    @FXML
    public void initialize() {
        System.out.println("AdminDashboardController initialized");
        
        // Link table columns to our UserSession properties
        colUsername.setCellValueFactory(cellData -> cellData.getValue().usernameProperty());
        colStatus.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        userTable.setItems(userList);
        
        // Add a placeholder for when the table is empty
        userTable.setPlaceholder(new Label("No active users connected."));
        
        // Configure server log
        serverLog.setWrapText(true);
        
        // Make table selectable
        userTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
    }
    
    // DEBUG METHOD - Add test users to verify table works (EMERGENCY ONLY)
    private void addTestUsers() {
        // This method is now ONLY for emergency debugging
        Platform.runLater(() -> {
            serverLog.appendText("[EMERGENCY] Adding emergency test users\n");
            userList.add(new UserSession("TestUser1", "Online"));
            userList.add(new UserSession("TestUser2", "Online"));
            userList.add(new UserSession("Admin", "ADMIN (Root)"));
            totalUsersLabel.setText("Active Sessions: " + userList.size());
            serverLog.appendText("[EMERGENCY] Added test users for debugging only\n");
        });
    }

    public void setChatClient(ChatClient chatClient) {
        System.out.println("AdminDashboardController: setChatClient called");
        this.chatClient = chatClient;

        // CLEAR any existing test users first
        userList.clear();
        totalUsersLabel.setText("Active Sessions: 0");
        
        // Request user list from server when dashboard loads
        if (chatClient != null) {
            System.out.println("Sending /getusers command to server");
            chatClient.sendMessage("/getusers");
            serverLog.appendText("[SYSTEM] Requesting user list from server...\n");
            
            // REMOVE or COMMENT OUT the auto-refresh:
            // startAutoRefresh(); // Comment this line out!
            
            // Listen for server messages - MOVE INSIDE NULL CHECK
            chatClient.setMessageListener(msg -> Platform.runLater(() -> {
                if (msg == null) {
                    System.out.println("Received null message");
                    return;
                }
                
                String raw = msg.trim();
                System.out.println("ADMIN RECEIVED FROM SERVER: \"" + raw + "\"");
                serverLog.appendText("[RAW] " + raw + "\n");
                
                // FIX 4: Better debugging - show what we received
                if (raw.isEmpty() || raw.equals("/getusers")) {
                    System.out.println("Ignoring empty or echo message: " + raw);
                    return;
                }

                // 1. Check for USER_LIST update - FIXED: More flexible checking
                if (raw.contains("USER_LIST") || raw.contains("user_list")) {
                    System.out.println("Detected USER_LIST message from server");
                    serverLog.appendText("[PARSING] Processing REAL user list from server\n");
                    
                    // Extract user list data - handle different formats
                    String userListData = extractUserListData(raw);
                    if (!userListData.isEmpty()) {
                        System.out.println("Extracted REAL user data from server: " + userListData);
                        updateTable(userListData);
                    } else {
                        System.out.println("Failed to extract user data from: " + raw);
                        serverLog.appendText("[ERROR] Could not extract user list from: " + raw + "\n");
                    }
                } 
                // 2. Check for online users in different formats
                else if (raw.toLowerCase().contains("online") || 
                         raw.toLowerCase().contains("users:") ||
                         raw.toLowerCase().contains("connected")) {
                    System.out.println("Detected potential user list message: " + raw);
                    serverLog.appendText("[INFO] Detected user-related message: " + raw + "\n");
                    
                    // Try to extract usernames anyway
                    String userListData = extractUserListData(raw);
                    if (!userListData.isEmpty()) {
                        updateTable(userListData);
                    }
                }
                // 3. Log all other messages
                else {
                    serverLog.appendText("[SERVER] " + raw + "\n");
                }
                
                // Auto-scroll to bottom
                serverLog.setScrollTop(Double.MAX_VALUE);
            }));
        } else {
            serverLog.appendText("[ERROR] ChatClient is null!\n");
            System.err.println("ERROR: ChatClient is null in AdminDashboardController");
            
            // Add test users when ChatClient is null for debugging
            addTestUsers();
        }
    }
    
    // Helper method to extract user list data from various formats
    private String extractUserListData(String message) {
        System.out.println("Extracting user list data from: \"" + message + "\"");
        
        String messageLower = message.toLowerCase();
        
        // Format 1: USER_LIST:user1,user2,user3
        if (messageLower.contains("user_list")) {
            int colonIndex = message.indexOf(":");
            if (colonIndex != -1 && colonIndex < message.length() - 1) {
                String result = message.substring(colonIndex + 1).trim();
                System.out.println("Extracted (format 1): " + result);
                return result;
            }
        }
        
        // Format 2: Online Users: user1, user2, user3
        if (message.contains(":")) {
            String[] parts = message.split(":", 2);
            if (parts.length == 2) {
                String afterColon = parts[1].trim();
                // Remove any extra text after the list
                if (afterColon.contains("\n")) {
                    afterColon = afterColon.split("\n")[0];
                }
                System.out.println("Extracted (format 2): " + afterColon);
                return afterColon;
            }
        }
        
        // Format 3: Just a comma-separated list
        if (message.contains(",")) {
            System.out.println("Extracted (format 3): " + message);
            return message;
        }
        
        // Format 4: Space separated list
        if (message.split(" ").length > 1) {
            System.out.println("Extracted (format 4): " + message);
            return message;
        }
        
        System.out.println("Failed to extract user list data");
        return "";
    }

    private void updateTable(String data) {
        Platform.runLater(() -> {
            System.out.println("Updating table with data: " + data);
            
            // CLEAR ALL existing users (including test ones)
            userList.clear();
            
            if (data == null || data.trim().isEmpty()) {
                totalUsersLabel.setText("Active Sessions: 0");
                serverLog.appendText("[SYSTEM] No users connected\n");
                return;
            }

            String[] names = data.split(",");
            int count = 0;
            for (String name : names) {
                String trimmedName = name.trim();
                if (!trimmedName.isEmpty() && 
                    !trimmedName.equalsIgnoreCase("SYSTEM") &&
                    !trimmedName.equalsIgnoreCase("SERVER") &&
                    !trimmedName.toLowerCase().contains("online") &&
                    !trimmedName.toLowerCase().contains("users")) {
                    
                    count++;
                    // Check if user is Admin to change status text
                    String status = trimmedName.equalsIgnoreCase("Admin") ? "ADMIN (Root)" : "Online";
                    userList.add(new UserSession(trimmedName, status));
                    System.out.println("Added REAL user from server: " + trimmedName + " with status: " + status);
                }
            }
            
            totalUsersLabel.setText("Active Sessions: " + count);
            serverLog.appendText("[SYSTEM] Updated: " + count + " active user(s) from server\n");
            
            serverLog.setScrollTop(Double.MAX_VALUE);
        });
    }

    // ===== DEBUG METHODS =====
    
    @FXML
    private void handleViewRawMessages() {
        serverLog.appendText("\n=== RAW MESSAGES ANALYSIS ===\n");
        serverLog.appendText("ChatClient: " + (chatClient != null ? "Connected" : "NULL") + "\n");
        serverLog.appendText("Users in table: " + userList.size() + "\n");
        
        // Check what users are currently in the table
        for (UserSession user : userList) {
            serverLog.appendText("Table has: " + user.getUsername() + " (" + user.getStatus() + ")\n");
        }
        
        serverLog.appendText("=== END ANALYSIS ===\n");
        serverLog.setScrollTop(Double.MAX_VALUE);
    }
    
    @FXML
    private void handleDebugTest() {
        // Debug method to manually add users - CLEAR FIRST
        userList.clear();
        String testUsers = "Alice,Bob,Charlie,David";
        updateTable(testUsers);
        serverLog.appendText("[DEBUG] Manually added TEST users\n");
        serverLog.appendText("[NOTE] These are TEST users, not from server\n");
    }
    
    @FXML
    private void handleClearAndRefresh() {
        // Clear everything and get fresh data from server
        userList.clear();
        serverLog.clear();
        totalUsersLabel.setText("Active Sessions: 0");
        
        if (chatClient != null) {
            serverLog.appendText("[SYSTEM] Clearing all data and requesting fresh user list...\n");
            chatClient.sendMessage("/getusers");
        } else {
            serverLog.appendText("[ERROR] Not connected to server\n");
        }
        serverLog.setScrollTop(Double.MAX_VALUE);
    }
    
    @FXML
    private void handleCheckConnection() {
        if (chatClient == null) {
            serverLog.appendText("[ERROR] Not connected to server!\n");
            showWarning("Connection Error", "Not connected to server.");
            return;
        }
        
        serverLog.appendText("[DEBUG] === CONNECTION TEST ===\n");
        
        // Send a test message to see if server responds
        chatClient.sendMessage("PING: Admin connection test");
        serverLog.appendText("[DEBUG] Sent test ping message\n");
        
        // Request user list
        chatClient.sendMessage("/getusers");
        serverLog.appendText("[DEBUG] Sent /getusers command\n");
        
        // Send a status request
        chatClient.sendMessage("/status");
        serverLog.appendText("[DEBUG] Sent /status command\n");
        
        serverLog.appendText("[DEBUG] Waiting for server responses...\n");
        serverLog.appendText("[DEBUG] Check server console for received messages\n");
        serverLog.setScrollTop(Double.MAX_VALUE);
    }
    
    // ADD THIS NEW METHOD TO DIAGNOSE "CONNECTING" ISSUE
    @FXML
    private void handleCheckConnectionStatus() {
        serverLog.appendText("\n=== CONNECTION STATUS CHECK ===\n");
        
        // Check ChatClient
        if (chatClient == null) {
            serverLog.appendText("✗ ChatClient is NULL\n");
            serverLog.appendText("ERROR: ChatClient was not passed from MainApp\n");
            serverLog.appendText("This is why you see 'connecting...'\n");
        } else {
            serverLog.appendText("✓ ChatClient exists\n");
            
            // Try to send a test message
            try {
                chatClient.sendMessage("PING: Admin dashboard connection test");
                serverLog.appendText("✓ Test message sent successfully\n");
                serverLog.appendText("✓ Connection appears to be working\n");
                serverLog.appendText("If you still see 'connecting...', check:\n");
                serverLog.appendText("1. Server console for 'PING:' messages\n");
                serverLog.appendText("2. Check if ChatClient.sendMessage() works\n");
            } catch (Exception e) {
                serverLog.appendText("✗ Error sending message: " + e.getMessage() + "\n");
                serverLog.appendText("This confirms connection problem\n");
            }
        }
        
        // Check user table
        serverLog.appendText("Users in table: " + userList.size() + "\n");
        
        // Check console messages
        serverLog.appendText("\nCHECK CONSOLE FOR THESE MESSAGES:\n");
        serverLog.appendText("1. 'ADMIN RECEIVED FROM SERVER:' - means messages arrive\n");
        serverLog.appendText("2. 'Extracting user list data from:' - means parsing works\n");
        serverLog.appendText("3. 'Updating table with data:' - means table updates\n");
        
        serverLog.appendText("\n=== END STATUS CHECK ===\n");
        serverLog.setScrollTop(Double.MAX_VALUE);
    }
    
    @FXML
    private void handleForceUserList() {
        // Force a specific user list format
        String forcedUsers = "User1,User2,User3,Admin";
        updateTable(forcedUsers);
        serverLog.appendText("[FORCE] Manually forced user list: " + forcedUsers + "\n");
        serverLog.appendText("[NOTE] If this works, server is not sending USER_LIST messages\n");
    }
    
    @FXML
    private void handleSimulateServer() {
        // Simulate server responses for testing
        serverLog.appendText("[SIM] === SIMULATING SERVER RESPONSES ===\n");
        
        // Simulate different server message formats
        String[] testMessages = {
            "USER_LIST:Alice,Bob,Charlie,Admin",
            "Online Users: David,Emma,Frank",
            "SYSTEM: John has joined the chat",
            "Connected users: Grace,Henry,Isabel",
            "[14:30] Alice: Hello everyone!"
        };
        
        for (String msg : testMessages) {
            serverLog.appendText("[SIM] Would receive: " + msg + "\n");
            
            // Process as if received from server
            if (msg.contains("USER_LIST") || msg.toLowerCase().contains("users")) {
                String userListData = extractUserListData(msg);
                if (!userListData.isEmpty()) {
                    updateTable(userListData);
                }
            }
        }
        
        serverLog.appendText("[SIM] Simulation complete. Check if users appear.\n");
        serverLog.setScrollTop(Double.MAX_VALUE);
    }
    
    @FXML
    private void handleMonitorNetwork() {
        // Monitor network traffic
        serverLog.appendText("[NETWORK] === NETWORK MONITOR ===\n");
        serverLog.appendText("[NETWORK] Checking connection status...\n");
        
        if (chatClient == null) {
            serverLog.appendText("[NETWORK] ERROR: ChatClient is null\n");
        } else {
            serverLog.appendText("[NETWORK] ChatClient is active\n");
            serverLog.appendText("[NETWORK] Last message sent: Now\n");
            serverLog.appendText("[NETWORK] Sending test request...\n");
            
            // Send multiple test requests
            chatClient.sendMessage("TEST: Network monitor check");
            chatClient.sendMessage("/getusers");
            
            serverLog.appendText("[NETWORK] Test requests sent. Watch for [RAW] responses.\n");
        }
        
        serverLog.appendText("[NETWORK] === END MONITOR ===\n");
        serverLog.setScrollTop(Double.MAX_VALUE);
    }
    
    // ===== PRIVATE HELPER METHODS =====
    
    private void startAutoRefresh() {
        // Create a timer to auto-refresh user list every 10 seconds
        Timeline timeline = new Timeline(
            new KeyFrame(
                Duration.seconds(10),
                event -> {
                    if (chatClient != null) {
                        chatClient.sendMessage("/getusers");
                        serverLog.appendText("[AUTO] Auto-refreshing user list...\n");
                        serverLog.setScrollTop(Double.MAX_VALUE);
                    }
                }
            )
        );
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }
    
    private void simulateServerResponse() {
        // Simulate receiving a user list from server (fallback)
        Timer timer = new Timer();
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                Platform.runLater(() -> {
                    if (userList.size() <= 3) { // Only test users exist
                        String simulatedUsers = "SimUser1,SimUser2,SimUser3,Admin";
                        updateTable(simulatedUsers);
                        serverLog.appendText("[SIM-FALLBACK] Simulated server response after timeout\n");
                    }
                });
            }
        }, 8000); // After 8 seconds
    }

    // ===== USER MANAGEMENT METHODS =====
    
    @FXML
    private void handleBanUser() {
        UserSession selected = userTable.getSelectionModel().getSelectedItem();
        
        if (selected == null) {
            showWarning("No Selection", "Please select a user from the table to ban.");
            return;
        }

        if (selected.getUsername().equalsIgnoreCase("Admin")) {
            showWarning("Invalid Action", "You cannot ban the Admin account.");
            return;
        }

        // Ask for ban duration
        TextInputDialog dialog = new TextInputDialog("60");
        dialog.setTitle("Ban User");
        dialog.setHeaderText("Ban User: " + selected.getUsername());
        dialog.setContentText("Ban duration in minutes (0 for permanent):");
        
        dialog.showAndWait().ifPresent(duration -> {
            try {
                int minutes = Integer.parseInt(duration);
                if (chatClient != null) {
                    chatClient.sendMessage("/ban " + selected.getUsername() + " " + minutes);
                    serverLog.appendText("[COMMAND] Banned user: " + selected.getUsername() + 
                                       " for " + minutes + " minutes\n");
                    serverLog.setScrollTop(Double.MAX_VALUE);
                }
            } catch (NumberFormatException e) {
                showWarning("Invalid Input", "Please enter a valid number for minutes.");
            }
        });
    }
    
    @FXML
    private void handleMuteUser() {
        UserSession selected = userTable.getSelectionModel().getSelectedItem();
        
        if (selected == null) {
            showWarning("No Selection", "Please select a user from the table to mute/unmute.");
            return;
        }

        // Ask for mute duration
        TextInputDialog dialog = new TextInputDialog("10");
        dialog.setTitle("Mute User");
        dialog.setHeaderText("Mute User: " + selected.getUsername());
        dialog.setContentText("Mute duration in minutes (0 to unmute):");
        
        dialog.showAndWait().ifPresent(duration -> {
            try {
                int minutes = Integer.parseInt(duration);
                if (chatClient != null) {
                    if (minutes == 0) {
                        chatClient.sendMessage("/unmute " + selected.getUsername());
                        serverLog.appendText("[COMMAND] Unmuted user: " + selected.getUsername() + "\n");
                    } else {
                        chatClient.sendMessage("/mute " + selected.getUsername() + " " + minutes);
                        serverLog.appendText("[COMMAND] Muted user: " + selected.getUsername() + 
                                           " for " + minutes + " minutes\n");
                    }
                    serverLog.setScrollTop(Double.MAX_VALUE);
                }
            } catch (NumberFormatException e) {
                showWarning("Invalid Input", "Please enter a valid number for minutes.");
            }
        });
    }
    
    @FXML
    private void handleSendPrivate() {
        UserSession selected = userTable.getSelectionModel().getSelectedItem();
        
        if (selected == null) {
            showWarning("No Selection", "Please select a user to send a private message.");
            return;
        }
        
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Private Message");
        dialog.setHeaderText("Send message to: " + selected.getUsername());
        dialog.setContentText("Message:");
        
        dialog.showAndWait().ifPresent(message -> {
            if (!message.trim().isEmpty() && chatClient != null) {
                chatClient.sendMessage("/msg " + selected.getUsername() + " " + message);
                serverLog.appendText("[COMMAND] Private to " + selected.getUsername() + ": " + message + "\n");
                serverLog.setScrollTop(Double.MAX_VALUE);
            }
        });
    }
    
    @FXML
    private void handleServerStats() {
        // Request server statistics
        if (chatClient != null) {
            chatClient.sendMessage("/stats");
            serverLog.appendText("[COMMAND] Requested server statistics\n");
            serverLog.setScrollTop(Double.MAX_VALUE);
        }
    }
    
    @FXML
    private void handleBroadcastMessage() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Broadcast Message");
        dialog.setHeaderText("Send message to all users");
        dialog.setContentText("Message:");
        
        dialog.showAndWait().ifPresent(message -> {
            if (!message.trim().isEmpty() && chatClient != null) {
                chatClient.sendMessage("/broadcast " + message);
                serverLog.appendText("[COMMAND] Broadcast: " + message + "\n");
                serverLog.setScrollTop(Double.MAX_VALUE);
            }
        });
    }
    
    @FXML
    private void handleGlobalAlert() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Global Alert");
        dialog.setHeaderText("Broadcast a System Message");
        dialog.setContentText("Enter message:");

        dialog.showAndWait().ifPresent(msg -> {
            if (!msg.trim().isEmpty() && chatClient != null) {
                chatClient.sendMessage("/alert " + msg.trim());
                serverLog.appendText("[COMMAND] Sent global alert: " + msg.trim() + "\n");
                serverLog.setScrollTop(Double.MAX_VALUE);
            }
        });
    }

    @FXML
    private void handleKickUser() {
        UserSession selected = userTable.getSelectionModel().getSelectedItem();
        
        if (selected == null) {
            showWarning("No Selection", "Please select a user from the table to kick.");
            return;
        }

        if (selected.getUsername().equalsIgnoreCase("Admin")) {
            showWarning("Invalid Action", "You cannot kick the Admin account.");
            return;
        }

        // Send the kick command to the server
        if (chatClient != null) {
            chatClient.sendMessage("/kick " + selected.getUsername());
            serverLog.appendText("[COMMAND] Sent kick request for user: " + selected.getUsername() + "\n");
            
            // Request updated user list after kicking
            chatClient.sendMessage("/getusers");
            serverLog.setScrollTop(Double.MAX_VALUE);
        }
    }

    @FXML
    private void handleRefresh() {
        // Refresh button action
        if (chatClient != null) {
            chatClient.sendMessage("/getusers");
            serverLog.appendText("[COMMAND] Requested user list refresh\n");
            serverLog.setScrollTop(Double.MAX_VALUE);
        } else {
            serverLog.appendText("[ERROR] Cannot refresh: ChatClient is null\n");
            showWarning("Connection Error", "Not connected to server.");
        }
    }

    @FXML
    private void handleClearLog() {
        serverLog.clear();
    }

    private void showWarning(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}