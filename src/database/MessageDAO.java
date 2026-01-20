package database;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MessageDAO {
    
    // Save a message to database
    public static boolean saveMessage(int senderId, Integer receiverId, String message, String messageType) {
        String sql = "INSERT INTO messages (sender_id, receiver_id, message, message_type, timestamp) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, senderId);
            if (receiverId != null) {
                pstmt.setInt(2, receiverId);
            } else {
                pstmt.setNull(2, Types.INTEGER);
            }
            pstmt.setString(3, message);
            pstmt.setString(4, messageType);
            pstmt.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
            
            int rows = pstmt.executeUpdate();
            return rows > 0;
            
        } catch (SQLException e) {
            System.err.println("Error saving message: " + e.getMessage());
            return false;
        }
    }
    
    // Save public message (null receiver)
    public static boolean savePublicMessage(int senderId, String message) {
        return saveMessage(senderId, null, message, "text");
    }
    
    // Save private message
    public static boolean savePrivateMessage(int senderId, int receiverId, String message) {
        return saveMessage(senderId, receiverId, message, "text");
    }
    
    // Get messages for a chat room (public messages)
    public static List<Message> getPublicMessages() {
        List<Message> messages = new ArrayList<>();
        String sql = """
            SELECT m.id, u.username, u.avatar, m.message, m.message_type, 
                   m.timestamp, m.is_edited, m.edited_at
            FROM messages m
            JOIN users u ON m.sender_id = u.id
            WHERE m.receiver_id IS NULL
            ORDER BY m.timestamp ASC
            """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                Message msg = new Message();
                msg.setId(rs.getInt("id"));
                msg.setUsername(rs.getString("username"));
                msg.setAvatar(rs.getString("avatar"));
                msg.setContent(rs.getString("message"));
                msg.setMessageType(rs.getString("message_type"));
                msg.setTimestamp(rs.getTimestamp("timestamp").toLocalDateTime());
                msg.setEdited(rs.getBoolean("is_edited"));
                if (rs.getTimestamp("edited_at") != null) {
                    msg.setEditedAt(rs.getTimestamp("edited_at").toLocalDateTime());
                }
                messages.add(msg);
            }
            
        } catch (SQLException e) {
            System.err.println("Error fetching messages: " + e.getMessage());
        }
        
        return messages;
    }
    
    // Get private messages between two users
    public static List<Message> getPrivateMessages(int user1Id, int user2Id) {
        List<Message> messages = new ArrayList<>();
        String sql = """
            SELECT m.id, u.username, u.avatar, m.message, m.message_type, 
                   m.timestamp, m.is_edited, m.edited_at
            FROM messages m
            JOIN users u ON m.sender_id = u.id
            WHERE (m.sender_id = ? AND m.receiver_id = ?)
               OR (m.sender_id = ? AND m.receiver_id = ?)
            ORDER BY m.timestamp ASC
            """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, user1Id);
            pstmt.setInt(2, user2Id);
            pstmt.setInt(3, user2Id);
            pstmt.setInt(4, user1Id);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Message msg = new Message();
                    msg.setId(rs.getInt("id"));
                    msg.setUsername(rs.getString("username"));
                    msg.setAvatar(rs.getString("avatar"));
                    msg.setContent(rs.getString("message"));
                    msg.setMessageType(rs.getString("message_type"));
                    msg.setTimestamp(rs.getTimestamp("timestamp").toLocalDateTime());
                    msg.setEdited(rs.getBoolean("is_edited"));
                    if (rs.getTimestamp("edited_at") != null) {
                        msg.setEditedAt(rs.getTimestamp("edited_at").toLocalDateTime());
                    }
                    messages.add(msg);
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Error fetching private messages: " + e.getMessage());
        }
        
        return messages;
    }
    
    // Message model class
    public static class Message {
        private int id;
        private String username;
        private String avatar;
        private String content;
        private String messageType;
        private LocalDateTime timestamp;
        private boolean isEdited;
        private LocalDateTime editedAt;
        
        // Getters and setters
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
        
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        
        public String getMessageType() { return messageType; }
        public void setMessageType(String messageType) { this.messageType = messageType; }
        
        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
        
        public boolean isEdited() { return isEdited; }
        public void setEdited(boolean edited) { isEdited = edited; }
        
        public LocalDateTime getEditedAt() { return editedAt; }
        public void setEditedAt(LocalDateTime editedAt) { this.editedAt = editedAt; }
        
        @Override
        public String toString() {
            return String.format("%s: %s", username, content);
        }
    }
}