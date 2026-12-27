(function () {
  // Reads the device counts shown on the router home page. Returns null when they are not on screen.
  var text = '';
  function walk(win) {
    try {
      var body = win.document.body;
      if (body) text += ' ' + body.innerText;
      var frames = win.document.querySelectorAll('iframe,frame');
      for (var i = 0; i < frames.length; i++) walk(frames[i].contentWindow);
    } catch (e) {}
  }
  walk(window);
  function count(label) {
    var m = text.match(new RegExp(label + '\\s*\\(\\s*(\\d+)\\s*\\)', 'i'));
    return m ? Number(m[1]) : null;
  }
  var wifi = count('Wi-?Fi devices'), wired = count('Wired devices');
  if (wifi === null || wired === null) return null;
  var status = text.match(/Network connection status\s*:\s*([A-Za-z]+)/i);
  return { wifi: wifi, wired: wired, phones: count('Phones'), ok: status ? /^normal$/i.test(status[1]) : null };
})()
