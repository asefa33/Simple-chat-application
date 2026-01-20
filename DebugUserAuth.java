import database.DBConnection;
import database.UserDAO;
import database.UserDAO.User;
import java.sql.*;

public class DebugUserAuth {
    public static void main(String[] args) {
        System.out.println("🔍 Debug User Authentication Issues");
        System.out.println("===================================");
        
        try {
            // Test 1: Check database connection
            Connection conn = DBConnection.getConnection();
            if (conn == null) {
                System.out.println("❌ Database connection failed!");
                return;
            }
            System.out.println("✅ Database connected successfully");
            
            // Test 2: Check what users exist in database
            System.out.println("\n📋 Users in database:");
            String query = "SELECT id, username, email, password, is_admin FROM users ORDER BY id";
            try (PreparedStatement pstmt = conn.prepareStatement(query);
                 ResultSet rs = pstmt.executeQuery()) {
                
                int count = 0;
                while (rs.next()) {
                    count++;
                    System.out.println("  " + count + ". ID: " + rs.getInt("id") + 
                                     ", Username: " + rs.getString("username") + 
                                     ", Email: " + rs.getString("email") +
                                     ", Admin: " + rs.getBoolean("is_admin"));
                    System.out.println("     Password Hash: " + rs.getString("password").substring(0, 10) + "...");
                }
                
                if (count == 0) {
                    System.out.println("  No users found in database!");
                }
            }
            
            // Test 3: Test password hashing
            System.out.println("\n🔐 Testing password hashing:");
            String testPassword = "admin123";
            String hashedPassword = hashPassword(testPassword);
            System.out.println("  Password: " + testPassword);
            System.out.println("  Hash: " + hashedPassword);
            
            // Test 4: Check if hash matches database
            System.out.println("\n🔍 Checking Admin password hash:");
            String adminQuery = "SELECT password FROM users WHERE username = 'Admin'";
            try (PreparedStatement pstmt = conn.prepareStatement(adminQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                
                if (rs.next()) {
                    String dbHash = rs.getString("password");
                    System.out.println("  DB Hash: " + dbHash);
                    System.out.println("  Our Hash: " + hashedPassword);
                    System.out.println("  Match: " + dbHash.equals(hashedPassword));
                } else {
                    System.out.println("  Admin user not found!");
                }
            }
            
            // Test 5: Test authentication methods
            System.out.println("\n🧪 Testing authentication:");
            
            // Test with username
            User user1 = UserDAO.authenticateUser("Admin", "admin123");
            System.out.println("  Username 'Admin' + 'admin123': " + (user1 != null ? "SUCCESS" : "FAILED"));
            
            // Test with email
            User user2 = UserDAO.authenticateUser("admin@chat.com", "admin123");
            System.out.println("  Email 'admin@chat.com' + 'admin123': " + (user2 != null ? "SUCCESS" : "FAILED"));
            
            // Test 6: Test username/email existence checks
            System.out.println("\n📝 Testing existence checks:");
            System.out.println("  Username 'Admin' exists: " + UserDAO.usernameExists("Admin"));
            System.out.println("  Username 'testuser' exists: " + UserDAO.usernameExists("testuser"));
            System.out.println("  Email 'admin@chat.com' exists: " + UserDAO.emailExists("admin@chat.com"));
            System.out.println("  Email 'test@example.com' exists: " + UserDAO.emailExists("test@example.com"));
            
            // Test 7: Try to register a new user
            System.out.println("\n➕ Testing user registration:");
            String newUsername = "debuguser";
            String newEmail = "debug@test.com";
            String newPassword = "password123";
            String newFullName = "Debug User";
            
            System.out.println("  Attempting to register:");
            System.out.println("    Username: " + newUsername);
            System.out.println("    Email: " + newEmail);
            System.out.println("    Password: " + newPassword);
            System.out.println("    Full Name: " + newFullName);
            
            boolean registered = UserDAO.registerUser(newUsername, newPassword, newEmail, newFullName);
            System.out.println("  Registration result: " + (registered ? "SUCCESS" : "FAILED"));
            
            if (registered) {
                // Test authentication with new user
                User newUser = UserDAO.authenticateUser(newUsername, newPassword);
                System.out.println("  New user authentication: " + (newUser != null ? "SUCCESS" : "FAILED"));
                
                if (newUser != null) {
                    System.out.println("    New user ID: " + newUser.getId());
                    System.out.println("    New user email: " + newUser.getEmail());
                }
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error during debug: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Copy the hash method from UserDAO for testing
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