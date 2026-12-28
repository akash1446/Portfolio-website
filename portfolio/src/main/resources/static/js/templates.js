(function () {
  'use strict';
  var grid = document.getElementById('templateGrid');
  var search = document.getElementById('templateSearch');
  if (!grid || !search) return;

  var cards = Array.prototype.slice.call(grid.querySelectorAll('[data-template]'));
  var filters = Array.prototype.slice.call(document.querySelectorAll('[data-filter]'));
  var count = document.getElementById('templateResultCount');
  var empty = document.getElementById('templateEmpty');
  var activeFilter = 'all';

  function category(id) {
    if (id.indexOf('food-') === 0) return 'food';
    if (['modern', 'futuristic', 'developer', 'tech-startup'].indexOf(id) !== -1) return 'developer';
    if (['minimal', 'macos', 'corporate', 'elegant', 'student'].indexOf(id) !== -1) return 'professional';
    return 'creative';
  }

  function render() {
    var query = search.value.trim().toLowerCase();
    var visible = 0;
    cards.forEach(function (card) {
      var id = card.getAttribute('data-template') || '';
      var matchesCategory = activeFilter === 'all' || category(id) === activeFilter;
      var matchesText = !query || card.textContent.toLowerCase().indexOf(query) !== -1 || id.indexOf(query) !== -1;
      var show = matchesCategory && matchesText;
      card.hidden = !show;
      if (show) visible += 1;
    });
    count.textContent = visible + (visible === 1 ? ' template' : ' templates');
    empty.hidden = visible !== 0;
  }

  search.addEventListener('input', render);
  filters.forEach(function (button) {
    button.addEventListener('click', function () {
      activeFilter = button.getAttribute('data-filter') || 'all';
      filters.forEach(function (item) {
        var active = item === button;
        item.classList.toggle('is-active', active);
        item.setAttribute('aria-pressed', active ? 'true' : 'false');
      });
      render();
    });
  });
  render();
}());
