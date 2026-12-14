// Helix YouTube helper content script.
// Reports the fullscreen video size to the app so it can orient the
// screen like the YouTube app (landscape video rotates landscape,
// portrait video and Shorts stay portrait). Also removes any Open App
// promo nodes the CSS could not catch. Everything is best effort.
(function () {
  "use strict";

  function reportFullscreenVideo() {
    try {
      var el = document.fullscreenElement;
      if (!el) return;
      var video = el.tagName === "VIDEO" ? el : el.querySelector("video");
      if (!video) return;
      var send = function () {
        if (video.videoWidth > 0 && video.videoHeight > 0) {
          browser.runtime
            .sendNativeMessage("helix", {
              type: "helix-fullscreen-video",
              width: video.videoWidth,
              height: video.videoHeight
            })
            .catch(function () {});
        }
      };
      send();
      video.addEventListener("loadedmetadata", send, { once: true });
      video.addEventListener("resize", send);
    } catch (e) {
      // Never break the page for a helper feature.
    }
  }

  document.addEventListener("fullscreenchange", reportFullscreenVideo);

  function removePromo() {
    try {
      var nodes = document.querySelectorAll(
        "ytm-app-promo, .ytm-app-promo, ytm-promotion, .ytm-promotion, " +
          ".open-app-button, .ytm-topbar-open-app-button"
      );
      nodes.forEach(function (node) {
        node.remove();
      });
    } catch (e) {}
  }

  removePromo();
  setInterval(removePromo, 3000);
})();
