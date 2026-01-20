package database;

import java.sql.*;

public class SimpleConnectionTest {
    public static void main(String[] args) {
        System.out.println("🔍 Simple Database Connection Test");
        System.out.println("==================================");
        
        // Test 1: Multiple connections
        System.out.println("Testing multiple connections...");
        
        for (int i = 1; i <= 3; i++) {
            System.out.println("\nConnection attempt " + i + ":");
            
            try (Connection conn = DBConnection.getConnection()) {
                if (conn != null && !conn.isClosed()) {
                    System.out.println("✅ Connection " + i + " successful");
                    
                    // Test a simple query
                    String sql = "SELECT COUNT(*) as user_count FROM users";
                    try (PreparedStatement pstmt = conn.prepareStatement(sql);
                         ResultSet rs = pstmt.executeQuery()) {
                        
                        if (rs.next()) {
                            int count = rs.getInt("user_count");
                            System.out.println("   Found " + count + " users in database");
                        }
                    }
                    
                    System.out.println("   Connection is still open: " + !conn.isClosed());
                } else {
                    System.out.println("❌ Connection " + i + " failed");
                }
            } catch (SQLException e) {
                System.out.println("❌ Connection " + i + " error: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        // Test 2: Register and login with direct SQL
        System.out.println("\n🧪 Testing register and login with direct SQL...");
        
        String testUsername = "directtest" + System.currentTimeMillis();
        String testPassword = "password123";
        String testEmail = testUsername + "@test.com";
        
        // Hash password
        String hashedPassword = hashPassword(testPassword);
        System.out.println("Test user: " + testUsername);
        System.out.println("Password hash: " + hashedPassword);
        
        // Step 1: Register
        try (Connection conn = DBConnection.getConnection()) {
            String insertSql = "INSERT INTO users (username, password, email, full_name, status, is_active) VALUES (?, ?, ?, ?, 'offline', true)";
            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                pstmt.setString(1, testUsername);
                pstmt.setString(2, hashedPassword);
                pstmt.setString(3, testEmail);
                pstmt.setString(4, "Direct Test User");
                
                int rows = pstmt.executeUpdate();
                System.out.println("Registration: " + (rows > 0 ? "SUCCESS ✅" : "FAILED ❌"));
            }
        } catch (SQLException e) {
            System.out.println("Registration error: " + e.getMessage());
        }
        
        // Step 2: Login (with NEW connection)
        try (Connection conn = DBConnection.getConnection()) {
            String selectSql = "SELECT id, username, email FROM users WHERE username = ? AND password = ? AND is_active = true";
            try (PreparedStatement pstmt = conn.prepareStatement(selectSql)) {
                pstmt.setString(1, testUsername);
                pstmt.setString(2, hashedPassword);
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("Login: SUCCESS ✅");
                        System.out.println("  User ID: " + rs.getInt("id"));
                        System.out.println("  Username: " + rs.getString("username"));
                        System.out.println("  Email: " + rs.getString("email"));
                    } else {
                        System.out.println("Login: FAILED ❌");
                    }
                }
            }
        } catch (SQLException e) {
            System.out.println("Login error: " + e.getMessage());
            e.printStackTrace();
        }
        
        System.out.println("\n✅ Test completed!");
    }
    
    private static String hashPassword(String password) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }
}