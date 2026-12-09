// Fills in and submits the login form. Config in window.__ABL = {u, p}.
(function () {
  if (window.__abLoginRunning) return;
  window.__abLoginRunning = true;
  var C = window.__ABL || {}, t0 = Date.now();
  function vis(e) { var r = e.getBoundingClientRect(); return r.width > 0 && r.height > 0; }
  function say(a, b) { try { if (window.AB && AB.report) AB.report(a, b || ''); } catch (e) {} }
  function setValue(el, v) {
    Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(el, v);
    ['input', 'change', 'keyup'].forEach(function (n) { el.dispatchEvent(new Event(n, { bubbles: true })); });
  }
  var iv = setInterval(function () {
    if (Date.now() - t0 > 6000) { clearInterval(iv); window.__abLoginRunning = false; return; }
    var pw = Array.prototype.slice.call(document.querySelectorAll('input[type=password]')).filter(vis)[0];
    if (!pw) return;
    clearInterval(iv);
    var scope = pw.form || document;
    var inputs = Array.prototype.slice.call(scope.querySelectorAll('input')).filter(function (e) {
      return vis(e) && /^(text|email|tel|number|)$/.test(e.type || '') && !e.disabled && !e.readOnly;
    });
    var user = null;
    inputs.forEach(function (e) { if (e.compareDocumentPosition(pw) & Node.DOCUMENT_POSITION_FOLLOWING) user = e; });  // last text field before the password
    if (user) setValue(user, C.u);
    setValue(pw, C.p);
    var cap = Array.prototype.slice.call(document.querySelectorAll('iframe[src*=captcha i],.g-recaptcha,[class*=captcha i],input[name*=captcha i],img[src*=captcha i]')).filter(vis)[0];
    if (cap) { say('captcha', 'Login page has a captcha'); return; }   // filled in, but a human has to finish it
    var btn = scope.querySelector('button[type=submit],input[type=submit]');
    if (!btn) Array.prototype.slice.call(scope.querySelectorAll('button,a,[role=button]')).forEach(function (b) {
      if (!btn && vis(b) && /(log ?in|sign ?in|submit|continue)/i.test(b.innerText || b.value || '')) btn = b;
    });
    setTimeout(function () {
      say('loginSubmitted', '');
      if (btn) btn.click(); else if (pw.form) { if (pw.form.requestSubmit) pw.form.requestSubmit(); else pw.form.submit(); }
    }, 300);
  }, 200);
})();
