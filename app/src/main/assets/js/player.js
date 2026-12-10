// MyTape 재생기 — 유튜브 영상 페이지 안에서 도는 스크립트.
//  · window.__mtState()  → 지금 상태(JSON 글자)
//  · window.__mt('play'|'pause'|'seek'|'seekTo'|'rate', 값)
//  · 광고는 그 자리에서 넘긴다: 음소거 + 끝으로 + 16배속 (화면이 없으니 넘겨도 보이지 않는다)
//  · 화면이 가려져도(document.hidden) 유튜브가 스스로 멈추지 않게 한다 — 잠금화면·화면 꺼짐 재생
//  · 영상이 끝나면 MyTape.onEnded() 로 알려 다음 테이프로 넘어가게 한다
(function () {
  if (window.__mt) return;

  try {
    Object.defineProperty(Document.prototype, 'hidden', { get: function () { return false; }, configurable: true });
    Object.defineProperty(Document.prototype, 'webkitHidden', { get: function () { return false; }, configurable: true });
    Object.defineProperty(Document.prototype, 'visibilityState', { get: function () { return 'visible'; }, configurable: true });
    Object.defineProperty(Document.prototype, 'webkitVisibilityState', { get: function () { return 'visible'; }, configurable: true });
  } catch (e) {}

  var wantPlay = false;
  var userMuted = false;
  var adMutedVideo = null;
  var adPrevRate = 1;
  var adSince = 0;
  var reloadedFor = '';
  var readySent = false;

  function video() {
    var v = document.querySelector('#movie_player video, video.html5-main-video');
    if (v) return v;
    var vs = document.querySelectorAll('video');
    var best = null, area = 0;
    for (var i = 0; i < vs.length; i++) {
      var r = vs[i].getBoundingClientRect();
      var a = (r.width || 0) * (r.height || 0);
      if (a > area) { area = a; best = vs[i]; }
    }
    return best;
  }

  function shown(el) {
    if (!el) return false;
    var r = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
    if (r && !(r.width > 0 && r.height > 0)) return false;
    var cs = null;
    try { cs = getComputedStyle(el); } catch (e) {}
    return !(cs && (cs.display === 'none' || cs.visibility === 'hidden'));
  }

  function adShowing() {
    var p = document.getElementById('movie_player');
    if (p && p.classList && (p.classList.contains('ad-showing') || p.classList.contains('ad-interrupting'))) return true;
    var els = document.querySelectorAll('.ytp-ad-player-overlay, .ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button, ytm-ad-overlay, .ytm-ad-overlay');
    for (var i = 0; i < els.length; i++) {
      if (shown(els[i])) return true;
    }
    return false;
  }

  function skipAd() {
    var b = document.querySelector('.ytp-ad-skip-button, .ytp-ad-skip-button-modern, .ytp-skip-ad-button');
    if (b && shown(b)) { try { b.click(); } catch (e) {} }
    var v = video();
    if (!v) return;
    if (adMutedVideo !== v) {
      adMutedVideo = v;
      adPrevRate = v.playbackRate || 1;
    }
    try { v.muted = true; } catch (e) {}
    try { v.playbackRate = 16; } catch (e) {}
    try {
      if (isFinite(v.duration) && v.duration > 0 && v.currentTime < v.duration - 0.4) {
        v.currentTime = Math.max(0, v.duration - 0.25);
      }
    } catch (e) {}
    // 10초가 넘도록 광고가 계속 붙어 있으면 페이지를 한 번 새로 받는다
    if (!adSince) adSince = Date.now();
    if (Date.now() - adSince > 10000) {
      var id = (location.search.match(/[?&]v=([\w-]{6,20})/) || [])[1] || '';
      if (id && reloadedFor !== id) { reloadedFor = id; adSince = 0; try { location.reload(); } catch (e) {} }
    }
  }

  function endAd() {
    adSince = 0;
    var v = video();
    if (!v) return;
    if (adMutedVideo === v) {
      try { v.muted = false; } catch (e) {}
      try { v.playbackRate = adPrevRate || 1; } catch (e) {}
      adMutedVideo = null;
    }
  }

  function unmuteButton() {
    var els = document.querySelectorAll('.ytp-unmute, button[aria-label], [role="button"][aria-label]');
    for (var i = 0; i < els.length; i++) {
      var el = els[i];
      var label = (el.getAttribute('aria-label') || '') + ' ' + (el.getAttribute('title') || '');
      var isUnmute = (el.classList && el.classList.contains('ytp-unmute')) ||
        /음소거\s*해제|unmute|ミュート解除/i.test(label);
      if (isUnmute && shown(el)) return el;
    }
    return null;
  }

  function tick() {
    var v = video();
    if (!v) return;
    if (!readySent && !v.paused) { readySent = true; }
    if (!v.__mtEndedHook) {
      v.__mtEndedHook = true;
      v.addEventListener('ended', function () {
        try { if (window.MyTape && MyTape.onEnded) MyTape.onEnded(); } catch (e) {}
      });
    }
    if (adShowing()) { skipAd(); return; }
    endAd();
    if (wantPlay && v.paused) {
      try { var p = v.play(); if (p && p.catch) p.catch(function () {}); } catch (e) {}
    }
    // 유튜브가 음소거로 틀었으면 소리를 되살린다 (사용자가 직접 소리를 건드리면 그대로 둔다)
    if (!userMuted && (v.muted || v.volume === 0)) {
      var b = unmuteButton();
      if (b) { try { b.click(); } catch (e) {} }
      try { v.muted = false; } catch (e) {}
      try { if (v.volume === 0) v.volume = 1; } catch (e) {}
    }
  }

  var SOUND_RE = /(음소거|음량|볼륨|소리|mute|volume|unmute|ミュート|音量)/i;
  function onUserPointer(e) {
    if (!e.isTrusted) return;
    var el = e.target;
    for (var i = 0; el && i < 4; i++, el = el.parentElement) {
      if (!el.getAttribute) continue;
      var cls = el.classList;
      if (cls && (cls.contains('ytp-mute-button') || cls.contains('ytp-volume-area') || cls.contains('ytp-volume-slider') || cls.contains('ytp-unmute'))) {
        userMuted = true;
        return;
      }
      var s = (el.getAttribute('aria-label') || '') + ' ' + (el.getAttribute('title') || '');
      if (SOUND_RE.test(s)) { userMuted = true; return; }
    }
  }
  document.addEventListener('pointerdown', onUserPointer, true);
  document.addEventListener('click', onUserPointer, true);

  setInterval(tick, 250);

  window.__mtState = function () {
    var v = video();
    var title = (document.title || '').replace(/\s*-\s*YouTube\s*$/, '').trim();
    if (!v) return JSON.stringify({ ok: false, title: title, t: 0, d: 0, paused: true, ad: false });
    return JSON.stringify({
      ok: true,
      title: title,
      t: v.currentTime || 0,
      d: isFinite(v.duration) ? (v.duration || 0) : 0,
      paused: !!v.paused,
      ended: !!v.ended,
      ad: adShowing(),
      muted: !!v.muted
    });
  };

  window.__mt = function (cmd, arg) {
    var v = video();
    if (cmd === 'play') {
      wantPlay = true;
      if (v) { try { var p = v.play(); if (p && p.catch) p.catch(function () {}); } catch (e) {} }
      return 'ok';
    }
    if (cmd === 'pause') {
      wantPlay = false;
      if (v) { try { v.pause(); } catch (e) {} }
      return 'ok';
    }
    if (!v) return 'novideo';
    if (cmd === 'seek') {
      var d = isFinite(v.duration) ? v.duration : 0;
      var t = (v.currentTime || 0) + (Number(arg) || 0);
      if (t < 0) t = 0;
      if (d > 0 && t > d - 0.3) t = Math.max(0, d - 0.3);
      try { v.currentTime = t; } catch (e) {}
      return 'ok';
    }
    if (cmd === 'seekTo') {
      try { v.currentTime = Math.max(0, Number(arg) || 0); } catch (e) {}
      return 'ok';
    }
    if (cmd === 'rate') {
      try { v.playbackRate = Number(arg) || 1; } catch (e) {}
      return 'ok';
    }
    return 'unknown';
  };

  tick();
})();
