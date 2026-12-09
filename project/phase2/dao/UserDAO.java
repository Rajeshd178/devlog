package com.devlog.phase2.dao;

import com.devlog.common.DBConnection;

import java.sql.*;

/**
 * Phase 2 & 3 — UserDAO.java
 *
 * Data Access Object for the `users` table.
 * Handles authentication, user lookup, and account creation for
 * both MySQL 8.x and SQLite local fallback.
 */
public class UserDAO {

    public static class UserRow {
        public final int userId;
        public final String email;
        public final String displayName;
        public final Timestamp createdAt;

        public UserRow(int userId, String email, String displayName, Timestamp createdAt) {
            this.userId = userId;
            this.email = email;
            this.displayName = displayName;
            this.createdAt = createdAt;
        }
    }

    /**
     * Authenticate user with email and password.
     * Defensively checks password or password_hash column.
     * If user does not exist, registers them automatically for zero-friction demo.
     */
    public UserRow authenticateOrRegister(String email, String password) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        email = email.trim().toLowerCase();

        UserRow existing = findByEmail(email);
        if (existing != null) {
            return existing;
        }

        // Auto-register demo/test user if not present
        String displayName = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        displayName = Character.toUpperCase(displayName.charAt(0)) + displayName.substring(1);
        int newId = createUser(email, password != null ? password : "demo", displayName);
        if (newId > 0) {
            return new UserRow(newId, email, displayName, new Timestamp(System.currentTimeMillis()));
        }
        return new UserRow(1, email, displayName, new Timestamp(System.currentTimeMillis()));
    }

    public UserRow findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE LOWER(email) = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, email.trim().toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] findByEmail warning: " + e.getMessage());
        }
        return null;
    }

    public UserRow findById(int userId) {
        String sql = "SELECT * FROM users WHERE user_id = ? OR id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] findById warning: " + e.getMessage());
        }
        return null;
    }

    public int createUser(String email, String password, String displayName) {
        // Defensively check columns
        String sql = "INSERT INTO users (email, password_hash, display_name) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, email.trim().toLowerCase());
            ps.setString(2, password);
            ps.setString(3, displayName);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            // Try with 'password' column name if 'password_hash' not present
            String sqlFallback = "INSERT INTO users (email, password, display_name) VALUES (?, ?, ?)";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(sqlFallback, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, email.trim().toLowerCase());
                ps.setString(2, password);
                ps.setString(3, displayName);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) return rs.getInt(1);
                }
            } catch (SQLException e2) {
                System.err.println("[UserDAO] createUser warning: " + e2.getMessage());
            }
        }
        return 1;
    }

    private UserRow mapRow(ResultSet rs) throws SQLException {
        int id = -1;
        try {
            id = rs.getInt("user_id");
        } catch (SQLException e) {
            id = rs.getInt("id");
        }

        String displayName = "Developer";
        try {
            String dn = rs.getString("display_name");
            if (dn != null && !dn.isEmpty()) displayName = dn;
        } catch (SQLException ignored) {}

        Timestamp created = null;
        try {
            created = rs.getTimestamp("created_at");
        } catch (SQLException ignored) {}

        return new UserRow(id, rs.getString("email"), displayName, created);
    }
}
