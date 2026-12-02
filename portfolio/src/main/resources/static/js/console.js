/* Admin console. One script for all pages; the page is chosen by <body data-page="...">.
   All data comes from the REST APIs (/api/admin/**, /api/analytics). Nothing here is dummy data. */
(function () {
  'use strict';
  var page = document.body.getAttribute('data-page');
  var $ = function (s, r) { return (r || document).querySelector(s); };
  var $$ = function (s, r) { return Array.prototype.slice.call((r || document).querySelectorAll(s)); };
  var meta = function (n) { var m = document.querySelector('meta[name=' + n + ']'); return m ? m.getAttribute('content') : ''; };
  var CSRF = meta('csrf-token'), CSRF_HEADER = meta('csrf-header') || 'X-XSRF-TOKEN';

  function esc(s) { return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]; }); }
  function when(iso) { if (!iso) return '-'; var d = new Date(iso); return isNaN(d) ? '-' : d.toLocaleString(undefined, { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }); }
  function dateOnly(iso) { if (!iso) return '-'; var d = new Date(iso); return isNaN(d) ? '-' : d.toLocaleDateString(undefined, { day: '2-digit', month: 'short', year: 'numeric' }); }
  function dur(s) { s = Math.round(s || 0); return s >= 60 ? Math.floor(s / 60) + 'm ' + (s % 60) + 's' : s + 's'; }
  function size(b) { return b >= 1048576 ? (b / 1048576).toFixed(1) + ' MB' : Math.max(1, Math.round(b / 1024)) + ' KB'; }
  function get(o, p) { return p.split('.').reduce(function (a, k) { return a == null ? a : a[k]; }, o); }
  function fill(root, data) {
    $$('[data-k]', root).forEach(function (e) {
      var v = get(data, e.getAttribute('data-k')); if (v == null) v = 0;
      e.textContent = e.getAttribute('data-f') === 'dur' ? dur(v) : Number(v).toLocaleString();
    });
  }
  function toast(msg, bad) {
    var t = document.createElement('div'); t.className = 'cx-toast' + (bad ? ' err' : ''); t.textContent = msg; $('#toasts').appendChild(t);
    setTimeout(function () { t.remove(); }, 4200);
  }
  function showError(msg) { var e = $('[data-state=error]'); if (!e) { toast(msg, true); return; } e.textContent = msg; e.hidden = !msg; }

  /* ---------- HTTP ---------- */
  function send(method, url, data, isForm) {
    var h = { 'Accept': 'application/json' }, o = { method: method, credentials: 'same-origin', headers: h };
    if (method !== 'GET') h[CSRF_HEADER] = CSRF;
    if (data !== undefined && data !== null) { if (isForm) o.body = data; else { h['Content-Type'] = 'application/json'; o.body = JSON.stringify(data); } }
    return fetch(url, o);
  }
  /** Loads this page again and takes the fresh security token from it (the server also refreshes the cookie in that response). */
  function refreshToken() {
    return fetch(location.pathname, { credentials: 'same-origin', headers: { 'Accept': 'text/html' } }).then(function (r) { return r.text(); }).then(function (t) {
      var m = t.match(/<meta name="csrf-token" content="([^"]*)"/), n = t.match(/<meta name="csrf-header" content="([^"]*)"/);
      if (m && m[1]) { CSRF = m[1]; if (n && n[1]) CSRF_HEADER = n[1]; return true; }
      return false;
    }).catch(function () { return false; });
  }
  function api(method, url, data, isForm) {
    return send(method, url, data, isForm).then(function (r) {
      // 403 on a write usually means the security token is stale: get a new one and try once more.
      if (r.status === 403 && method !== 'GET') return refreshToken().then(function (ok) { return ok ? send(method, url, data, isForm) : r; });
      return r;
    }).then(function (r) {
      if (r.status === 401) { location.href = '/login'; throw new Error('Please sign in again.'); }
      if (r.status === 204) return null;
      return r.text().then(function (t) {
        var j = null; try { j = t ? JSON.parse(t) : null; } catch (e) { j = null; }
        if (!r.ok) {
          var msg = r.status === 403 ? 'The security check failed. Reload the page (Ctrl+F5) and try again. If it keeps happening, sign out and sign in again.' : (j && j.error) || 'Request failed (' + r.status + ').';
          var err = new Error(msg); err.fields = j && j.fields; err.status = r.status; throw err;
        }
        return j;
      });
    });
  }

  /* ---------- layout: mobile sidebar ---------- */
  (function () {
    var b = $('#burger'), s = $('#side'); if (!b || !s) return;
    var scrim = null;
    function set(open) {
      s.classList.toggle('open', open); b.setAttribute('aria-expanded', open ? 'true' : 'false');
      if (open && !scrim) { scrim = document.createElement('div'); scrim.className = 'cx-scrim'; scrim.onclick = function () { set(false); }; document.body.appendChild(scrim); }
      if (!open && scrim) { scrim.remove(); scrim = null; }
    }
    b.addEventListener('click', function () { set(!s.classList.contains('open')); });
    document.addEventListener('keydown', function (e) { if (e.key === 'Escape') set(false); });
  })();

  /* ---------- theme: dark (default) or light, remembered in this browser ---------- */
  (function () {
    var btn = $('#themeBtn'), root = document.documentElement;
    function paint() { if (btn) btn.innerHTML = root.getAttribute('data-theme') === 'light' ? '&#9790; Dark' : '&#9728; Light'; }
    paint();
    if (btn) btn.addEventListener('click', function () {
      var next = root.getAttribute('data-theme') === 'light' ? 'dark' : 'light';
      root.setAttribute('data-theme', next); try { localStorage.setItem('cx-theme', next); } catch (e) { /* private mode: still works for this visit */ }
      paint();
    });
  })();

  /* ---------- charts (SVG, hover tooltip, line or bar) ---------- */
  var COLORS = ['#5b8cff', '#22d3ee', '#a78bfa', '#34d399'];
  function shortLabel(l) { l = String(l); return /^\d{4}-\d{2}-\d{2}$/.test(l) ? l.slice(5) : l.replace('Week of ', 'Wk '); }
  function chart(el, labels, series, type) {
    if (!el) return;
    el._cfg = { labels: labels, series: series, type: type || el._cfg && el._cfg.type || 'bar' };
    draw(el);
    if (!el._wired) {
      el._wired = true;
      var move = function (ev) {
        var c = el._cfg, svg = el.querySelector('svg'); if (!svg || !c) return;
        var pt = ev.touches ? ev.touches[0] : ev, r = svg.getBoundingClientRect();
        var x = (pt.clientX - r.left) * c.geom.W / r.width, i = Math.floor((x - c.geom.l) / c.geom.gw);
        if (i < 0 || i >= c.labels.length) { hide(); return; }
        var tip = el.querySelector('.cx-tip');
        if (!tip) { tip = document.createElement('div'); tip.className = 'cx-tip'; el.appendChild(tip); }
        tip.innerHTML = '<b>' + esc(c.labels[i]) + '</b>' + c.series.map(function (s, j) { return '<div><span style="color:' + COLORS[j % 4] + '">&#9679;</span> ' + esc(s.name) + ': <b>' + Number(s.values[i]).toLocaleString() + '</b></div>'; }).join('');
        var er = el.getBoundingClientRect(), left = pt.clientX - er.left + 14;
        tip.style.left = Math.min(left, er.width - tip.offsetWidth - 4) + 'px'; tip.style.top = Math.max(0, pt.clientY - er.top - 20) + 'px';
      };
      var hide = function () { var t = el.querySelector('.cx-tip'); if (t) t.remove(); };
      el.addEventListener('mousemove', move); el.addEventListener('touchmove', move, { passive: true }); el.addEventListener('mouseleave', hide); el.addEventListener('touchend', hide);
    }
  }
  function draw(el) {
    var c = el._cfg, L = c.labels, S = c.series, max = 1;
    S.forEach(function (s) { s.values.forEach(function (v) { if (v > max) max = v; }); });
    if (!L.length || S.every(function (s) { return s.values.every(function (v) { return !v; }); })) { el.innerHTML = '<div class="cx-nodata">' + esc(el.getAttribute('data-empty') || 'No data yet.') + '</div>'; return; }
    max = Math.ceil(max / 4) * 4;
    var W = 720, H = 260, P = { l: 42, r: 10, t: 12, b: 30 }, iw = W - P.l - P.r, ih = H - P.t - P.b, n = L.length, gw = iw / n;
    c.geom = { W: W, l: P.l, gw: gw };
    var s = '<svg viewBox="0 0 ' + W + ' ' + H + '" role="img" aria-label="Chart">', i, j;
    for (i = 0; i <= 4; i++) { var y = P.t + ih * i / 4; s += '<line class="grid" x1="' + P.l + '" x2="' + (W - P.r) + '" y1="' + y + '" y2="' + y + '"/><text x="' + (P.l - 6) + '" y="' + (y + 4) + '" text-anchor="end">' + Math.round(max * (4 - i) / 4) + '</text>'; }
    var step = Math.max(1, Math.ceil(n / 8));
    L.forEach(function (l, k) { if (k % step === 0) s += '<text x="' + (P.l + k * gw + gw / 2) + '" y="' + (H - 8) + '" text-anchor="middle">' + esc(shortLabel(l)) + '</text>'; });
    var yOf = function (v) { return P.t + ih - v / max * ih; };
    if (c.type === 'bar') {
      var bw = Math.max(3, Math.min(28, gw / (S.length + 0.8)));
      S.forEach(function (st, k) {
        st.values.forEach(function (v, q) {
          var x = P.l + q * gw + (gw - bw * S.length) / 2 + k * bw, h = v / max * ih;
          s += '<rect class="bar" x="' + x + '" y="' + (P.t + ih - h) + '" width="' + bw + '" height="' + h + '" rx="3" fill="' + COLORS[k % 4] + '"/>';
        });
      });
    } else {
      S.forEach(function (st, k) {
        var pts = st.values.map(function (v, q) { return [P.l + q * gw + gw / 2, yOf(v)]; });
        var line = pts.map(function (p) { return p[0].toFixed(1) + ',' + p[1].toFixed(1); }).join(' ');
        s += '<polygon class="area" fill="' + COLORS[k % 4] + '" points="' + pts[0][0] + ',' + (P.t + ih) + ' ' + line + ' ' + pts[pts.length - 1][0] + ',' + (P.t + ih) + '"/>';
        s += '<polyline class="ln" stroke="' + COLORS[k % 4] + '" points="' + line + '"/>';
        if (n <= 40) pts.forEach(function (p) { s += '<circle cx="' + p[0].toFixed(1) + '" cy="' + p[1].toFixed(1) + '" r="3" fill="' + COLORS[k % 4] + '"/>'; });
      });
    }
    s += '</svg>';
    if (S.length > 1 || S[0].name) s += '<div class="cx-legend">' + S.map(function (st, k) { return '<span><i style="background:' + COLORS[k % 4] + '"></i>' + esc(st.name) + '</span>'; }).join('') + '</div>';
    el.innerHTML = s;
  }
  $$('.cx-seg').forEach(function (seg) {
    seg.addEventListener('click', function (e) {
      var b = e.target.closest('button[data-t]'); if (!b) return;
      $$('button', seg).forEach(function (x) { x.setAttribute('aria-pressed', x === b ? 'true' : 'false'); });
      var el = document.getElementById(seg.getAttribute('data-for'));
      if (el && el._cfg) { el._cfg.type = b.getAttribute('data-t'); draw(el); }
    });
  });
  function segType(id, fallback) { var b = $('.cx-seg[data-for=' + id + '] button[aria-pressed=true]'); return b ? b.getAttribute('data-t') : fallback; }

  /* ---------- dialog form ---------- */
  var dlg = $('#dlg'), dlgForm = $('#dlgForm');
  function fieldHtml(f, v) {
    var val = v == null ? '' : v, id = 'f_' + f.n, req = f.req ? ' required' : '', mx = f.max ? ' maxlength="' + f.max + '"' : '', lab = esc(f.l) + (f.req ? ' *' : '');
    if (f.t === 'textarea') return '<label class="full" style="grid-column:1/-1">' + lab + '<textarea id="' + id + '" name="' + f.n + '" rows="4"' + req + mx + '>' + esc(val) + '</textarea></label>';
    if (f.t === 'select') return '<label>' + lab + '<select id="' + id + '" name="' + f.n + '">' + f.opts.map(function (o) { return '<option value="' + esc(o[0]) + '"' + (String(o[0]) === String(val) ? ' selected' : '') + '>' + esc(o[1]) + '</option>'; }).join('') + '</select></label>';
    if (f.t === 'checkbox') return '<label class="cx-check" style="grid-column:1/-1"><input type="checkbox" id="' + id + '" name="' + f.n + '"' + (val ? ' checked' : '') + '> ' + esc(f.l) + '</label>';
    var type = f.t || 'text', ex = type === 'number' ? ' min="' + (f.min || 0) + '" max="' + (f.maxv || 9999) + '"' : '';
    return '<label' + (f.full ? ' style="grid-column:1/-1"' : '') + '>' + lab + '<input id="' + id + '" name="' + f.n + '" type="' + type + '"' + req + mx + ex + ' value="' + esc(val) + '"></label>';
  }
  function openForm(title, fields, values, submit) {
    $('#dlgTitle').textContent = title; $('#dlgErr').hidden = true;
    $('#dlgBody').innerHTML = '<div class="cx-cols">' + fields.map(function (f) { return fieldHtml(f, values ? values[f.n] : ''); }).join('') + '</div>';
    var cur = $('#f_current'), end = $('#f_endDate');
    if (cur && end) { var sync = function () { end.disabled = cur.checked; if (cur.checked) end.value = ''; }; cur.addEventListener('change', sync); sync(); }
    dlgForm.onsubmit = function (ev) {
      ev.preventDefault();
      if (!dlgForm.reportValidity()) return;
      var out = {};
      fields.forEach(function (f) {
        var el = dlgForm.elements[f.n], v;
        if (f.t === 'checkbox') v = el.checked;
        else if (f.t === 'number' || f.t === 'select' && f.num) v = el.value === '' ? null : parseInt(el.value, 10);
        else if (f.t === 'date') v = el.value === '' ? null : el.value;
        else v = el.value.trim();
        out[f.n] = v;
      });
      var btn = $('#dlgSave'); btn.disabled = true;
      submit(out).then(function () { dlg.close(); }).catch(function (e) {
        var msg = e.message || 'Could not save.'; if (e.fields) msg = Object.keys(e.fields).map(function (k) { return k + ' ' + e.fields[k]; }).join('. ');
        $('#dlgErr').textContent = msg; $('#dlgErr').hidden = false;
      }).then(function () { btn.disabled = false; });
    };
    if (!dlg.open) dlg.showModal();
    var first = $('input,textarea,select', $('#dlgBody')); if (first) first.focus();
  }
  if (dlg) { $('#dlgCancel').addEventListener('click', function () { dlg.close(); }); dlg.addEventListener('click', function (e) { if (e.target === dlg) dlg.close(); }); }

  /* ---------- resource pages (education, projects, skills, experience) ---------- */
  var HTTPS_NOTE = 'https://...';
  var RES = {
    education: {
      url: '/api/admin/education', noun: 'education', heads: ['Period', 'Qualification', 'Institution', 'Grade', 'Certificate', ''],
      fields: [
        { n: 'institution', l: 'Institution name', req: 1, max: 150, full: 1 }, { n: 'degree', l: 'Degree / qualification', req: 1, max: 120 }, { n: 'specialization', l: 'Course / specialization', max: 120 },
        { n: 'startYear', l: 'Start year', t: 'number', req: 1, min: 1950, maxv: 2100 }, { n: 'endYear', l: 'End year (blank = present)', t: 'number', min: 1950, maxv: 2100 },
        { n: 'grade', l: 'CGPA / percentage', max: 60, full: 1 }, { n: 'description', l: 'Description', t: 'textarea', max: 2000 }],
      cells: function (x) {
        return ['<b>' + x.startYear + ' &ndash; ' + (x.endYear || 'Present') + '</b>', '<b>' + esc(x.degree) + '</b>' + (x.specialization ? '<div class="cx-mute">' + esc(x.specialization) + '</div>' : ''), esc(x.institution), esc(x.grade || '-'),
          x.certificate ? '<span class="cx-tag ok">Uploaded</span><div class="cx-mute small">' + esc(x.certificate.fileName) + ' (' + size(x.certificate.sizeBytes) + ')</div>' : '<span class="cx-mute">None</span>'];
      },
      actions: function (x) {
        return (x.certificate ? '<a class="cx-btn ghost sm" target="_blank" rel="noopener" href="/api/admin/education/' + x.id + '/certificate">View</a><button class="cx-btn danger sm" data-act="rmcert" data-id="' + x.id + '" type="button">Remove file</button>' : '') +
          '<button class="cx-btn ghost sm" data-act="cert" data-id="' + x.id + '" type="button">' + (x.certificate ? 'Replace file' : 'Upload certificate') + '</button>';
      }
    },
    projects: {
      url: '/api/admin/projects', noun: 'project', heads: ['Project', 'Tech stack', 'Links', ''],
      fields: [{ n: 'title', l: 'Title', req: 1, max: 120, full: 1 }, { n: 'description', l: 'Description', t: 'textarea', max: 2000 }, { n: 'techStack', l: 'Tech stack (comma separated)', max: 250, full: 1 },
        { n: 'liveUrl', l: 'Live demo link (' + HTTPS_NOTE + ')', t: 'url', max: 255 }, { n: 'repoUrl', l: 'Source code link (' + HTTPS_NOTE + ')', t: 'url', max: 255 }],
      cells: function (x) {
        return ['<b>' + esc(x.title) + '</b>' + (x.description ? '<div class="cx-mute">' + esc(x.description.length > 140 ? x.description.slice(0, 140) + '...' : x.description) + '</div>' : ''),
          (x.techStack || '').split(/[,;]/).map(function (t) { return t.trim(); }).filter(Boolean).map(function (t) { return '<span class="cx-tag">' + esc(t) + '</span>'; }).join('') || '<span class="cx-mute">-</span>',
          (x.liveUrl ? '<a href="' + esc(x.liveUrl) + '" target="_blank" rel="noopener noreferrer">Live</a> ' : '') + (x.repoUrl ? '<a href="' + esc(x.repoUrl) + '" target="_blank" rel="noopener noreferrer">Code</a>' : '') || '<span class="cx-mute">-</span>'];
      }
    },
    skills: {
      url: '/api/admin/skills', noun: 'skill', heads: ['Skill', 'Category', 'Level', ''],
      fields: [{ n: 'name', l: 'Skill name', req: 1, max: 60 }, { n: 'category', l: 'Category (e.g. Backend, Database, Tools)', req: 1, max: 60 },
        { n: 'level', l: 'Level', t: 'select', num: 1, opts: [[1, '1 - Beginner'], [2, '2 - Basic'], [3, '3 - Intermediate'], [4, '4 - Advanced'], [5, '5 - Expert']] }],
      cells: function (x) { return ['<b>' + esc(x.name) + '</b>', '<span class="cx-tag">' + esc(x.category) + '</span>', '<span class="cx-dots" title="' + x.level + ' of 5">' + '&#9679;'.repeat(x.level) + '<span style="opacity:.25">' + '&#9679;'.repeat(5 - x.level) + '</span></span>']; }
    },
    experience: {
      url: '/api/admin/experience', noun: 'experience', heads: ['Period', 'Role', 'Company', ''],
      fields: [{ n: 'role', l: 'Role / title', req: 1, max: 120 }, { n: 'company', l: 'Company / organization', req: 1, max: 120 },
        { n: 'startDate', l: 'Start date', t: 'date', req: 1 }, { n: 'endDate', l: 'End date', t: 'date' }, { n: 'current', l: 'I currently work here', t: 'checkbox' },
        { n: 'description', l: 'Description', t: 'textarea', max: 2000 }],
      cells: function (x) {
        return ['<b>' + esc(dateOnly(x.startDate)) + ' &ndash; ' + (x.current || !x.endDate ? 'Present' : esc(dateOnly(x.endDate))) + '</b>',
          '<b>' + esc(x.role) + '</b>' + (x.description ? '<div class="cx-mute">' + esc(x.description.length > 140 ? x.description.slice(0, 140) + '...' : x.description) + '</div>' : ''), esc(x.company)];
      }
    }
  };
  function resourcePage(cfg) {
    var items = [], rows = $('#rows');
    $('#thead').innerHTML = '<tr>' + cfg.heads.map(function (h) { return '<th>' + esc(h) + '</th>'; }).join('') + '</tr>';
    function render() {
      if (!items.length) { rows.innerHTML = '<tr><td colspan="' + cfg.heads.length + '"><div class="cx-empty"><b>No ' + cfg.noun + ' records yet</b><p class="cx-mute">Click the Add button to create the first one.</p></div></td></tr>'; return; }
      rows.innerHTML = items.map(function (x) {
        return '<tr data-id="' + x.id + '">' + cfg.cells(x).map(function (c) { return '<td>' + c + '</td>'; }).join('') +
          '<td><div class="cx-actions">' + (cfg.actions ? cfg.actions(x) : '') + '<button class="cx-btn ghost sm" data-act="edit" data-id="' + x.id + '" type="button">Edit</button><button class="cx-btn danger sm" data-act="del" data-id="' + x.id + '" type="button">Delete</button></div></td></tr>';
      }).join('');
    }
    function load() { return api('GET', cfg.url).then(function (l) { items = l; render(); showError(''); }).catch(function (e) { showError(e.message); }); }
    function byId(id) { return items.filter(function (x) { return String(x.id) === String(id); })[0]; }
    function add() { openForm('Add ' + cfg.noun, cfg.fields, null, function (v) { return api('POST', cfg.url, v).then(function () { toast('Saved.'); return load(); }); }); }
    $('#addBtn').addEventListener('click', add);
    var picker = null;
    rows.addEventListener('click', function (ev) {
      var b = ev.target.closest('button[data-act]'); if (!b) return;
      var id = b.getAttribute('data-id'), act = b.getAttribute('data-act'), x = byId(id);
      if (act === 'edit') openForm('Edit ' + cfg.noun, cfg.fields, x, function (v) { return api('PUT', cfg.url + '/' + id, v).then(function () { toast('Saved.'); return load(); }); });
      else if (act === 'del') { if (confirm('Delete this ' + cfg.noun + ' record? This cannot be undone.')) api('DELETE', cfg.url + '/' + id).then(function () { toast('Deleted.'); return load(); }).catch(function (e) { toast(e.message, true); }); }
      else if (act === 'rmcert') { if (confirm('Remove the certificate file?')) api('DELETE', cfg.url + '/' + id + '/certificate').then(function () { toast('Certificate removed.'); return load(); }).catch(function (e) { toast(e.message, true); }); }
      else if (act === 'cert') {
        if (!picker) { picker = document.createElement('input'); picker.type = 'file'; picker.accept = 'application/pdf,image/png,image/jpeg,.pdf,.png,.jpg,.jpeg'; picker.hidden = true; document.body.appendChild(picker); }
        picker.value = ''; picker.onchange = function () {
          var f = picker.files[0]; if (!f) return;
          if (f.size > 5 * 1024 * 1024) { toast('The certificate must be 5 MB or smaller.', true); return; }
          var fd = new FormData(); fd.append('file', f);
          api('POST', cfg.url + '/' + id + '/certificate', fd, true).then(function () { toast('Certificate uploaded.'); return load(); }).catch(function (e) { toast(e.message, true); });
        }; picker.click();
      }
    });
    load().then(function () { if (/[?&]new=1/.test(location.search)) add(); });
  }

  /* ---------- overview ---------- */
  function overviewPage() {
    api('GET', '/api/admin/overview').then(function (d) {
      fill(document, d);
      if (d.cards.unreadMessages > 0) { var dot = $('#navUnread'); if (dot) dot.hidden = false; }
      $('#recentVisitors').innerHTML = d.recentVisitors.length ? d.recentVisitors.map(function (v) {
        return '<tr><td><b>' + esc(v.visitor) + '</b></td><td>' + esc(when(v.lastSeen)) + '</td><td>' + v.pageViews + '</td><td><span class="cx-tag' + (v.returning ? ' ok' : '') + '">' + (v.returning ? 'Returning' : 'New') + '</span></td></tr>';
      }).join('') : '<tr><td colspan="4" class="cx-mute">No visitors yet. Visits are counted once your portfolio is published and visitors allow analytics.</td></tr>';
      $('#recentMessages').innerHTML = d.recentMessages.length ? d.recentMessages.map(function (m) {
        return '<li><b>' + esc(m.name) + (m.status === 'UNREAD' ? ' <span class="cx-tag warn">New</span>' : '') + '</b><span class="cx-mute small">' + esc(m.email) + ' &middot; ' + esc(when(m.createdAt)) + '</span><p>' + esc(m.message) + '</p></li>';
      }).join('') : '<li class="cx-mute">No messages yet.</li>';
      $('#activities').innerHTML = d.activities.length ? d.activities.map(function (a) { return '<li><time>' + esc(when(a.at)) + '</time><span>' + esc(a.text) + '</span></li>'; }).join('') : '<li class="cx-mute">No activity yet.</li>';
      chart($('#ch-monthly'), d.monthly.map(function (m) { return m.label; }), [{ name: 'Page views', values: d.monthly.map(function (m) { return m.pageViews; }) }, { name: 'Unique visitors', values: d.monthly.map(function (m) { return m.unique; }) }], 'bar');
    }).catch(function (e) { showError(e.message); });
  }

  /* ---------- analytics ---------- */
  function analyticsPage() {
    var preset = '7d';
    function load() {
      var q = 'preset=' + preset; if (preset === 'custom') q += '&from=' + encodeURIComponent($('#from').value) + '&to=' + encodeURIComponent($('#to').value);
      api('GET', '/api/analytics?' + q).then(function (d) {
        showError(''); fill(document, d); $('#rangeLbl').textContent = d.range.from + ' to ' + d.range.to;
        chart($('#ch-daily'), d.daily.labels, [{ name: 'Page views', values: d.daily.pageViews }, { name: 'Unique visitors', values: d.daily.unique }], segType('ch-daily', 'line'));
        chart($('#ch-weekly'), d.weekly.labels, [{ name: 'Page views', values: d.weekly.pageViews }, { name: 'Unique visitors', values: d.weekly.unique }], segType('ch-weekly', 'bar'));
        chart($('#ch-trend'), d.daily.labels, [{ name: 'Unique visitors', values: d.daily.unique }], 'line');
        chart($('#ch-clicks'), ['Email', 'LinkedIn', 'GitHub', 'Resume'], [{ name: 'Clicks', values: [d.clicks.EMAIL_CLICK, d.clicks.LINKEDIN_CLICK, d.clicks.GITHUB_CLICK, d.clicks.RESUME_DOWNLOAD] }], 'bar');
        var keys = Object.keys(d.sections).sort(function (a, b) { return d.sections[b] - d.sections[a]; });
        $('#sectionRows').innerHTML = keys.length ? keys.map(function (k) { return '<tr><td>' + esc(k.charAt(0) + k.slice(1).toLowerCase().replace('_', ' ')) + '</td><td>' + d.sections[k] + '</td></tr>'; }).join('') : '<tr><td colspan="2" class="cx-mute">No section views yet.</td></tr>';
      }).catch(function (e) { showError(e.message); });
    }
    api('GET', '/api/admin/stats/series').then(function (s) {
      chart($('#ch-monthly'), s.monthly.map(function (m) { return m.label; }), [{ name: 'Page views', values: s.monthly.map(function (m) { return m.pageViews; }) }, { name: 'Unique visitors', values: s.monthly.map(function (m) { return m.unique; }) }], segType('ch-monthly', 'bar'));
      chart($('#ch-yearly'), s.yearly.map(function (m) { return m.label; }), [{ name: 'Page views', values: s.yearly.map(function (m) { return m.pageViews; }) }, { name: 'Unique visitors', values: s.yearly.map(function (m) { return m.unique; }) }], segType('ch-yearly', 'bar'));
    }).catch(function (e) { showError(e.message); });
    var iso = function (d) { return d.toISOString().slice(0, 10); }, now = new Date();
    $('#to').value = iso(now); $('#from').value = iso(new Date(now.getTime() - 6 * 864e5));
    $$('[data-preset]').forEach(function (b) {
      b.addEventListener('click', function () {
        preset = b.getAttribute('data-preset'); $$('[data-preset]').forEach(function (x) { x.setAttribute('aria-pressed', x === b ? 'true' : 'false'); });
        $('#customBox').hidden = preset !== 'custom'; if (preset !== 'custom') load();
      });
    });
    $('#apply').addEventListener('click', load); load();
  }

  /* ---------- profile views ---------- */
  function profileViewsPage() {
    var iso = function (d) { return d.toISOString().slice(0, 10); };
    function load() {
      api('GET', '/api/admin/profile-views?from=' + encodeURIComponent($('#from').value) + '&to=' + encodeURIComponent($('#to').value)).then(function (d) {
        showError(''); fill(document, d);
        $('#visitorRows').innerHTML = d.visitors.length ? d.visitors.map(function (v) {
          return '<tr><td><b>' + esc(v.visitor) + '</b></td><td>' + esc(when(v.firstSeen)) + '</td><td>' + esc(when(v.lastSeen)) + '</td><td>' + v.pageViews + '</td><td>' + v.visits + '</td><td>' + (v.avgSeconds ? dur(v.avgSeconds) : '-') + '</td><td><span class="cx-tag' + (v.returning ? ' ok' : '') + '">' + (v.returning ? 'Returning' : 'New') + '</span></td></tr>';
        }).join('') : '<tr><td colspan="7" class="cx-mute">No visitors recorded yet.</td></tr>';
        $('#dayRows').innerHTML = d.daily.slice().reverse().map(function (r) { return '<tr><td>' + esc(r.date) + '</td><td>' + r.pageViews + '</td><td>' + r.unique + '</td><td>' + (r.avgSeconds ? dur(r.avgSeconds) : '-') + '</td></tr>'; }).join('');
        chart($('#ch-daily'), d.daily.map(function (r) { return r.date; }), [{ name: 'Page views', values: d.daily.map(function (r) { return r.pageViews; }) }, { name: 'Unique visitors', values: d.daily.map(function (r) { return r.unique; }) }], segType('ch-daily', 'bar'));
      }).catch(function (e) { showError(e.message); });
    }
    function days(n) { var now = new Date(); $('#to').value = iso(now); $('#from').value = iso(new Date(now.getTime() - (n - 1) * 864e5)); }
    days(30);
    $$('[data-days]').forEach(function (b) { b.addEventListener('click', function () { $$('[data-days]').forEach(function (x) { x.setAttribute('aria-pressed', x === b ? 'true' : 'false'); }); days(parseInt(b.getAttribute('data-days'), 10)); load(); }); });
    $('#apply').addEventListener('click', load); load();
  }

  /* ---------- resume ---------- */
  function resumePage() {
    var input = $('#file'), drop = $('#drop');
    function show(m) {
      $('#resumeEmpty').hidden = m.exists; $('#resumeInfo').hidden = !m.exists; $('#del').hidden = !m.exists; $('#dl').hidden = !m.exists;
      $('#dropTitle').textContent = m.exists ? 'Replace resume' : 'Upload resume';
      if (m.exists) {
        $('#rName').textContent = m.fileName; $('#rVersion').textContent = 'v' + m.version; $('#rDate').textContent = when(m.uploadedAt); $('#rSize').textContent = size(m.sizeBytes);
        var l = $('#rLink'); l.href = m.publicUrl; l.textContent = location.origin + m.publicUrl;
        $('#dl').href = '/api/admin/resume/file?download=true';
        $('#preview').innerHTML = '<iframe title="Resume preview" src="/api/admin/resume/file?v=' + m.version + '-' + encodeURIComponent(m.uploadedAt) + '"></iframe>';
      } else $('#preview').innerHTML = '<p class="cx-mute">Nothing to preview.</p>';
    }
    function upload(f) {
      if (!f) return;
      if (!/\.pdf$/i.test(f.name)) { toast('Only PDF files are accepted.', true); return; }
      if (f.size > 5 * 1024 * 1024) { toast('The resume must be 5 MB or smaller.', true); return; }
      var fd = new FormData(); fd.append('file', f);
      api('POST', '/api/admin/resume', fd, true).then(function (m) { show(m); toast('Resume saved as version ' + m.version + '.'); }).catch(function (e) { toast(e.message, true); });
    }
    drop.addEventListener('click', function () { input.value = ''; input.click(); });
    drop.addEventListener('keydown', function (e) { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); input.click(); } });
    input.addEventListener('change', function () { upload(input.files[0]); });
    ['dragenter', 'dragover'].forEach(function (n) { drop.addEventListener(n, function (e) { e.preventDefault(); drop.classList.add('over'); }); });
    ['dragleave', 'drop'].forEach(function (n) { drop.addEventListener(n, function (e) { e.preventDefault(); drop.classList.remove('over'); }); });
    drop.addEventListener('drop', function (e) { upload(e.dataTransfer.files[0]); });
    $('#del').addEventListener('click', function () {
      if (confirm('Delete the uploaded resume? The Download resume button will use your external resume link, or disappear if you have none.')) api('DELETE', '/api/admin/resume').then(function () { show({ exists: false }); toast('Resume deleted.'); }).catch(function (e) { toast(e.message, true); });
    });
    api('GET', '/api/admin/resume').then(show).catch(function (e) { showError(e.message); });
  }

  /* ---------- messages ---------- */
  function messagesPage() {
    var list = [], box = $('#msgList');
    function render() {
      var unread = list.filter(function (m) { return m.status === 'UNREAD'; }).length; $('#unreadPill').textContent = unread + ' unread';
      if (!list.length) { box.innerHTML = '<div class="cx-card cx-empty"><b>No messages yet</b><p class="cx-mute">Messages appear here when visitors use the contact form on your public portfolio.</p></div>'; return; }
      box.innerHTML = list.map(function (m) {
        var href = 'mailto:' + encodeURIComponent(m.email).replace('%40', '@') + '?subject=' + encodeURIComponent('Re: your message') + '&body=' + encodeURIComponent('Hi ' + m.name + ',\n\n');
        return '<article class="cx-card cx-msg' + (m.status === 'UNREAD' ? ' unread' : '') + '"><header><div><b>' + esc(m.name) + '</b> <span class="cx-mute">' + esc(m.email) + '</span></div><div><span class="cx-tag' + (m.status === 'UNREAD' ? ' warn' : '') + '">' + m.status + '</span> <span class="cx-mute small">' + esc(when(m.createdAt)) + '</span></div></header><p>' + esc(m.message) + '</p>' +
          '<div class="cx-actions left"><a class="cx-btn sm" href="' + href + '">Reply by email</a><button class="cx-btn ghost sm" data-act="toggle" data-id="' + m.id + '" type="button">' + (m.status === 'READ' ? 'Mark as unread' : 'Mark as read') + '</button><button class="cx-btn danger sm" data-act="del" data-id="' + m.id + '" type="button">Delete</button></div></article>';
      }).join('');
      var dot = $('#navUnread'); if (dot) dot.hidden = unread === 0;
    }
    function load() { return api('GET', '/api/admin/messages').then(function (l) { list = l; render(); showError(''); }).catch(function (e) { showError(e.message); }); }
    box.addEventListener('click', function (ev) {
      var b = ev.target.closest('button[data-act]'); if (!b) return;
      var id = b.getAttribute('data-id'), m = list.filter(function (x) { return String(x.id) === id; })[0];
      if (b.getAttribute('data-act') === 'toggle') api('PUT', '/api/admin/messages/' + id + '/status', { status: m.status === 'READ' ? 'UNREAD' : 'READ' }).then(load).catch(function (e) { toast(e.message, true); });
      else if (confirm('Delete this message permanently?')) api('DELETE', '/api/admin/messages/' + id).then(function () { toast('Message deleted.'); return load(); }).catch(function (e) { toast(e.message, true); });
    });
    load();
  }

  /* ---------- settings ---------- */
  function settingsPage() {
    var f = $('#settingsForm');
    api('GET', '/api/admin/settings').then(function (s) {
      ['accountName', 'title', 'slug', 'headline', 'summary', 'photoUrl', 'resumeUrl', 'contactEmail', 'linkedinUrl', 'githubUrl'].forEach(function (k) { f.elements[k].value = s[k] || ''; });
      f.elements.template.innerHTML = s.templates.map(function (t) { return '<option value="' + esc(t) + '"' + (t === s.template ? ' selected' : '') + '>' + esc(t.charAt(0).toUpperCase() + t.slice(1)) + '</option>'; }).join('');
      f.elements.published.checked = s.published; $('#sEmail').textContent = s.email; $('#sRole').textContent = s.role.toLowerCase();
    }).catch(function (e) { showError(e.message); });
    f.addEventListener('submit', function (ev) {
      ev.preventDefault(); var err = $('#formErr'); err.hidden = true;
      if (!f.reportValidity()) return;
      var body = {}; ['accountName', 'title', 'slug', 'headline', 'summary', 'photoUrl', 'resumeUrl', 'contactEmail', 'linkedinUrl', 'githubUrl', 'template'].forEach(function (k) { body[k] = f.elements[k].value.trim(); });
      body.published = f.elements.published.checked;
      api('PUT', '/api/admin/settings', body).then(function (s) { f.elements.slug.value = s.slug; toast('Settings saved.'); })
        .catch(function (e) { var m = e.message; if (e.fields) m = Object.keys(e.fields).map(function (k) { return k + ' ' + e.fields[k]; }).join('. '); err.textContent = m; err.hidden = false; });
    });
  }

  /* ---------- start ---------- */
  if (RES[page]) resourcePage(RES[page]);
  else if (page === 'overview') overviewPage();
  else if (page === 'analytics') analyticsPage();
  else if (page === 'profile-views') profileViewsPage();
  else if (page === 'resume') resumePage();
  else if (page === 'messages') messagesPage();
  else if (page === 'settings') settingsPage();
})();
