/* Anonymous visit tracking for public portfolio pages. No IP, name or message text is sent.
   Respects Do-Not-Track / Global Privacy Control and (by default) asks before counting. */
(function () {
  var el = document.getElementById('trk'); if (!el) return;
  if (navigator.doNotTrack === '1' || navigator.globalPrivacyControl === true) return;
  var slug = el.getAttribute('data-slug'), need = el.getAttribute('data-consent') === 'true', KEY = 'folio-consent';
  function get(k) { try { return localStorage.getItem(k); } catch (e) { return null; } }
  function set(k, v) { try { localStorage.setItem(k, v); } catch (e) {} }
  function rid() { var a = new Uint8Array(16); (window.crypto || window.msCrypto).getRandomValues(a); var s = ''; for (var i = 0; i < a.length; i++) s += ('0' + a[i].toString(16)).slice(-2); return s; }
  var vid, sid, pv = null, t0 = Date.now(), started = false;
  function post(path, body) {
    try { return fetch(path, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body), keepalive: true, credentials: 'same-origin' }); }
    catch (e) { return Promise.resolve(null); }
  }
  function start() {
    if (started) return; started = true;
    vid = get('folio-vid'); if (!vid) { vid = rid(); set('folio-vid', vid); }
    try { sid = sessionStorage.getItem('folio-sid'); if (!sid) { sid = rid(); sessionStorage.setItem('folio-sid', sid); } } catch (e) { sid = rid(); }
    var fv = document.querySelector('input[name=vid]'), fs = document.querySelector('input[name=sid]');
    if (fv) fv.value = vid; if (fs) fs.value = sid;
    post('/t/hit', { slug: slug, vid: vid, sid: sid })
      .then(function (r) { return r && r.status === 200 ? r.json() : null; })
      .then(function (j) { if (j && j.id) pv = j.id; }).catch(function () {});
    document.addEventListener('click', function (e) {
      var a = e.target.closest && e.target.closest('[data-track]');
      if (a) post('/t/event', { slug: slug, vid: vid, sid: sid, type: a.getAttribute('data-track') });
    });
    if ('IntersectionObserver' in window) {
      var seen = {}, io = new IntersectionObserver(function (es) {
        es.forEach(function (en) {
          var k = en.target.getAttribute('data-section');
          if (en.isIntersecting && k && !seen[k]) { seen[k] = 1; post('/t/event', { slug: slug, vid: vid, sid: sid, type: 'SECTION_VIEW', label: k }); }
        });
      }, { threshold: 0.4 });
      document.querySelectorAll('[data-section]').forEach(function (s) { io.observe(s); });
    }
    function leave() { if (pv) post('/t/leave', { id: pv, vid: vid, sid: sid, seconds: Math.round((Date.now() - t0) / 1000) }); }
    document.addEventListener('visibilitychange', function () { if (document.visibilityState === 'hidden') leave(); });
    window.addEventListener('pagehide', leave);
  }
  function banner() {
    var b = document.createElement('div'); b.className = 'consent'; b.setAttribute('role', 'dialog'); b.setAttribute('aria-label', 'Analytics');
    b.innerHTML = '<p>This page counts anonymous visits (no IP address, no name) so the owner can see how the portfolio is used. Allow?</p>' +
      '<div class="row"><button class="btn sm" type="button" id="cYes">Allow</button><button class="btn ghost sm" type="button" id="cNo">No thanks</button></div>';
    document.body.appendChild(b);
    b.querySelector('#cYes').onclick = function () { set(KEY, 'yes'); b.remove(); start(); };
    b.querySelector('#cNo').onclick = function () { set(KEY, 'no'); b.remove(); };
  }
  var c = get(KEY);
  if (!need || c === 'yes') start(); else if (c !== 'no') banner();
})();
