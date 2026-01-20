package database;

import database.UserDAO;
import database.UserDAO.User;

public class TestRegisterLogin {
    public static void main(String[] args) {
        System.out.println("🧪 Testing Register -> Login Issue");
        System.out.println("==================================");
        
        // Create unique test credentials
        long timestamp = System.currentTimeMillis();
        String testUsername = "testfix" + (timestamp % 10000);
        String testEmail = "testfix" + (timestamp % 10000) + "@test.com";
        String testPassword = "password123";
        String testFullName = "Test Fix User";
        
        System.out.println("Test credentials:");
        System.out.println("  Username: '" + testUsername + "'");
        System.out.println("  Email: '" + testEmail + "'");
        System.out.println("  Password: '" + testPassword + "'");
        System.out.println("  Full Name: '" + testFullName + "'");
        
        // Step 1: Register the user
        System.out.println("\n📝 Step 1: Registering user...");
        boolean registered = UserDAO.registerUser(testUsername, testPassword, testEmail, testFullName);
        System.out.println("Registration result: " + (registered ? "SUCCESS ✅" : "FAILED ❌"));
        
        if (!registered) {
            System.out.println("❌ Registration failed, cannot test login");
            return;
        }
        
        // Step 2: Immediately try to login with exact same credentials
        System.out.println("\n🔐 Step 2: Testing immediate login...");
        System.out.println("Using exact same credentials:");
        System.out.println("  Username: '" + testUsername + "'");
        System.out.println("  Password: '" + testPassword + "'");
        
        User user = UserDAO.authenticateUser(testUsername, testPassword);
        System.out.println("Login result: " + (user != null ? "SUCCESS ✅" : "FAILED ❌"));
        
        if (user != null) {
            System.out.println("✅ Login worked! User details:");
            System.out.println("  ID: " + user.getId());
            System.out.println("  Username: '" + user.getUsername() + "'");
            System.out.println("  Email: '" + user.getEmail() + "'");
            System.out.println("  Full Name: '" + user.getFullName() + "'");
        } else {
            System.out.println("❌ Login failed immediately after registration!");
            System.out.println("This indicates a password hashing issue.");
        }
        
        // Step 3: Test with email login
        System.out.println("\n📧 Step 3: Testing email login...");
        User emailUser = UserDAO.authenticateUser(testEmail, testPassword);
        System.out.println("Email login result: " + (emailUser != null ? "SUCCESS ✅" : "FAILED ❌"));
        
        // Summary
        System.out.println("\n📊 Summary:");
        System.out.println("  Registration: " + (registered ? "✅" : "❌"));
        System.out.println("  Username login: " + (user != null ? "✅" : "❌"));
        System.out.println("  Email login: " + (emailUser != null ? "✅" : "❌"));
        
        if (registered && (user == null || emailUser == null)) {
            System.out.println("\n🚨 ISSUE CONFIRMED: Registration works but login fails!");
            System.out.println("The problem is in password handling between registration and authentication.");
        } else if (registered && user != null && emailUser != null) {
            System.out.println("\n✅ Everything is working correctly!");
        }
    }
}