package database;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.UUID;

public class SessionDAO {
    
    // Session model class
    public static class Session {
        private int id;
        private int userId;
        private String sessionToken;
        private String ipAddress;
        private String userAgent;
        private LocalDateTime loginTime;
        private LocalDateTime lastActivity;
        private LocalDateTime expiresAt;
        private boolean isActive;
        
        // Constructors
        public Session() {}
        
        public Session(int userId, String ipAddress, String userAgent) {
            this.userId = userId;
            this.ipAddress = ipAddress;
            this.userAgent = userAgent;
            this.sessionToken = generateSessionToken();
            this.isActive = true;
        }
        
        // Getters and setters
        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        
        public int getUserId() { return userId; }
        public void setUserId(int userId) { this.userId = userId; }
        
        public String getSessionToken() { return sessionToken; }
        public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }
        
        public String getIpAddress() { return ipAddress; }
        public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
        
        public String getUserAgent() { return userAgent; }
        public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
        
        public LocalDateTime getLoginTime() { return loginTime; }
        public void setLoginTime(LocalDateTime loginTime) { this.loginTime = loginTime; }
        
        public LocalDateTime getLastActivity() { return lastActivity; }
        public void setLastActivity(LocalDateTime lastActivity) { this.lastActivity = lastActivity; }
        
        public LocalDateTime getExpiresAt() { return expiresAt; }
        public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
        
        public boolean isActive() { return isActive; }
        public void setActive(boolean active) { isActive = active; }
        
        private String generateSessionToken() {
            return UUID.randomUUID().toString().replace("-", "");
        }
    }
    
    // Create a new session
    public static String createSession(int userId, String ipAddress, String userAgent) {
        System.out.println("🔑 Creating session for user ID: " + userId);
        
        try (Connection conn = DBConnection.getConnection()) {
            if (conn == null) {
                System.out.println("❌ Database connection is null!");
                return null;
            }
            
            // First, deactivate any existing sessions for this user
            deactivateUserSessions(userId);
            
            String sessionToken = UUID.randomUUID().toString().replace("-", "");
            System.out.println("   Generated session token: " + sessionToken.substring(0, 8) + "...");
            
            String sql = """
                INSERT INTO sessions (user_id, session_token, ip_address, user_agent, 
                                    login_time, last_activity, expires_at, is_active) 
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 
                       CURRENT_TIMESTAMP + INTERVAL '24 hours', true)
                """;
            
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, userId);
                pstmt.setString(2, sessionToken);
                pstmt.setString(3, ipAddress);
                pstmt.setString(4, userAgent);
                
                int rows = pstmt.executeUpdate();
                if (rows > 0) {
                    System.out.println("✅ Session created successfully");
                    return sessionToken;
                } else {
                    System.out.println("❌ No rows affected when creating session");
                    return null;
                }
                
            } catch (SQLException e) {
                System.err.println("❌ Error inserting session: " + e.getMessage());
                System.err.println("   SQL State: " + e.getSQLState());
                System.err.println("   Error Code: " + e.getErrorCode());
                
                // Check if sessions table exists
                if (e.getMessage().contains("relation \"sessions\" does not exist")) {
                    System.out.println("   Sessions table doesn't exist, creating it...");
                    createSessionsTable(conn);
                    // Try again
                    return createSession(userId, ipAddress, userAgent);
                }
                
                e.printStackTrace();
                return null;
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Connection error: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    // Helper method to create sessions table if it doesn't exist
    private static void createSessionsTable(Connection conn) {
        System.out.println("🛠️ Creating sessions table...");
        try (Statement stmt = conn.createStatement()) {
            String createTableSQL = """
                CREATE TABLE IF NOT EXISTS sessions (
                    id SERIAL PRIMARY KEY,
                    user_id INTEGER NOT NULL,
                    session_token VARCHAR(255) UNIQUE NOT NULL,
                    ip_address VARCHAR(45),
                    user_agent TEXT,
                    login_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    last_activity TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    expires_at TIMESTAMP,
                    is_active BOOLEAN DEFAULT TRUE,
                    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                )
                """;
            stmt.executeUpdate(createTableSQL);
            System.out.println("✅ Sessions table created successfully");
        } catch (SQLException e) {
            System.err.println("❌ Error creating sessions table: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Validate session and get user ID
    public static Integer validateSession(String sessionToken) {
        String sql = """
            SELECT user_id FROM sessions 
            WHERE session_token = ? 
              AND is_active = true 
              AND expires_at > CURRENT_TIMESTAMP
            """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, sessionToken);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    int userId = rs.getInt("user_id");
                    
                    // Update last activity
                    updateLastActivity(sessionToken);
                    
                    return userId;
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Error validating session: " + e.getMessage());
        }
        
        return null;
    }
    
    // Update last activity timestamp
    public static boolean updateLastActivity(String sessionToken) {
        String sql = "UPDATE sessions SET last_activity = CURRENT_TIMESTAMP WHERE session_token = ? AND is_active = true";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, sessionToken);
            
            int rows = pstmt.executeUpdate();
            return rows > 0;
            
        } catch (SQLException e) {
            System.err.println("Error updating last activity: " + e.getMessage());
            return false;
        }
    }
    
    // Deactivate a specific session (logout)
    public static boolean deactivateSession(String sessionToken) {
        String sql = "UPDATE sessions SET is_active = false WHERE session_token = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, sessionToken);
            
            int rows = pstmt.executeUpdate();
            return rows > 0;
            
        } catch (SQLException e) {
            System.err.println("Error deactivating session: " + e.getMessage());
            return false;
        }
    }
    
    // Deactivate all sessions for a user
    public static boolean deactivateUserSessions(int userId) {
        System.out.println("🔄 Deactivating existing sessions for user ID: " + userId);
        String sql = "UPDATE sessions SET is_active = false WHERE user_id = ? AND is_active = true";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            if (conn == null) {
                System.out.println("❌ Database connection is null!");
                return false;
            }
            
            pstmt.setInt(1, userId);
            
            int rows = pstmt.executeUpdate();
            System.out.println("   Deactivated " + rows + " existing sessions");
            return true; // Return true even if no rows affected (no existing sessions)
            
        } catch (SQLException e) {
            // If sessions table doesn't exist, that's okay - we'll create it later
            if (e.getMessage().contains("relation \"sessions\" does not exist")) {
                System.out.println("   Sessions table doesn't exist yet, will be created");
                return true;
            }
            
            System.err.println("❌ Error deactivating user sessions: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    // Get session by token
    public static Session getSession(String sessionToken) {
        String sql = "SELECT * FROM sessions WHERE session_token = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, sessionToken);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToSession(rs);
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Error getting session: " + e.getMessage());
        }
        
        return null;
    }
    
    // Check if user has active session
    public static boolean hasActiveSession(int userId) {
        String sql = """
            SELECT 1 FROM sessions 
            WHERE user_id = ? 
              AND is_active = true 
              AND expires_at > CURRENT_TIMESTAMP
            """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
            
        } catch (SQLException e) {
            System.err.println("Error checking active session: " + e.getMessage());
            return false;
        }
    }
    
    // Clean up expired sessions
    public static int cleanupExpiredSessions() {
        String sql = "UPDATE sessions SET is_active = false WHERE expires_at < CURRENT_TIMESTAMP AND is_active = true";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                System.out.println("Cleaned up " + rows + " expired sessions");
            }
            return rows;
            
        } catch (SQLException e) {
            System.err.println("Error cleaning up expired sessions: " + e.getMessage());
            return 0;
        }
    }
    
    // Get active session count for user
    public static int getActiveSessionCount(int userId) {
        String sql = """
            SELECT COUNT(*) FROM sessions 
            WHERE user_id = ? 
              AND is_active = true 
              AND expires_at > CURRENT_TIMESTAMP
            """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, userId);
            
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            
        } catch (SQLException e) {
            System.err.println("Error getting active session count: " + e.getMessage());
        }
        
        return 0;
    }
    
    // Helper method to map ResultSet to Session object
    private static Session mapResultSetToSession(ResultSet rs) throws SQLException {
        Session session = new Session();
        session.setId(rs.getInt("id"));
        session.setUserId(rs.getInt("user_id"));
        session.setSessionToken(rs.getString("session_token"));
        session.setIpAddress(rs.getString("ip_address"));
        session.setUserAgent(rs.getString("user_agent"));
        session.setActive(rs.getBoolean("is_active"));
        
        Timestamp loginTime = rs.getTimestamp("login_time");
        if (loginTime != null) {
            session.setLoginTime(loginTime.toLocalDateTime());
        }
        
        Timestamp lastActivity = rs.getTimestamp("last_activity");
        if (lastActivity != null) {
            session.setLastActivity(lastActivity.toLocalDateTime());
        }
        
        Timestamp expiresAt = rs.getTimestamp("expires_at");
        if (expiresAt != null) {
            session.setExpiresAt(expiresAt.toLocalDateTime());
        }
        
        return session;
    }
}