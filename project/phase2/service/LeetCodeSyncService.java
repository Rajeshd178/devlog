package com.devlog.phase2.service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Phase 2 — LeetCodeSyncService.java
 *
 * Calls LeetCode's community GraphQL endpoint via HttpURLConnection
 * to retrieve publicly-visible profile stats for a given username.
 *
 * SCOPE DECISION — DOCUMENTED HONESTLY:
 *   LeetCode does not offer an official public API for profile stats.
 *   The https://leetcode.com/graphql endpoint is a community-known,
 *   reverse-engineered endpoint used by countless open-source tools.
 *   It may change shape or rate-limit without notice.
 *
 *   This class implements defensive handling:
 *     - Connection and read timeouts (a few seconds)
 *     - Catches malformed/changed response shapes gracefully
 *     - Returns a clear "sync unavailable" status on any failure
 *     - Never throws — the caller always gets a result object
 *
 *   JSON parsing is done manually (no JSON library) by simple
 *   string extraction for the known response shape. This is a
 *   deliberate scope decision — we extract only the fields we
 *   need (totalSolved, easy/medium/hard counts) by looking for
 *   known key names in the raw JSON string.
 *
 *   In a production app you would use a JSON library (Jackson/Gson)
 *   and a proper API contract. For the course project, this
 *   demonstrates HttpURLConnection + manual parsing as required
 *   by CLO3.
 */
public class LeetCodeSyncService {

    private static final String GRAPHQL_URL = "https://leetcode.com/graphql";
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 8000;

    /**
     * Result object — always returned, never null.
     */
    public static class SyncResult {
        public final boolean success;
        public final String status;   // "connected" | "partial" | "failed"
        public final String message;
        public final int totalSolved;
        public final int easySolved;
        public final int mediumSolved;
        public final int hardSolved;

        public SyncResult(boolean success, String status, String message,
                          int totalSolved, int easySolved, int mediumSolved, int hardSolved) {
            this.success = success;
            this.status = status;
            this.message = message;
            this.totalSolved = totalSolved;
            this.easySolved = easySolved;
            this.mediumSolved = mediumSolved;
            this.hardSolved = hardSolved;
        }

        public static SyncResult failed(String message) {
            return new SyncResult(false, "failed", message, 0, 0, 0, 0);
        }

        public static SyncResult connected(int total, int easy, int medium, int hard) {
            return new SyncResult(true, "connected", "Synced successfully",
                total, easy, medium, hard);
        }
    }

    /**
     * Fetch public LeetCode stats for a username.
     * @param username the LeetCode handle (e.g. "neetcode")
     * @return SyncResult — never null, never throws.
     */
    public SyncResult fetchStats(String username) {
        if (username == null || username.trim().isEmpty()) {
            return SyncResult.failed("Username is required.");
        }

        // GraphQL query body — requests the public profile stats.
        // This query shape is based on the community-known endpoint.
        String query = "{\"query\": \"" +
            "query userSessionProgress($userSlug: String!) {" +
            "  allQuestionsCount { difficulty count }" +
            "  matchedUser(username: $userSlug) {" +
            "    submitStats {" +
            "      acSubmissionNum { difficulty count }" +
            "    }" +
            "  }" +
            "}\", " +
            "\"variables\": {\"userSlug\": \"" + escapeJson(username.trim()) + "\"}}";

        HttpURLConnection conn = null;
        try {
            URL url = new URL(GRAPHQL_URL);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("User-Agent", "DevLog/1.0");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(query.getBytes(StandardCharsets.UTF_8));
            }

            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                return SyncResult.failed(
                    "LeetCode returned HTTP " + responseCode + " — try again or log manually.");
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }
            }

            return parseResponse(response.toString());

        } catch (java.net.SocketTimeoutException e) {
            return SyncResult.failed(
                "Timed out reaching LeetCode — try again or log sessions manually.");
        } catch (Exception e) {
            return SyncResult.failed(
                "Couldn't reach LeetCode right now — try again or log manually.");
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Manual JSON extraction — no JSON library.
     * Looks for known field names in the raw JSON string.
     * This is deliberately simple: we find "difficulty":"EASY" and
     * extract the adjacent "count" value.
     *
     * If the response shape changes, this returns a failed result
     * rather than crashing.
     */
    private SyncResult parseResponse(String json) {
        if (json == null || json.isEmpty()) {
            return SyncResult.failed("Empty response from LeetCode.");
        }

        // Check if user was found
        if (json.contains("\"matchedUser\":null") || json.contains("\"matchedUser\": null")) {
            return SyncResult.failed("LeetCode user not found — check the username.");
        }

        try {
            int easy = extractCountByDifficulty(json, "EASY");
            int medium = extractCountByDifficulty(json, "MEDIUM");
            int hard = extractCountByDifficulty(json, "HARD");
            int total = easy + medium + hard;

            if (total == 0 && easy == 0 && medium == 0 && hard == 0) {
                return SyncResult.failed(
                    "No solved problems found — the user may be private.");
            }

            return SyncResult.connected(total, easy, medium, hard);
        } catch (Exception e) {
            return SyncResult.failed(
                "LeetCode response format changed — couldn't parse stats.");
        }
    }

    /**
     * Extract the count for a given difficulty from the JSON string.
     * Looks for pattern: "difficulty":"EASY","count":42
     * This is a best-effort manual parser.
     */
    private int extractCountByDifficulty(String json, String difficulty) {
        // Find the difficulty key, then look for the nearest "count" after it.
        String key = "\"difficulty\":\"" + difficulty + "\"";
        int idx = json.indexOf(key);
        if (idx == -1) {
            // Try with a space (some formatters add one)
            key = "\"difficulty\": \"" + difficulty + "\"";
            idx = json.indexOf(key);
        }
        if (idx == -1) return 0;

        // Search for "count": after this position
        String countKey = "\"count\":";
        int countIdx = json.indexOf(countKey, idx);
        if (countIdx == -1) {
            countKey = "\"count\": ";
            countIdx = json.indexOf(countKey, idx);
        }
        if (countIdx == -1) return 0;

        // Extract the number after "count":
        int start = countIdx + countKey.length();
        int end = start;
        while (end < json.length() &&
               (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        if (start == end) return 0;
        return Integer.parseInt(json.substring(start, end).trim());
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
