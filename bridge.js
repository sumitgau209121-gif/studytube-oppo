/* Android WebView <-> Chrome Extension Storage Bridge (Zero-Lag) */
(function () {
  if (window.__RG_ANDROID_BRIDGE_READY) return;
  window.__RG_ANDROID_BRIDGE_READY = true;
  var listeners = [];
  window.__RG_NOTIFY_CONFIG_CHANGED = function (jsonStr) {
    try {
      var cfg = JSON.parse(jsonStr);
      listeners.forEach(function (fn) {
        try { fn({ rgConfig: { newValue: cfg } }, "local"); } catch (e) {}
      });
    } catch (e) {}
  };
  window.chrome = window.chrome || {};
  window.chrome.storage = {
    local: {
      get: function (_keys, cb) {
        try {
          var raw = (window.ReadingGuardAndroid && window.ReadingGuardAndroid.getConfigJson)
            ? window.ReadingGuardAndroid.getConfigJson()
            : "{}";
          cb({ rgConfig: JSON.parse(raw), rgAiCache: {} });
        } catch (e) {
          cb({});
        }
      },
      set: function (obj, cb) {
        try {
          if (obj && obj.rgConfig && window.ReadingGuardAndroid && window.ReadingGuardAndroid.saveConfigJson) {
            window.ReadingGuardAndroid.saveConfigJson(JSON.stringify(obj.rgConfig));
          }
        } catch (e) {}
        if (cb) cb();
      }
    },
    onChanged: {
      addListener: function (fn) { listeners.push(fn); }
    }
  };
})();