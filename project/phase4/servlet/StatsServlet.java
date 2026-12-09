package com.devlog.phase4.servlet;

import com.devlog.phase2.dao.SessionDAO;
import com.devlog.phase4.model.AggregatedStats;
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
 * Phase 4 — StatsServlet.java
 *
 * Implements CLO3 Data Processing:
 *   - computeTotals(userId, dateRange)
 *   - computeAveragesByTopic(userId)
 *   - computeStreak(userId)
 *   - computeDifficultyBreakdown(userId, dateRange)
 *
 * Delegates calculations cleanly to DataProcessingService and models
 * results in AggregatedStats bean. Supports both dynamic JSON API and
 * server-rendered summary.jsp view.
 */
@WebServlet(urlPatterns = {"/StatsServlet", "/Stats", "/stats", "/summary"})
public class StatsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        // Session gate with fallback
        HttpSession session = req.getSession(false);
        Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
        if (userId == null) {
            userId = 1;
        }

        // Optional date range filter
        String fromStr = req.getParameter("from");
        String toStr = req.getParameter("to");
        Date from = (fromStr != null && !fromStr.isEmpty()) ? Date.valueOf(fromStr) : null;
        Date to = (toStr != null && !toStr.isEmpty()) ? Date.valueOf(toStr) : null;

        SessionDAO dao = new SessionDAO();
        List<SessionDAO.SessionRow> allSessions = dao.getAllSessions(userId);

        // Service layer computes aggregated metrics
        DataProcessingService processingService = new DataProcessingService();
        List<SessionDAO.SessionRow> filtered = processingService.filter(allSessions, null, null, null, from, to);
        AggregatedStats stats = processingService.processAggregates(filtered);

        // Check if HTML summary view requested
        String servletPath = req.getServletPath();
        String format = req.getParameter("format");
        String accept = req.getHeader("Accept");
        boolean wantHtml = "/summary".equalsIgnoreCase(servletPath) ||
                           "html".equalsIgnoreCase(format) ||
                           (accept != null && accept.contains("text/html") && !accept.contains("application/json"));

        if (wantHtml) {
            req.setAttribute("stats", stats);
            req.setAttribute("userId", userId);
            req.getRequestDispatcher("/WEB-INF/jsp/summary.jsp").forward(req, resp);
            return;
        }

        // Build dynamic JSON response
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        StringBuilder json = new StringBuilder();
        json.append("{\"success\":true,");
        json.append("\"servlet\":\"StatsServlet\",");
        json.append("\"phase\":4,");

        // Totals
        json.append("\"totals\":{");
        json.append("\"totalMinutes\":").append(stats.getTotalMinutes()).append(",");
        json.append("\"totalHours\":").append(stats.getTotalHours()).append(",");
        json.append("\"totalProblems\":").append(stats.getTotalProblems()).append(",");
        json.append("\"totalSessions\":").append(stats.getTotalSessions());
        json.append("},");

        // Topic averages
        json.append("\"topicAverages\":[");
        List<AggregatedStats.TopicAverage> tavgs = stats.getTopicAverages();
        for (int i = 0; i < tavgs.size(); i++) {
            if (i > 0) json.append(",");
            AggregatedStats.TopicAverage t = tavgs.get(i);
            json.append("{");
            json.append("\"topic\":\"").append(escapeJson(t.getTopic())).append("\",");
            json.append("\"avgMinutes\":").append(t.getAvgMinutes()).append(",");
            json.append("\"avgProblems\":").append(t.getAvgProblems()).append(",");
            json.append("\"sessionCount\":").append(t.getSessionCount());
            json.append("}");
        }
        json.append("],");

        // Streak
        json.append("\"streak\":").append(stats.getStreak()).append(",");

        // Difficulty breakdown
        AggregatedStats.DifficultyBreakdown diff = stats.getDifficulty();
        json.append("\"difficulty\":{");
        json.append("\"easy\":").append(diff.getEasy()).append(",");
        json.append("\"medium\":").append(diff.getMedium()).append(",");
        json.append("\"hard\":").append(diff.getHard()).append(",");
        json.append("\"easyPct\":").append(diff.getEasyPct()).append(",");
        json.append("\"mediumPct\":").append(diff.getMediumPct()).append(",");
        json.append("\"hardPct\":").append(diff.getHardPct());
        json.append("}");

        json.append("}");
        resp.getWriter().write(json.toString());
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
