import database.DBConnection;
import database.UserDAO;
import database.UserDAO.User;

public class TestDatabaseConnection {
    public static void main(String[] args) {
        System.out.println("🧪 Testing Database Connection for Chat App");
        System.out.println("============================================");
        
        try {
            // Test 1: Basic connection
            System.out.println("1. Testing database connection...");
            if (DBConnection.getConnection() != null) {
                System.out.println("✅ Database connection successful!");
            } else {
                System.out.println("❌ Database connection failed!");
                return;
            }
            
            // Test 2: Test authentication with existing users
            System.out.println("\n2. Testing user authentication...");
            
            // Try to authenticate with sample users from your database
            User admin = UserDAO.authenticateUser("Admin", "admin123");
            if (admin != null) {
                System.out.println("✅ Admin authentication successful!");
                System.out.println("   Admin ID: " + admin.getId());
                System.out.println("   Admin Email: " + admin.getEmail());
                System.out.println("   Is Admin: " + admin.isAdmin());
            } else {
                System.out.println("❌ Admin authentication failed!");
            }
            
            // Try with Alice
            User alice = UserDAO.authenticateUser("Alice", "admin123");
            if (alice != null) {
                System.out.println("✅ Alice authentication successful!");
                System.out.println("   Alice ID: " + alice.getId());
                System.out.println("   Alice Email: " + alice.getEmail());
            } else {
                System.out.println("❌ Alice authentication failed!");
            }
            
            // Test 3: Test email login
            System.out.println("\n3. Testing email-based login...");
            User emailUser = UserDAO.authenticateUser("admin@chat.com", "admin123");
            if (emailUser != null) {
                System.out.println("✅ Email authentication successful!");
                System.out.println("   User: " + emailUser.getUsername());
            } else {
                System.out.println("❌ Email authentication failed!");
            }
            
            System.out.println("\n🎉 Database tests completed!");
            
        } catch (Exception e) {
            System.out.println("❌ Error during testing: " + e.getMessage());
            e.printStackTrace();
        }
    }
}