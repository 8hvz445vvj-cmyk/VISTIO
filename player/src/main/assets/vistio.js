(function () {
  if (window.__vistio) return;
  var filled = null, changed = [], current = null;

  function visible(el) {
    var r = el.getBoundingClientRect(), s = getComputedStyle(el);
    return r.width > 4 && r.height > 4 && s.display !== 'none' && s.opacity !== '0';
  }

  /* Souhlas s cookies a přihlášení nikdy nezakrýváme: uživatel je musí vidět. */
  function needsUser() {
    var q = '[id*="didomi-popup"],[id*="didomi-notice"],#onetrust-banner-sdk,[id^="CybotCookiebot"],' +
      '[id^="sp_message_container"],[class*="cmp-container"],[class*="consent-modal"],' +
      '[aria-modal="true"],input[type="password"]';
    return Array.prototype.some.call(document.querySelectorAll(q), function (el) {
      var r = el.getBoundingClientRect();
      var s = getComputedStyle(el);
      return r.width > 100 && r.height > 20 && s.display !== 'none' && s.opacity !== '0' &&
        (s.visibility !== 'hidden' || el.closest('[data-vistio-hidden]'));
    });
  }

  function findPlayer() {
    var best = null, score = 0;
    Array.prototype.forEach.call(document.querySelectorAll('video,iframe'), function (el) {
      var r = el.getBoundingClientRect();
      if (r.width < 240 || r.height < 135) return;
      var ratio = r.width / r.height;
      var named = /play|embed|video|live/i.test((el.src || '') + ' ' + el.id + ' ' + el.className);
      if (el.tagName === 'IFRAME' && (!named || ratio < 1.2 || ratio > 2.6)) return;
      var value = r.width * r.height * (el.tagName === 'VIDEO' ? 4 : 1);
      if (value > score) { best = el; score = value; }
    });
    if (!best) return null;
    /* U videa vezmeme i obal stejné velikosti, kde bývají ovládací prvky. */
    if (best.tagName === 'VIDEO') {
      var box = best.getBoundingClientRect();
      while (best.parentElement && best.parentElement !== document.body) {
        var p = best.parentElement.getBoundingClientRect();
        if (Math.abs(p.width - box.width) > box.width * 0.08 || Math.abs(p.height - box.height) > box.height * 0.12) break;
        best = best.parentElement;
      }
    }
    return best;
  }

  function style(el, css) {
    changed.push([el, el.getAttribute('style')]);
    for (var k in css) el.style.setProperty(k, css[k], 'important');
  }

  function restore() {
    changed.reverse().forEach(function (c) {
      if (c[1] === null) c[0].removeAttribute('style'); else c[0].setAttribute('style', c[1]);
      c[0].removeAttribute('data-vistio-hidden');
    });
    changed = [];
    filled = null;
  }

  function fill(el) {
    style(el, { position: 'fixed', top: '0', left: '0', width: '100vw', height: '100vh', 'max-width': 'none',
      'max-height': 'none', margin: '0', padding: '0', 'z-index': '2147483647', background: '#000' });
    Array.prototype.forEach.call(el.querySelectorAll('video'), function (v) {
      style(v, { width: '100%', height: '100%', 'object-fit': 'contain' });
    });
    var node = el;
    while (node.parentElement) {
      var parent = node.parentElement;
      /* Okolí přehrávače se nevykresluje, stránka je pak lehčí. */
      Array.prototype.forEach.call(parent.children, function (sibling) {
        if (sibling !== node && !/^(SCRIPT|STYLE|HEAD|LINK|META)$/.test(sibling.tagName)) {
          style(sibling, { visibility: 'hidden' });
          sibling.setAttribute('data-vistio-hidden', '');
        }
      });
      style(parent, { transform: 'none', filter: 'none', perspective: 'none', contain: 'none',
        'z-index': 'auto', overflow: parent === document.body || parent === document.documentElement ? 'hidden' : 'visible' });
      node = parent;
    }
    filled = el;
  }

  function targets() {
    var q = 'a[href],button,input:not([type="hidden"]),select,textarea,[role="button"],[role="link"],[tabindex]:not([tabindex="-1"]),video';
    return Array.prototype.filter.call(document.querySelectorAll(q), visible);
  }

  function mark(el) {
    if (current) current.style.removeProperty('outline');
    current = el;
    if (!el) return;
    el.style.setProperty('outline', '4px solid #2DD4BF', 'important');
    el.scrollIntoView({ block: 'center', inline: 'nearest' });
  }

  function center(el) {
    var r = el.getBoundingClientRect();
    return { x: r.left + r.width / 2, y: r.top + r.height / 2 };
  }

  window.__vistio = {
    /* Vrací "player", když přehrávač vyplňuje obrazovku, jinak "page". */
    tick: function (wantPlayer, force) {
      if (!wantPlayer || (!force && needsUser())) { if (filled) restore(); return 'page'; }
      if (filled && document.contains(filled)) return 'player';
      restore();
      var el = findPlayer();
      if (!el) return 'page';
      mark(null);
      fill(el);
      return 'player';
    },
    /* Skok na nejbližší prvek ve směru šipky. */
    move: function (direction) {
      var list = targets();
      if (!current || !document.contains(current) || !visible(current)) {
        mark(list.filter(function (el) { var c = center(el); return c.y >= 0 && c.y <= innerHeight; })[0] || list[0]);
        return;
      }
      var from = center(current), best = null, bestScore = Infinity;
      var horizontal = direction === 'left' || direction === 'right';
      var sign = direction === 'left' || direction === 'up' ? -1 : 1;
      list.forEach(function (el) {
        if (el === current) return;
        var to = center(el);
        var main = sign * (horizontal ? to.x - from.x : to.y - from.y);
        if (main <= 4) return;
        var cross = Math.abs(horizontal ? to.y - from.y : to.x - from.x);
        var value = main + cross * 3;
        if (value < bestScore) { bestScore = value; best = el; }
      });
      if (best) mark(best);
      else if (!horizontal) window.scrollBy(0, sign * innerHeight * 0.4);
    },
    /* Poloha vybraného prvku jako podíl obrazovky; Vistio na ni klepne. */
    point: function () {
      if (!current || !document.contains(current)) return '';
      var c = center(current);
      return (c.x / innerWidth) + ',' + (c.y / innerHeight);
    }
  };
})();
