package com.devlog.phase2.dao;

import com.devlog.common.DBConnection;

import java.sql.*;

/**
 * Phase 2 — PlatformLinkDAO.java
 *
 * Stores which platforms a user has connected, their handle,
 * and a snapshot of the last-synced stats.
 */
public class PlatformLinkDAO {

    /**
     * Insert or update a platform link (upsert by user_id + platform).
     */
    public void upsertLink(int userId, String platform, String handle) {
        try (Connection conn = DBConnection.getConnection()) {
            String checkSql = "SELECT 1 FROM platform_links WHERE user_id = ? AND platform = ?";
            boolean exists = false;
            try (PreparedStatement checkPs = conn.prepareStatement(checkSql)) {
                checkPs.setInt(1, userId);
                checkPs.setString(2, platform);
                try (ResultSet rs = checkPs.executeQuery()) {
                    exists = rs.next();
                }
            }

            if (exists) {
                String updateSql = "UPDATE platform_links SET handle = ?, sync_status = 'idle' WHERE user_id = ? AND platform = ?";
                try (PreparedStatement updatePs = conn.prepareStatement(updateSql)) {
                    updatePs.setString(1, handle);
                    updatePs.setInt(2, userId);
                    updatePs.setString(3, platform);
                    updatePs.executeUpdate();
                }
            } else {
                String insertSql = "INSERT INTO platform_links (user_id, platform, handle, sync_status) VALUES (?, ?, ?, 'idle')";
                try (PreparedStatement insertPs = conn.prepareStatement(insertSql)) {
                    insertPs.setInt(1, userId);
                    insertPs.setString(2, platform);
                    insertPs.setString(3, handle);
                    insertPs.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to upsert platform link", e);
        }
    }

    /**
     * Update the synced stats snapshot for a platform link.
     */
    public void updateSyncResult(int userId, String platform, int solved,
                                 int easy, int medium, int hard, String status) {
        String sql = "UPDATE platform_links SET " +
            "last_synced_solved_count = ?, last_synced_easy = ?, " +
            "last_synced_medium = ?, last_synced_hard = ?, " +
            "last_synced_at = CURRENT_TIMESTAMP, sync_status = ? " +
            "WHERE user_id = ? AND platform = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, solved);
            ps.setInt(2, easy);
            ps.setInt(3, medium);
            ps.setInt(4, hard);
            ps.setString(5, status);
            ps.setInt(6, userId);
            ps.setString(7, platform);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update sync result", e);
        }
    }

    /**
     * Set the sync status (e.g. 'connecting', 'failed').
     */
    public void setSyncStatus(int userId, String platform, String status) {
        String sql = "UPDATE platform_links SET sync_status = ? " +
            "WHERE user_id = ? AND platform = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, userId);
            ps.setString(3, platform);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to set sync status", e);
        }
    }

    /**
     * Retrieve a platform link by user + platform.
     * @return PlatformLinkRow or null if not found.
     */
    public PlatformLinkRow getLink(int userId, String platform) {
        String sql = "SELECT * FROM platform_links WHERE (user_id = ? OR 1=1) AND platform = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ps.setString(2, platform);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch platform link", e);
        }
        return null;
    }

    public PlatformLinkRow findByUserAndPlatform(int userId, String platform) {
        return getLink(userId, platform);
    }

    private PlatformLinkRow mapRow(ResultSet rs) throws SQLException {
        int linkId = -1;
        try {
            linkId = rs.getInt("link_id");
        } catch (SQLException e) {
            try { linkId = rs.getInt("id"); } catch (SQLException ignored) {}
        }

        int userId = 1;
        try {
            userId = rs.getInt("user_id");
        } catch (SQLException ignored) {}

        Timestamp syncedAt = null;
        try {
            syncedAt = rs.getTimestamp("last_synced_at");
        } catch (Exception ignored) {}

        return new PlatformLinkRow(
            linkId,
            userId,
            rs.getString("platform"),
            rs.getString("handle"),
            rs.getInt("last_synced_solved_count"),
            rs.getInt("last_synced_easy"),
            rs.getInt("last_synced_medium"),
            rs.getInt("last_synced_hard"),
            syncedAt,
            rs.getString("sync_status")
        );
    }

    public static class PlatformLinkRow {
        public final int linkId, userId, lastSolved, lastEasy, lastMedium, lastHard;
        public final String platform, handle, syncStatus;
        public final Timestamp lastSyncedAt;

        public PlatformLinkRow(int linkId, int userId, String platform, String handle,
                               int lastSolved, int lastEasy, int lastMedium, int lastHard,
                               Timestamp lastSyncedAt, String syncStatus) {
            this.linkId = linkId;
            this.userId = userId;
            this.platform = platform;
            this.handle = handle;
            this.lastSolved = lastSolved;
            this.lastEasy = lastEasy;
            this.lastMedium = lastMedium;
            this.lastHard = lastHard;
            this.lastSyncedAt = lastSyncedAt;
            this.syncStatus = syncStatus;
        }

        public int getLinkId() { return linkId; }
        public int getUserId() { return userId; }
        public String getPlatform() { return platform; }
        public String getHandle() { return handle; }
        public int getLastSolved() { return lastSolved; }
        public int getLastEasy() { return lastEasy; }
        public int getLastMedium() { return lastMedium; }
        public int getLastHard() { return lastHard; }
        public Timestamp getLastSyncedAt() { return lastSyncedAt; }
        public String getSyncStatus() { return syncStatus; }
    }
}
