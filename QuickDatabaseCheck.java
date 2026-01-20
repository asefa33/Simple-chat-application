import database.DBConnection;
import java.sql.*;

public class QuickDatabaseCheck {
    public static void main(String[] args) {
        System.out.println("🔍 Quick Database Check");
        System.out.println("======================");
        
        try {
            Connection conn = DBConnection.getConnection();
            if (conn == null) {
                System.out.println("❌ Cannot connect to database!");
                return;
            }
            
            System.out.println("✅ Database connected");
            
            // Check if users table exists
            DatabaseMetaData meta = conn.getMetaData();
            ResultSet tables = meta.getTables(null, "public", "users", null);
            if (tables.next()) {
                System.out.println("✅ Users table exists");
            } else {
                System.out.println("❌ Users table does not exist!");
                return;
            }
            
            // Count total users
            String countQuery = "SELECT COUNT(*) FROM users";
            try (PreparedStatement pstmt = conn.prepareStatement(countQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    int count = rs.getInt(1);
                    System.out.println("📊 Total users in database: " + count);
                }
            }
            
            // Show all users
            String allUsersQuery = "SELECT id, username, email, created_at FROM users ORDER BY id";
            try (PreparedStatement pstmt = conn.prepareStatement(allUsersQuery);
                 ResultSet rs = pstmt.executeQuery()) {
                
                System.out.println("\n👥 All users in database:");
                int count = 0;
                while (rs.next()) {
                    count++;
                    System.out.println("  " + count + ". ID: " + rs.getInt("id") + 
                                     ", Username: '" + rs.getString("username") + 
                                     "', Email: '" + rs.getString("email") + 
                                     "', Created: " + rs.getTimestamp("created_at"));
                }
                
                if (count == 0) {
                    System.out.println("  (No users found)");
                }
            }
            
            // Test a simple email check
            System.out.println("\n🧪 Testing email check for 'test@example.com':");
            String testQuery = "SELECT COUNT(*) FROM users WHERE email = ?";
            try (PreparedStatement pstmt = conn.prepareStatement(testQuery)) {
                pstmt.setString(1, "test@example.com");
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        int count = rs.getInt(1);
                        System.out.println("  Count for 'test@example.com': " + count);
                        System.out.println("  Exists: " + (count > 0));
                    }
                }
            }
            
            // Test case sensitivity
            System.out.println("\n🔤 Testing case sensitivity:");
            String[] testEmails = {"TEST@EXAMPLE.COM", "Test@Example.Com", "test@EXAMPLE.com"};
            for (String email : testEmails) {
                try (PreparedStatement pstmt = conn.prepareStatement(testQuery)) {
                    pstmt.setString(1, email);
                    try (ResultSet rs = pstmt.executeQuery()) {
                        if (rs.next()) {
                            int count = rs.getInt(1);
                            System.out.println("  '" + email + "': " + count + " matches");
                        }
                    }
                }
            }
            
        } catch (Exception e) {
            System.out.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}