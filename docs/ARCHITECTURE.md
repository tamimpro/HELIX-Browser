# Helix Browser Architecture

## Engine

Mozilla GeckoView 162.0.20261204170453 (release, arm64-v8a), pinned in
`gradle/libs.versions.toml` and mirrored in `BuildConfig.GECKOVIEW_VERSION`.

- `BrowserEngineManager` owns one `GeckoRuntime` and one `GeckoSession` per tab.
- Delegates wired per session: navigation (location, back/forward, load
  requests, new windows as tabs, load errors), progress (page start/stop,
  progress, security), content (title, fullscreen, context menu, external
  responses/downloads, crash/kill recovery), content blocking (blocked count),
  permissions (geolocation, notifications, camera/mic media), and prompts
  (alert, confirm, text, auth, choice, color, date/time, beforeunload, file
  upload, popup).
- Private tabs use `GeckoSessionSettings.usePrivateMode(true)`: cookies and
  site data are isolated in memory and dropped when the session closes.
- Runtime settings from `BrowserSettings`: strict tracking protection, cookie
  isolation, Safe Browsing, HTTPS-Only mode, DNS-over-HTTPS (TRR mode first),
  Global Privacy Control, font size factor. Gecko preferences set ECH,
  back/forward cache, fingerprinting resistance, referrer trimming, autoplay
  policy, Do Not Track, and WebRTC local-IP protection.
- Add-ons use `WebExtensionController`: list, install by .xpi URL (uBlock
  Origin one-tap), enable/disable, uninstall, options page in a tab.
- Reader mode uses `PageExtractionController` page content extraction.
- Find in page uses `SessionFinder`. Downloads stream through the Gecko
  response body so session cookies are included, with DownloadManager as a
  fallback for plain links.

## Data

Room database (bookmarks, history, downloads, shortcuts, saved tabs, ad-block
rules, site settings) and DataStore preferences survive the engine change.
The legacy `installed_extensions` table is kept in the schema so existing
installs migrate without data loss; it is no longer used by the UI.
WebView cookies/logins cannot move to Gecko; users sign in again once.

## Known limits

- Chrome extensions cannot run in GeckoView.
- Only arm64-v8a is bundled in this build.
- The built-in Helix Shield list (`AdBlockEngine`) is unchanged; real
  blocking comes from Gecko tracking protection plus uBlock Origin.
