// Helix YouTube helper content script.
// Reports the fullscreen video size to the app so it can orient the
// screen like the YouTube app (landscape video rotates landscape,
// portrait video and Shorts stay portrait), and reports fullscreen
// exit as a safety cross-check. The app only stores the size; it
// rotates only while the Gecko delegate says the page is truly in
// fullscreen. Also removes any Open App promo nodes the CSS could
// not catch. Everything is best effort.
(function () {
  "use strict";

  var watchedVideo = null;

  function send(message) {
    try {
      browser.runtime.sendNativeMessage("helix", message).catch(function () {});
    } catch (e) {}
  }

  function reportSize() {
    try {
      var video = watchedVideo;
      if (video && video.videoWidth > 0 && video.videoHeight > 0) {
        send({
          type: "helix-fullscreen-video",
          width: video.videoWidth,
          height: video.videoHeight
        });
      }
    } catch (e) {}
  }

  function unwatch() {
    if (watchedVideo) {
      watchedVideo.removeEventListener("loadedmetadata", reportSize);
      watchedVideo.removeEventListener("resize", reportSize);
      watchedVideo = null;
    }
  }

  function onFullscreenChange() {
    try {
      var el = document.fullscreenElement;
      if (!el) {
        unwatch();
        send({ type: "helix-fullscreen-exit" });
        return;
      }
      var video = el.tagName === "VIDEO" ? el : el.querySelector("video");
      if (!video) return;
      unwatch();
      watchedVideo = video;
      reportSize();
      video.addEventListener("loadedmetadata", reportSize);
      video.addEventListener("resize", reportSize);
    } catch (e) {
      // Never break the page for a helper feature.
    }
  }

  document.addEventListener("fullscreenchange", onFullscreenChange);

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
