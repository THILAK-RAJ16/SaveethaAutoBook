// Injected into the Saveetha booking page. Config from window.__AB: {title, hall, slot, purpose}
// Reports through the Android bridge: AB.report(status, message)
(function () {
  if (window.__abRunning) return;
  window.__abRunning = true;
  var C = window.__AB || {};
  var started = Date.now(), stateAt = Date.now(), state = 'seek', lastLabel = '';
  var BOOK_RE = /^(book now|book|register|reserve)$/, WAIT_RE = /^(join waitlist|waitlist|join wait list)$/;
  var DONE_BTN_RE = /(cancel booking|leave waitlist|cancel waitlist|remove from waitlist)/;
  var CONFIRM_RE = /^(submit|confirm|join|join waitlist|book|book now|yes|ok|save|proceed|continue)\b/;
  var BAD_RE = /(cancel|close|dismiss|back|\bno\b)/;

  function norm(s) { return (s || '').replace(/\s+/g, ' ').trim().toLowerCase(); }
  function visible(e) { var r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0 && getComputedStyle(e).visibility !== 'hidden'; }
  function disabled(e) { return e.disabled || e.getAttribute('aria-disabled') === 'true' || /\bdisabled\b/.test(e.className || ''); }
  function label(e) { return norm(e.innerText || e.value || e.textContent); }
  var SEL = 'button,a,input[type=button],input[type=submit],[role=button]';
  function allBtns(root) { return Array.prototype.slice.call(root.querySelectorAll(SEL)).filter(visible); }
  function clickables(root) { return allBtns(root).filter(function (e) { return !disabled(e); }); }
  function setValue(el, v) {
    var proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
    Object.getOwnPropertyDescriptor(proto, 'value').set.call(el, v);
    el.dispatchEvent(new Event('input', { bubbles: true }));
    el.dispatchEvent(new Event('change', { bubbles: true }));
  }
  function go(s) { state = s; stateAt = Date.now(); }

  // The event's own card: smallest element holding title + "Venue: <hall>" + date line + a button
  function findCard() {
    var title = norm(C.title), hall = norm(C.hall), slot = norm(C.slot), best = null;
    var els = document.querySelectorAll('div,li,tr,article,section');
    for (var i = 0; i < els.length; i++) {
      var t = norm(els[i].innerText);
      if (!t || t.indexOf(title) < 0) continue;
      if (hall && t.indexOf('venue: ' + hall) < 0 && t.indexOf(hall) < 0) continue;
      if (slot && t.indexOf(slot) < 0) continue;
      if (!els[i].querySelector(SEL)) continue;
      if (!best || t.length < norm(best.innerText).length) best = els[i];
    }
    return best;
  }
  function alreadyDone(card) {
    var b = allBtns(card);
    for (var i = 0; i < b.length; i++) if (DONE_BTN_RE.test(label(b[i]))) return true;
    return false;
  }
  function toast(re) {
    var ts = document.querySelectorAll('.toast.show,.alert,.swal2-popup,.Toastify__toast,[role=alert]');
    for (var i = 0; i < ts.length; i++) if (visible(ts[i]) && re.test(norm(ts[i].innerText))) return norm(ts[i].innerText);
    return '';
  }
  function dialog() {
    var ds = document.querySelectorAll('.modal.show,.modal[style*="display: block"],[role=dialog],.swal2-popup,.ant-modal,.MuiDialog-root');
    for (var i = 0; i < ds.length; i++) if (visible(ds[i])) return ds[i];
    return null;
  }
  function fillInputs(root) {
    var f = root.querySelectorAll('textarea,input[type=text],input:not([type])');
    for (var i = 0; i < f.length; i++) if (visible(f[i]) && !f[i].value) setValue(f[i], C.purpose || '.');
  }

  var timer = setInterval(function () {
    try {
      if (Date.now() - started > 25000) { clearInterval(timer); return; }
      var card = findCard();

      if (state === 'seek') {
        if (!card) {
          var pw = document.querySelector('input[type=password]');
          if (pw && visible(pw) && Date.now() - started > 1500) { clearInterval(timer); AB.report('login', ''); }
          return;
        }
        if (alreadyDone(card)) { clearInterval(timer); AB.report('done', 'Already booked / on waitlist'); return; }
        var btns = clickables(card), pick = null, i, j;
        for (i = 0; i < btns.length && !pick; i++) if (BOOK_RE.test(label(btns[i]))) pick = btns[i];
        for (j = 0; j < btns.length && !pick; j++) if (WAIT_RE.test(label(btns[j]))) pick = btns[j];
        if (!pick) return;                    // still disabled ("Opening Soon") - keep polling
        fillInputs(card);                     // the Purpose box on the card
        lastLabel = label(pick);
        pick.click();
        AB.report('clicked', lastLabel);
        go('form');
        return;
      }

      if (state === 'form') {
        var dlg = dialog();
        if (dlg) {
          fillInputs(dlg);
          var cb = clickables(dlg), conf = null;
          for (var m = 0; m < cb.length && !conf; m++) { var l = label(cb[m]); if (CONFIRM_RE.test(l) && !BAD_RE.test(l)) conf = cb[m]; }
          if (conf) { lastLabel += ' > ' + label(conf); conf.click(); go('verify'); return; }
        }
        if (!dlg && Date.now() - stateAt > 1200) go('verify');
        return;
      }

      if (state === 'verify') {
        if ((card && alreadyDone(card)) || toast(/(success|booked|waitlist|confirmed)/)) { clearInterval(timer); AB.report('done', lastLabel); return; }
        var bad = toast(/(fail|error|full|not (allowed|open|eligible)|closed|invalid|unable)/);
        if (bad) { AB.report('rejected', bad); go('seek'); return; }   // let the service retry
        if (Date.now() - stateAt > 10000) { clearInterval(timer); AB.report('unverified', lastLabel); }
      }
    } catch (e) { AB.report('error', String(e)); clearInterval(timer); }
  }, 150);
})();
