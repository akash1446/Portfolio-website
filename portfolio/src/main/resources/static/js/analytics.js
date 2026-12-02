(function () {
  var root = document.getElementById('an'); if (!root) return;
  var $ = function (s) { return root.querySelector(s); }, $$ = function (s) { return root.querySelectorAll(s); };
  var preset = '7d';
  var NAMES = { ABOUT: 'About', SKILLS: 'Skills', EXPERIENCE: 'Experience', INTERNSHIP: 'Internship', EDUCATION: 'Education', PROJECTS: 'Projects', CERTIFICATIONS: 'Certifications', ACHIEVEMENTS: 'Achievements', SERVICES: 'Services', SOCIAL: 'Social links', CONTACT: 'Contact', CONTACT_FORM: 'Contact form' };
  function esc(s) { return String(s).replace(/[&<>"]/g, function (c) { return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]; }); }
  function dur(s) { return s >= 60 ? Math.floor(s / 60) + 'm ' + (s % 60) + 's' : s + 's'; }
  function get(o, p) { return p.split('.').reduce(function (a, k) { return a == null ? a : a[k]; }, o); }
  function show(st, msg) {
    $$('[data-state]').forEach(function (e) { e.hidden = e.getAttribute('data-state') !== st; });
    if (st === 'error') $('[data-state=error]').textContent = msg;
  }
  function short(l) { return /^\d{4}-\d{2}-\d{2}$/.test(l) ? l.slice(5) : l.replace('Week of ', 'Wk '); }
  function frame(el, labels, max, body) {
    var W = 640, H = 220, P = { l: 34, r: 8, t: 10, b: 26 }, s = '<svg class="chart" viewBox="0 0 ' + W + ' ' + H + '" role="img">';
    for (var i = 0; i <= 4; i++) { var y = P.t + (H - P.t - P.b) * i / 4; s += '<line x1="' + P.l + '" x2="' + (W - P.r) + '" y1="' + y + '" y2="' + y + '"/><text x="' + (P.l - 4) + '" y="' + (y + 3) + '" text-anchor="end">' + Math.round(max * (4 - i) / 4) + '</text>'; }
    var step = Math.ceil(labels.length / 8), n = Math.max(labels.length, 1), gw = (W - P.l - P.r) / n;
    labels.forEach(function (l, k) { if (k % step === 0) s += '<text x="' + (P.l + k * gw + gw / 2) + '" y="' + (H - 8) + '" text-anchor="middle">' + esc(short(l)) + '</text>'; });
    el.innerHTML = s + body(P, W, H, gw) + '</svg>' + legend(el);
  }
  var legends = {};
  function legend(el) { return legends[el.id] || ''; }
  function bars(el, labels, sets) {
    var max = Math.max.apply(null, [1].concat.apply([], sets.map(function (s) { return s.v; })));
    legends[el.id] = '<div class="legend">' + sets.map(function (s, j) { return '<span><i class="c' + j + '"></i>' + esc(s.n) + '</span>'; }).join('') + '</div>';
    frame(el, labels, max, function (P, W, H, gw) {
      var out = '', bw = Math.max(2, Math.min(26, gw / (sets.length + 0.6)));
      labels.forEach(function (l, i) { sets.forEach(function (st, j) {
        var h = st.v[i] / max * (H - P.t - P.b), x = P.l + i * gw + (gw - bw * sets.length) / 2 + j * bw;
        out += '<rect class="c' + j + '" x="' + x + '" y="' + (H - P.b - h) + '" width="' + bw + '" height="' + h + '"><title>' + esc(l) + ' - ' + esc(st.n) + ': ' + st.v[i] + '</title></rect>';
      }); });
      return out;
    });
  }
  function line(el, labels, st) {
    var max = Math.max.apply(null, [1].concat(st.v));
    legends[el.id] = '<div class="legend"><span><i class="c0"></i>' + esc(st.n) + '</span></div>';
    frame(el, labels, max, function (P, W, H, gw) {
      var pts = st.v.map(function (v, i) { return (P.l + i * gw + gw / 2) + ',' + (H - P.b - v / max * (H - P.t - P.b)); });
      return '<polyline class="l0" points="' + pts.join(' ') + '"/>' + st.v.map(function (v, i) { var p = pts[i].split(','); return '<circle class="c0" cx="' + p[0] + '" cy="' + p[1] + '" r="3"><title>' + esc(labels[i]) + ': ' + v + '</title></circle>'; }).join('');
    });
  }
  function render(d) {
    if (d.empty) { show('empty'); return; }
    show('data');
    $$('[data-k]').forEach(function (e) { var v = get(d, e.getAttribute('data-k')), f = e.getAttribute('data-f'); e.textContent = f === 'dur' ? dur(v) : f === 'pct' ? v + '%' : v; });
    $('#range').textContent = d.range.from + ' to ' + d.range.to;
    var dl = d.daily.labels;
    bars($('#ch-daily'), dl, [{ n: 'Page views', v: d.daily.pageViews }, { n: 'Unique visitors', v: d.daily.unique }]);
    bars($('#ch-weekly'), d.weekly.labels, [{ n: 'Page views', v: d.weekly.pageViews }, { n: 'Unique visitors', v: d.weekly.unique }]);
    bars($('#ch-monthly'), d.monthly.labels, [{ n: 'Page views', v: d.monthly.pageViews }, { n: 'Unique visitors', v: d.monthly.unique }]);
    bars($('#ch-contact'), dl, [{ n: 'Sent', v: d.daily.contactSuccess }, { n: 'Failed or blocked', v: d.daily.contactFailed }]);
    bars($('#ch-clicks'), ['Email', 'LinkedIn', 'GitHub', 'Resume'], [{ n: 'Clicks', v: [d.clicks.EMAIL_CLICK, d.clicks.LINKEDIN_CLICK, d.clicks.GITHUB_CLICK, d.clicks.RESUME_DOWNLOAD] }]);
    line($('#ch-time'), dl, { n: 'Average time on page (seconds)', v: d.daily.avgDuration });
    line($('#ch-secviews'), dl, { n: 'Section views', v: d.daily.sectionViews });
    var keys = Object.keys(d.sections).sort(function (a, b) { return d.sections[b] - d.sections[a]; });
    $('#sectionRows').innerHTML = keys.length ? keys.map(function (k) { return '<tr><td>' + esc(NAMES[k] || k) + '</td><td>' + d.sections[k] + '</td></tr>'; }).join('') : '<tr><td colspan="2" class="mute">No section views yet.</td></tr>';
  }
  function load() {
    show('loading');
    var q = 'preset=' + preset;
    if (preset === 'custom') q += '&from=' + encodeURIComponent($('#from').value) + '&to=' + encodeURIComponent($('#to').value);
    fetch('/api/analytics?' + q, { credentials: 'same-origin' }).then(function (r) {
      if (r.status === 401) { location.href = '/login'; return null; }
      if (r.status === 400) return r.json().then(function (j) { throw new Error(j.error || 'Invalid range.'); });
      if (!r.ok) throw new Error('Could not load analytics (error ' + r.status + ').');
      return r.json();
    }).then(function (d) { if (d) render(d); }).catch(function (e) { show('error', e.message || 'Could not load analytics.'); });
  }
  var iso = function (dt) { return dt.toISOString().slice(0, 10); }, now = new Date();
  $('#to').value = iso(now); $('#from').value = iso(new Date(now.getTime() - 6 * 864e5));
  $$('[data-preset]').forEach(function (b) {
    b.addEventListener('click', function () {
      preset = b.getAttribute('data-preset');
      $$('[data-preset]').forEach(function (x) { x.setAttribute('aria-pressed', x === b ? 'true' : 'false'); });
      $('#customBox').hidden = preset !== 'custom';
      if (preset !== 'custom') load();
    });
  });
  $('#apply').addEventListener('click', load);
  load();
})();
