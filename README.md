# Helix Browser

**Helix Browser** is a premium, privacy-first Android browser built with Kotlin,
Jetpack Compose, Material Design 3, Room, and DataStore.

## Engine

Helix runs on **Mozilla GeckoView 162.0.20261204170453** (release channel,
arm64-v8a), the same engine as Firefox. Pages render like Firefox, private
tabs are truly isolated, and real Firefox add-ons such as uBlock Origin can be
installed from Mozilla Add-ons.

- Chrome extensions (.crx) cannot run in the Firefox engine and are not supported.
- Logins and cookies from older WebView builds do not carry over. Bookmarks,
  history, and settings in the app database do.
- Minimum Android version: 8.0 (API 26). The APK is roughly 70-90 MB on arm64
  because the engine is bundled.

## Privacy by default

- Strict Enhanced Tracking Protection, social tracking protection, query
  parameter stripping, cryptominer and fingerprinting blocking.
- Total cookie protection style isolation (first-party cookies, others isolated).
- HTTPS-Only mode with a friendly fallback for http-only sites.
- DNS-over-HTTPS on by default (Cloudflare, Quad9, NextDNS, or custom), which
  bypasses ISP DNS blocking. Encrypted Client Hello hides the site name from
  the network. Neither hides your IP address like a VPN.
- Fingerprinting resistance, referrer trimming, autoplay with sound off,
  Global Privacy Control, no telemetry, no cloud backup of browsing data.
- Screenshot protection in private mode.

## Features

- Tabs, tab groups, pinned tabs, recently closed, session restore, private tabs.
- Bookmarks, history, downloads (with session cookies), reader mode, find in page.
- Desktop site mode, text scaling, page translation, voice search, QR sharing.
- File upload, fullscreen video, long-press context menu, external app links
  (tel:, mailto:, intent://), crash recovery.
- Themes: light, dark, system, AMOLED black, dynamic colour, accent palettes,
  distinct private theme, astronomy wallpapers and custom photo wallpaper.
- Search engines: DuckDuckGo by default, Google, Brave, Startpage, Ecosia, custom.

## Build

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

CI (`.github/workflows/android-apk-release.yml`) builds the arm64 debug APK,
publishes it to the rolling `geckoview-dev-latest` pre-release, and blocks
tagged releases if the Gecko engine (`libxul.so`) is not bundled.

## Documentation

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — module layout and engine wiring.
