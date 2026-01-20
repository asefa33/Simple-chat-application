package server;

import java.io.*;
import java.net.*;
import java.util.List;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ClientHandler implements Runnable {
    private Socket socket;
    private List<ClientHandler> clients;
    private BufferedReader reader;
    private PrintWriter writer;
    private String username; 
    private boolean connected = true;

    public ClientHandler(Socket socket, List<ClientHandler> clients) {
        this.socket = socket;
        this.clients = clients;
        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getUsername() {
        return this.username;
    }

    public boolean isConnected() {
        return connected && !socket.isClosed();
    }

    public void sendMessage(String message) {
        if (writer != null) {
            writer.println(message);
        }
    }

   @Override
public void run() {
    try {
        // 1. Read username immediately
        this.username = reader.readLine(); 
        
        if (this.username != null && !this.username.trim().isEmpty()) {
            this.username = this.username.trim();
            
            // --- CRITICAL ADDITION ---
            // Ensure this handler is in the ChatServer's list before broadcasting
            if (!clients.contains(this)) {
                clients.add(this);
            }
            // -------------------------

            System.out.println("User registered: " + username);

            // === FIXED: IMPORTANT - Send user list to admin FIRST ===
            // Send user list to admin BEFORE loading history
            if (username.equalsIgnoreCase("Admin")) {
                // Admin gets immediate user list
                ChatServer.sendUserListToClient(this);
            } else {
                // When regular user joins, update admin
                ChatServer.sendUserListToAdmin();
            }
            // ========================================================

            // 2. Load history from DB
            ChatServer.loadChatHistory(this);

            // === ADDED: SEND WELCOME MESSAGES ===
            // Welcome message to the new user
            sendMessage("SYSTEM: Welcome to the chat, " + username + "!");
            
            // Special welcome for Admin
            if (username.equalsIgnoreCase("Admin")) {
                sendMessage("SYSTEM: Welcome Admin! Admin commands: /getusers, /kick, /ban, /mute, /alert, /broadcast, /stats");
            }
            
            // Send user list to the new user (so they see who's online)
            ChatServer.sendUserListToClient(this);
            // =====================================

            // 3. Notify others
            ChatServer.broadcast("SYSTEM: " + username + " has joined.", this);

            // === FIXED: CRITICAL - Update user list for EVERYONE ===
            // This is what makes users appear in admin dashboard
            ChatServer.broadcastUserList();
            System.out.println("Broadcasted user list after " + username + " joined");
            // =======================================================

            // 5. Message loop
            String msg;
            while ((msg = reader.readLine()) != null) {
                
                // === ADDED: CHECK FOR ADMIN COMMANDS ===
                if (msg.startsWith("/")) {
                    // Check if user is admin
                    if (username.equalsIgnoreCase("Admin")) {
                        ChatServer.handleAdminCommand(msg, this);
                    } else {
                        sendMessage("SYSTEM: Admin commands are for administrators only.");
                    }
                } 
                // Regular chat message
                else {
                    String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                    String formattedMsg = "[" + time + "] " + username + ": " + msg;
                    
                    ChatServer.saveMessageToDB(this.username, msg);
                    // Broadcast includes username so others know who sent it
                    ChatServer.broadcast(formattedMsg, this);
                }
                // =========================================
            }
        }
    } catch (IOException e) {
        System.out.println(username + " disconnected.");
    } finally {
        disconnect();
        // Refresh list for others after someone leaves
        ChatServer.broadcastUserList(); 
    }
}
    // === ADDED: DISCONNECT METHOD FOR KICKING ===
    public void disconnect() {
        try {
            connected = false;
            
            // Notify about disconnection
            if (username != null && !username.isEmpty()) {
                System.out.println("User disconnected: " + username);
            }
            
            ChatServer.removeClient(this);
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    // =============================================
}