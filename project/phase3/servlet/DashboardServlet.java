package com.devlog.phase3.servlet;

import com.devlog.phase2.dao.PlatformLinkDAO;
import com.devlog.phase2.dao.SessionDAO;
import com.devlog.phase3.model.PracticeSession;
import com.devlog.phase3.model.SessionManager;
import com.devlog.phase4.model.AggregatedStats;
import com.devlog.phase4.service.DataProcessingService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * Phase 3 — DashboardServlet.java
 *
 * Implements CLO3 Session Management & Dynamic Structured Display:
 * 1. Real session gate: checks active session, redirects to login if unauthenticated
 * 2. Fetches recent sessions & platform connections via DAOs
 * 3. Uses DataProcessingService to calculate KPIs (total hours, streak, solved this week, sessions)
 * 4. Syncs with in-memory SessionManager
 * 5. Passes all structured attributes to dashboard.jsp for JSTL rendering
 */
@WebServlet(urlPatterns = {"/DashboardServlet", "/dashboard"})
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        // ---- Session gate (CLO3) ----
        HttpSession session = req.getSession(false);
        Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;

        if (userId == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Object displayNameObj = session.getAttribute("displayName");
        String displayName = (displayNameObj != null) ? displayNameObj.toString() : "Developer";

        // ---- Fetch data via DAOs ----
        SessionDAO sessionDAO = new SessionDAO();
        PlatformLinkDAO linkDAO = new PlatformLinkDAO();

        // Recent sessions (last 50) and all sessions for stats/heatmap
        List<SessionDAO.SessionRow> recentSessions = sessionDAO.getRecentSessions(userId, 50);
        List<SessionDAO.SessionRow> allSessions = sessionDAO.getAllSessions(userId);

        // Platform links
        PlatformLinkDAO.PlatformLinkRow leetCodeLink = linkDAO.getLink(userId, "leetcode");
        PlatformLinkDAO.PlatformLinkRow hackerRankLink = linkDAO.getLink(userId, "hackerrank");

        // ---- Data Processing & Aggregation (CLO3) ----
        DataProcessingService processingService = new DataProcessingService();
        AggregatedStats stats = processingService.processAggregates(allSessions);

        // Calculate solved this week (last 7 days)
        LocalDate sevenDaysAgo = LocalDate.now().minusDays(7);
        int solvedThisWeek = 0;
        for (SessionDAO.SessionRow s : allSessions) {
            if (s.sessionDate != null) {
                LocalDate sDate = s.sessionDate.toLocalDate();
                if (!sDate.isBefore(sevenDaysAgo)) {
                    solvedThisWeek += s.problems;
                }
            }
        }

        // Sync with SessionManager (in-memory lifecycle tracking)
        SessionManager sessionManager = SessionManager.getInstance();
        for (SessionDAO.SessionRow s : recentSessions) {
            sessionManager.storeSession(userId, new PracticeSession(
                s.sessionId, s.userId, "user@devlog.app", s.source, s.topicTags,
                s.sessionDate, s.minutes, s.problems, s.easy, s.medium, s.hard, s.notes
            ));
        }

        // ---- Pass attributes to JSP ----
        req.setAttribute("userId", userId);
        req.setAttribute("displayName", displayName);
        req.setAttribute("sessions", recentSessions);
        req.setAttribute("recentSessions", recentSessions);
        req.setAttribute("allSessions", allSessions);
        req.setAttribute("totalHours", stats.getTotalHours());
        req.setAttribute("totalMinutes", stats.getTotalMinutes());
        req.setAttribute("totalProblems", stats.getTotalProblems());
        req.setAttribute("totalSessions", stats.getTotalSessions());
        req.setAttribute("streak", stats.getStreak());
        req.setAttribute("solvedThisWeek", solvedThisWeek);
        req.setAttribute("stats", stats);
        req.setAttribute("leetCodeLink", leetCodeLink);
        req.setAttribute("hackerRankLink", hackerRankLink);
        req.setAttribute("leetcodeHandle", leetCodeLink != null ? leetCodeLink.getHandle() : null);

        // Forward to JSP view (no scriptlets)
        req.getRequestDispatcher("/WEB-INF/jsp/dashboard.jsp").forward(req, resp);
    }
}
