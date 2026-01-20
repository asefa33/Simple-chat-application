import database.UserDAO;
import database.UserDAO.User;

public class TestRegistrationLogin {
    public static void main(String[] args) {
        System.out.println("🧪 Testing Registration -> Login Flow");
        System.out.println("=====================================");
        
        // Create unique test credentials
        long timestamp = System.currentTimeMillis();
        String testUsername = "testuser" + timestamp;
        String testEmail = "test" + timestamp + "@example.com";
        String testPassword = "password123";
        String testFullName = "Test User " + timestamp;
        
        System.out.println("Test credentials:");
        System.out.println("  Username: " + testUsername);
        System.out.println("  Email: " + testEmail);
        System.out.println("  Password: " + testPassword);
        System.out.println("  Full Name: " + testFullName);
        
        // Step 1: Register the user
        System.out.println("\n📝 Step 1: Registering user...");
        boolean registered = UserDAO.registerUser(testUsername, testPassword, testEmail, testFullName);
        System.out.println("Registration result: " + (registered ? "SUCCESS ✅" : "FAILED ❌"));
        
        if (!registered) {
            System.out.println("❌ Registration failed, cannot test login");
            return;
        }
        
        // Step 2: Immediately try to login with username
        System.out.println("\n🔐 Step 2: Testing login with username...");
        User userByUsername = UserDAO.authenticateUser(testUsername, testPassword);
        System.out.println("Username login result: " + (userByUsername != null ? "SUCCESS ✅" : "FAILED ❌"));
        
        if (userByUsername != null) {
            System.out.println("  Logged in user: " + userByUsername.getUsername());
            System.out.println("  User ID: " + userByUsername.getId());
            System.out.println("  Email: " + userByUsername.getEmail());
            System.out.println("  Full Name: " + userByUsername.getFullName());
        }
        
        // Step 3: Try to login with email
        System.out.println("\n📧 Step 3: Testing login with email...");
        User userByEmail = UserDAO.authenticateUser(testEmail, testPassword);
        System.out.println("Email login result: " + (userByEmail != null ? "SUCCESS ✅" : "FAILED ❌"));
        
        if (userByEmail != null) {
            System.out.println("  Logged in user: " + userByEmail.getUsername());
            System.out.println("  User ID: " + userByEmail.getId());
        }
        
        // Step 4: Try with wrong password
        System.out.println("\n❌ Step 4: Testing with wrong password...");
        User userWrongPassword = UserDAO.authenticateUser(testUsername, "wrongpassword");
        System.out.println("Wrong password result: " + (userWrongPassword != null ? "UNEXPECTED SUCCESS ⚠️" : "CORRECTLY FAILED ✅"));
        
        // Step 5: Summary
        System.out.println("\n📊 Summary:");
        System.out.println("  Registration: " + (registered ? "✅" : "❌"));
        System.out.println("  Username login: " + (userByUsername != null ? "✅" : "❌"));
        System.out.println("  Email login: " + (userByEmail != null ? "✅" : "❌"));
        System.out.println("  Wrong password rejected: " + (userWrongPassword == null ? "✅" : "❌"));
        
        if (registered && userByUsername == null) {
            System.out.println("\n🚨 ISSUE DETECTED: User registered successfully but cannot login!");
            System.out.println("This indicates a problem with password hashing or authentication logic.");
        } else if (registered && userByUsername != null) {
            System.out.println("\n✅ Everything working correctly!");
        }
    }
}