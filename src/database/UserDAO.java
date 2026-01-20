package database;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class UserDAO {
    
    // User model class
    public static class User {
        private int id;
        private String username;
        private String email;
        private String fullName;
        private String avatar;
        private String bio;
        private String status;
        private boolean isAdmin;
        private boolean isActive;
        private LocalDateTime createdAt;
        private LocalDateTime lastLogin;
        private LocalDateTime lastSeen;
        private int loginCount;
        
        // Constructors
        public User() {}
        
        public User(String username, String email, String fullName) {
            this.username = username;
            this.email = email;
            this.fullName = fullName;
        }
        
        // Getters and setters
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
        
        public String getBio() { return bio; }
        public void setBio(String bio) { this.bio = bio; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public boolean isAdmin() { return isAdmin; }
        public void setAdmin(boolean admin) { isAdmin = admin; }
        
        public boolean isActive() { return isActive; }
        public void setActive(boolean active) { isActive = active; }
        
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        
        public LocalDateTime getLastLogin() { return lastLogin; }
        public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }
        
        public LocalDateTime getLastSeen() { return lastSeen; }
        public void setLastSeen(LocalDateTime lastSeen) { this.lastSeen = lastSeen; }
        
        public int getLoginCount() { return loginCount; }
        public void setLoginCount(int loginCount) { this.loginCount = loginCount; }
        
        @Override
        public String toString() {
            return String.format("User{id=%d, username='%s', email='%s', fullName='%s', status='%s'}", 
                               id, username, email, fullName, status);
        }
    }
    
    // Hash password using SHA-256 (matches your database sample data)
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
    
    // Register a new user
    public static boolean registerUser(String username, String password, String email, String fullName) {
        System.out.println("📝 Registration attempt:");
        System.out.println("   Username: '" + username + "'");
        System.out.println("   Email: '" + email + "'");
        System.out.println("   Full Name: '" + fullName + "'");
        System.out.println("   Password length: " + password.length());
        
        // Normalize inputs
        username = username.trim();
        email = email.trim().toLowerCase(); // Normalize email to lowercase
        fullName = fullName.trim();
        
        System.out.println("   Normalized email: '" + email + "'");
        
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.out.println("❌ Database connection is null!");
                return false;
            }
            
            // Check if username already exists (case-insensitive)
            String usernameCheckSql = "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(?)";
            try (PreparedStatement pstmt = conn.prepareStatement(usernameCheckSql)) {
                pstmt.setString(1, username);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        System.out.println("❌ Registration failed: Username already exists (case-insensitive check)");
                        return false;
                    }
                }
            }
            
            // Check if email already exists (case-insensitive)
            String emailCheckSql = "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)";
            try (PreparedStatement pstmt = conn.prepareStatement(emailCheckSql)) {
                pstmt.setString(1, email);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        System.out.println("❌ Registration failed: Email already exists (case-insensitive check)");
                        
                        // Show which user has this email
                        String debugSql = "SELECT id, username, email FROM users WHERE LOWER(email) = LOWER(?)";
                        try (PreparedStatement debugStmt = conn.prepareStatement(debugSql)) {
                            debugStmt.setString(1, email);
                            try (ResultSet debugRs = debugStmt.executeQuery()) {
                                if (debugRs.next()) {
                                    System.out.println("   Existing user with this email: ID=" + debugRs.getInt("id") + 
                                                     ", Username='" + debugRs.getString("username") + 
                                                     "', Email='" + debugRs.getString("email") + "'");
                                }
                            }
                        }
                        return false;
                    }
                }
            }
            
            // Proceed with registration
            String sql = "INSERT INTO users (username, password, email, full_name, status, is_active) VALUES (?, ?, ?, ?, 'offline', true)";
            
            try (PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                String hashedPassword = hashPassword(password);
                System.out.println("   Original password: '" + password + "'");
                System.out.println("   Hashed password: " + hashedPassword);
                
                pstmt.setString(1, username);
                pstmt.setString(2, hashedPassword);
                pstmt.setString(3, email);
                pstmt.setString(4, fullName);
                
                System.out.println("   Executing registration SQL...");
                int rows = pstmt.executeUpdate();
                
                if (rows > 0) {
                    // Get the generated user ID
                    try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                        if (generatedKeys.next()) {
                            int newUserId = generatedKeys.getInt(1);
                            System.out.println("✅ Registration successful! New user ID: " + newUserId);
                            
                            // CRITICAL: Test immediate authentication with same password
                            System.out.println("🧪 Testing immediate authentication...");
                            System.out.println("   Testing with username: '" + username + "' and password: '" + password + "'");
                            
                            // Test authentication immediately
                            String testSql = "SELECT * FROM users WHERE (LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)) AND password = ? AND is_active = true";
                            try (PreparedStatement testStmt = conn.prepareStatement(testSql)) {
                                testStmt.setString(1, username);
                                testStmt.setString(2, username);
                                testStmt.setString(3, hashedPassword);
                                
                                try (ResultSet testRs = testStmt.executeQuery()) {
                                    if (testRs.next()) {
                                        System.out.println("✅ Immediate authentication test PASSED!");
                                    } else {
                                        System.out.println("❌ WARNING: Immediate authentication test FAILED!");
                                        
                                        // Debug what was actually stored
                                        String debugSql = "SELECT username, email, password, is_active FROM users WHERE id = ?";
                                        try (PreparedStatement debugStmt = conn.prepareStatement(debugSql)) {
                                            debugStmt.setInt(1, newUserId);
                                            try (ResultSet debugRs = debugStmt.executeQuery()) {
                                                if (debugRs.next()) {
                                                    System.out.println("   What was stored:");
                                                    System.out.println("   - Username: '" + debugRs.getString("username") + "'");
                                                    System.out.println("   - Email: '" + debugRs.getString("email") + "'");
                                                    System.out.println("   - Password: " + debugRs.getString("password"));
                                                    System.out.println("   - Active: " + debugRs.getBoolean("is_active"));
                                                    System.out.println("   - Expected: " + hashedPassword);
                                                    System.out.println("   - Match: " + debugRs.getString("password").equals(hashedPassword));
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    return true;
                } else {
                    System.out.println("❌ Registration failed: No rows affected");
                    return false;
                }
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error registering user: " + e.getMessage());
            System.err.println("   SQL State: " + e.getSQLState());
            System.err.println("   Error Code: " + e.getErrorCode());
            if (e.getMessage().contains("duplicate key")) {
                System.err.println("   Duplicate key error - username or email already exists!");
            }
            e.printStackTrace();
            return false;
        }
    }
    
    // Authenticate user login (supports both username and email)
    public static User authenticateUser(String usernameOrEmail, String password) {
        System.out.println("🔐 Login attempt: '" + usernameOrEmail + "' with password length: " + password.length());
        
        if (usernameOrEmail == null || usernameOrEmail.trim().isEmpty()) {
            System.out.println("❌ Username/email is empty");
            return null;
        }
        
        if (password == null || password.isEmpty()) {
            System.out.println("❌ Password is empty");
            return null;
        }
        
        String hashedPassword = hashPassword(password);
        System.out.println("   Generated hash: " + hashedPassword);
        
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.out.println("❌ Database connection failed");
                return null;
            }
            
            // Single query to check both username and email
            String sql = "SELECT * FROM users WHERE (LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)) AND password = ? AND is_active = true";
            
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, usernameOrEmail.trim());
                pstmt.setString(2, usernameOrEmail.trim());
                pstmt.setString(3, hashedPassword);
                
                System.out.println("   Executing SQL with parameters: ['" + usernameOrEmail.trim() + "', '" + usernameOrEmail.trim() + "', hash]");
                
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        User user = mapResultSetToUser(rs);
                        System.out.println("✅ Login successful for: " + user.getUsername());
                        updateLoginInfo(user.getId());
                        return user;
                    }
                }
            }
            
            // If login failed, show debug info
            System.out.println("❌ Login failed. Debug info:");
            
            // Check if user exists at all
            String checkUserSql = "SELECT id, username, email, password, is_active FROM users WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkUserSql)) {
                checkStmt.setString(1, usernameOrEmail.trim());
                checkStmt.setString(2, usernameOrEmail.trim());
                
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        String dbUsername = rs.getString("username");
                        String dbEmail = rs.getString("email");
                        String dbPassword = rs.getString("password");
                        boolean isActive = rs.getBoolean("is_active");
                        
                        System.out.println("   User found:");
                        System.out.println("   - Username: " + dbUsername);
                        System.out.println("   - Email: " + dbEmail);
                        System.out.println("   - Active: " + isActive);
                        System.out.println("   - DB Password: " + dbPassword);
                        System.out.println("   - Our Password: " + hashedPassword);
                        System.out.println("   - Password match: " + dbPassword.equals(hashedPassword));
                        
                        if (!isActive) {
                            System.out.println("   Issue: User account is not active");
                        } else if (!dbPassword.equals(hashedPassword)) {
                            System.out.println("   Issue: Password doesn't match");
                        }
                    } else {
                        System.out.println("   User '" + usernameOrEmail + "' not found in database");
                        
                        // Show available users for debugging
                        System.out.println("   Available users:");
                        String allUsersSql = "SELECT username, email FROM users WHERE is_active = true LIMIT 5";
                        try (PreparedStatement allStmt = conn.prepareStatement(allUsersSql);
                             ResultSet allRs = allStmt.executeQuery()) {
                            
                            int count = 0;
                            while (allRs.next()) {
                                count++;
                                System.out.println("     " + count + ". " + allRs.getString("username") + " (" + allRs.getString("email") + ")");
                            }
                            
                            if (count == 0) {
                                System.out.println("     No active users found! Database may be empty.");
                            }
                        }
                    }
                }
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Database error during login: " + e.getMessage());
            e.printStackTrace();
        }
        
        return null;
    }
    
    // Update user login information
    private static void updateLoginInfo(int userId) {
        String sql = "UPDATE users SET last_login = CURRENT_TIMESTAMP, login_count = login_count + 1, status = 'online' WHERE id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            pstmt.executeUpdate();
            
        } catch (SQLException e) {
            System.err.println("Error updating login info: " + e.getMessage());
        }
    }
    
    // Get user by ID
    public static User getUserById(int userId) {
        String sql = "SELECT * FROM users WHERE id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Error getting user by ID: " + e.getMessage());
        }
        
        return null;
    }
    
    // Get user by username
    public static User getUserByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Error getting user by username: " + e.getMessage());
        }
        
        return null;
    }
    
    // Get all online users
    public static List<User> getOnlineUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE status = 'online' AND is_active = true ORDER BY username";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            
            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }
            
        } catch (SQLException e) {
            System.err.println("Error getting online users: " + e.getMessage());
        }
        
        return users;
    }
    
    // Update user status
    public static boolean updateUserStatus(int userId, String status) {
        String sql = "UPDATE users SET status = ?, last_seen = CURRENT_TIMESTAMP WHERE id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, status);
            pstmt.setInt(2, userId);
            
            int rows = pstmt.executeUpdate();
            return rows > 0;
            
        } catch (SQLException e) {
            System.err.println("Error updating user status: " + e.getMessage());
            return false;
        }
    }
    
    // Update user profile
    public static boolean updateUserProfile(int userId, String fullName, String bio, String avatar) {
        String sql = "UPDATE users SET full_name = ?, bio = ?, avatar = ? WHERE id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, fullName);
            pstmt.setString(2, bio);
            pstmt.setString(3, avatar);
            pstmt.setInt(4, userId);
            
            int rows = pstmt.executeUpdate();
            return rows > 0;
            
        } catch (SQLException e) {
            System.err.println("Error updating user profile: " + e.getMessage());
            return false;
        }
    }
    
    // Check if username exists
    public static boolean usernameExists(String username) {
        System.out.println("🔍 Checking if username exists: '" + username + "'");
        String sql = "SELECT 1 FROM users WHERE username = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            if (conn == null) {
                System.out.println("❌ Database connection is null!");
                return true; // Return true to be safe
            }
            
            pstmt.setString(1, username);
            System.out.println("   Executing SQL: " + sql);
            System.out.println("   With parameter: '" + username + "'");
            
            try (ResultSet rs = pstmt.executeQuery()) {
                boolean exists = rs.next();
                System.out.println("   Result: Username '" + username + "' exists = " + exists);
                
                if (exists) {
                    // Debug: Show which user has this username
                    String debugSql = "SELECT id, username, email FROM users WHERE username = ?";
                    try (PreparedStatement debugStmt = conn.prepareStatement(debugSql)) {
                        debugStmt.setString(1, username);
                        try (ResultSet debugRs = debugStmt.executeQuery()) {
                            if (debugRs.next()) {
                                System.out.println("   Found user: ID=" + debugRs.getInt("id") + 
                                                 ", Username='" + debugRs.getString("username") + 
                                                 "', Email='" + debugRs.getString("email") + "'");
                            }
                        }
                    }
                }
                
                return exists;
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error checking username: " + e.getMessage());
            System.err.println("   SQL State: " + e.getSQLState());
            System.err.println("   Error Code: " + e.getErrorCode());
            e.printStackTrace();
            return true; // Return true to be safe
        }
    }
    
    // Check if email exists
    public static boolean emailExists(String email) {
        System.out.println("🔍 Checking if email exists: '" + email + "'");
        String sql = "SELECT 1 FROM users WHERE email = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            if (conn == null) {
                System.out.println("❌ Database connection is null!");
                return true; // Return true to be safe
            }
            
            pstmt.setString(1, email);
            System.out.println("   Executing SQL: " + sql);
            System.out.println("   With parameter: '" + email + "'");
            
            try (ResultSet rs = pstmt.executeQuery()) {
                boolean exists = rs.next();
                System.out.println("   Result: Email '" + email + "' exists = " + exists);
                
                if (exists) {
                    // Debug: Show which user has this email
                    String debugSql = "SELECT id, username, email FROM users WHERE email = ?";
                    try (PreparedStatement debugStmt = conn.prepareStatement(debugSql)) {
                        debugStmt.setString(1, email);
                        try (ResultSet debugRs = debugStmt.executeQuery()) {
                            if (debugRs.next()) {
                                System.out.println("   Found user: ID=" + debugRs.getInt("id") + 
                                                 ", Username='" + debugRs.getString("username") + 
                                                 "', Email='" + debugRs.getString("email") + "'");
                            }
                        }
                    }
                }
                
                return exists;
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error checking email: " + e.getMessage());
            System.err.println("   SQL State: " + e.getSQLState());
            System.err.println("   Error Code: " + e.getErrorCode());
            e.printStackTrace();
            return true; // Return true to be safe
        }
    }
    
    // Helper method to determine if input is email format
    public static boolean isEmailFormat(String input) {
        return input != null && input.contains("@") && input.contains(".");
    }
    
    // Get user by email
    public static User getUserByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, email);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Error getting user by email: " + e.getMessage());
        }
        
        return null;
    }
    
    // Helper method to map ResultSet to User object
    private static User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setFullName(rs.getString("full_name"));
        user.setAvatar(rs.getString("avatar"));
        user.setBio(rs.getString("bio"));
        user.setStatus(rs.getString("status"));
        user.setAdmin(rs.getBoolean("is_admin"));
        user.setActive(rs.getBoolean("is_active"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toLocalDateTime());
        }
        
        Timestamp lastLogin = rs.getTimestamp("last_login");
        if (lastLogin != null) {
            user.setLastLogin(lastLogin.toLocalDateTime());
        }
        
        Timestamp lastSeen = rs.getTimestamp("last_seen");
        if (lastSeen != null) {
            user.setLastSeen(lastSeen.toLocalDateTime());
        }
        
        user.setLoginCount(rs.getInt("login_count"));
        
        return user;
    }
}