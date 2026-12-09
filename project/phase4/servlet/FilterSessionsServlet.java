package com.devlog.phase4.servlet;

import com.devlog.phase2.dao.SessionDAO;
import com.devlog.phase4.service.DataProcessingService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.Date;
import java.util.List;

/**
 * Phase 4 — FilterSessionsServlet.java
 *
 * Implements CLO3 Data Processing:
 * GET (AJAX) endpoint that filters practice sessions by multi-criteria:
 * date range, topic tag, source platform, and difficulty.
 * Delegates filtering to DataProcessingService.
 */
@WebServlet(urlPatterns = {"/FilterSessionsServlet", "/filterSessions", "/api/sessions/filter"})
public class FilterSessionsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        // Session check with demo fallback
        HttpSession session = req.getSession(false);
        Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
        if (userId == null) {
            userId = 1;
        }

        // Read filter parameters
        String source = req.getParameter("source");
        String topic = req.getParameter("topic");
        String difficulty = req.getParameter("difficulty");
        String fromStr = req.getParameter("from");
        String toStr = req.getParameter("to");

        Date from = null;
        if (fromStr != null && !fromStr.trim().isEmpty()) {
            try { from = Date.valueOf(fromStr.trim()); } catch (Exception ignored) {}
        }
        Date to = null;
        if (toStr != null && !toStr.trim().isEmpty()) {
            try { to = Date.valueOf(toStr.trim()); } catch (Exception ignored) {}
        }

        SessionDAO dao = new SessionDAO();
        List<SessionDAO.SessionRow> allSessions = dao.getAllSessions(userId);

        // Delegate to DataProcessingService
        DataProcessingService service = new DataProcessingService();
        List<SessionDAO.SessionRow> filtered = service.filter(allSessions, source, topic, difficulty, from, to);

        // Build JSON response
        StringBuilder json = new StringBuilder();
        json.append("{\"success\":true,");
        json.append("\"servlet\":\"FilterSessionsServlet\",");
        json.append("\"phase\":4,");
        json.append("\"count\":").append(filtered.size()).append(",");
        json.append("\"sessions\":[");

        for (int i = 0; i < filtered.size(); i++) {
            if (i > 0) json.append(",");
            SessionDAO.SessionRow s = filtered.get(i);
            json.append("{");
            json.append("\"id\":").append(s.sessionId).append(",");
            json.append("\"date\":\"").append(s.sessionDate != null ? s.sessionDate.toString() : "").append("\",");
            json.append("\"source\":\"").append(escapeJson(s.source)).append("\",");
            json.append("\"topic\":\"").append(escapeJson(s.topicTags != null ? s.topicTags : "")).append("\",");
            json.append("\"minutes\":").append(s.minutes).append(",");
            json.append("\"problems\":").append(s.problems).append(",");
            json.append("\"easy\":").append(s.easy).append(",");
            json.append("\"medium\":").append(s.medium).append(",");
            json.append("\"hard\":").append(s.hard).append(",");
            json.append("\"notes\":\"").append(escapeJson(s.notes != null ? s.notes : "")).append("\"");
            json.append("}");
        }

        json.append("]}");
        resp.getWriter().write(json.toString());
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
