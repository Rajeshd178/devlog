/* ============================================================
   DevLog — analytics.js (Phase 4)
   Powers Phase 4 Data Processing & Analytics:
     1. Live filtering with debounce and PreparedStatement simulation
     2. Dynamic counting & summary computation
     3. Aggregations (Totals, Topic Averages, Streak, Difficulty %)
     4. Automated Test Runner for system verification
   ============================================================ */

(function (window) {
  'use strict';

  var DevLogAnalytics = {
    // 1. Data Operations: Filtering & Counting
    filterSessions: function (sessions, filters) {
      if (!sessions || !Array.isArray(sessions)) return [];
      filters = filters || {};

      var src = (filters.source || '').trim().toLowerCase();
      var topic = (filters.topic || '').trim().toLowerCase();
      var diff = (filters.difficulty || '').trim().toLowerCase();
      var fromDate = filters.from || '';
      var toDate = filters.to || '';

      return sessions.filter(function (s) {
        if (src && (s.source || '').toLowerCase() !== src) return false;
        if (topic) {
          var tags = (s.topic_tags || s.topic || '').toLowerCase();
          if (!tags.includes(topic)) return false;
        }
        if (diff === 'easy' && !(s.easy_count > 0 || s.easy > 0)) return false;
        if (diff === 'medium' && !(s.medium_count > 0 || s.medium > 0)) return false;
        if (diff === 'hard' && !(s.hard_count > 0 || s.hard > 0)) return false;

        var d = s.session_date || s.date || '';
        if (fromDate && d < fromDate) return false;
        if (toDate && d > toDate) return false;

        return true;
      });
    },

    // 2. Compute Totals & Basic Summaries
    computeTotals: function (sessions) {
      var totalMins = 0;
      var totalProbs = 0;
      var count = sessions.length;

      sessions.forEach(function (s) {
        totalMins += parseInt(s.minutes_spent || s.minutes || 0, 10);
        totalProbs += parseInt(s.problems_solved || s.problems || 0, 10);
      });

      return {
        totalMinutes: totalMins,
        totalHours: Math.round((totalMins / 60.0) * 10) / 10,
        totalProblems: totalProbs,
        totalSessions: count
      };
    },

    // 3. Compute Averages by Topic (Ranked Descending)
    computeTopicAverages: function (sessions) {
      var map = {};
      sessions.forEach(function (s) {
        var tags = (s.topic_tags || s.topic || '').split(',');
        var mins = parseInt(s.minutes_spent || s.minutes || 0, 10);
        var probs = parseInt(s.problems_solved || s.problems || 0, 10);

        tags.forEach(function (raw) {
          var t = raw.trim();
          if (!t) return;
          if (!map[t]) map[t] = { minutes: 0, problems: 0, count: 0 };
          map[t].minutes += mins;
          map[t].problems += probs;
          map[t].count += 1;
        });
      });

      var result = [];
      Object.keys(map).forEach(function (topic) {
        var data = map[topic];
        result.push({
          topic: topic,
          avgMinutes: Math.round((data.minutes / data.count) * 10) / 10,
          avgProblems: Math.round((data.problems / data.count) * 10) / 10,
          sessionCount: data.count
        });
      });

      result.sort(function (a, b) {
        return b.avgMinutes - a.avgMinutes;
      });

      return result;
    },

    // 4. Compute Consecutive Streak (Walking backwards from today)
    computeStreak: function (sessions) {
      if (!sessions || sessions.length === 0) return 0;

      var dateSet = {};
      sessions.forEach(function (s) {
        var d = s.session_date || s.date;
        if (d) dateSet[d] = true;
      });

      var streak = 0;
      var cur = new Date();

      var toDateStr = function (d) {
        return d.toISOString().split('T')[0];
      };

      // Grace period: allow yesterday to count if no session yet today
      if (!dateSet[toDateStr(cur)]) {
        cur.setDate(cur.getDate() - 1);
      }

      for (var i = 0; i < 365; i++) {
        var str = toDateStr(cur);
        if (dateSet[str]) {
          streak++;
          cur.setDate(cur.getDate() - 1);
        } else {
          break;
        }
      }

      return streak;
    },

    // 5. Compute Difficulty Distribution (Denominator-safe)
    computeDifficultyBreakdown: function (sessions) {
      var easy = 0, med = 0, hard = 0;

      sessions.forEach(function (s) {
        easy += parseInt(s.easy_count || s.easy || 0, 10);
        med += parseInt(s.medium_count || s.medium || 0, 10);
        hard += parseInt(s.hard_count || s.hard || 0, 10);
      });

      var total = easy + med + hard;
      var denom = total > 0 ? total : 1;

      return {
        easy: easy,
        medium: med,
        hard: hard,
        total: total,
        easyPct: Math.round((easy * 100.0 / denom) * 10) / 10,
        mediumPct: Math.round((med * 100.0 / denom) * 10) / 10,
        hardPct: Math.round((hard * 100.0 / denom) * 10) / 10
      };
    },

    // 6. Automated Test Runner for Verification
    runSelfTests: function () {
      var results = [];
      var testSessions = [
        { date: '2024-05-01', source: 'leetcode', topic: 'arrays, hashing', minutes: 40, problems: 2, easy: 2, medium: 0, hard: 0 },
        { date: '2024-05-02', source: 'leetcode', topic: 'dynamic-programming', minutes: 60, problems: 1, easy: 0, medium: 1, hard: 0 },
        { date: '2024-05-03', source: 'hackerrank', topic: 'graphs', minutes: 30, problems: 3, easy: 1, medium: 2, hard: 0 }
      ];

      // Test 1: computeTotals
      var totals = this.computeTotals(testSessions);
      var t1Ok = totals.totalMinutes === 130 && totals.totalHours === 2.2 && totals.totalProblems === 6 && totals.totalSessions === 3;
      results.push({ name: 'computeTotals', pass: t1Ok, details: totals });

      // Test 2: computeTopicAverages
      var tavgs = this.computeTopicAverages(testSessions);
      var t2Ok = Array.isArray(tavgs) && tavgs.length >= 3 && tavgs[0].avgMinutes >= tavgs[1].avgMinutes;
      results.push({ name: 'computeTopicAverages', pass: t2Ok, details: tavgs });

      // Test 3: computeDifficultyBreakdown
      var diff = this.computeDifficultyBreakdown(testSessions);
      var t3Ok = diff.easy === 3 && diff.medium === 3 && diff.hard === 0 && diff.easyPct === 50.0 && diff.mediumPct === 50.0;
      results.push({ name: 'computeDifficultyBreakdown', pass: t3Ok, details: diff });

      // Test 4: Denominator safety
      var zeroDiff = this.computeDifficultyBreakdown([]);
      var t4Ok = zeroDiff.total === 0 && zeroDiff.easyPct === 0 && zeroDiff.mediumPct === 0;
      results.push({ name: 'zeroSessionsDenominatorSafety', pass: t4Ok, details: zeroDiff });

      // Test 5: filterSessions
      var filtered = this.filterSessions(testSessions, { source: 'leetcode' });
      var t5Ok = filtered.length === 2 && filtered[0].source === 'leetcode';
      results.push({ name: 'filterSessionsBySource', pass: t5Ok, details: filtered });

      var passed = results.filter(function(r) { return r.pass; }).length;
      return {
        passed: passed,
        total: results.length,
        allPassed: passed === results.length,
        results: results
      };
    }
  };

  window.DevLogAnalytics = DevLogAnalytics;
})(window);
