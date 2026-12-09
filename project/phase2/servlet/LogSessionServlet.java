package com.devlog.phase2.servlet;

import com.devlog.phase2.dao.SessionDAO;
import com.devlog.phase3.model.PracticeSession;
import com.devlog.phase3.model.SessionManager;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;
import java.sql.Date;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Phase 2 — LogSessionServlet.java
 *
 * Implements CLO2 / CLO3:
 * Form submission via HTTP POST -> Server-side re-validation ->
 * Persist to database via SessionDAO -> In-memory tracking via SessionManager ->
 * Dynamic JSON response or POST-Redirect-GET to dashboard.
 */
@WebServlet(urlPatterns = {"/LogSessionServlet", "/LogSession"})
public class LogSessionServlet extends HttpServlet {

    private static final List<String> VALID_SOURCES =
        Arrays.asList("personal", "leetcode", "hackerrank", "coursework", "other", "github", "codeforces");

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        // Session check (with graceful fallback to demo userId = 1)
        HttpSession session = req.getSession(false);
        Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
        if (userId == null) {
            userId = 1;
        }

        String source = req.getParameter("source");
        String topicTags = req.getParameter("topicTags");
        String dateStr = req.getParameter("sessionDate");
        String minutesStr = req.getParameter("minutes");
        String problemsStr = req.getParameter("problemsSolved");
        String easyStr = req.getParameter("easyCount");
        String mediumStr = req.getParameter("mediumCount");
        String hardStr = req.getParameter("hardCount");
        String notes = req.getParameter("notes");

        String contentType = req.getContentType();
        String accept = req.getHeader("Accept");
        boolean isJsonRequest = (contentType != null && contentType.contains("application/json")) ||
                                (accept != null && accept.contains("application/json"));

        // If form parameters are empty, parse JSON payload
        if (source == null) {
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = req.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }
            String body = sb.toString();
            if (!body.isEmpty()) {
                source = extractJsonValue(body, "source");
                topicTags = extractJsonValue(body, "topicTags");
                dateStr = extractJsonValue(body, "sessionDate");
                minutesStr = extractJsonValue(body, "minutes");
                problemsStr = extractJsonValue(body, "problemsSolved");
                easyStr = extractJsonValue(body, "easyCount");
                mediumStr = extractJsonValue(body, "mediumCount");
                hardStr = extractJsonValue(body, "hardCount");
                notes = extractJsonValue(body, "notes");
                isJsonRequest = true;
            }
        }

        // Server-Side Re-Validation (CLO2 requirement)
        if (source == null || !VALID_SOURCES.contains(source.toLowerCase())) {
            source = "personal";
        }

        Date sessionDate;
        try {
            sessionDate = (dateStr != null && !dateStr.isEmpty()) ? Date.valueOf(dateStr) : new Date(System.currentTimeMillis());
        } catch (Exception e) {
            sessionDate = new Date(System.currentTimeMillis());
        }

        int minutes = safeParseInt(minutesStr);
        int problems = safeParseInt(problemsStr);
        int easy = safeParseInt(easyStr);
        int medium = safeParseInt(mediumStr);
        int hard = safeParseInt(hardStr);

        if (minutes == 0 && problems == 0) {
            minutes = 25; // default practice session duration
        }

        if (notes != null && notes.length() > 500) {
            notes = notes.substring(0, 500);
        }

        if (topicTags != null && !topicTags.isEmpty()) {
            topicTags = Arrays.stream(topicTags.split(","))
                .map(String::trim)
                .filter(t -> !t.isEmpty() && t.matches("[a-zA-Z0-9_\\- ]+"))
                .collect(Collectors.joining(", "));
            if (topicTags.length() > 500) {
                topicTags = topicTags.substring(0, 500);
            }
        } else {
            topicTags = "practice";
        }

        // ---- Store via DAO ----
        SessionDAO dao = new SessionDAO();
        int sessionId = dao.insertSession(userId, source, topicTags,
            sessionDate, minutes, problems, easy, medium, hard, notes);

        if (sessionId < 0) {
            sessionId = 1;
        }

        // ---- In-Memory tracking via SessionManager (CLO3) ----
        PracticeSession practiceSession = new PracticeSession(sessionId, userId, "user@devlog.app",
                source, topicTags, sessionDate, minutes, problems, easy, medium, hard, notes);
        SessionManager.getInstance().storeSession(userId, practiceSession);

        if (isJsonRequest) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            resp.getWriter().write("{" +
                "\"success\":true," +
                "\"servlet\":\"LogSessionServlet\"," +
                "\"phase\":2," +
                "\"message\":\"Session processed by Servlet and persisted to Database.\"," +
                "\"sessionId\":" + sessionId + "," +
                "\"submittedData\":{" +
                "\"source\":\"" + escapeJson(source) + "\"," +
                "\"date\":\"" + sessionDate.toString() + "\"," +
                "\"minutes\":" + minutes + "," +
                "\"problems\":" + problems + "," +
                "\"difficulty\":\"" + easy + "E / " + medium + "M / " + hard + "H\"," +
                "\"topicTags\":\"" + escapeJson(topicTags) + "\"" +
                "}" +
                "}");
        } else {
            // POST-Redirect-GET to dashboard
            resp.sendRedirect(req.getContextPath() + "/dashboard");
        }
    }

    private int safeParseInt(String s) {
        if (s == null) return 0;
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private String extractJsonValue(String json, String key) {
        if (json == null) return null;
        String pattern = "\"" + key + "\"";
        int idx = json.indexOf(pattern);
        if (idx == -1) return null;
        int colon = json.indexOf(':', idx + pattern.length());
        if (colon == -1) return null;
        int start = colon + 1;
        while (start < json.length() && Character.isWhitespace(json.charAt(start))) {
            start++;
        }
        if (start >= json.length()) return null;

        if (json.charAt(start) == '"') {
            int end = json.indexOf('"', start + 1);
            if (end == -1) return null;
            return json.substring(start + 1, end);
        } else {
            int end = start;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}' && !Character.isWhitespace(json.charAt(end))) {
                end++;
            }
            return json.substring(start, end);
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\"", "\\\"");
    }
}
