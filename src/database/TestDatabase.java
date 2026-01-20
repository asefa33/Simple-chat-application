package database;

import database.DBConnection;
import database.UserDAO;
import database.UserDAO.User;
import database.MessageDAO;
import database.MessageDAO.Message;
import database.SessionDAO;
import java.sql.*;
import java.util.List;

public class TestDatabase {
    public static void main(String[] args) {
        System.out.println("🧪 Testing PostgreSQL Database Connection & Operations");
        System.out.println("=====================================================");
        
        // Test 1: Database Connection
        testDatabaseConnection();
        
        // Test 2: Show all users
        showAllUsers();
        
        // Test 3: Test Admin login
        testAdminLogin();
        
        // Test 4: User Operations
        testUserOperations();
        
        System.out.println("\n🎉 All tests completed!");
    }
    
    private static void testDatabaseConnection() {
        System.out.println("\n1️⃣ Testing Database Connection");
        System.out.println("--------------------------------");
        
        try {
            Connection conn = DBConnection.getConnection();
            
            if (conn != null && !conn.isClosed()) {
                System.out.println("✅ PostgreSQL Connection successful!");
                
                // Show database info
                DatabaseMetaData meta = conn.getMetaData();
                System.out.println("Database: " + meta.getDatabaseProductName());
                System.out.println("Version: " + meta.getDatabaseProductVersion());
                
                // List tables
                System.out.println("\n📋 Tables in database:");
                ResultSet tables = meta.getTables(null, "public", "%", new String[]{"TABLE"});
                int count = 0;
                while (tables.next()) {
                    System.out.println("  - " + tables.getString("TABLE_NAME"));
                    count++;
                }
                if (count == 0) {
                    System.out.println("  No tables found. Database is empty.");
                }
                
            } else {
                System.out.println("❌ Connection failed!");
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void showAllUsers() {
        System.out.println("\n2️⃣ Showing All Users in Database");
        System.out.println("----------------------------------");
        
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.out.println("❌ Cannot connect to database!");
                return;
            }
            
            String query = "SELECT id, username, email, password, is_admin, is_active, created_at FROM users ORDER BY id";
            try (PreparedStatement pstmt = conn.prepareStatement(query);
                 ResultSet rs = pstmt.executeQuery()) {
                
                System.out.println("ID | Username | Email | Password Hash | Admin | Active | Created");
                System.out.println("---|----------|-------|---------------|-------|--------|--------");
                
                int count = 0;
                while (rs.next()) {
                    count++;
                    String passwordHash = rs.getString("password");
                    String shortHash = passwordHash.length() > 10 ? passwordHash.substring(0, 10) + "..." : passwordHash;
                    
                    System.out.printf("%2d | %-8s | %-20s | %-13s | %-5s | %-6s | %s%n",
                        rs.getInt("id"),
                        rs.getString("username"),
                        rs.getString("email"),
                        shortHash,
                        rs.getBoolean("is_admin") ? "Yes" : "No",
                        rs.getBoolean("is_active") ? "Yes" : "No",
                        rs.getTimestamp("created_at")
                    );
                }
                
                if (count == 0) {
                    System.out.println("❌ No users found in database!");
                    System.out.println("💡 You need to run the database setup SQL first!");
                } else {
                    System.out.println("\nTotal users: " + count);
                }
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error showing users: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void testAdminLogin() {
        System.out.println("\n3️⃣ Testing Admin Login");
        System.out.println("-----------------------");
        
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.out.println("❌ Cannot connect to database!");
                return;
            }
            
            // Check if Admin user exists
            String checkQuery = "SELECT username, email, password, is_active FROM users WHERE username = 'Admin'";
            try (PreparedStatement pstmt = conn.prepareStatement(checkQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                
                if (rs.next()) {
                    String username = rs.getString("username");
                    String email = rs.getString("email");
                    String storedPassword = rs.getString("password");
                    boolean isActive = rs.getBoolean("is_active");
                    
                    System.out.println("✅ Admin user found:");
                    System.out.println("   Username: " + username);
                    System.out.println("   Email: " + email);
                    System.out.println("   Active: " + isActive);
                    System.out.println("   Stored password hash: " + storedPassword);
                    
                    // Test password hashing
                    String testPassword = "admin123";
                    String hashedTest = hashPassword(testPassword);
                    System.out.println("   Test password: " + testPassword);
                    System.out.println("   Test hash: " + hashedTest);
                    System.out.println("   Hashes match: " + storedPassword.equals(hashedTest));
                    
                    if (storedPassword.equals(hashedTest) && isActive) {
                        System.out.println("✅ Admin login should work with: Admin / admin123");
                    } else if (!isActive) {
                        System.out.println("❌ Admin user is not active!");
                    } else {
                        System.out.println("❌ Password hash doesn't match!");
                        System.out.println("💡 Try using the original password from database setup");
                    }
                    
                } else {
                    System.out.println("❌ Admin user not found!");
                    System.out.println("💡 You need to run the database setup SQL to create the Admin user");
                }
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error testing admin login: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void testUserOperations() {
        System.out.println("\n4️⃣ Testing UserDAO Authentication");
        System.out.println("-----------------------------------");
        
        try {
            // Test with Admin
            System.out.println("Testing UserDAO.authenticateUser('Admin', 'admin123'):");
            User admin = UserDAO.authenticateUser("Admin", "admin123");
            if (admin != null) {
                System.out.println("✅ Admin authentication successful!");
                System.out.println("   User ID: " + admin.getId());
                System.out.println("   Username: " + admin.getUsername());
                System.out.println("   Email: " + admin.getEmail());
                System.out.println("   Is Admin: " + admin.isAdmin());
            } else {
                System.out.println("❌ Admin authentication failed!");
            }
            
            // Test with Alice if exists
            System.out.println("\nTesting UserDAO.authenticateUser('Alice', 'admin123'):");
            User alice = UserDAO.authenticateUser("Alice", "admin123");
            if (alice != null) {
                System.out.println("✅ Alice authentication successful!");
                System.out.println("   User ID: " + alice.getId());
                System.out.println("   Username: " + alice.getUsername());
                System.out.println("   Email: " + alice.getEmail());
            } else {
                System.out.println("❌ Alice authentication failed (user may not exist)");
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error in user operations: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Helper method to hash password (same as UserDAO)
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