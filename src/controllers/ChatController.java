package controllers;

import client.ChatClient;
import client.MainApp;
import database.DBConnection;  // ADD THIS IMPORT
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import java.io.ByteArrayInputStream;
import java.sql.*;  // ADD THIS IMPORT
import java.time.LocalDateTime;
import java.util.Base64;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ChatController {

    @FXML private TextArea chatArea;
    @FXML private TextField messageField;
    @FXML private ListView<String> userListView;
    
    // Add a VBox for chat bubbles
    @FXML private VBox chatContainer;
    @FXML private ScrollPane chatScrollPane;
    
    // User profile elements in top bar
    @FXML private Button userAvatarButton;
    @FXML private Label currentUserLabel;
    @FXML private Circle userStatusDot;
    @FXML private Label userStatusLabel;

    private ChatClient chatClient;
    private String username;
    private MainApp mainApp;
    private int userId;  // ADD THIS to store user ID for database

    @FXML
    public void initialize() {
        // Configure chat container
        if (chatContainer != null) {
            chatContainer.setSpacing(5);
            chatContainer.setPadding(new Insets(10));
            chatContainer.setFillWidth(true);
        }
        
        // Configure scroll pane
        if (chatScrollPane != null) {
            chatScrollPane.setFitToWidth(true);
            chatScrollPane.vvalueProperty().bind(chatContainer.heightProperty());
        }
        
        // This manages how the "Online User Box" draws each person
        userListView.setCellFactory(param -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    // 1. Create Status Dot
                    Circle statusDot = new Circle(4, Color.LIMEGREEN);
                    
                    // 2. Load Actor Icon
                    String iconData = "iVBORw0KGgoAAAANSUhEUgAAABgAAAAYCAYAAADgdz34AAAABmJLR0QA/wD/AP+gvaeTAAAAbklEQVRIie2PMQqAMAxEn1/SxdXBycVJwclFvIuD6uLqIuIdvIuLg+Kki6uXp9IkbToI8mBKyDeEJB9SCoByS8kAsu8SAtSeSAnA9V0C0LsnAca6ZwHGu2cB5r9nAW7v96u13p9mSTosS9K7L+m9S9K7bwAAAABJRU5ErkJggg==";
                    byte[] imageBytes = Base64.getDecoder().decode(iconData);
                    Image img = new Image(new ByteArrayInputStream(imageBytes));
                    ImageView actorIcon = new ImageView(img);
                    actorIcon.setFitWidth(18);
                    actorIcon.setFitHeight(18);

                    // 3. Layout: [Dot] [Icon] [Name]
                    HBox cellLayout = new HBox(8); 
                    cellLayout.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                    Label nameLabel = new Label(item);
                    
                    // Identify you in the list
                    if (username != null && item.equals(username)) {
                        nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2980b9;");
                        nameLabel.setText(item + " (You)");
                    }
                    
                    cellLayout.getChildren().addAll(statusDot, actorIcon, nameLabel);
                    setGraphic(cellLayout);
                    setText(null); 
                }
            }
        });
    }

    public void setChatClient(ChatClient chatClient, String username, MainApp mainApp) {
        this.chatClient = chatClient;
        this.username = username;
        this.mainApp = mainApp;
        
        // Initialize user profile display in top bar
        initializeUserProfile();
        
        // ADD THIS: Get or create user in database and get user ID
        this.userId = getOrCreateUserId(username);
        System.out.println("🔑 User ID for " + username + ": " + userId);

        // Force refresh to apply (You) styling immediately
        userListView.refresh();

        chatClient.setMessageListener(msg -> Platform.runLater(() -> {
            String raw = msg.trim();

            // FIX: Check for user list command first
            if (raw.toUpperCase().startsWith("USER_LIST:")) {
                userListView.getItems().clear();
                String data = raw.substring(raw.indexOf(":") + 1);
                String[] users = data.split(",");
                
                for (String user : users) {
                    if (!user.trim().isEmpty()) {
                        userListView.getItems().add(user.trim());
                    }
                }
                userListView.refresh(); // Triggers the initialize() icons

            } else if (raw.startsWith("System:")) {
                // System messages in center
                addSystemMessage("📢 " + raw.substring(7));
                
                // ADD THIS: Save system messages to database
                saveMessageToDatabase(0, raw.substring(7), "system");
                
            } else {
                // Regular chat messages
                boolean isMyMessage = raw.startsWith("[YOU]") || 
                                     (raw.contains(": ") && raw.startsWith("[" + username + "]"));
                
                if (isMyMessage) {
                    // Your message - right side
                    addMessageToChat(raw, true);
                } else {
                    // Others' message - left side
                    addMessageToChat(raw, false);
                    
                    // ADD THIS: Save other users' messages to database
                    // Extract sender username from message
                    String senderUsername = extractSenderFromMessage(raw);
                    if (!senderUsername.equals(username)) {
                        System.out.println("💾 Saving other user's message...");
                        System.out.println("   Sender: " + senderUsername);
                        
                        int senderId = getOrCreateUserId(senderUsername);
                        System.out.println("   Sender ID: " + senderId);
                        
                        String messageContent = extractMessageContent(raw);
                        
                        boolean saved = saveMessageToDatabase(senderId, messageContent, "text");
                        
                        if (saved) {
                            System.out.println("✅ Other user's message saved!");
                        } else {
                            System.out.println("❌ Failed to save other user's message!");
                        }
                    }
                }
            }
        }));
    }
    
    // NEW METHOD: Initialize user profile display in top bar
    private void initializeUserProfile() {
        if (username != null) {
            // Set username
            if (currentUserLabel != null) {
                currentUserLabel.setText(username);
            }
            
            // Set avatar (first letter of username)
            if (userAvatarButton != null) {
                String firstLetter = username.substring(0, 1).toUpperCase();
                userAvatarButton.setText(firstLetter);
            }
            
            // Set status to online
            if (userStatusLabel != null) {
                userStatusLabel.setText("Online");
            }
            
            if (userStatusDot != null) {
                userStatusDot.setFill(Color.LIMEGREEN);
            }
        }
    }
    
    // NEW METHOD: Get or create user ID from database
    private int getOrCreateUserId(String username) {
        System.out.println("🔍 Getting/creating user ID for: " + username);
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.err.println("❌ Database connection is null!");
                return 0;
            }
            
            // First, try to get existing user
            String query = "SELECT id FROM users WHERE username = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, username);
                ResultSet rs = pstmt.executeQuery();
                
                if (rs.next()) {
                    int id = rs.getInt("id");
                    System.out.println("   Found existing user ID: " + id);
                    return id;
                } else {
                    System.out.println("   User not found, creating new user...");
                    // Create new user
                    String insertQuery = """
                        INSERT INTO users (username, password, email, status, created_at) 
                        VALUES (?, ?, ?, ?, ?) 
                        RETURNING id
                        """;
                    try (PreparedStatement insertStmt = conn.prepareStatement(insertQuery)) {
                        insertStmt.setString(1, username);
                        insertStmt.setString(2, "default_password"); // Set default password
                        insertStmt.setString(3, username + "@chat.com");
                        insertStmt.setString(4, "online");
                        insertStmt.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
                        
                        ResultSet newUserRs = insertStmt.executeQuery();
                        if (newUserRs.next()) {
                            int newId = newUserRs.getInt("id");
                            System.out.println("   Created new user ID: " + newId);
                            return newId;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Error getting/creating user: " + e.getMessage());
            
            // Try to create table if doesn't exist
            if (e.getMessage().contains("relation \"users\" does not exist")) {
                System.out.println("   Creating users table...");
                createMessagesTable(); // This creates both tables
                // Try again
                return getOrCreateUserId(username);
            }
        }
        System.err.println("⚠️ Failed to get/create user ID for: " + username);
        return 0; // Return 0 if failed
    }
    
    // UPDATED METHOD: Save message to PostgreSQL database (returns boolean)
    private boolean saveMessageToDatabase(int senderId, String message, String messageType) {
        if (senderId == 0 || message == null || message.trim().isEmpty()) {
            System.err.println("⚠️ Cannot save: senderId=0 or empty message");
            return false;
        }
        
        // Debug output
        System.out.println("📝 Database save attempt:");
        System.out.println("   Sender ID: " + senderId);
        System.out.println("   Message: " + message);
        System.out.println("   Type: " + messageType);
        
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.err.println("❌ Database connection is null!");
                return false;
            }
            
            System.out.println("   Database connected: " + conn.getMetaData().getURL());
            
            String query = """
                INSERT INTO messages (sender_id, message, message_type, timestamp) 
                VALUES (?, ?, ?, ?)
                """;
            
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, senderId);
                pstmt.setString(2, message);
                pstmt.setString(3, messageType);
                pstmt.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
                
                int rows = pstmt.executeUpdate();
                System.out.println("   Rows affected: " + rows);
                return rows > 0;
                
            } catch (SQLException e) {
                System.err.println("❌ SQL Error: " + e.getMessage());
                System.err.println("   SQL State: " + e.getSQLState());
                
                // Try to create table if doesn't exist
                if (e.getMessage().contains("relation \"messages\" does not exist")) {
                    System.out.println("   Creating messages table...");
                    createMessagesTable();
                    // Try again
                    return saveMessageToDatabase(senderId, message, messageType);
                }
                return false;
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Connection Error: " + e.getMessage());
            return false;
        }
    }
    
    // NEW METHOD: Create messages table if it doesn't exist
    private void createMessagesTable() {
        System.out.println("🛠️ Creating database tables...");
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.err.println("❌ Cannot create tables: no database connection");
                return;
            }
            
            try (Statement stmt = conn.createStatement()) {
                // First create users table
                String createUsersSQL = """
                    CREATE TABLE IF NOT EXISTS users (
                        id SERIAL PRIMARY KEY,
                        username VARCHAR(50) UNIQUE NOT NULL,
                        password VARCHAR(255) NOT NULL DEFAULT 'default',
                        email VARCHAR(100) DEFAULT 'default@chat.com',
                        status VARCHAR(20) DEFAULT 'online',
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """;
                stmt.executeUpdate(createUsersSQL);
                System.out.println("✅ Created users table");
                
                // Then create messages table
                String createTableSQL = """
                    CREATE TABLE IF NOT EXISTS messages (
                        id SERIAL PRIMARY KEY,
                        sender_id INTEGER NOT NULL,
                        receiver_id INTEGER,
                        message TEXT NOT NULL,
                        message_type VARCHAR(20) DEFAULT 'text',
                        timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        is_read BOOLEAN DEFAULT FALSE,
                        FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """;
                stmt.executeUpdate(createTableSQL);
                System.out.println("✅ Created messages table");
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error creating tables: " + e.getMessage());
        }
    }
    
    // NEW METHOD: Extract sender username from message
    private String extractSenderFromMessage(String message) {
        // Message format: [HH:mm] [username]: message
        try {
            int start = message.indexOf("]") + 2; // After first bracket
            int end = message.indexOf(":", start);
            if (start > 0 && end > start) {
                String senderPart = message.substring(start, end).trim();
                // Remove [ ] if present
                if (senderPart.startsWith("[") && senderPart.endsWith("]")) {
                    return senderPart.substring(1, senderPart.length() - 1);
                }
                return senderPart;
            }
        } catch (Exception e) {
            // Ignore and return default
        }
        return "unknown";
    }
    
    // NEW METHOD: Extract message content
    private String extractMessageContent(String message) {
        // Message format: [HH:mm] [username]: message
        int colonIndex = message.indexOf(":");
        if (colonIndex > 0 && colonIndex < message.length() - 1) {
            return message.substring(colonIndex + 1).trim();
        }
        return message;
    }
    
    // Existing methods remain the same...
    // New method to add chat bubbles
    private void addMessageToChat(String message, boolean isMyMessage) {
        if (chatContainer == null) {
            // Fallback to old TextArea if VBox not available
            chatArea.appendText(message + "\n");
            chatArea.setScrollTop(Double.MAX_VALUE);
            return;
        }
        
        // Create text
        Text text = new Text(message);
        text.setStyle("-fx-font-size: 14px; -fx-font-family: 'Segoe UI', Arial;");
        
        // Create text bubble
        TextFlow textFlow = new TextFlow(text);
        textFlow.setPadding(new Insets(8, 12, 8, 12));
        textFlow.setMaxWidth(300);
        
        if (isMyMessage) {
            // Your message - right side, blue bubble
            textFlow.setStyle(textFlow.getStyle() + 
                "-fx-background-color: #0084ff; " +
                "-fx-background-radius: 18 18 4 18; " +
                "-fx-text-fill: white;");
            text.setFill(Color.WHITE);
        } else {
            // Others' message - left side, light gray bubble
            textFlow.setStyle(textFlow.getStyle() + 
                "-fx-background-color: #e4e6eb; " +
                "-fx-background-radius: 18 18 18 4; " +
                "-fx-text-fill: black;");
            text.setFill(Color.BLACK);
        }
        
        // Create container for alignment
        HBox messageContainer = new HBox();
        messageContainer.setPadding(new Insets(3, 0, 3, 0));
        messageContainer.setMaxWidth(Double.MAX_VALUE);
        
        if (isMyMessage) {
            // Right align your messages
            messageContainer.setAlignment(Pos.CENTER_RIGHT);
            HBox.setMargin(textFlow, new Insets(0, 0, 0, 50));
        } else {
            // Left align others' messages
            messageContainer.setAlignment(Pos.CENTER_LEFT);
            HBox.setMargin(textFlow, new Insets(0, 50, 0, 0));
        }
        
        messageContainer.getChildren().add(textFlow);
        chatContainer.getChildren().add(messageContainer);
        
        // Auto-scroll to bottom
        Platform.runLater(() -> {
            if (chatScrollPane != null) {
                chatScrollPane.setVvalue(1.0);
            }
        });
    }
    
    // New method for system messages with optional user avatar
    private void addSystemMessage(String message) {
        if (chatContainer == null) {
            chatArea.appendText(message + "\n");
            chatArea.setScrollTop(Double.MAX_VALUE);
            return;
        }
        
        HBox container = new HBox();
        container.setAlignment(Pos.CENTER);
        container.setPadding(new Insets(5, 0, 5, 0));
        container.setSpacing(8);
        
        // ONLY add avatar for "has joined" messages - don't change the text
        if (message.contains("has joined the chat")) {
            String joinedUser = extractUserFromJoinMessage(message);
            if (joinedUser != null && !joinedUser.isEmpty()) {
                Circle userAvatar = createUserAvatar(joinedUser);
                userAvatar.setRadius(12); // Small avatar for join messages
                container.getChildren().add(userAvatar);
            }
        }
        
        Text text = new Text(message);
        text.setStyle("-fx-font-size: 12px; -fx-font-family: 'Segoe UI', Arial; -fx-font-style: italic; -fx-fill: #666;");
        
        container.getChildren().add(text);
        chatContainer.getChildren().add(container);
        
        Platform.runLater(() -> {
            if (chatScrollPane != null) {
                chatScrollPane.setVvalue(1.0);
            }
        });
    }
    
    // NEW METHOD: Extract username ONLY from join messages
    private String extractUserFromJoinMessage(String message) {
        try {
            // Only handle "has joined the chat" messages
            if (message.contains("has joined the chat")) {
                // Remove "📢 SYSTEM:" prefix if present
                String cleanMessage = message.replace("📢 SYSTEM:", "").trim();
                // Extract username before "has joined the chat"
                String username = cleanMessage.replace("has joined the chat", "").trim();
                return username;
            }
        } catch (Exception e) {
            // Ignore parsing errors
        }
        return null;
    }
    
    // NEW METHOD: Create user avatar circle (ONLY for join messages)
    private Circle createUserAvatar(String username) {
        Circle avatar = new Circle(12); // Small avatar for join messages
        
        // Set avatar color based on username
        String avatarColor = getUserAvatarColor(username);
        avatar.setFill(Color.web(avatarColor));
        
        // Add tooltip with username
        String firstLetter = username.substring(0, 1).toUpperCase();
        Tooltip tooltip = new Tooltip(username + " (" + firstLetter + ")");
        Tooltip.install(avatar, tooltip);
        
        return avatar;
    }
    
    // NEW METHOD: Get consistent color for user avatar
    private String getUserAvatarColor(String username) {
        // Generate consistent color based on username hash
        int hash = username.hashCode();
        String[] colors = {
            "#3498db", "#e74c3c", "#2ecc71", "#f39c12", 
            "#9b59b6", "#1abc9c", "#34495e", "#e67e22",
            "#8e44ad", "#27ae60", "#2980b9", "#c0392b"
        };
        return colors[Math.abs(hash) % colors.length];
    }

    @FXML
    private void sendMessage() {
        String msg = messageField.getText().trim();
        if (!msg.isEmpty()) {
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            String standardMsg = "[" + time + "] " + username + ": " + msg;

            chatClient.sendMessage(standardMsg);
            
            // Display your message with bubble styling
            String displayMsg = "[" + time + "] [YOU]: " + msg;
            addMessageToChat(displayMsg, true);
            
            // DEBUG: Save your own message to database
            System.out.println("💾 Attempting to save to database...");
            System.out.println("   User ID: " + userId);
            System.out.println("   Message: " + msg);
            
            boolean saved = saveMessageToDatabase(userId, msg, "text");
            
            if (saved) {
                System.out.println("✅ Message saved to database!");
            } else {
                System.out.println("❌ FAILED to save to database!");
            }
            
            messageField.clear();
        }
    }

    @FXML
    private void handleProfile() {
        mainApp.showProfileScreen(username);
    }

    @FXML
    private void handleDisconnectButton() {
        chatClient.disconnect();
        addSystemMessage("📢 SYSTEM: YOU HAVE DISCONNECTED.");
        
        // ADD THIS: Save disconnect message to database
        boolean saved = saveMessageToDatabase(0, "User disconnected: " + username, "system");
        System.out.println("Disconnect message saved: " + saved);
        
        messageField.setDisable(true);
    }
}