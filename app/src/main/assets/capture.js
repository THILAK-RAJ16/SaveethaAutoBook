// Watches for the user logging in by hand and hands the username/password to the app.
(function () {
  if (window.__abCap) return;
  window.__abCap = true;
  function vis(e) { var r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0; }
  function grab() {
    try {
      var pw = Array.prototype.slice.call(document.querySelectorAll('input[type=password]')).filter(vis)[0];
      if (!pw || !pw.value) return;
      var scope = pw.form || document, user = null;
      Array.prototype.slice.call(scope.querySelectorAll('input')).forEach(function (e) {
        if (vis(e) && /^(text|email|tel|number|)$/.test(e.type || '') && (e.compareDocumentPosition(pw) & Node.DOCUMENT_POSITION_FOLLOWING)) user = e;
      });
      if (user && user.value) AB.saveLogin(user.value, pw.value);
    } catch (e) {}
  }
  document.addEventListener('submit', grab, true);
  document.addEventListener('click', function (ev) {
    var t = ev.target && ev.target.closest ? ev.target.closest('button,input[type=submit],a,[role=button]') : null;
    if (t && /(log ?in|sign ?in|submit|continue)/i.test(t.innerText || t.value || '')) grab();
  }, true);
})();
