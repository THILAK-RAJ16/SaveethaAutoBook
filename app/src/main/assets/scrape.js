// Reads the event cards currently shown on the booking page. Returns a JSON string.
(function () {
  function norm(s) { return (s || '').replace(/\s+/g, ' ').trim(); }
  var MONTHS = ['jan','feb','mar','apr','may','jun','jul','aug','sep','oct','nov','dec'];
  function p2(n) { return (n < 10 ? '0' : '') + n; }
  // "Dec 2, 2026, 7 p.m." | "Nov 30, 2026, 5 p.m." | "Dec 4, 2026, noon" | "Dec 3, 2026, 3:30 p.m."  ->  "2026-12-02T19:00"
  function parseDT(s) {
    var m = /([A-Za-z]{3})[a-z]*\.?\s+(\d{1,2}),\s+(\d{4}),?\s*(.*)$/.exec(norm(s));
    if (!m) return '';
    var mon = MONTHS.indexOf(m[1].toLowerCase()); if (mon < 0) return '';
    var t = m[4].toLowerCase().replace(/\./g, '').trim(), h = 0, mi = 0;
    if (t === 'noon') h = 12;
    else if (t === 'midnight') h = 0;
    else {
      var tm = /^(\d{1,2})(?::(\d{2}))?\s*(am|pm)$/.exec(t); if (!tm) return '';
      h = (+tm[1]) % 12; mi = tm[2] ? +tm[2] : 0; if (tm[3] === 'pm') h += 12;
    }
    return m[3] + '-' + p2(mon + 1) + '-' + p2(+m[2]) + 'T' + p2(h) + ':' + p2(mi);
  }
  function count(t) { return t.split('booking window:').length - 1; }
  function isCard(el) { var t = norm(el.innerText).toLowerCase(); return count(t) === 1 && t.indexOf('venue:') >= 0; }

  var all = Array.prototype.slice.call(document.querySelectorAll('div,li,article,section'));
  var cards = all.filter(function (el) { return isCard(el) && !(el.parentElement && isCard(el.parentElement)); });

  var out = cards.map(function (el) {
    var lines = (el.innerText || '').split('\n').map(norm).filter(Boolean), t = norm(el.innerText);
    var h = el.querySelector('h1,h2,h3,h4,h5,h6,.card-title');
    var title = h ? norm(h.innerText) : lines[0];
    var venue = '', when = '';
    lines.forEach(function (l) {
      if (!venue && /^venue:/i.test(l)) venue = norm(l.replace(/^venue:/i, ''));
      if (!when && l.indexOf('\u00b7') >= 0 && /20\d\d/.test(l)) when = l;
    });
    var w = /booking window:\s*(.+?)\s*(?:\u2192|->)\s*(.+?)(?=\s*cancellation ends|\s*capacity:|\s*waitlist:|$)/i.exec(t) || [];
    var status = '';
    Array.prototype.slice.call(el.querySelectorAll('.badge,[class*=badge]')).forEach(function (b) {
      var s = norm(b.innerText);
      if (!status && /^(open|opening soon|booked|waitlist open|waitlisted|closed|full|cancelled)$/i.test(s)) status = s;
    });
    var action = '';
    Array.prototype.slice.call(el.querySelectorAll('button,a,input[type=button],input[type=submit]')).forEach(function (b) {
      var s = norm(b.innerText || b.value);
      if (!action && /^(book now|join waitlist|cancel booking|leave waitlist|cancel waitlist|book|register)$/i.test(s)) action = s;
    });
    return { title: title, venue: venue, when: when, status: status, action: action,
             opensText: w[1] || '', opens: parseDT(w[1] || ''), closes: parseDT(w[2] || '') };
  });
  return JSON.stringify(out);
})();
