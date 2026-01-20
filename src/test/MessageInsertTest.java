package test;  // NOT database!

import database.DBConnection;
import java.sql.*;

public class MessageInsertTest {
    public static void main(String[] args) {
        System.out.println("💬 Testing Message Insert");
        System.out.println("=========================");
        
        try (Connection conn = DBConnection.getConnection()) {
            System.out.println("✅ Connected to database");
            
            // 1. Create or get a test user
            System.out.println("\n👤 Checking/Creating test user...");
            String username = "chat_test_user";
            
            // Check if user exists
            String checkUserSQL = "SELECT id FROM users WHERE username = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(checkUserSQL)) {
                pstmt.setString(1, username);
                ResultSet rs = pstmt.executeQuery();
                
                int userId;
                if (rs.next()) {
                    userId = rs.getInt("id");
                    System.out.println("✅ User exists with ID: " + userId);
                } else {
                    // Create user
                    System.out.println("   Creating new user...");
                    String createUserSQL = """
                        INSERT INTO users (username, password, email, status) 
                        VALUES (?, 'testpass', 'test@chat.com', 'online') 
                        RETURNING id
                        """;
                    try (PreparedStatement insertStmt = conn.prepareStatement(createUserSQL)) {
                        insertStmt.setString(1, username);
                        ResultSet newUserRs = insertStmt.executeQuery();
                        if (newUserRs.next()) {
                            userId = newUserRs.getInt("id");
                            System.out.println("✅ Created user with ID: " + userId);
                        } else {
                            System.err.println("❌ Failed to create user");
                            return;
                        }
                    }
                }
                
                // 2. Insert a test message
                System.out.println("\n💌 Inserting test message...");
                String insertMessageSQL = "INSERT INTO messages (sender_id, message) VALUES (?, ?)";
                try (PreparedStatement msgStmt = conn.prepareStatement(insertMessageSQL)) {
                    msgStmt.setInt(1, userId);
                    msgStmt.setString(2, "TEST MESSAGE from MessageInsertTest program");
                    
                    int rows = msgStmt.executeUpdate();
                    System.out.println("✅ Message inserted! Rows affected: " + rows);
                }
            }
            
            // 3. Check messages count
            System.out.println("\n📊 Checking message count...");
            String countSQL = "SELECT COUNT(*) as count FROM messages";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(countSQL)) {
                if (rs.next()) {
                    System.out.println("Total messages in database: " + rs.getInt("count"));
                }
            }
            
            // 4. Show recent messages
            System.out.println("\n📨 Recent messages:");
            String recentSQL = """
                SELECT 
                    m.id,
                    u.username,
                    m.message,
                    m.timestamp
                FROM messages m
                LEFT JOIN users u ON m.sender_id = u.id
                ORDER BY m.timestamp DESC
                LIMIT 5
                """;
            
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(recentSQL)) {
                
                while (rs.next()) {
                    System.out.printf("  [%d] %s: %s (%s)%n",
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("message"),
                        rs.getTimestamp("timestamp"));
                }
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}