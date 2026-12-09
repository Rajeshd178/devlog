package com.devlog.phase3.servlet;

import com.devlog.phase3.model.SessionManager;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Phase 3 — LogoutServlet.java
 *
 * Clean session invalidation, redirect to login.html.
 * After logout, any access to /dashboard is blocked by
 * DashboardServlet's session gate.
 */
@WebServlet(urlPatterns = {"/LogoutServlet", "/logout"})
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session != null) {
            String sid = session.getId();
            session.invalidate();
            SessionManager.getInstance().invalidateSession(sid);
        }

        String target = req.getContextPath() + "/login";

        String accept = req.getHeader("Accept");
        if (accept != null && accept.contains("application/json")) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            resp.getWriter().write("{\"success\":true,\"servlet\":\"LogoutServlet\",\"message\":\"Logged out successfully.\",\"redirect\":\"" + target + "\"}");
        } else {
            resp.sendRedirect(target);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        doGet(req, resp);
    }
}
