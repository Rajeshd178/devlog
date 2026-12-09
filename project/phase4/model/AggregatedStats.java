package com.devlog.phase4.model;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Phase 4 — AggregatedStats.java
 *
 * Encapsulates the processed and aggregated results calculated by StatsServlet:
 *   - computeTotals: totalMinutes, totalHours, totalProblems, totalSessions
 *   - computeAveragesByTopic: ranked topic metrics (avgMinutes, avgProblems, count)
 *   - computeStreak: consecutive practice days
 *   - computeDifficultyBreakdown: easy/medium/hard counts and percentages
 */
public class AggregatedStats implements Serializable {
    private static final long serialVersionUID = 1L;

    private int totalMinutes;
    private double totalHours;
    private int totalProblems;
    private int totalSessions;
    private int streak;
    private List<TopicAverage> topicAverages;
    private DifficultyBreakdown difficulty;

    public AggregatedStats() {}

    public AggregatedStats(int totalMinutes, int totalProblems, int totalSessions, int streak,
                           List<TopicAverage> topicAverages, DifficultyBreakdown difficulty) {
        this.totalMinutes = totalMinutes;
        this.totalHours = Math.round((totalMinutes / 60.0) * 10.0) / 10.0;
        this.totalProblems = totalProblems;
        this.totalSessions = totalSessions;
        this.streak = streak;
        this.topicAverages = topicAverages;
        this.difficulty = difficulty;
    }

    public static class TopicAverage implements Serializable {
        private String topic;
        private double avgMinutes;
        private double avgProblems;
        private int sessionCount;

        public TopicAverage(String topic, double avgMinutes, double avgProblems, int sessionCount) {
            this.topic = topic;
            this.avgMinutes = avgMinutes;
            this.avgProblems = avgProblems;
            this.sessionCount = sessionCount;
        }

        public String getTopic() { return topic; }
        public double getAvgMinutes() { return avgMinutes; }
        public double getAvgProblems() { return avgProblems; }
        public int getSessionCount() { return sessionCount; }
    }

    public static class DifficultyBreakdown implements Serializable {
        private int easy;
        private int medium;
        private int hard;
        private double easyPct;
        private double mediumPct;
        private double hardPct;

        public DifficultyBreakdown(int easy, int medium, int hard) {
            this.easy = easy;
            this.medium = medium;
            this.hard = hard;
            int total = easy + medium + hard;
            if (total > 0) {
                this.easyPct = Math.round((easy * 100.0 / total) * 10.0) / 10.0;
                this.mediumPct = Math.round((medium * 100.0 / total) * 10.0) / 10.0;
                this.hardPct = Math.round((hard * 100.0 / total) * 10.0) / 10.0;
            } else {
                this.easyPct = 0;
                this.mediumPct = 0;
                this.hardPct = 0;
            }
        }

        public int getEasy() { return easy; }
        public int getMedium() { return medium; }
        public int getHard() { return hard; }
        public double getEasyPct() { return easyPct; }
        public double getMediumPct() { return mediumPct; }
        public double getHardPct() { return hardPct; }
    }

    // Getters
    public int getTotalMinutes() { return totalMinutes; }
    public double getTotalHours() { return totalHours; }
    public int getTotalProblems() { return totalProblems; }
    public int getTotalSessions() { return totalSessions; }
    public int getStreak() { return streak; }
    public List<TopicAverage> getTopicAverages() { return topicAverages; }
    public DifficultyBreakdown getDifficulty() { return difficulty; }
}
