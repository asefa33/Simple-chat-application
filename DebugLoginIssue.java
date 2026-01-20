import database.DBConnection;
import database.UserDAO;
import database.UserDAO.User;
import java.sql.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class DebugLoginIssue {
    public static void main(String[] args) {
        System.out.println("🔍 Debug Login Issue After Registration");
        System.out.println("=======================================");
        
        try {
            Connection conn = DBConnection.getConnection();
            if (conn == null) {
                System.out.println("❌ Database connection failed!");
                return;
            }
            System.out.println("✅ Database connected");
            
            // Test 1: Show all users in database
            System.out.println("\n👥 All users in database:");
            String allUsersQuery = "SELECT id, username, email, password, is_active FROM users ORDER BY id DESC LIMIT 10";
            try (PreparedStatement pstmt = conn.prepareStatement(allUsersQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                
                int count = 0;
                while (rs.next()) {
                    count++;
                    System.out.println("  " + count + ". ID: " + rs.getInt("id") + 
                                     ", Username: '" + rs.getString("username") + 
                                     "', Email: '" + rs.getString("email") + 
                                     "', Active: " + rs.getBoolean("is_active"));
                    System.out.println("     Password Hash: " + rs.getString("password"));
                }
                
                if (count == 0) {
                    System.out.println("  No users found!");
                    return;
                }
            }
            
            // Test 2: Get the most recently registered user
            System.out.println("\n🔍 Testing with most recent user:");
            String recentUserQuery = "SELECT username, email, password FROM users ORDER BY id DESC LIMIT 1";
            String testUsername = null;
            String testEmail = null;
            String storedPasswordHash = null;
            
            try (PreparedStatement pstmt = conn.prepareStatement(recentUserQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                
                if (rs.next()) {
                    testUsername = rs.getString("username");
                    testEmail = rs.getString("email");
                    storedPasswordHash = rs.getString("password");
                    
                    System.out.println("  Username: " + testUsername);
                    System.out.println("  Email: " + testEmail);
                    System.out.println("  Stored Hash: " + storedPasswordHash);
                }
            }
            
            if (testUsername == null) {
                System.out.println("❌ No users found to test with!");
                return;
            }
            
            // Test 3: Try different passwords to see which one works
            String[] testPasswords = {"password123", "admin123", "123456", "testpass", "password"};
            
            System.out.println("\n🧪 Testing different passwords:");
            for (String testPassword : testPasswords) {
                String hashedPassword = hashPassword(testPassword);
                System.out.println("  Password: '" + testPassword + "'");
                System.out.println("  Our Hash: " + hashedPassword);
                System.out.println("  Matches stored: " + hashedPassword.equals(storedPasswordHash));
                
                // Test authentication
                User user = UserDAO.authenticateUser(testUsername, testPassword);
                System.out.println("  Authentication result: " + (user != null ? "SUCCESS" : "FAILED"));
                System.out.println();
            }
            
            // Test 4: Test with email login
            System.out.println("🧪 Testing email login:");
            for (String testPassword : testPasswords) {
                User user = UserDAO.authenticateUser(testEmail, testPassword);
                System.out.println("  Email + '" + testPassword + "': " + (user != null ? "SUCCESS" : "FAILED"));
            }
            
            // Test 5: Manual registration and immediate login test
            System.out.println("\n🔄 Testing fresh registration and login:");
            String newUsername = "debugtest" + System.currentTimeMillis();
            String newEmail = "debug" + System.currentTimeMillis() + "@test.com";
            String newPassword = "testpass123";
            
            System.out.println("  Registering new user:");
            System.out.println("    Username: " + newUsername);
            System.out.println("    Email: " + newEmail);
            System.out.println("    Password: " + newPassword);
            
            boolean registered = UserDAO.registerUser(newUsername, newPassword, newEmail, "Debug Test User");
            System.out.println("  Registration: " + (registered ? "SUCCESS" : "FAILED"));
            
            if (registered) {
                // Immediately try to login
                System.out.println("  Immediate login test:");
                User loginUser = UserDAO.authenticateUser(newUsername, newPassword);
                System.out.println("    Username login: " + (loginUser != null ? "SUCCESS" : "FAILED"));
                
                User emailLoginUser = UserDAO.authenticateUser(newEmail, newPassword);
                System.out.println("    Email login: " + (emailLoginUser != null ? "SUCCESS" : "FAILED"));
                
                // Check what was actually stored
                String checkQuery = "SELECT username, email, password FROM users WHERE username = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(checkQuery)) {
                    pstmt.setString(1, newUsername);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            String actualStoredHash = rs.getString("password");
                            String expectedHash = hashPassword(newPassword);
                            System.out.println("    Stored hash: " + actualStoredHash);
                            System.out.println("    Expected hash: " + expectedHash);
                            System.out.println("    Hashes match: " + actualStoredHash.equals(expectedHash));
                        }
                    }
                }
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Copy the hash method from UserDAO
    private static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }
}