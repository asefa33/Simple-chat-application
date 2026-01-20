import database.UserDAO;
import database.UserDAO.User;

public class TestLogin {
    public static void main(String[] args) {
        System.out.println("=== TESTING LOGIN AUTHENTICATION ===");
        
        // Test with admin credentials
        System.out.println("\n1. Testing admin login:");
        User adminUser = UserDAO.authenticateUser("admin", "admin123");
        if (adminUser != null) {
            System.out.println("✅ Admin login successful: " + adminUser.getUsername());
        } else {
            System.out.println("❌ Admin login failed");
        }
        
        // Test with Admin (capital A)
        System.out.println("\n2. Testing Admin login:");
        User adminUser2 = UserDAO.authenticateUser("Admin", "admin123");
        if (adminUser2 != null) {
            System.out.println("✅ Admin login successful: " + adminUser2.getUsername());
        } else {
            System.out.println("❌ Admin login failed");
        }
        
        // Show available users
        System.out.println("\n3. Checking available users in database:");
        try {
            java.sql.Connection conn = database.DBConnection.getConnection();
            if (conn != null) {
                String sql = "SELECT id, username, email, is_active FROM users LIMIT 10";
                java.sql.PreparedStatement stmt = conn.prepareStatement(sql);
                java.sql.ResultSet rs = stmt.executeQuery();
                
                int count = 0;
                while (rs.next()) {
                    count++;
                    System.out.println("   " + count + ". ID=" + rs.getInt("id") + 
                                     ", Username='" + rs.getString("username") + 
                                     "', Email='" + rs.getString("email") + 
                                     "', Active=" + rs.getBoolean("is_active"));
                }
                
                if (count == 0) {
                    System.out.println("   No users found in database!");
                }
                
                conn.close();
            } else {
                System.out.println("   Database connection failed!");
            }
        } catch (Exception e) {
            System.out.println("   Error: " + e.getMessage());
        }
    }
}