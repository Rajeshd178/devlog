package com.devlog.phase3.model;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Phase 3 — SessionManager.java
 *
 * Implements CLO3 Requirements:
 * 1. "Storing and managing submitted data (in-memory or simple structure)"
 *    - In-memory data store using ConcurrentHashMap and CopyOnWriteArrayList
 *    - Fast lookup by userId, topic tag, or date
 * 2. "Managing user interaction flow using sessions (basic usage)"
 *    - Simulates and monitors HTTP Session lifecycle: creation, attribute storage,
 *      invalidation, and access tracking.
 */
public class SessionManager implements Serializable {
    private static final long serialVersionUID = 1L;

    // Singleton instance
    private static final SessionManager INSTANCE = new SessionManager();

    // In-memory data structures for submitted data (CLO3 Topic 1)
    // Key: userId -> List of PracticeSession beans
    private final Map<Integer, List<PracticeSession>> inMemoryStore = new ConcurrentHashMap<>();

    // Active user session attributes map (CLO3 Topic 3)
    // Key: sessionId (token) -> Map of session attributes
    private final Map<String, UserSessionState> activeSessions = new ConcurrentHashMap<>();

    private SessionManager() {
        // Seed default in-memory data for demo user (id: 1)
        initDefaultData();
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    private void initDefaultData() {
        List<PracticeSession> defaultList = new CopyOnWriteArrayList<>();
        java.sql.Date today = new java.sql.Date(System.currentTimeMillis());
        java.sql.Date yesterday = new java.sql.Date(System.currentTimeMillis() - 86400000L);
        java.sql.Date twoDaysAgo = new java.sql.Date(System.currentTimeMillis() - 172800000L);

        defaultList.add(new PracticeSession(101, 1, "alex@devlog.app", "leetcode", "dynamic-programming, memoization",
                today, 45, 2, 0, 2, 0, "Solved Coin Change & Climbing Stairs"));
        defaultList.add(new PracticeSession(102, 1, "alex@devlog.app", "leetcode", "graphs, bfs-dfs",
                yesterday, 60, 3, 1, 2, 0, "Number of Islands & Course Schedule"));
        defaultList.add(new PracticeSession(103, 1, "alex@devlog.app", "hackerrank", "arrays-and-hashing",
                twoDaysAgo, 30, 2, 2, 0, 0, "Warmup problems and array rotation"));

        inMemoryStore.put(1, defaultList);

        // Seed default active session
        createSession("sess_demo_default", 1, "alex@devlog.app", "Alex Chen", "STUDENT");
    }

    // ============================================================
    // 1. IN-MEMORY DATA STORAGE & MANAGEMENT (CLO3 Topic 1)
    // ============================================================

    public void storeSession(int userId, PracticeSession session) {
        inMemoryStore.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(0, session);
    }

    public List<PracticeSession> getSessions(int userId) {
        return inMemoryStore.getOrDefault(userId, Collections.emptyList());
    }

    public int getTotalMinutes(int userId) {
        return getSessions(userId).stream().mapToInt(PracticeSession::getMinutesSpent).sum();
    }

    public int getTotalProblems(int userId) {
        return getSessions(userId).stream().mapToInt(PracticeSession::getProblemsSolved).sum();
    }

    // ============================================================
    // 2. SESSION LIFECYCLE MANAGEMENT (CLO3 Topic 3)
    // ============================================================

    public static class UserSessionState {
        public String sessionId;
        public int userId;
        public String email;
        public String displayName;
        public String role;
        public long creationTime;
        public long lastAccessedTime;
        public int maxInactiveIntervalSeconds = 1800; // 30 minutes
        public boolean isValid = true;
        public Map<String, Object> attributes = new ConcurrentHashMap<>();

        public UserSessionState(String sessionId, int userId, String email, String displayName, String role) {
            this.sessionId = sessionId;
            this.userId = userId;
            this.email = email;
            this.displayName = displayName;
            this.role = role;
            this.creationTime = System.currentTimeMillis();
            this.lastAccessedTime = creationTime;
            this.attributes.put("userId", userId);
            this.attributes.put("displayName", displayName);
            this.attributes.put("email", email);
            this.attributes.put("role", role);
        }

        public boolean isExpired() {
            if (!isValid) return true;
            long elapsed = (System.currentTimeMillis() - lastAccessedTime) / 1000;
            return elapsed > maxInactiveIntervalSeconds;
        }

        public void touch() {
            this.lastAccessedTime = System.currentTimeMillis();
        }

        public void invalidate() {
            this.isValid = false;
            this.attributes.clear();
        }
    }

    public UserSessionState createSession(String sessionId, int userId, String email, String displayName, String role) {
        UserSessionState state = new UserSessionState(sessionId, userId, email, displayName, role);
        activeSessions.put(sessionId, state);
        return state;
    }

    public UserSessionState getSession(String sessionId) {
        if (sessionId == null) return null;
        UserSessionState session = activeSessions.get(sessionId);
        if (session != null) {
            if (session.isExpired()) {
                activeSessions.remove(sessionId);
                return null;
            }
            session.touch();
        }
        return session;
    }

    public void invalidateSession(String sessionId) {
        if (sessionId != null) {
            UserSessionState session = activeSessions.remove(sessionId);
            if (session != null) {
                session.invalidate();
            }
        }
    }

    public Collection<UserSessionState> getAllActiveSessions() {
        // Clean up expired ones first
        activeSessions.entrySet().removeIf(e -> e.getValue().isExpired());
        return activeSessions.values();
    }
}
