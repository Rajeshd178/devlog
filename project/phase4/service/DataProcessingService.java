package com.devlog.phase4.service;

import com.devlog.phase2.dao.SessionDAO;
import com.devlog.phase4.model.AggregatedStats;

import java.sql.Date;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Phase 4 — DataProcessingService.java
 *
 * Implements CLO3 Data Processing logic:
 *   1. Simple data operations (filtering, counting, basic summaries)
 *   2. Aggregated results (totals, averages, consecutive streak)
 *   3. Safe edge-case handling (zero sessions, empty filter results, boundary dates)
 */
public class DataProcessingService {

    // ============================================================
    // 1. FILTERING & COUNTING (CLO3 Topic 1)
    // ============================================================
    public List<SessionDAO.SessionRow> filter(List<SessionDAO.SessionRow> list,
                                             String source, String topic, String difficulty,
                                             Date fromDate, Date toDate) {
        if (list == null) return Collections.emptyList();

        return list.stream().filter(s -> {
            if (source != null && !source.trim().isEmpty() && !source.equalsIgnoreCase(s.source)) {
                return false;
            }
            if (topic != null && !topic.trim().isEmpty()) {
                if (s.topicTags == null || !s.topicTags.toLowerCase().contains(topic.toLowerCase())) {
                    return false;
                }
            }
            if (difficulty != null && !difficulty.trim().isEmpty()) {
                switch (difficulty.toLowerCase()) {
                    case "easy":   if (s.easy <= 0) return false; break;
                    case "medium": if (s.medium <= 0) return false; break;
                    case "hard":   if (s.hard <= 0) return false; break;
                }
            }
            if (fromDate != null && s.sessionDate != null && s.sessionDate.before(fromDate)) {
                return false;
            }
            if (toDate != null && s.sessionDate != null && s.sessionDate.after(toDate)) {
                return false;
            }
            return true;
        }).collect(Collectors.toList());
    }

    // ============================================================
    // 2. TOTALS & BASIC SUMMARIES (CLO3 Topic 2)
    // ============================================================
    public AggregatedStats processAggregates(List<SessionDAO.SessionRow> sessions) {
        if (sessions == null || sessions.isEmpty()) {
            return new AggregatedStats(0, 0, 0, 0, Collections.emptyList(),
                    new AggregatedStats.DifficultyBreakdown(0, 0, 0));
        }

        int totalMins = 0;
        int totalProbs = 0;
        int easySum = 0;
        int medSum = 0;
        int hardSum = 0;

        Map<String, int[]> topicMap = new HashMap<>(); // topic -> [totalMins, totalProbs, count]

        for (SessionDAO.SessionRow s : sessions) {
            totalMins += s.minutes;
            totalProbs += s.problems;
            easySum += s.easy;
            medSum += s.medium;
            hardSum += s.hard;

            if (s.topicTags != null && !s.topicTags.trim().isEmpty()) {
                String[] tags = s.topicTags.split(",");
                for (String rawTag : tags) {
                    String tag = rawTag.trim();
                    if (!tag.isEmpty()) {
                        int[] agg = topicMap.computeIfAbsent(tag, k -> new int[3]);
                        agg[0] += s.minutes;
                        agg[1] += s.problems;
                        agg[2] += 1;
                    }
                }
            }
        }

        // Compute Topic Averages ranked descending by average minutes
        List<AggregatedStats.TopicAverage> topicAverages = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : topicMap.entrySet()) {
            int count = entry.getValue()[2];
            double avgMin = Math.round((entry.getValue()[0] / (double) count) * 10.0) / 10.0;
            double avgProb = Math.round((entry.getValue()[1] / (double) count) * 10.0) / 10.0;
            topicAverages.add(new AggregatedStats.TopicAverage(entry.getKey(), avgMin, avgProb, count));
        }
        topicAverages.sort((a, b) -> Double.compare(b.getAvgMinutes(), a.getAvgMinutes()));

        // Consecutive Day Streak
        int streak = computeStreak(sessions);

        // Difficulty Breakdown
        AggregatedStats.DifficultyBreakdown diff = new AggregatedStats.DifficultyBreakdown(easySum, medSum, hardSum);

        return new AggregatedStats(totalMins, totalProbs, sessions.size(), streak, topicAverages, diff);
    }

    public int computeStreak(List<SessionDAO.SessionRow> sessions) {
        if (sessions == null || sessions.isEmpty()) return 0;

        Set<LocalDate> activeDates = sessions.stream()
                .filter(s -> s.sessionDate != null)
                .map(s -> s.sessionDate.toLocalDate())
                .collect(Collectors.toSet());

        LocalDate cur = LocalDate.now();
        int streak = 0;

        // Grace check: if today has no session yet, allow yesterday to continue streak
        if (!activeDates.contains(cur)) {
            cur = cur.minusDays(1);
        }

        while (activeDates.contains(cur)) {
            streak++;
            cur = cur.minusDays(1);
        }

        return streak;
    }
}
