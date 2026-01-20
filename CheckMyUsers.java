import database.DBConnection;
import java.sql.*;

public class CheckMyUsers {
    public static void main(String[] args) {
        System.out.println("🔍 Checking Your Database Users");
        System.out.println("===============================");
        
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.out.println("❌ Cannot connect to database!");
                return;
            }
            
            System.out.println("✅ Connected to database: chat_app_db");
            
            // Show all users
            String query = "SELECT id, username, email, is_admin, is_active, created_at FROM users ORDER BY id DESC";
            try (PreparedStatement pstmt = conn.prepareStatement(query);
                 ResultSet rs = pstmt.executeQuery()) {
                
                System.out.println("\n👥 All users in your database:");
                System.out.println("ID | Username | Email | Admin | Active | Created");
                System.out.println("---|----------|-------|-------|--------|--------");
                
                int count = 0;
                while (rs.next()) {
                    count++;
                    System.out.printf("%2d | %-8s | %-20s | %-5s | %-6s | %s%n",
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("email"),
                        rs.getBoolean("is_admin") ? "Yes" : "No",
                        rs.getBoolean("is_active") ? "Yes" : "No",
                        rs.getTimestamp("created_at")
                    );
                }
                
                if (count == 0) {
                    System.out.println("No users found! You need to register first.");
                    return;
                }
                
                System.out.println("\nTotal users: " + count);
            }
            
            // Test the default Admin user
            System.out.println("\n🔐 Testing default Admin login:");
            testLogin("Admin", "admin123");
            
            // Test Alice if exists
            System.out.println("\n🔐 Testing Alice login:");
            testLogin("Alice", "admin123");
            
            // Get the most recent user and suggest testing
            String recentQuery = "SELECT username, email FROM users WHERE is_active = true ORDER BY id DESC LIMIT 1";
            try (PreparedStatement pstmt = conn.prepareStatement(recentQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                
                if (rs.next()) {
                    String recentUsername = rs.getString("username");
                    String recentEmail = rs.getString("email");
                    
                    System.out.println("\n💡 Most recent user: " + recentUsername + " (" + recentEmail + ")");
                    System.out.println("Try logging in with:");
                    System.out.println("  Username: " + recentUsername);
                    System.out.println("  Password: (the password you used when registering)");
                    System.out.println("  OR");
                    System.out.println("  Email: " + recentEmail);
                    System.out.println("  Password: (the password you used when registering)");
                }
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void testLogin(String username, String password) {
        try (Connection conn = DBConnection.getConnection()) {
            // Check if user exists
            String checkQuery = "SELECT username, email, password, is_active FROM users WHERE username = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(checkQuery)) {
                pstmt.setString(1, username);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        String dbUsername = rs.getString("username");
                        String dbEmail = rs.getString("email");
                        String dbPassword = rs.getString("password");
                        boolean isActive = rs.getBoolean("is_active");
                        
                        System.out.println("  User found: " + dbUsername + " (" + dbEmail + ")");
                        System.out.println("  Active: " + isActive);
                        System.out.println("  Stored password hash: " + dbPassword);
                        
                        // Test password
                        String hashedInput = hashPassword(password);
                        System.out.println("  Input password hash:  " + hashedInput);
                        System.out.println("  Password match: " + dbPassword.equals(hashedInput));
                        
                        if (dbPassword.equals(hashedInput) && isActive) {
                            System.out.println("  ✅ Login should work!");
                        } else if (!isActive) {
                            System.out.println("  ❌ User is not active");
                        } else {
                            System.out.println("  ❌ Password doesn't match");
                        }
                    } else {
                        System.out.println("  User '" + username + "' not found");
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("  Error testing login: " + e.getMessage());
        }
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