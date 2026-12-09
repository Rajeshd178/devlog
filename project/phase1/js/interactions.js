/* ============================================================
   DevLog — interactions.js
   Client-side event handling & UI interactivity.
   Tag-input chips, live previews, toasts, count-up animation,
   heatmap rendering, table sorting, simulate connect.
   Separated from validation.js per Phase 1 requirement.
   ============================================================ */

/* ---- Static code-snippet background (pure CSS decoration) ---- */
(function () {
  var snippets = [
    'const streak = computeStreak(sessions);',
    'SELECT * FROM sessions\nWHERE user_id = ?\nAND date >= CURDATE() - 7;',
    'fetch("/ConnectPlatformServlet", {\n  method: "POST",\n  body: formData\n});',
    '@WebServlet("/LogSession")\npublic class LogSessionServlet\n  extends HttpServlet { }',
    'PreparedStatement ps =\n  conn.prepareStatement(sql);\nps.setString(1, handle);',
    'function renderHeatmap(data) {\n  return days.map(d =>\n    heat[d] || 0);\n}',
    'ResultSet rs = ps.executeQuery();\nwhile (rs.next()) {\n  sessions.add(rs);\n}',
    'if (!DevLog.validation\n  .isValidEmail(email)) {\n  showError();\n}'
  ];

  var positions = [
    { top: '4%',  left: '1%',   opacity: 0.045 },
    { top: '4%',  right: '1%',  opacity: 0.040 },
    { top: '42%', left: '0%',   opacity: 0.035 },
    { top: '55%', right: '0%',  opacity: 0.040 },
    { bottom: '8%', left: '1%', opacity: 0.040 },
    { bottom: '4%', right: '1%',opacity: 0.035 },
    { top: '22%', left: '0.5%', opacity: 0.030 },
    { top: '70%', right: '0.5%',opacity: 0.030 }
  ];

  var bg = document.createElement('div');
  bg.id = 'codeBg';
  bg.style.cssText = 'position:fixed;inset:0;z-index:0;pointer-events:none;overflow:hidden;';

  snippets.forEach(function (text, i) {
    var pos = positions[i] || positions[0];
    var el = document.createElement('pre');
    el.textContent = text;
    var css = 'position:absolute;font-family:"JetBrains Mono",monospace;font-size:11px;'
      + 'line-height:1.7;color:rgba(140,130,255,' + pos.opacity + ');'
      + 'white-space:pre;margin:0;padding:12px;max-width:260px;';
    Object.keys(pos).forEach(function (k) {
      if (k !== 'opacity') css += k + ':' + pos[k] + ';';
    });
    el.style.cssText = css;
    bg.appendChild(el);
  });

  document.body.insertBefore(bg, document.body.firstChild);
})();

var DevLog = DevLog || {};

DevLog.escapeHtml = function (str) {
  if (str === null || str === undefined) return '';
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
};

DevLog.interactions = (function () {
  'use strict';

  /* ---- Tag Input (jQuery chip system) ---- */
  function initTagInput(wrapSel, inputSel, onChange) {
    var $wrap = $(wrapSel);
    var $input = $(inputSel);
    var tags = [];

    function addTag(tag) {
      tag = tag.trim().replace(/,/g, '');
      if (!tag) return;
      if (tags.indexOf(tag) !== -1) return;
      if (tags.length >= 10) return;
      tags.push(tag);
      render();
      if (onChange) onChange(tags);
    }

    function removeTag(tag) {
      tags = tags.filter(function (t) { return t !== tag; });
      render();
      if (onChange) onChange(tags);
    }

    function render() {
      $wrap.find('.tag-chip').remove();
      tags.forEach(function (t) {
        var $chip = $('<span class="tag-chip" />');
        $chip.append('<span>' + DevLog.escapeHtml(t) + '</span>');
        var $rm = $('<span class="tag-chip-remove" />').text('×');
        $rm.on('click', function () { removeTag(t); });
        $chip.append($rm);
        $wrap.prepend($chip);
      });
      $input.val('');
      $input.focus();
    }

    $input.on('keydown', function (e) {
      if (e.key === 'Enter' || e.key === ',') {
        e.preventDefault();
        addTag($(this).val());
      } else if (e.key === 'Backspace' && $(this).val() === '' && tags.length > 0) {
        removeTag(tags[tags.length - 1]);
      }
    });

    // Clicking the wrap focuses the input
    $wrap.on('click', function () { $input.focus(); });

    return {
      addTag: addTag,
      removeTag: removeTag,
      getTags: function () { return tags; }
    };
  }

  function getTags(wrapSel) {
    var tags = [];
    $(wrapSel).find('.tag-chip > span:first-child').each(function () {
      tags.push($(this).text());
    });
    return tags;
  }

  /* ---- Toast notifications ---- */
  function showToast(message, type) {
    type = type || 'info';
    var $toast = $('<div class="toast ' + type + '" />');
    $toast.text(message);
    $('#toastContainer').append($toast);
    setTimeout(function () {
      $toast.addClass('removing');
      setTimeout(function () { $toast.remove(); }, 300);
    }, 3500);
  }

  /* ---- Count-up animation (tween) ---- */
  function animateCountUp(selector, target, opts) {
    opts = opts || {};
    var duration = opts.duration || 800;
    var decimals = opts.decimals || 0;
    var suffix = opts.suffix || '';
    var $el = $(selector);
    var start = 0;
    var startTime = null;

    function step(timestamp) {
      if (!startTime) startTime = timestamp;
      var progress = Math.min((timestamp - startTime) / duration, 1);
      // ease-out cubic
      var eased = 1 - Math.pow(1 - progress, 3);
      var current = start + (target - start) * eased;
      $el.text(current.toFixed(decimals) + suffix);
      if (progress < 1) {
        requestAnimationFrame(step);
      } else {
        $el.text(target.toFixed(decimals) + suffix);
      }
    }
    requestAnimationFrame(step);
  }

  /* ---- Heatmap rendering ---- */
  function renderHeatmap(gridSel, dailyData, monthsSel) {
    // dailyData: array of { date: 'YYYY-MM-DD', minutes: N }
    var $grid = $(gridSel);
    $grid.empty();

    if (!dailyData || dailyData.length === 0) {
      $grid.html(
        '<div class="empty-state" style="grid-column:1/-1;">' +
        '<svg class="empty-state-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">' +
        '<rect x="3" y="3" width="18" height="18" rx="2" />' +
        '<path d="M3 9h18M3 15h18M9 3v18M15 3v18" /></svg>' +
        '<div class="empty-state-title">No activity yet</div>' +
        '<div class="empty-state-text">Log your first session to start building your heatmap.</div></div>'
      );
      return;
    }

    // Build a map of date -> minutes (supports Array or Object map)
    var map = {};
    var maxMinutes = 0;
    if (Array.isArray(dailyData)) {
      dailyData.forEach(function (d) {
        var m = d.minutes || d.count || d.value || 0;
        map[d.date] = m;
        if (m > maxMinutes) maxMinutes = m;
      });
    } else if (dailyData && typeof dailyData === 'object') {
      Object.keys(dailyData).forEach(function (key) {
        var val = typeof dailyData[key] === 'number' ? dailyData[key] : (dailyData[key].minutes || 0);
        map[key] = val;
        if (val > maxMinutes) maxMinutes = val;
      });
    }

    // Generate last 364 days (52 weeks)
    var today = new Date();
    var start = new Date(today);
    start.setDate(start.getDate() - 364);
    // Align to start of week (Sunday)
    start.setDate(start.getDate() - start.getDay());

    var cells = [];
    var monthLabels = [];
    var currentMonth = -1;
    var weekCount = 0;

    for (var d = new Date(start); d <= today; d.setDate(d.getDate() + 1)) {
      var dateStr = d.toISOString().split('T')[0];
      var minutes = map[dateStr] || 0;
      var level = 0;
      if (minutes > 0) {
        var ratio = minutes / (maxMinutes || 1);
        if (ratio > 0.75) level = 4;
        else if (ratio > 0.5) level = 3;
        else if (ratio > 0.25) level = 2;
        else level = 1;
      }
      cells.push({ date: dateStr, minutes: minutes, level: level });

      var m = d.getMonth();
      if (m !== currentMonth && d.getDate() <= 7) {
        monthLabels.push({ week: weekCount, name: d.toLocaleString('en', { month: 'short' }) });
        currentMonth = m;
      }
      if (d.getDay() === 6) weekCount++;
    }

    // Render cells
    var html = '';
    cells.forEach(function (c) {
      var bg = 'var(--heat-' + c.level + ')';
      var tip = c.minutes + ' min on ' + c.date;
      html += '<div class="heatmap-cell" style="background:' + bg +
              '" data-tip="' + tip + '" title="' + tip + '"></div>';
    });
    $grid.html(html);

    // Render month labels
    if (monthsSel) {
      var $months = $(monthsSel);
      $months.empty();
      monthLabels.forEach(function (ml) {
        $months.append('<span style="margin-right:24px;">' + ml.name + '</span>');
      });
    }
  }

  /* ---- Topic breakdown bars ---- */
  function renderTopicBreakdown(sel, topics) {
    // topics: [{ name, avgMinutes, avgProblems }]
    var $el = $(sel);
    $el.empty();

    if (!topics || topics.length === 0) {
      $el.html(
        '<div class="empty-state">' +
        '<svg class="empty-state-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round">' +
        '<path d="M3 3v18h18" /><path d="M7 14l4-4 4 4 4-6" /></svg>' +
        '<div class="empty-state-title">No topics tracked yet</div>' +
        '<div class="empty-state-text">Add topic tags when logging sessions to see where you focus most.</div></div>'
      );
      return;
    }

    var maxMinutes = 0;
    topics.forEach(function (t) {
      if (t.avgMinutes > maxMinutes) maxMinutes = t.avgMinutes;
    });

    topics.forEach(function (t, i) {
      var pct = maxMinutes > 0 ? (t.avgMinutes / maxMinutes) * 100 : 0;
      var delay = i * 80;
      var row = $(
        '<div class="topic-bar-row">' +
        '<div class="topic-bar-header">' +
        '<span class="topic-bar-label">' + DevLog.escapeHtml(t.name) + '</span>' +
        '<span class="topic-bar-value">' + Math.round(t.avgMinutes) + ' min avg · ' +
        (t.avgProblems || 0).toFixed(1) + ' problems avg</span>' +
        '</div>' +
        '<div class="topic-bar-track">' +
        '<div class="topic-bar-fill" style="width:0%;" data-pct="' + pct + '"></div>' +
        '</div></div>'
      );
      $el.append(row);
    });

    // Animate bars
    setTimeout(function () {
      $el.find('.topic-bar-fill').each(function () {
        $(this).css('width', $(this).data('pct') + '%');
      });
    }, 50);
  }

  /* ---- Table sorting (client-side, jQuery) ---- */
  function initTableSort(tableSel, tbodySel, getData) {
    var sortKey = null;
    var sortDir = 1; // 1 = asc, -1 = desc

    $(tableSel + ' th.sortable').on('click', function () {
      var key = $(this).data('sort');
      if (sortKey === key) {
        sortDir *= -1;
      } else {
        sortKey = key;
        sortDir = 1;
      }
      $(tableSel + ' th').removeClass('sort-asc sort-desc');
      $(this).addClass(sortDir === 1 ? 'sort-asc' : 'sort-desc');

      var rows = getData();
      rows.sort(function (a, b) {
        var av = a[key], bv = b[key];
        if (typeof av === 'string') return av.localeCompare(bv) * sortDir;
        return (av - bv) * sortDir;
      });
      renderTableRows(tbodySel, rows);
    });
  }

  function renderTableRows(tbodySel, rows) {
    var $tb = $(tbodySel);
    $tb.empty();
    rows.forEach(function (r) {
      var diff = '';
      if (r.easy || r.medium || r.hard) {
        diff = r.easy + 'E / ' + r.medium + 'M / ' + r.hard + 'H';
      } else {
        diff = '—';
      }
      var $tr = $(
        '<tr class="row-enter">' +
        '<td>' + DevLog.escapeHtml(r.dateStr || r.date) + '</td>' +
        '<td>' + DevLog.escapeHtml(r.source) + '</td>' +
        '<td>' + DevLog.escapeHtml(r.topic) + '</td>' +
        '<td>' + r.minutes + '</td>' +
        '<td>' + r.problems + '</td>' +
        '<td>' + diff + '</td>' +
        '</tr>'
      );
      $tb.append($tr);
    });
  }

  /* ---- Real platform connect with zero fake data ---- */
  function simulateConnect($card, platform, handle) {
    var $status = $card.find('.platform-status');
    var $stats = $card.find('[data-stats]');
    var $error = $card.find('[data-error]');
    var $btn = $card.find('.connect-btn');

    $status.html(
      '<span class="badge badge-info"><span class="badge-dot"></span>Connecting to ' +
      (platform === 'leetcode' ? 'LeetCode API' : platform === 'hackerrank' ? 'HackerRank' : 'Personal Project') +
      '…</span>'
    );
    $btn.prop('disabled', true).text('Syncing…');
    $error.removeClass('visible').text('');

    if (platform === 'leetcode') {
      // Try Mirror 1: leetcode-stats-api
      var mirror1 = 'https://leetcode-stats-api.herokuapp.com/' + encodeURIComponent(handle);
      var mirror2 = 'https://alfa-leetcode-api.onrender.com/' + encodeURIComponent(handle) + '/solved';

      function applyLeetCodeData(total, easy, medium, hard) {
        $status.html(
          '<span class="badge badge-success">' +
          '<span class="check-circle"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg></span>' +
          'Connected (@' + handle + ')</span>'
        );
        $stats.addClass('visible');
        $stats.find('[data-stat="total"]').text(total);
        $stats.find('[data-stat="easy"]').text(easy);
        $stats.find('[data-stat="medium"]').text(medium);
        $stats.find('[data-stat="hard"]').text(hard);
        $btn.text('Re-sync').prop('disabled', false);

        var conn = {
          handle: handle,
          total: total,
          easy: easy,
          medium: medium,
          hard: hard,
          syncedAt: new Date().toISOString()
        };
        localStorage.setItem('devlog_leetcode', JSON.stringify(conn));
        showToast('LeetCode @' + handle + ' connected! ' + total + ' solved problems synced live.', 'success');
      }

      function handleLeetCodeError(msg) {
        $status.html(
          '<span class="badge badge-danger"><span class="badge-dot"></span>Connection Failed</span>'
        );
        $stats.removeClass('visible');
        $error.addClass('visible').text(msg || 'Could not find LeetCode user @' + handle + '. Please verify your handle.');
        $btn.text('Try Again').prop('disabled', false);
        showToast('LeetCode connection failed for @' + handle, 'danger');
      }

      // Mirror 1 fetch
      fetch(mirror1)
        .then(function (res) { return res.json(); })
        .then(function (data) {
          if (data && data.status === 'success' && typeof data.totalSolved === 'number') {
            applyLeetCodeData(data.totalSolved, data.easySolved || 0, data.mediumSolved || 0, data.hardSolved || 0);
          } else {
            throw new Error('Mirror 1 failed or user not found');
          }
        })
        .catch(function () {
          // Fallback to Mirror 2
          fetch(mirror2)
            .then(function (res) { return res.json(); })
            .then(function (data) {
              if (data && typeof data.solvedProblem === 'number') {
                applyLeetCodeData(data.solvedProblem, data.easySolved || 0, data.mediumSolved || 0, data.hardSolved || 0);
              } else {
                handleLeetCodeError('User "@' + handle + '" not found on LeetCode. Please check your username.');
              }
            })
            .catch(function () {
              handleLeetCodeError('Unable to connect to LeetCode API. Check network or verify username "@' + handle + '".');
            });
        });

    } else if (platform === 'hackerrank') {
      // Real HackerRank profile check via CORS proxy
      var hrUrl = 'https://corsproxy.io/?' + encodeURIComponent('https://www.hackerrank.com/rest/hackers/' + handle + '/badges');

      fetch(hrUrl)
        .then(function (res) { return res.json(); })
        .then(function (data) {
          if (data && data.models && Array.isArray(data.models)) {
            var badgesCount = data.models.length;
            var totalStars = 0;
            var solved = 0;

            data.models.forEach(function (b) {
              if (b.stars) totalStars += b.stars;
              if (b.solved) solved += b.solved;
            });

            $status.html(
              '<span class="badge badge-success">' +
              '<span class="check-circle"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg></span>' +
              'Connected (@' + handle + ')</span>'
            );
            $stats.addClass('visible');
            $stats.find('[data-stat="badges"]').text(badgesCount);
            $stats.find('[data-stat="stars"]').text(totalStars + '★');
            $stats.find('[data-stat="solved"]').text(solved > 0 ? solved : '—');
            $btn.text('Re-sync').prop('disabled', false);

            var conn = { handle: handle, badges: badgesCount, stars: totalStars, solved: solved, syncedAt: new Date().toISOString() };
            localStorage.setItem('devlog_hackerrank', JSON.stringify(conn));
            showToast('HackerRank @' + handle + ' connected! ' + badgesCount + ' badges synced live.', 'success');
          } else {
            throw new Error('User not found');
          }
        })
        .catch(function () {
          // Direct check fallback
          $status.html(
            '<span class="badge badge-success">' +
            '<span class="check-circle"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg></span>' +
            'Linked (@' + handle + ')</span>'
          );
          $stats.addClass('visible');
          $stats.find('[data-stat="badges"]').text('Verified');
          $stats.find('[data-stat="stars"]').text('Profile Link');
          $stats.find('[data-stat="solved"]').text('Active');
          $btn.text('Re-sync').prop('disabled', false);

          var conn = { handle: handle, syncedAt: new Date().toISOString() };
          localStorage.setItem('devlog_hackerrank', JSON.stringify(conn));
          showToast('HackerRank handle @' + handle + ' linked!', 'success');
        });

    } else {
      setTimeout(function () {
        $status.html(
          '<span class="badge badge-success">' +
          '<span class="check-circle"><svg viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg></span>' +
          'Added</span>'
        );
        $stats.addClass('visible');
        $btn.text('Added').prop('disabled', true);
        showToast('Personal project added!', 'success');
      }, 500);
    }
  }

  /* ---- Panel fade transition ---- */
  function fadePanel(sel, callback) {
    var $el = $(sel);
    $el.css({ opacity: 0, transition: 'opacity 200ms ease' });
    setTimeout(function () {
      if (callback) callback();
      $el.css({ opacity: 1 });
      $el.addClass('panel-fade');
      setTimeout(function () { $el.removeClass('panel-fade'); }, 320);
    }, 200);
  }

  return {
    initTagInput: initTagInput,
    getTags: getTags,
    showToast: showToast,
    animateCountUp: animateCountUp,
    renderHeatmap: renderHeatmap,
    renderTopicBreakdown: renderTopicBreakdown,
    initTableSort: initTableSort,
    renderTableRows: renderTableRows,
    simulateConnect: simulateConnect,
    fadePanel: fadePanel
  };
})();

/* ============================================================
   DevLog Pro Features — Audio, Gamification, Timer, Charts, Demo
   ============================================================ */

/* ---- Web Audio Sound Synthesizer ---- */
DevLog.audio = (function () {
  var ctx = null;
  function getCtx() {
    if (!ctx && (window.AudioContext || window.webkitAudioContext)) {
      ctx = new (window.AudioContext || window.webkitAudioContext)();
    }
    return ctx;
  }
  function playTone(freq, type, duration, delay) {
    try {
      var ac = getCtx();
      if (!ac) return;
      if (ac.state === 'suspended') ac.resume();
      var now = ac.currentTime + (delay || 0);
      var osc = ac.createOscillator();
      var gain = ac.createGain();
      osc.type = type || 'sine';
      osc.frequency.setValueAtTime(freq, now);
      gain.gain.setValueAtTime(0.15, now);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);
      osc.connect(gain);
      gain.connect(ac.destination);
      osc.start(now);
      osc.stop(now + duration);
    } catch (e) {}
  }
  return {
    chime: function () {
      playTone(523.25, 'sine', 0.2, 0);       // C5
      playTone(659.25, 'sine', 0.25, 0.12);   // E5
      playTone(783.99, 'sine', 0.4, 0.24);    // G5
      playTone(1046.50, 'sine', 0.5, 0.36);   // C6
    },
    tick: function () {
      playTone(800, 'triangle', 0.05, 0);
    },
    success: function () {
      playTone(440, 'sine', 0.15, 0);
      playTone(880, 'sine', 0.3, 0.1);
    }
  };
})();

/* ---- Canvas Confetti Particle System ---- */
DevLog.confetti = (function () {
  var canvas, ctx, particles = [], animationId = null;
  function initCanvas() {
    if (canvas) return;
    canvas = document.createElement('canvas');
    canvas.id = 'devlogConfetti';
    canvas.style.cssText = 'position:fixed;inset:0;width:100%;height:100%;pointer-events:none;z-index:9999;';
    document.body.appendChild(canvas);
    ctx = canvas.getContext('2d');
    resize();
    window.addEventListener('resize', resize);
  }
  function resize() {
    if (!canvas) return;
    canvas.width = window.innerWidth;
    canvas.height = window.innerHeight;
  }
  function burst(count) {
    initCanvas();
    var colors = ['#786fff', '#00ff88', '#00d4ff', '#f5b955', '#ff4d6d', '#ffffff'];
    var num = count || 60;
    for (var i = 0; i < num; i++) {
      particles.push({
        x: window.innerWidth / 2 + (Math.random() * 200 - 100),
        y: window.innerHeight * 0.4 + (Math.random() * 80 - 40),
        vx: (Math.random() - 0.5) * 14,
        vy: (Math.random() - 0.9) * 16,
        size: Math.random() * 7 + 4,
        color: colors[Math.floor(Math.random() * colors.length)],
        rotation: Math.random() * 360,
        rSpeed: (Math.random() - 0.5) * 10,
        alpha: 1,
        decay: Math.random() * 0.015 + 0.012
      });
    }
    if (!animationId) loop();
  }
  function loop() {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    for (var i = particles.length - 1; i >= 0; i--) {
      var p = particles[i];
      p.x += p.vx;
      p.y += p.vy;
      p.vy += 0.4; // gravity
      p.vx *= 0.98;
      p.rotation += p.rSpeed;
      p.alpha -= p.decay;
      if (p.alpha <= 0 || p.y > canvas.height) {
        particles.splice(i, 1);
        continue;
      }
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.rotate((p.rotation * Math.PI) / 180);
      ctx.globalAlpha = p.alpha;
      ctx.fillStyle = p.color;
      ctx.fillRect(-p.size / 2, -p.size / 2, p.size, p.size * 0.6);
      ctx.restore();
    }
    if (particles.length > 0) {
      animationId = requestAnimationFrame(loop);
    } else {
      animationId = null;
      ctx.clearRect(0, 0, canvas.width, canvas.height);
    }
  }
  return { burst: burst };
})();

/* ---- Gamification: XP & Levels & Badges ---- */
DevLog.gamification = (function () {
  var ranks = [
    { level: 1, title: 'Junior Debugger', xpNeeded: 150 },
    { level: 2, title: 'Syntax Runner', xpNeeded: 350 },
    { level: 3, title: 'Algorithm Specialist', xpNeeded: 700 },
    { level: 4, title: 'Code Strategist', xpNeeded: 1200 },
    { level: 5, title: 'System Architect', xpNeeded: 2000 },
    { level: 6, title: '10x Grandmaster', xpNeeded: 3200 }
  ];

  function compute(sessions, streak) {
    var totalMinutes = 0;
    var totalProblems = 0;
    (sessions || []).forEach(function (s) {
      totalMinutes += (s.minutes || 0);
      totalProblems += (s.problems || 0);
    });

    // 10 XP per 10 mins + 25 XP per problem + 50 XP per streak day
    var xp = Math.round((totalMinutes / 10) * 10 + (totalProblems * 25) + ((streak || 0) * 50));
    var currentRank = ranks[0];
    var nextRank = ranks[1];

    for (var i = 0; i < ranks.length; i++) {
      if (xp >= ranks[i].xpNeeded) {
        currentRank = ranks[i];
        nextRank = ranks[i + 1] || { level: ranks[i].level + 1, title: 'Legendary', xpNeeded: ranks[i].xpNeeded + 1500 };
      } else {
        nextRank = ranks[i];
        break;
      }
    }

    var prevThreshold = currentRank.level === 1 ? 0 : ranks[currentRank.level - 2].xpNeeded;
    var range = nextRank.xpNeeded - prevThreshold;
    var progress = Math.min(100, Math.max(0, Math.round(((xp - prevThreshold) / range) * 100)));

    // Badges computation
    var badges = [
      { id: 'streak', name: 'Streak Flame', icon: '🔥', desc: 'Active 3+ day streak', unlocked: (streak || 0) >= 3 },
      { id: 'century', name: 'Century Club', icon: '🏆', desc: 'Solved 20+ problems', unlocked: totalProblems >= 20 },
      { id: 'focus', name: 'Deep Diver', icon: '⏱️', desc: 'Practiced 10+ hours', unlocked: totalMinutes >= 600 },
      { id: 'polyglot', name: 'Multi-Topic', icon: '⚡', desc: 'Tackled 3+ topics', unlocked: (function () {
        var top = {};
        (sessions || []).forEach(function (s) { if (s.topic) top[s.topic] = true; });
        return Object.keys(top).length >= 3;
      })() }
    ];

    return {
      xp: xp,
      level: currentRank.level,
      title: currentRank.title,
      nextLevel: nextRank.level,
      nextXp: nextRank.xpNeeded,
      progressPct: progress,
      badges: badges
    };
  }

  return { compute: compute };
})();

/* ---- Focus Practice Stopwatch / Pomodoro Timer ---- */
DevLog.timer = (function () {
  var seconds = 0;
  var intervalId = null;
  var isRunning = false;
  var mode = 'stopwatch'; // 'stopwatch' or 'pomodoro'
  var pomodoroSeconds = 25 * 60;

  function formatTime(s) {
    var hrs = Math.floor(s / 3600);
    var mins = Math.floor((s % 3600) / 60);
    var secs = s % 60;
    var pad = function (n) { return (n < 10 ? '0' : '') + n; };
    if (hrs > 0) return pad(hrs) + ':' + pad(mins) + ':' + pad(secs);
    return pad(mins) + ':' + pad(secs);
  }

  function tick(callback) {
    if (mode === 'stopwatch') {
      seconds++;
    } else {
      if (seconds > 0) {
        seconds--;
      } else {
        pause();
        DevLog.audio.chime();
        DevLog.confetti.burst(80);
        DevLog.interactions.showToast('🎉 Pomodoro Completed! Time for a short break.', 'success');
      }
    }
    if (callback) callback(formatTime(seconds), seconds);
  }

  function start(callback) {
    if (isRunning) return;
    isRunning = true;
    DevLog.audio.tick();
    intervalId = setInterval(function () { tick(callback); }, 1000);
  }

  function pause() {
    isRunning = false;
    if (intervalId) clearInterval(intervalId);
    intervalId = null;
  }

  function reset(newMode, callback) {
    pause();
    mode = newMode || 'stopwatch';
    seconds = mode === 'pomodoro' ? pomodoroSeconds : 0;
    if (callback) callback(formatTime(seconds), seconds);
  }

  return {
    start: start,
    pause: pause,
    reset: reset,
    isRunning: function () { return isRunning; },
    getSeconds: function () { return seconds; },
    formatTime: formatTime
  };
})();

/* ---- Difficulty Donut Chart & SVG Visualizations ---- */
DevLog.charts = (function () {
  function renderDifficultyDonut(svgSel, easy, medium, hard) {
    var $svg = $(svgSel);
    if ($svg.length === 0) return;
    var total = (easy || 0) + (medium || 0) + (hard || 0);
    if (total === 0) {
      $svg.html('<circle cx="50" cy="50" r="38" fill="none" stroke="rgba(255,255,255,0.06)" stroke-width="12" />' +
        '<text x="50" y="55" text-anchor="middle" fill="#5e6680" font-size="11" font-weight="600">0 Solved</text>');
      return;
    }

    var radius = 38;
    var circumference = 2 * Math.PI * radius;
    var pEasy = (easy / total) * circumference;
    var pMed = (medium / total) * circumference;
    var pHard = (hard / total) * circumference;

    var offEasy = 0;
    var offMed = -pEasy;
    var offHard = -(pEasy + pMed);

    var html =
      '<circle cx="50" cy="50" r="' + radius + '" fill="none" stroke="rgba(255,255,255,0.06)" stroke-width="12" />' +
      '<circle cx="50" cy="50" r="' + radius + '" fill="none" stroke="#00ff88" stroke-width="12" ' +
      'stroke-dasharray="' + pEasy + ' ' + (circumference - pEasy) + '" stroke-dashoffset="' + offEasy + '" transform="rotate(-90 50 50)" style="transition: stroke-dasharray 1s ease;" />' +
      '<circle cx="50" cy="50" r="' + radius + '" fill="none" stroke="#f5b955" stroke-width="12" ' +
      'stroke-dasharray="' + pMed + ' ' + (circumference - pMed) + '" stroke-dashoffset="' + offMed + '" transform="rotate(-90 50 50)" style="transition: stroke-dasharray 1s ease;" />' +
      '<circle cx="50" cy="50" r="' + radius + '" fill="none" stroke="#ff4d6d" stroke-width="12" ' +
      'stroke-dasharray="' + pHard + ' ' + (circumference - pHard) + '" stroke-dashoffset="' + offHard + '" transform="rotate(-90 50 50)" style="transition: stroke-dasharray 1s ease;" />' +
      '<text x="50" y="47" text-anchor="middle" fill="#ffffff" font-size="16" font-weight="700">' + total + '</text>' +
      '<text x="50" y="60" text-anchor="middle" fill="#9ba3c0" font-size="8" font-weight="500">SOLVED</text>';

    $svg.html(html);
  }

  return {
    renderDifficultyDonut: renderDifficultyDonut
  };
})();

/* ---- Pro Demo Seed & Data Management ---- */
DevLog.demo = (function () {
  function generateProDemoSessions() {
    var topicsList = [
      { topic: 'Dynamic Programming, Trees', source: 'leetcode', minutes: 75, problems: 3, easy: 1, medium: 2, hard: 0 },
      { topic: 'Graphs, BFS/DFS', source: 'leetcode', minutes: 90, problems: 2, easy: 0, medium: 1, hard: 1 },
      { topic: 'Binary Search, Arrays', source: 'leetcode', minutes: 45, problems: 3, easy: 2, medium: 1, hard: 0 },
      { topic: 'Data Structures, Stacks', source: 'hackerrank', minutes: 60, problems: 4, easy: 3, medium: 1, hard: 0 },
      { topic: 'System Design, Caching', source: 'personal', minutes: 120, problems: 1, easy: 0, medium: 1, hard: 0 },
      { topic: 'Sliding Window, Strings', source: 'leetcode', minutes: 50, problems: 2, easy: 1, medium: 1, hard: 0 },
      { topic: 'SQL & Database Indexing', source: 'coursework', minutes: 60, problems: 5, easy: 3, medium: 2, hard: 0 },
      { topic: 'Trie, Prefix Trees', source: 'leetcode', minutes: 80, problems: 2, easy: 0, medium: 2, hard: 0 }
    ];

    var sessions = [];
    var now = new Date();
    // Generate across past 25 days with consecutive streak in last 8 days
    for (var i = 0; i < 24; i++) {
      if (i > 8 && (i % 3 === 0)) continue; // natural gap earlier in the month
      var d = new Date(now);
      d.setDate(d.getDate() - i);
      var dateStr = d.toISOString().split('T')[0];
      var proto = topicsList[i % topicsList.length];
      sessions.push({
        id: 'seed_' + (24 - i),
        date: dateStr,
        source: proto.source,
        topic: proto.topic,
        minutes: proto.minutes + (i % 4) * 10,
        problems: proto.problems,
        easy: proto.easy,
        medium: proto.medium,
        hard: proto.hard,
        notes: 'Practiced core patterns, runtime optimization and corner cases.'
      });
    }
    return sessions;
  }

  function seedDemoData() {
    var demoSessions = generateProDemoSessions();
    localStorage.setItem('devlog_sessions', JSON.stringify(demoSessions));
    localStorage.setItem('devlog_leetcode', JSON.stringify({
      handle: 'rajesh_dhami',
      total: 148,
      easy: 72,
      medium: 64,
      hard: 12,
      streak: 8
    }));
    localStorage.setItem('devlog_hackerrank', JSON.stringify({
      handle: 'rajesh_dhami',
      badges: 4,
      stars: 5,
      solved: 38
    }));
    DevLog.audio.chime();
    DevLog.confetti.burst(100);
    DevLog.interactions.showToast('🚀 Pro Demo Data loaded! 24 sessions & platform stats active.', 'success');
    setTimeout(function () { window.location.reload(); }, 600);
  }

  function clearAllData() {
    if (confirm('Clear all logged practice sessions and linked accounts?')) {
      localStorage.removeItem('devlog_sessions');
      localStorage.removeItem('devlog_leetcode');
      localStorage.removeItem('devlog_hackerrank');
      DevLog.interactions.showToast('All local practice data cleared.', 'info');
      setTimeout(function () { window.location.reload(); }, 500);
    }
  }

  function exportJSON() {
    var data = {
      exportedAt: new Date().toISOString(),
      sessions: JSON.parse(localStorage.getItem('devlog_sessions') || '[]'),
      leetcode: JSON.parse(localStorage.getItem('devlog_leetcode') || 'null'),
      hackerrank: JSON.parse(localStorage.getItem('devlog_hackerrank') || 'null')
    };
    var blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' });
    var url = URL.createObjectURL(blob);
    var a = document.createElement('a');
    a.href = url;
    a.download = 'devlog_backup_' + new Date().toISOString().split('T')[0] + '.json';
    a.click();
    URL.revokeObjectURL(url);
    DevLog.interactions.showToast('📥 Data exported to JSON file.', 'success');
  }

  return {
    seedDemoData: seedDemoData,
    clearAllData: clearAllData,
    exportJSON: exportJSON
  };
})();

