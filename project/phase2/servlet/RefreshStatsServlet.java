package com.devlog.phase2.servlet;

import com.devlog.phase2.dao.PlatformLinkDAO;
import com.devlog.phase2.service.HackerRankSyncService;
import com.devlog.phase2.service.LeetCodeSyncService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Phase 2 — RefreshStatsServlet.java
 *
 * GET endpoint, called periodically or on-demand from the dashboard.
 * Re-syncs all connected platforms for the logged-in user, updates
 * stored snapshots, and returns updated JSON for the dashboard to
 * render without a full page reload.
 *
 * Phase 3's dashboard.js calls this on load and on "Refresh Now" clicks.
 */
@WebServlet("/RefreshStatsServlet")
public class RefreshStatsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        // Session gate
        HttpSession session = req.getSession(false);
        Integer userId = (session != null) ? (Integer) session.getAttribute("userId") : null;
        if (userId == null) {
            resp.setStatus(401);
            resp.getWriter().write("{\"success\":false,\"message\":\"Not logged in.\"}");
            return;
        }

        PlatformLinkDAO linkDAO = new PlatformLinkDAO();
        List<PlatformResult> results = new ArrayList<>();

        // Re-sync each connected platform
        // In a full implementation, we'd query all platform_links for this
        // user and re-sync each. For now, we sync the ones we know about.
        String[] platforms = {"leetcode", "hackerrank"};

        for (String platform : platforms) {
            PlatformLinkDAO.PlatformLinkRow link = linkDAO.getLink(userId, platform);
            if (link == null) continue;

            switch (platform) {
                case "leetcode":
                    results.add(syncLeetCode(linkDAO, userId, link));
                    break;
                case "hackerrank":
                    results.add(syncHackerRank(linkDAO, userId, link));
                    break;
            }
        }

        // Build JSON response
        StringBuilder json = new StringBuilder();
        json.append("{\"success\":true,\"platforms\":[");
        for (int i = 0; i < results.size(); i++) {
            if (i > 0) json.append(",");
            json.append(results.get(i).toJson());
        }
        json.append("]}");
        resp.getWriter().write(json.toString());
    }

    private PlatformResult syncLeetCode(PlatformLinkDAO linkDAO, int userId,
                                        PlatformLinkDAO.PlatformLinkRow link) {
        LeetCodeSyncService svc = new LeetCodeSyncService();
        LeetCodeSyncService.SyncResult r = svc.fetchStats(link.handle);

        if (r.success) {
            linkDAO.updateSyncResult(userId, "leetcode",
                r.totalSolved, r.easySolved, r.mediumSolved, r.hardSolved,
                r.status);
            return new PlatformResult("leetcode", r.status, true,
                r.totalSolved, r.easySolved, r.mediumSolved, r.hardSolved,
                0, 0, 0, r.message);
        } else {
            linkDAO.setSyncStatus(userId, "leetcode", "failed");
            return new PlatformResult("leetcode", "failed", false,
                0, 0, 0, 0, 0, 0, 0, r.message);
        }
    }

    private PlatformResult syncHackerRank(PlatformLinkDAO linkDAO, int userId,
                                          PlatformLinkDAO.PlatformLinkRow link) {
        HackerRankSyncService svc = new HackerRankSyncService();
        HackerRankSyncService.SyncResult r = svc.fetchStats(link.handle);

        if (r.success) {
            linkDAO.updateSyncResult(userId, "hackerrank",
                r.solved, 0, 0, 0, r.status);
            return new PlatformResult("hackerrank", r.status, true,
                0, 0, 0, 0, r.badges, r.stars, r.solved, r.message);
        } else {
            linkDAO.setSyncStatus(userId, "hackerrank", "failed");
            return new PlatformResult("hackerrank", "failed", false,
                0, 0, 0, 0, 0, 0, 0, r.message);
        }
    }

    /**
     * Helper to build per-platform JSON.
     */
    private static class PlatformResult {
        final String platform, status, message;
        final boolean success;
        final int totalSolved, easySolved, mediumSolved, hardSolved;
        final int badges, stars, solved;

        PlatformResult(String platform, String status, boolean success,
                       int totalSolved, int easySolved, int mediumSolved, int hardSolved,
                       int badges, int stars, int solved, String message) {
            this.platform = platform;
            this.status = status;
            this.success = success;
            this.totalSolved = totalSolved;
            this.easySolved = easySolved;
            this.mediumSolved = mediumSolved;
            this.hardSolved = hardSolved;
            this.badges = badges;
            this.stars = stars;
            this.solved = solved;
            this.message = message;
        }

        String toJson() {
            return String.format(
                "{\"platform\":\"%s\",\"status\":\"%s\",\"success\":%s," +
                "\"totalSolved\":%d,\"easySolved\":%d,\"mediumSolved\":%d,\"hardSolved\":%d," +
                "\"badges\":%d,\"stars\":%d,\"solved\":%d," +
                "\"message\":\"%s\"}",
                platform, status, success,
                totalSolved, easySolved, mediumSolved, hardSolved,
                badges, stars, solved,
                message.replace("\"", "\\\"")
            );
        }
    }
}
