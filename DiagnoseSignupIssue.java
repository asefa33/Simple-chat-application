import database.DBConnection;
import database.UserDAO;
import java.sql.*;

public class DiagnoseSignupIssue {
    public static void main(String[] args) {
        System.out.println("🔍 Diagnosing Signup Issue");
        System.out.println("==========================");
        
        try {
            // Test 1: Check database connection
            Connection conn = DBConnection.getConnection();
            if (conn == null) {
                System.out.println("❌ Database connection failed!");
                return;
            }
            System.out.println("✅ Database connected successfully");
            
            // Test 2: Check what emails exist in database
            System.out.println("\n📧 All emails in database:");
            String emailQuery = "SELECT id, username, email FROM users ORDER BY id";
            try (PreparedStatement pstmt = conn.prepareStatement(emailQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                
                int count = 0;
                while (rs.next()) {
                    count++;
                    System.out.println("  " + count + ". ID: " + rs.getInt("id") + 
                                     ", Username: " + rs.getString("username") + 
                                     ", Email: " + rs.getString("email"));
                }
                
                if (count == 0) {
                    System.out.println("  No users found in database!");
                } else {
                    System.out.println("  Total users: " + count);
                }
            }
            
            // Test 3: Test specific email checks
            String testEmail = "newuser@test.com";
            System.out.println("\n🧪 Testing email existence check for: " + testEmail);
            
            // Direct SQL check
            String directQuery = "SELECT COUNT(*) FROM users WHERE email = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(directQuery)) {
                pstmt.setString(1, testEmail);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        int count = rs.getInt(1);
                        System.out.println("  Direct SQL count: " + count);
                        System.out.println("  Email exists (direct): " + (count > 0));
                    }
                }
            }
            
            // UserDAO method check
            boolean existsViaDAO = UserDAO.emailExists(testEmail);
            System.out.println("  Email exists (DAO): " + existsViaDAO);
            
            // Test 4: Test username checks
            String testUsername = "newuser123";
            System.out.println("\n👤 Testing username existence check for: " + testUsername);
            
            // Direct SQL check
            String usernameQuery = "SELECT COUNT(*) FROM users WHERE username = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(usernameQuery)) {
                pstmt.setString(1, testUsername);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        int count = rs.getInt(1);
                        System.out.println("  Direct SQL count: " + count);
                        System.out.println("  Username exists (direct): " + (count > 0));
                    }
                }
            }
            
            // UserDAO method check
            boolean usernameExistsViaDAO = UserDAO.usernameExists(testUsername);
            System.out.println("  Username exists (DAO): " + usernameExistsViaDAO);
            
            // Test 5: Try actual registration
            System.out.println("\n➕ Testing actual registration:");
            System.out.println("  Username: " + testUsername);
            System.out.println("  Email: " + testEmail);
            System.out.println("  Password: testpass123");
            System.out.println("  Full Name: Test User");
            
            boolean registered = UserDAO.registerUser(testUsername, "testpass123", testEmail, "Test User");
            System.out.println("  Registration result: " + (registered ? "SUCCESS" : "FAILED"));
            
            // Test 6: Check if user was actually created
            if (registered) {
                System.out.println("\n✅ Verifying user was created:");
                String verifyQuery = "SELECT id, username, email FROM users WHERE username = ? OR email = ?";
                try (PreparedStatement pstmt = conn.prepareStatement(verifyQuery)) {
                    pstmt.setString(1, testUsername);
                    pstmt.setString(2, testEmail);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            System.out.println("  ✅ User found in database:");
                            System.out.println("    ID: " + rs.getInt("id"));
                            System.out.println("    Username: " + rs.getString("username"));
                            System.out.println("    Email: " + rs.getString("email"));
                        } else {
                            System.out.println("  ❌ User not found in database after registration!");
                        }
                    }
                }
            }
            
            // Test 7: Check database constraints
            System.out.println("\n🔧 Checking database constraints:");
            String constraintQuery = """
                SELECT conname, contype, pg_get_constraintdef(oid) as definition
                FROM pg_constraint 
                WHERE conrelid = 'users'::regclass
                """;
            try (PreparedStatement pstmt = conn.prepareStatement(constraintQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                
                System.out.println("  Database constraints:");
                while (rs.next()) {
                    System.out.println("    " + rs.getString("conname") + " (" + rs.getString("contype") + "): " + rs.getString("definition"));
                }
            } catch (SQLException e) {
                System.out.println("  Could not check constraints: " + e.getMessage());
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error during diagnosis: " + e.getMessage());
            e.printStackTrace();
        }
    }
}