package server;

import java.io.*;
import java.net.*;
import java.util.*;
import database.DBConnection;
import java.sql.PreparedStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ChatServer {
    private static final int PORT = 12345;
    private static List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());

    public static void main(String[] args) {
        System.out.println("=== CHAT SERVER STARTING ===");
        System.out.println("Port: " + PORT);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server ready. Waiting for clients...\n");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " +
                        clientSocket.getInetAddress().getHostAddress());

                ClientHandler clientHandler = new ClientHandler(clientSocket, clients);
                clients.add(clientHandler);
                new Thread(clientHandler).start();
                
                // Send updated user list to all clients when someone connects
                broadcastUserList();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    // --- 1. SAVE TO DATABASE ---
    public static void saveMessageToDB(String sender, String message) {
        String sql = "INSERT INTO messages (sender, message) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, sender);
            pstmt.setString(2, message);
            pstmt.executeUpdate();
        } catch (Exception e) {
            System.err.println("Error saving to DB: " + e.getMessage());
        }
    }

    // --- 2. NEW: LOAD HISTORY FROM DATABASE ---
    public static void loadChatHistory(ClientHandler client) {
        // Fetches last 30 messages
        String sql = "SELECT sender, message, timestamp FROM messages ORDER BY timestamp DESC LIMIT 30";
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            List<String> history = new ArrayList<>();
            while (rs.next()) {
                String entry = "[" + rs.getTimestamp("timestamp") + "] " + 
                               rs.getString("sender") + ": " + rs.getString("message");
                history.add(entry);
            }
            
            // Reverse so they appear in chronological order
            Collections.reverse(history);
            for (String msg : history) {
                client.sendMessage(msg);
            }
        } catch (Exception e) {
            System.err.println("Error loading history: " + e.getMessage());
        }
    }

    // --- 3. BROADCAST USER LIST ---
    public static void broadcastUserList() {
        StringBuilder sb = new StringBuilder("USER_LIST:");
        synchronized (clients) {
            for (ClientHandler client : clients) {
                // Only add clients who have finished their handshake (username is set)
                if (client.getUsername() != null && !client.getUsername().isEmpty()) {
                    sb.append(client.getUsername()).append(",");
                }
            }
        }
        
        // Remove trailing comma if exists
        String userListMsg = sb.toString();
        if (userListMsg.endsWith(",")) {
            userListMsg = userListMsg.substring(0, userListMsg.length() - 1);
        }
        
        System.out.println("Broadcasting User List: " + userListMsg); // Debug print
        
        // Use null for the second parameter so EVERY client receives this update
        broadcast(userListMsg, null); 
    }
    
    // --- 4. GET ALL USERNAMES AS COMMA-SEPARATED STRING ---
    public static String getAllUsernames() {
        StringBuilder sb = new StringBuilder();
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.getUsername() != null && !client.getUsername().isEmpty()) {
                    if (sb.length() > 0) {
                        sb.append(",");
                    }
                    sb.append(client.getUsername());
                }
            }
        }
        return sb.toString();
    }
    
    // --- 5. SEND USER LIST TO SPECIFIC CLIENT ---
    public static void sendUserListToClient(ClientHandler client) {
        String userList = "USER_LIST:" + getAllUsernames();
        System.out.println("Sending user list to " + client.getUsername() + ": " + userList);
        client.sendMessage(userList);
    }
    
    // --- 6. SEND USER LIST TO ADMIN ONLY ---
    public static void sendUserListToAdmin() {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.getUsername() != null && client.getUsername().equalsIgnoreCase("Admin")) {
                    String userList = "USER_LIST:" + getAllUsernames();
                    System.out.println("Sending user list to Admin: " + userList);
                    client.sendMessage(userList);
                    break;
                }
            }
        }
    }
    
    // --- 7. HANDLE ADMIN COMMANDS ---
    public static void handleAdminCommand(String message, ClientHandler sender) {
        System.out.println("Processing admin command from " + sender.getUsername() + ": " + message);
        
        if (message.equals("/getusers")) {
            System.out.println("Admin " + sender.getUsername() + " requested user list");
            sendUserListToClient(sender);
        } 
        else if (message.startsWith("/kick ")) {
            String username = message.substring(6).trim();
            System.out.println("Admin " + sender.getUsername() + " kicking user: " + username);
            kickUser(username);
            // Send updated user list to admin
            sendUserListToAdmin();
        }
        else if (message.startsWith("/ban ")) {
            String[] parts = message.split(" ", 3);
            if (parts.length == 3) {
                String username = parts[1];
                String duration = parts[2];
                System.out.println("Admin " + sender.getUsername() + " banning " + username + " for " + duration + " minutes");
                // Add ban logic here
                broadcast("📢 SYSTEM: User " + username + " has been banned for " + duration + " minutes", null);
            }
        }
        else if (message.startsWith("/mute ")) {
            String[] parts = message.split(" ", 3);
            if (parts.length == 3) {
                String username = parts[1];
                String duration = parts[2];
                System.out.println("Admin " + sender.getUsername() + " muting " + username + " for " + duration + " minutes");
                broadcast("📢 SYSTEM: User " + username + " has been muted for " + duration + " minutes", null);
            }
        }
        else if (message.startsWith("/unmute ")) {
            String username = message.substring(8).trim();
            System.out.println("Admin " + sender.getUsername() + " unmuting user: " + username);
            broadcast("📢 SYSTEM: User " + username + " has been unmuted", null);
        }
        else if (message.startsWith("/alert ")) {
            String alertMsg = message.substring(7);
            System.out.println("Admin " + sender.getUsername() + " sending alert: " + alertMsg);
            broadcast("📢 ADMIN ALERT: " + alertMsg, null);
        }
        else if (message.startsWith("/broadcast ")) {
            String broadcastMsg = message.substring(11);
            System.out.println("Admin " + sender.getUsername() + " broadcasting: " + broadcastMsg);
            broadcast("📢 " + broadcastMsg, null);
        }
        else if (message.startsWith("/msg ")) {
            String[] parts = message.split(" ", 3);
            if (parts.length == 3) {
                String targetUser = parts[1];
                String privateMsg = parts[2];
                System.out.println("Admin " + sender.getUsername() + " sending private to " + targetUser + ": " + privateMsg);
                sendPrivateMessage(sender.getUsername(), targetUser, privateMsg);
            }
        }
        else if (message.equals("/stats")) {
            String stats = "📊 SERVER STATS: " + clients.size() + " connected users, Port: " + PORT;
            sender.sendMessage(stats);
            System.out.println("Sent server stats to admin");
        }
        else {
            sender.sendMessage("SYSTEM: Unknown admin command. Use: /getusers, /kick, /ban, /mute, /alert, /broadcast, /stats");
        }
    }
    
    // --- 8. KICK A USER ---
    public static void kickUser(String username) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.getUsername() != null && client.getUsername().equalsIgnoreCase(username)) {
                    System.out.println("Kicking user: " + username);
                    client.sendMessage("SYSTEM: You have been kicked by admin.");
                    client.disconnect();
                    broadcast("📢 SYSTEM: User " + username + " has been kicked by admin.", null);
                    break;
                }
            }
        }
    }
    
    // --- 9. SEND PRIVATE MESSAGE ---
    public static void sendPrivateMessage(String fromUser, String toUser, String message) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.getUsername() != null && client.getUsername().equalsIgnoreCase(toUser)) {
                    String privateMsg = "[PRIVATE from " + fromUser + "] " + message;
                    client.sendMessage(privateMsg);
                    System.out.println("Private message sent from " + fromUser + " to " + toUser);
                    break;
                }
            }
        }
    }
    
    // --- 10. BROADCAST MESSAGE TO ALL CLIENTS ---
    public static void broadcast(String message, ClientHandler exclude) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.isConnected()) {
                    if (exclude == null || client != exclude) {
                        client.sendMessage(message);
                    }
                }
            }
        }
        
        // If it's a chat message (not system/command), save to DB
        if (!message.startsWith("USER_LIST:") && 
            !message.startsWith("SYSTEM:") && 
            !message.startsWith("📢") &&
            !message.contains("[PRIVATE")) {
            String sender = (exclude != null && exclude.getUsername() != null) ? exclude.getUsername() : "System";
            saveMessageToDB(sender, message);
        }
    }

    // --- 11. REMOVE CLIENT ---
    public static void removeClient(ClientHandler client) {
        String username = client.getUsername();
        clients.remove(client);
        System.out.println("Client disconnected: " + username + ". Total: " + clients.size());
        
        // Notify everyone about the disconnection
        if (username != null && !username.isEmpty()) {
            broadcast("SYSTEM: " + username + " has left the chat.", null);
        }
        
        // Update user list for everyone
        broadcastUserList();
    }
    
    // --- 12. GET CLIENT BY USERNAME ---
    public static ClientHandler getClientByUsername(String username) {
        synchronized (clients) {
            for (ClientHandler client : clients) {
                if (client.getUsername() != null && client.getUsername().equalsIgnoreCase(username)) {
                    return client;
                }
            }
        }
        return null;
    }
}