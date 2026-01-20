package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    // Change database name to chat_app_db
    private static final String URL = "jdbc:postgresql://localhost:5432/chat_app_db";
    private static final String USER = "postgres";
    private static final String PASSWORD = "4345"; // Your PostgreSQL password

    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            throw new RuntimeException("PostgreSQL JDBC Driver not found. Add postgresql.jar to your project.", e);
        }
    }

    public static Connection getConnection() {
        try {
            // Create a NEW connection each time instead of reusing a static one
            Connection connection = DriverManager.getConnection(URL, USER, PASSWORD);
            // Don't print connection message every time to reduce noise
            // System.out.println("✅ PostgreSQL Database connected!");
            return connection;
        } catch (SQLException e) {
            System.err.println("❌ Failed to connect to PostgreSQL!");
            System.err.println("Error: " + e.getMessage());
            
            if (e.getMessage().contains("database \"chat_app_db\" does not exist")) {
                System.err.println("\n💡 Solution: Your database is named 'chat_app_db'");
                System.err.println("The program is trying to connect to: " + URL);
                suggestFix();
            }
            e.printStackTrace();
            return null;
        }
    }
    
    private static void suggestFix() {
        System.err.println("\n📋 To fix this:");
        System.err.println("1. Check if database 'chat_app_db' exists:");
        System.err.println("   psql -U postgres -c \"\\l\"");
        System.err.println("2. If not, create it:");
        System.err.println("   psql -U postgres -c \"CREATE DATABASE chat_app_db;\"");
        System.err.println("3. Or update DBConnection.java if wrong name");
    }

    public static void closeConnection(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
                System.out.println("🔌 Database connection closed.");
            } catch (SQLException e) {
                System.err.println("Error closing database connection!");
                e.printStackTrace();
            }
        }
    }
}