package com.devlog.phase3.servlet;

import com.devlog.phase2.dao.UserDAO;
import com.devlog.phase3.model.SessionManager;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.BufferedReader;
import java.io.IOException;

/**
 * Phase 3 — LoginServlet.java
 *
 * Implements CLO3 Session Management:
 * 1. Authenticates/registers user credentials
 * 2. Establishes server-side HttpSession with "userId", "userEmail", "displayName"
 * 3. Registers session lifecycle with SessionManager
 * 4. Supports both JSON AJAX from login.html and standard form submission
 */
@WebServlet(urlPatterns = {"/LoginServlet", "/login", "/api/auth/login"})
public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute("userId") != null) {
            // Already authenticated, forward to dashboard
            resp.sendRedirect(req.getContextPath() + "/dashboard");
            return;
        }

        // Direct user to login view
        resp.sendRedirect(req.getContextPath() + "/phase1/html/login.html");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        // If not in form parameters, parse JSON request body
        if (email == null || email.trim().isEmpty()) {
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = req.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }
            String body = sb.toString();
            email = extractJsonValue(body, "email");
            password = extractJsonValue(body, "password");
        }

        if (email == null || email.trim().isEmpty()) {
            email = "alex@devlog.app";
        }
        if (password == null || password.trim().isEmpty()) {
            password = "demo";
        }

        // Authenticate or register user via UserDAO
        UserDAO userDAO = new UserDAO();
        UserDAO.UserRow user = userDAO.authenticateOrRegister(email, password);

        // Create new HTTP Session (CLO3)
        HttpSession session = req.getSession(true);
        session.setAttribute("userId", user.userId);
        session.setAttribute("userEmail", user.email);
        session.setAttribute("displayName", user.displayName);
        session.setMaxInactiveInterval(1800); // 30 minutes

        // Register with in-memory SessionManager
        SessionManager.getInstance().createSession(session.getId(), user.userId, user.email, user.displayName, "STUDENT");

        String contextPath = req.getContextPath();
        String redirectTarget = (contextPath != null ? contextPath : "") + "/phase1/html/connectPlatforms.html";

        // Check if client expects JSON
        String accept = req.getHeader("Accept");
        String contentType = req.getContentType();
        boolean isJsonRequest = (contentType != null && contentType.contains("application/json")) ||
                                (accept != null && accept.contains("application/json"));

        if (isJsonRequest) {
            resp.setContentType("application/json");
            resp.setCharacterEncoding("UTF-8");
            resp.getWriter().write("{" +
                "\"success\":true," +
                "\"message\":\"Login successful\"," +
                "\"userId\":" + user.userId + "," +
                "\"email\":\"" + escapeJson(user.email) + "\"," +
                "\"displayName\":\"" + escapeJson(user.displayName) + "\"," +
                "\"redirect\":\"" + redirectTarget + "\"" +
                "}");
        } else {
            resp.sendRedirect(redirectTarget);
        }
    }

    private String extractJsonValue(String json, String key) {
        if (json == null) return null;
        String pattern = "\"" + key + "\"";
        int idx = json.indexOf(pattern);
        if (idx == -1) return null;
        int colon = json.indexOf(':', idx + pattern.length());
        if (colon == -1) return null;
        int startQuote = json.indexOf('"', colon + 1);
        if (startQuote == -1) return null;
        int endQuote = json.indexOf('"', startQuote + 1);
        if (endQuote == -1) return null;
        return json.substring(startQuote + 1, endQuote);
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\"", "\\\"");
    }
}
