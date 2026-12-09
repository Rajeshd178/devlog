<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<!DOCTYPE html>
<html lang="en" data-phase="3">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>DevLog — Dashboard</title>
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
          <polyline points="4 17 10 11 4 5" />
          <line x1="12" y1="19" x2="20" y2="19" />
        </svg>
        DevLog
      </a>
      <nav class="app-nav">
        <a href="${pageContext.request.contextPath}/phase1/connectPlatforms.html" class="app-nav-link">Connect</a>
        <a href="${pageContext.request.contextPath}/phase1/logSession.html" class="app-nav-link">Log Session</a>
        <a href="${pageContext.request.contextPath}/dashboard" class="app-nav-link active">Dashboard</a>
        <a href="${pageContext.request.contextPath}/logout" class="app-nav-link" style="color:var(--text-tertiary);">Logout</a>
      </nav>
    </header>

    <main class="app-main">
      <h1 class="page-title">Dashboard</h1>
      <p class="page-subtitle">Welcome back, <c:out value="${displayName}" />. Your coding practice at a glance.</p>

      <!-- ---- KPI Strip ---- -->
      <!-- JSTL renders initial values; JS animates from 0 to real value on load -->
      <div class="kpi-strip">
        <div class="kpi-card">
          <div class="kpi-header">
            <span class="kpi-label">Total Hours</span>
            <div class="kpi-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <circle cx="12" cy="12" r="10" />
                <polyline points="12 6 12 12 16 14" />
              </svg>
            </div>
          </div>
          <div class="kpi-value" id="kpiHours"
               data-target="<c:out value="${totalHours}" default="0" />">0</div>
          <div class="kpi-sub">across all sessions</div>
        </div>

        <div class="kpi-card">
          <div class="kpi-header">
            <span class="kpi-label">Current Streak</span>
            <div class="kpi-icon">
              <svg class="kpi-flame-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M8.5 14.5A2.5 2.5 0 0 0 11 12c0-1.38-.5-2-1-3-1.072-2.143-.224-4.054 2-6 .5 2.5 2 4.9 4 6.5 2 1.6 3 3.5 3 5.5a7 7 0 1 1-14 0c0-1.153.433-2.294 1-3a2.5 2.5 0 0 0 1.5 3z" />
              </svg>
            </div>
          </div>
          <div class="kpi-value kpi-flame">
            <span id="kpiStreak" data-target="<c:out value="${streak}" default="0" />">0</span>
            <span style="font-size:var(--text-md); color:var(--text-tertiary);">days</span>
          </div>
          <div class="kpi-sub">keep it going!</div>
        </div>

        <div class="kpi-card">
          <div class="kpi-header">
            <span class="kpi-label">Solved This Week</span>
            <div class="kpi-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M22 11.08V12a10 10 0 1 1-5.93-9.14" />
                <polyline points="22 4 12 14.01 9 11.01" />
              </svg>
            </div>
          </div>
          <div class="kpi-value" id="kpiSolved"
               data-target="<c:out value="${solvedThisWeek}" default="0" />">0</div>
          <div class="kpi-sub">problems this week</div>
        </div>

        <div class="kpi-card">
          <div class="kpi-header">
            <span class="kpi-label">Total Sessions</span>
            <div class="kpi-icon">
              <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
                <polyline points="14 2 14 8 20 8" />
                <line x1="8" y1="13" x2="16" y2="13" />
                <line x1="8" y1="17" x2="16" y2="17" />
              </svg>
            </div>
          </div>
          <div class="kpi-value" id="kpiSessions"
               data-target="<c:out value="${totalSessions}" default="0" />">0</div>
          <div class="kpi-sub">all-time logged</div>
        </div>
      </div>

      <!-- ---- Dashboard Grid ---- -->
      <div class="dashboard-grid">
        <!-- Heatmap — server provides daily data as JSON, JS builds the grid -->
        <div class="card heatmap-card">
          <div class="heatmap-header">
            <h2 class="card-title">Practice Activity</h2>
            <div class="heatmap-legend">
              <span>Less</span>
              <div class="heatmap-legend-cells">
                <div class="heatmap-legend-cell" style="background:var(--heat-0)"></div>
                <div class="heatmap-legend-cell" style="background:var(--heat-1)"></div>
                <div class="heatmap-legend-cell" style="background:var(--heat-2)"></div>
                <div class="heatmap-legend-cell" style="background:var(--heat-3)"></div>
                <div class="heatmap-legend-cell" style="background:var(--heat-4)"></div>
              </div>
              <span>More</span>
            </div>
          </div>
          <div class="heatmap-container">
            <div class="heatmap-day-labels">
              <span>Mon</span>
              <span>Wed</span>
              <span>Fri</span>
            </div>
            <div style="flex:1;">
              <div class="heatmap-grid" id="heatmapGrid"></div>
              <div class="heatmap-months" id="heatmapMonths"></div>
            </div>
          </div>
        </div>

        <!-- Topic Breakdown -->
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Topic Breakdown</h2>
          </div>
          <div class="topic-breakdown" id="topicBreakdown"></div>
        </div>

        <!-- Filter Bar + Recent Sessions Table -->
        <div class="card">
          <div class="card-header">
            <h2 class="card-title">Recent Sessions</h2>
            <div style="display:flex; gap:8px;">
              <button class="btn btn-secondary btn-sm" id="refreshBtn">Refresh Now</button>
              <a href="${pageContext.request.contextPath}/phase1/logSession.html" class="btn btn-primary btn-sm">+ New Session</a>
            </div>
          </div>

          <!-- Filter bar (Phase 4 wires to FilterSessionsServlet) -->
          <div class="filter-bar">
            <div class="filter-item">
              <label for="filterSource">Source</label>
              <select class="select" id="filterSource">
                <option value="">All Sources</option>
                <option value="leetcode">LeetCode</option>
                <option value="hackerrank">HackerRank</option>
                <option value="personal">Personal Project</option>
                <option value="coursework">Coursework</option>
              </select>
            </div>
            <div class="filter-item">
              <label for="filterTopic">Topic</label>
              <select class="select" id="filterTopic">
                <option value="">All Topics</option>
              </select>
            </div>
            <div class="filter-item">
              <label for="filterDifficulty">Difficulty</label>
              <select class="select" id="filterDifficulty">
                <option value="">Any Difficulty</option>
                <option value="easy">Easy</option>
                <option value="medium">Medium</option>
                <option value="hard">Hard</option>
              </select>
            </div>
            <div class="filter-item">
              <label for="filterFrom">From</label>
              <input class="input" type="date" id="filterFrom" />
            </div>
            <div class="filter-item">
              <label for="filterTo">To</label>
              <input class="input" type="date" id="filterTo" />
            </div>
            <button class="btn btn-ghost btn-sm" id="clearFilters">Clear</button>
          </div>

          <div class="table-wrap">
            <table class="table" id="sessionsTable">
              <thead>
                <tr>
                  <th class="sortable" data-sort="date">Date</th>
                  <th class="sortable" data-sort="source">Source</th>
                  <th class="sortable" data-sort="topic">Topic</th>
                  <th class="sortable" data-sort="minutes">Minutes</th>
                  <th class="sortable" data-sort="problems">Problems</th>
                  <th>Difficulty</th>
                </tr>
              </thead>
              <tbody id="sessionsTableBody">
                <c:choose>
                  <c:when test="${empty recentSessions}">
                    <tr><td colspan="6">
                      <div class="empty-state">
                        <svg class="empty-state-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">
                          <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
                          <polyline points="14 2 14 8 20 8" />
                        </svg>
                        <div class="empty-state-title">No sessions logged yet</div>
                        <div class="empty-state-text">Your first session is one click away. Start building your streak!</div>
                        <a href="${pageContext.request.contextPath}/phase1/logSession.html" class="btn btn-primary btn-sm" style="margin-top:var(--space-3)">Log Your First Session</a>
                      </div>
                    </td></tr>
                  </c:when>
                  <c:otherwise>
                    <c:forEach var="s" items="${recentSessions}">
                      <tr class="row-enter">
                        <td><fmt:formatDate value="${s.sessionDate}" pattern="MMM d, yyyy" /></td>
                        <td><c:out value="${s.source}" /></td>
                        <td><c:out value="${s.topicTags}" default="—" /></td>
                        <td><c:out value="${s.minutes}" /></td>
                        <td><c:out value="${s.problems}" /></td>
                        <td>
                          <c:choose>
                            <c:when test="${s.easy + s.medium + s.hard > 0}">
                              <c:out value="${s.easy}" />E / <c:out value="${s.medium}" />M / <c:out value="${s.hard}" />H
                            </c:when>
                            <c:otherwise>—</c:otherwise>
                          </c:choose>
                        </td>
                      </tr>
                    </c:forEach>
                  </c:otherwise>
                </c:choose>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </main>
  </div>

  <div class="toast-container" id="toastContainer"></div>

  <!-- Server provides session data as embedded JSON for JS to build heatmap -->
  <script type="application/json" id="sessionData">
    [
    <c:forEach var="s" items="${allSessions}" varStatus="vs">
      {"date":"<fmt:formatDate value="${s.sessionDate}" pattern="yyyy-MM-dd" />","minutes":<c:out value="${s.minutes}" />,"problems":<c:out value="${s.problems}" />,"source":"<c:out value="${s.source}" />","topicTags":"<c:out value="${s.topicTags}" />","easy":<c:out value="${s.easy}" />,"medium":<c:out value="${s.medium}" />,"hard":<c:out value="${s.hard}" />}<c:if test="${not vs.last}">,</c:if>
    </c:forEach>
    ]
  </script>

  <script src="https://code.jquery.com/jquery-3.7.1.min.js"></script>
  <script src="${pageContext.request.contextPath}/phase1/js/validation.js"></script>
  <script src="${pageContext.request.contextPath}/phase1/js/interactions.js"></script>
  <script src="${pageContext.request.contextPath}/phase3/js/dashboard.js"></script>
</body>
</html>
