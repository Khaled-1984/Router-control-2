(function () {
  // Collects menu element names only. Never reads form field values.
  var out = [];
  function walk(win, depth) {
    try {
      var doc = win.document;
      out.push('PAGE ' + depth + ' ' + win.location.pathname);
      var els = doc.querySelectorAll('[id],[onclick],a[href]');
      for (var i = 0; i < els.length && out.length < 250; i++) {
        var e = els[i];
        if (/^(INPUT|SELECT|TEXTAREA|OPTION|TABLE|TBODY|TR|TD|SCRIPT|STYLE)$/.test(e.tagName)) continue;
        var text = (e.textContent || '').replace(/\s+/g, ' ').trim();
        if (!text && e.tagName !== 'IFRAME' && !e.getAttribute('onclick')) continue;
        if (text.length > 30) text = '';
        out.push(e.tagName + ' #' + e.id + ' .' + String(e.className).slice(0, 30) + ' | ' + text);
      }
      var frames = doc.querySelectorAll('iframe,frame');
      for (var j = 0; j < frames.length; j++) walk(frames[j].contentWindow, depth + 1);
    } catch (err) {
      out.push('BLOCKED ' + depth);
    }
  }
  walk(window, 0);
  return out.join('\n');
})();
