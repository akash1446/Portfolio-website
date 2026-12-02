(function () {
  var reduce = window.matchMedia && matchMedia('(prefers-reduced-motion: reduce)').matches;
  // animated particles
  var c = document.getElementById('fxBg');
  if (c && !reduce) {
    var x = c.getContext('2d'), w, h, dots = [], N = 60;
    function size() { w = c.width = innerWidth; h = c.height = innerHeight; }
    size(); addEventListener('resize', size);
    for (var i = 0; i < N; i++) dots.push({ x: Math.random() * innerWidth, y: Math.random() * innerHeight, vx: (Math.random() - .5) * .35, vy: (Math.random() - .5) * .35 });
    (function tick() {
      if (!document.hidden) {
        x.clearRect(0, 0, w, h);
        dots.forEach(function (d, i) {
          d.x += d.vx; d.y += d.vy; if (d.x < 0 || d.x > w) d.vx *= -1; if (d.y < 0 || d.y > h) d.vy *= -1;
          x.fillStyle = 'rgba(170,150,255,.7)'; x.beginPath(); x.arc(d.x, d.y, 1.6, 0, 6.3); x.fill();
          for (var j = i + 1; j < N; j++) { var e = dots[j], dx = d.x - e.x, dy = d.y - e.y, q = dx * dx + dy * dy;
            if (q < 14000) { x.strokeStyle = 'rgba(140,120,255,' + (0.18 * (1 - q / 14000)) + ')'; x.beginPath(); x.moveTo(d.x, d.y); x.lineTo(e.x, e.y); x.stroke(); } }
        });
      }
      requestAnimationFrame(tick);
    })();
  }
  // typing intro
  var t = document.getElementById('typed');
  if (t) {
    var words = (t.getAttribute('data-words') || '').split('|').filter(Boolean);
    if (words.length) {
      if (reduce) t.textContent = words[0];
      else { var wi = 0, ci = 0, del = false;
        (function step() {
          var wd = words[wi]; t.textContent = wd.slice(0, ci);
          if (!del && ci === wd.length) { del = words.length > 1; setTimeout(step, del ? 1400 : 100000); return; }
          if (del && ci === 0) { del = false; wi = (wi + 1) % words.length; }
          ci += del ? -1 : 1; setTimeout(step, del ? 35 : 80);
        })(); }
    }
  }
  // animated counters
  var counts = document.querySelectorAll('.count');
  function run(el) {
    var to = parseInt(el.getAttribute('data-to'), 10) || 0; if (reduce || to < 2) { el.textContent = to; return; }
    var t0 = null; (function f(ts) { if (!t0) t0 = ts; var k = Math.min(1, (ts - t0) / 1100); el.textContent = Math.round(to * k); if (k < 1) requestAnimationFrame(f); })(performance.now());
  }
  if ('IntersectionObserver' in window) {
    var io = new IntersectionObserver(function (es) { es.forEach(function (e) { if (e.isIntersecting) { run(e.target); io.unobserve(e.target); } }); }, { threshold: .5 });
    counts.forEach(function (el) { io.observe(el); });
  } else counts.forEach(run);
  // live GitHub data (public API, nothing invented)
  var g = document.getElementById('github');
  if (g) {
    var u = g.getAttribute('data-user'), st = document.getElementById('ghStatus'), stats = document.getElementById('ghStats'), repos = document.getElementById('ghRepos');
    function el(tag, cls, txt) { var n = document.createElement(tag); if (cls) n.className = cls; if (txt != null) n.textContent = txt; return n; }
    Promise.all([fetch('https://api.github.com/users/' + encodeURIComponent(u)), fetch('https://api.github.com/users/' + encodeURIComponent(u) + '/repos?sort=updated&per_page=6')])
      .then(function (rs) { if (!rs[0].ok || !rs[1].ok) throw new Error('x'); return Promise.all([rs[0].json(), rs[1].json()]); })
      .then(function (d) {
        var user = d[0], list = d[1];
        [['Public repositories', user.public_repos], ['Followers', user.followers]].forEach(function (p) { var b = el('div', 'fx-glass'); b.appendChild(el('b', null, p[1])); b.appendChild(el('span', null, p[0])); stats.appendChild(b); });
        if (!list.length) { st.textContent = 'No public repositories yet.'; return; }
        st.textContent = 'Latest updated public repositories:';
        list.forEach(function (r) {
          var a = el('article', 'fx-glass'), h = el('h3'), l = el('a', null, r.name); l.href = r.html_url; l.target = '_blank'; l.rel = 'noopener noreferrer'; h.appendChild(l); a.appendChild(h);
          a.appendChild(el('p', 'mute', r.description || 'No description.'));
          var m = el('div', 'chips'); if (r.language) m.appendChild(el('span', 'chip', r.language)); m.appendChild(el('span', 'chip', '\u2605 ' + r.stargazers_count)); a.appendChild(m); repos.appendChild(a);
        });
      }).catch(function () { st.textContent = 'GitHub data could not be loaded right now (it may be rate limited). Use the profile link below.'; });
  }
})();
