<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html lang="en" data-phase="4">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>DevLog — Practice Performance Summary (Phase 4)</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/phase1/css/tokens.css" />
  <link rel="stylesheet" href="${pageContext.request.contextPath}/phase1/css/base.css" />
  <link rel="stylesheet" href="${pageContext.request.contextPath}/phase1/css/components.css" />
  <link rel="stylesheet" href="${pageContext.request.contextPath}/phase1/css/pages.css" />
</head>
<body>
  <div id="app">
    <header class="app-header">
      <a href="${pageContext.request.contextPath}/dashboard" class="app-logo">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
          <polyline points="4 17 10 11 4 5" /><line x1="12" y1="19" x2="20" y2="19" />
        </svg>
        DevLog
      </a>
      <nav class="app-nav">
        <a href="${pageContext.request.contextPath}/dashboard" class="app-nav-link">Dashboard</a>
        <a href="${pageContext.request.contextPath}/phase3/data-handling-flow.html" class="app-nav-link">Phase 3</a>
        <a href="${pageContext.request.contextPath}/phase4/data-processing-flow.html" class="app-nav-link active">Phase 4</a>
        <a href="${pageContext.request.contextPath}/logout" class="app-nav-link">Logout</a>
      </nav>
    </header>

    <main class="app-main">
      <h1 class="page-title">Performance Summary &amp; Analytics</h1>
      <p class="page-subtitle">Server-aggregated practice metrics computed via StatsServlet.</p>

      <!-- KPI Summary Cards -->
      <div class="kpi-strip">
        <div class="kpi-card">
          <div class="kpi-label">Total Practice Hours</div>
          <div class="kpi-value"><c:out value="${stats.totalHours}" default="0.0" />h</div>
          <div class="kpi-sub"><c:out value="${stats.totalMinutes}" default="0" /> minutes logged</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Active Streak</div>
          <div class="kpi-value kpi-flame"><c:out value="${stats.streak}" default="0" /> <span style="font-size:14px;">days</span></div>
          <div class="kpi-sub">consecutive study</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Problems Solved</div>
          <div class="kpi-value" style="color:var(--accent);"><c:out value="${stats.totalProblems}" default="0" /></div>
          <div class="kpi-sub">across all platforms</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Total Sessions</div>
          <div class="kpi-value"><c:out value="${stats.totalSessions}" default="0" /></div>
          <div class="kpi-sub">recorded entries</div>
        </div>
      </div>

      <!-- Topic Breakdown Table -->
      <div class="card" style="margin-top:24px;">
        <h2 style="font-size:18px; margin-bottom:14px;">Topic Averages &amp; Ranking</h2>
        <table class="table">
          <thead>
            <tr>
              <th>Rank</th>
              <th>Topic Tag</th>
              <th>Avg Time / Session</th>
              <th>Avg Problems</th>
              <th>Total Sessions</th>
            </tr>
          </thead>
          <tbody>
            <c:choose>
              <c:when test="${not empty stats.topicAverages}">
                <c:forEach var="t" items="${stats.topicAverages}" varStatus="status">
                  <tr>
                    <td>#<c:out value="${status.count}" /></td>
                    <td style="font-family:monospace; font-weight:600;"><c:out value="${t.topic}" /></td>
                    <td><c:out value="${t.avgMinutes}" /> mins</td>
                    <td><c:out value="${t.avgProblems}" /></td>
                    <td><c:out value="${t.sessionCount}" /></td>
                  </tr>
                </c:forEach>
              </c:when>
              <c:otherwise>
                <tr><td colspan="5" style="text-align:center; color:var(--text-tertiary);">No topic data available.</td></tr>
              </c:otherwise>
            </c:choose>
          </tbody>
        </table>
      </div>
    </main>
  </div>
</body>
</html>
