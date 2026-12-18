(function () {
  "use strict";

  /* ---------- Alarm simulator (mirrors the logic in burglar_alarm.ino) ---------- */
  var led = document.getElementById("led");
  var badge = document.getElementById("state");
  var sensor = document.getElementById("sensor");
  var log = document.getElementById("serial");
  if (led && badge && sensor && log) {
    var state = "DISARMED";
    var motion = 0;
    var testing = false;
    var blinkOn = false;
    var calm = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    function line(text, cls) {
      var d = document.createElement("div");
      d.className = cls || "";
      d.textContent = text;
      log.appendChild(d);
      while (log.childNodes.length > 60) log.removeChild(log.firstChild);
      log.scrollTop = log.scrollHeight;
    }
    function render() {
      badge.textContent = state;
      badge.className = "badge " + state;
      sensor.textContent = motion ? "Motion sensor: movement seen" : "Motion sensor: quiet";
      var on = testing || (state === "ALARM" && (calm || blinkOn));
      led.classList.toggle("on", on);
    }
    function report() {
      line("< STATE:" + state, "rx");
      line("< MOTION:" + motion, "rx");
      render();
    }
    function send(cmd) {
      line("> " + cmd, "tx");
      if (cmd === "ARM") {
        if (state === "DISARMED") state = "ARMED";
      } else if (cmd === "DISARM") {
        state = "DISARMED";
      } else if (cmd === "TEST") {
        testing = true;
        setTimeout(function () { testing = false; render(); }, 500);
      } else {
        line("< ERR UNKNOWN_COMMAND", "err");
        return;
      }
      line("< OK " + cmd, "rx");
      report();
    }
    function wave() {
      motion = 1;
      if (state === "ARMED") state = "ALARM";
      report();
      setTimeout(function () { motion = 0; report(); }, 2000);
    }

    setInterval(function () { blinkOn = !blinkOn; if (state === "ALARM" && !calm) render(); }, 150);

    document.querySelectorAll("[data-cmd]").forEach(function (b) {
      b.addEventListener("click", function () { send(b.getAttribute("data-cmd")); });
    });
    var waveBtn = document.getElementById("wave");
    if (waveBtn) waveBtn.addEventListener("click", wave);
    var form = document.getElementById("cmdform");
    if (form) form.addEventListener("submit", function (e) {
      e.preventDefault();
      var input = document.getElementById("cmdin");
      var v = input.value.trim().toUpperCase();
      if (v) send(v);
      input.value = "";
    });

    line("READY", "rx");
    report();
  }

  /* ---------- Code tabs ---------- */
  var tabs = Array.prototype.slice.call(document.querySelectorAll("[role=tab]"));
  var panels = Array.prototype.slice.call(document.querySelectorAll("[role=tabpanel]"));
  function select(i) {
    tabs.forEach(function (t, k) {
      t.setAttribute("aria-selected", k === i ? "true" : "false");
      t.tabIndex = k === i ? 0 : -1;
    });
    panels.forEach(function (p, k) { p.hidden = k !== i; });
  }
  tabs.forEach(function (t, i) {
    t.addEventListener("click", function () { select(i); });
    t.addEventListener("keydown", function (e) {
      var n = null;
      if (e.key === "ArrowRight") n = (i + 1) % tabs.length;
      if (e.key === "ArrowLeft") n = (i - 1 + tabs.length) % tabs.length;
      if (n !== null) { select(n); tabs[n].focus(); }
    });
  });
  if (tabs.length) select(0);

  /* ---------- Copy buttons ---------- */
  document.querySelectorAll("[data-copy]").forEach(function (b) {
    b.addEventListener("click", function () {
      var code = document.getElementById(b.getAttribute("data-copy"));
      if (!code) return;
      var done = function () { b.textContent = "Copied"; setTimeout(function () { b.textContent = "Copy"; }, 1600); };
      if (navigator.clipboard) navigator.clipboard.writeText(code.textContent).then(done, function () {});
    });
  });
})();
