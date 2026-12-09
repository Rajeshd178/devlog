/* ============================================================
   DevLog — dashboard.js  (Phase 3)
   Orchestrates the dashboard:
     1. On load: read JSTL-rendered data, render heatmap,
        animate KPI numbers, fetch latest stats via AJAX.
     2. "Refresh Now" button: re-sync platforms via
        RefreshStatsServlet, update cards with shimmer, no reload.
     3. Table sorting: jQuery click-to-sort on column headers.
   Server provides data; client renders the visual.
   ============================================================ */

$(function () {
  'use strict';

  var ctx = (window.location.pathname.indexOf('/devlog') !== -1) ? '/devlog' : '';

  // ---- Read embedded session data from JSP ----
  var allSessions = [];
  try {
    var raw = $('#sessionData').text().trim();
    if (raw) allSessions = JSON.parse(raw);
  } catch (e) {
    console.warn('Could not parse embedded session data', e);
  }

  // ---- Animate KPI count-up on page load ----
  animateKPIs();

  // ---- Render heatmap from session data ----
  var dailyData = buildDailyActivity(allSessions);
  DevLog.interactions.renderHeatmap('#heatmapGrid', dailyData, '#heatmapMonths');

  // ---- Render topic breakdown ----
  var topicData = computeTopicAverages(allSessions);
  DevLog.interactions.renderTopicBreakdown('#topicBreakdown', topicData);

  // ---- Initialize table sorting ----
  var tableData = buildTableRows(allSessions);
  DevLog.interactions.initTableSort('#sessionsTable', '#sessionsTableBody',
    function () { return tableData.slice(); });

  // ---- On load: fetch latest platform stats via AJAX ----
  refreshStats();

  // ---- "Refresh Now" button ----
  $('#refreshBtn').on('click', function () {
    var $btn = $(this);
    $btn.prop('disabled', true).text('Syncing…');
    refreshStats(function () {
      $btn.prop('disabled', false).text('Refresh Now');
      DevLog.interactions.showToast('Stats refreshed!', 'success');
    });
  });

  // ---- Filter bar (Phase 4 will wire to FilterSessionsServlet) ----
  $('#filterSource, #filterTopic, #filterDifficulty, #filterFrom, #filterTo')
    .on('change', applyFilters);
  $('#clearFilters').on('click', function () {
    $('#filterSource, #filterTopic, #filterDifficulty').val('');
    $('#filterFrom, #filterTo').val('');
    applyFilters();
  });

  // ---- Populate topic dropdown from data ----
  var topicSet = {};
  allSessions.forEach(function (s) {
    if (s.topicTags) {
      s.topicTags.split(',').forEach(function (t) {
        t = t.trim();
        if (t) topicSet[t] = true;
      });
    }
  });
  Object.keys(topicSet).sort().forEach(function (t) {
    $('#filterTopic').append('<option value="' + t + '">' + t + '</option>');
  });

  // ============================================================
  // Functions
  // ============================================================

  function animateKPIs() {
    $('#kpiHours').each(function () {
      var target = parseFloat($(this).data('target')) || 0;
      DevLog.interactions.animateCountUp(this, target, { decimals: 1, suffix: 'h' });
    });
    $('#kpiStreak').each(function () {
      var target = parseInt($(this).data('target'), 10) || 0;
      DevLog.interactions.animateCountUp(this, target);
    });
    $('#kpiSolved').each(function () {
      var target = parseInt($(this).data('target'), 10) || 0;
      DevLog.interactions.animateCountUp(this, target);
    });
    $('#kpiSessions').each(function () {
      var target = parseInt($(this).data('target'), 10) || 0;
      DevLog.interactions.animateCountUp(this, target);
    });
  }

  /**
   * Build daily activity data for the heatmap.
   * Sums minutes per day from all sessions.
   */
  function buildDailyActivity(sessions) {
    var map = {};
    sessions.forEach(function (s) {
      if (!map[s.date]) map[s.date] = 0;
      map[s.date] += s.minutes || 0;
    });
    return Object.keys(map).map(function (date) {
      return { date: date, minutes: map[date] };
    });
  }

  /**
   * Compute average minutes and problems per topic tag.
   * Returns array sorted by avgMinutes descending.
   */
  function computeTopicAverages(sessions) {
    var topicMap = {};
    sessions.forEach(function (s) {
      if (!s.topicTags) return;
      s.topicTags.split(',').forEach(function (t) {
        t = t.trim();
        if (!t) return;
        if (!topicMap[t]) topicMap[t] = { totalMinutes: 0, totalProblems: 0, count: 0 };
        topicMap[t].totalMinutes += s.minutes || 0;
        topicMap[t].totalProblems += s.problems || 0;
        topicMap[t].count++;
      });
    });
    var result = Object.keys(topicMap).map(function (t) {
      var d = topicMap[t];
      return {
        name: t,
        avgMinutes: d.totalMinutes / d.count,
        avgProblems: d.totalProblems / d.count
      };
    });
    result.sort(function (a, b) { return b.avgMinutes - a.avgMinutes; });
    return result;
  }

  /**
   * Build table row objects from session data.
   */
  function buildTableRows(sessions) {
    return sessions.map(function (s) {
      return {
        date: s.date,
        dateStr: s.date,
        source: s.source,
        topic: s.topicTags || '—',
        minutes: s.minutes || 0,
        problems: s.problems || 0,
        easy: s.easy || 0,
        medium: s.medium || 0,
        hard: s.hard || 0
      };
    });
  }

  /**
   * Fetch latest platform stats via RefreshStatsServlet AJAX.
   * Updates platform cards without a page reload.
   */
  function refreshStats(callback) {
    $.ajax({
      url: ctx + '/RefreshStatsServlet',
      type: 'GET',
      dataType: 'json',
      timeout: 15000
    }).done(function (data) {
      if (data.platforms) {
        data.platforms.forEach(function (p) {
          // Update platform card stats if present on page
          var $card = $('[data-platform="' + p.platform + '"]');
          if ($card.length === 0) return;

          $card.addClass('shimmer-overlay');
          setTimeout(function () { $card.removeClass('shimmer-overlay'); }, 600);

          if (p.success && p.platform === 'leetcode') {
            $card.find('[data-stat="total"]').text(p.totalSolved);
            $card.find('[data-stat="easy"]').text(p.easySolved);
            $card.find('[data-stat="hard"]').text(p.hardSolved);
          }
          if (p.success && p.platform === 'hackerrank') {
            $card.find('[data-stat="badges"]').text(p.badges);
            $card.find('[data-stat="stars"]').text(p.stars + '★');
            $card.find('[data-stat="solved"]').text(p.solved || '—');
          }
        });
      }
    }).fail(function () {
      // Silent fail — don't break the dashboard
    }).always(function () {
      if (callback) callback();
    });
  }

  /**
   * Apply filters via AJAX to FilterSessionsServlet (Phase 4),
   * with smooth panel fade transition and in-memory fallback.
   */
  function applyFilters() {
    var source = $('#filterSource').val();
    var topic = $('#filterTopic').val();
    var difficulty = $('#filterDifficulty').val();
    var from = $('#filterFrom').val();
    var to = $('#filterTo').val();

    var $body = $('#sessionsTableBody');
    $body.css({ opacity: 0.4, transition: 'opacity 180ms ease' });

    var params = {
      source: source || '',
      topic: topic || '',
      difficulty: difficulty || '',
      from: from || '',
      to: to || ''
    };

    $.ajax({
      url: ctx + '/FilterSessionsServlet',
      type: 'GET',
      data: params,
      dataType: 'json',
      timeout: 5000
    }).done(function (res) {
      $body.css('opacity', 1);
      if (res && res.sessions) {
        var rows = res.sessions.map(function (s) {
          return {
            date: s.date,
            dateStr: s.date,
            source: s.source,
            topic: s.topic || '—',
            minutes: s.minutes || 0,
            problems: s.problems || 0,
            easy: s.easy || 0,
            medium: s.medium || 0,
            hard: s.hard || 0
          };
        });
        DevLog.interactions.renderTableRows('#sessionsTableBody', rows);
        if (rows.length === 0) {
          renderEmptyFilterState();
        }
      } else {
        fallbackFilter();
      }
    }).fail(function () {
      $body.css('opacity', 1);
      fallbackFilter();
    });

    function fallbackFilter() {
      var filtered = allSessions.filter(function (s) {
        if (source && s.source !== source) return false;
        if (topic && (!s.topicTags || s.topicTags.indexOf(topic) === -1)) return false;
        if (difficulty) {
          var map = { easy: 'easy', medium: 'medium', hard: 'hard' };
          if (!s[map[difficulty]] || s[map[difficulty]] === 0) return false;
        }
        if (from && s.date < from) return false;
        if (to && s.date > to) return false;
        return true;
      });

      var rows = buildTableRows(filtered);
      DevLog.interactions.renderTableRows('#sessionsTableBody', rows);

      if (filtered.length === 0) {
        renderEmptyFilterState();
      }
    }

    function renderEmptyFilterState() {
      $('#sessionsTableBody').html(
        '<tr><td colspan="6"><div class="empty-state" style="padding:32px 16px;">' +
        '<div class="empty-state-title">No sessions in this range</div>' +
        '<div class="empty-state-text">Try adjusting or clearing your filters.</div>' +
        '<button class="btn btn-ghost btn-sm" style="margin-top:12px;" onclick="$(\'#clearFilters\').click()">Reset Filters</button>' +
        '</div></td></tr>'
      );
    }
  }
});
