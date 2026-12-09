package com.devlog.phase3.model;

import java.io.Serializable;
import java.sql.Date;
import java.sql.Timestamp;

/**
 * Phase 3 — PracticeSession.java
 *
 * Data Transfer Object (DTO) / Bean representing a submitted coding practice session.
 * Used for storing and managing submitted data in simple in-memory structures
 * (ArrayList, ConcurrentHashMap) as well as database result mapping.
 */
public class PracticeSession implements Serializable {
    private static final long serialVersionUID = 1L;

    private int id;
    private int userId;
    private String userEmail;
    private String source;          // leetcode, hackerrank, github, codeforces, personal
    private String topicTags;       // e.g. "dynamic-programming, memoization"
    private Date sessionDate;
    private int minutesSpent;
    private int problemsSolved;
    private int easyCount;
    private int mediumCount;
    private int hardCount;
    private String notes;
    private Timestamp createdAt;

    public PracticeSession() {}

    public PracticeSession(int id, int userId, String userEmail, String source, String topicTags,
                           Date sessionDate, int minutesSpent, int problemsSolved,
                           int easyCount, int mediumCount, int hardCount, String notes) {
        this.id = id;
        this.userId = userId;
        this.userEmail = userEmail;
        this.source = source;
        this.topicTags = topicTags;
        this.sessionDate = sessionDate;
        this.minutesSpent = minutesSpent;
        this.problemsSolved = problemsSolved;
        this.easyCount = easyCount;
        this.mediumCount = mediumCount;
        this.hardCount = hardCount;
        this.notes = notes;
        this.createdAt = new Timestamp(System.currentTimeMillis());
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getTopicTags() { return topicTags; }
    public void setTopicTags(String topicTags) { this.topicTags = topicTags; }

    public Date getSessionDate() { return sessionDate; }
    public void setSessionDate(Date sessionDate) { this.sessionDate = sessionDate; }

    public int getMinutesSpent() { return minutesSpent; }
    public void setMinutesSpent(int minutesSpent) { this.minutesSpent = minutesSpent; }

    public int getProblemsSolved() { return problemsSolved; }
    public void setProblemsSolved(int problemsSolved) { this.problemsSolved = problemsSolved; }

    public int getEasyCount() { return easyCount; }
    public void setEasyCount(int easyCount) { this.easyCount = easyCount; }

    public int getMediumCount() { return mediumCount; }
    public void setMediumCount(int mediumCount) { this.mediumCount = mediumCount; }

    public int getHardCount() { return hardCount; }
    public void setHardCount(int hardCount) { this.hardCount = hardCount; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public double getHours() {
        return Math.round((minutesSpent / 60.0) * 10.0) / 10.0;
    }
}
