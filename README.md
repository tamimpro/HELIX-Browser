# Helix Browser

**Helix Browser** is an Android browser built with Kotlin, Jetpack Compose, Material Design 3, Room, and DataStore.

---

## Current Build Status & Engine Transparency

- **Default Search Engine**: **Google** (configurable to DuckDuckGo, Brave Search, Startpage, Ecosia, or custom URL template).
- **Pinned Upstream Stable Chromium Target**: **`159.0.8154.58`** (`refs/tags/159.0.8154.58`, `refs/branch-heads/8154`, branch base commit `5abc82b75a12aba2070f008c93349d463e81dc10`, verified `2026-12-11` — see [`chromium/pin.json`](chromium/pin.json)).
- **Current Gradle APK Engine Status (Blocker Notice)**:
  - The standard Gradle build (`./gradlew :app:assembleDebug`) currently runs on **Android System WebView** because compiling full upstream Chromium C++ (`~100 GB` source, `>= 32 GB` RAM, `depot_tools`, `gn`/`ninja`) cannot execute inside standard cloud Gradle sandboxes or 14 GB GitHub-hosted runners.
  - **About Helix** reports the **real live runtime engine** from `WebView.getCurrentWebViewPackage()` and `WebSettings.getDefaultUserAgent()`—never a spoofed version string.
  - The CI release workflow (`.github/workflows/android-apk-release.yml`) labels Gradle debug outputs explicitly as **`helix-browser-webview-dev-*.apk`** and **blocks tagged production releases** if native Chromium libraries (`libchrome.so` / `libmonochrome.so`) are not bundled.
  - Full native Chromium Android compilation with `enable_desktop_android_extensions = true` is configured in [`.github/workflows/chromium-native-engine-staged.yml`](.github/workflows/chromium-native-engine-staged.yml) for a self-hosted Linux x64 runner (`>= 32 GB` RAM, `>= 150 GB` SSD).

---

## Implemented Features (Verified in Current Android Shell)

- **Clean Mainstream Interface**:
  - Compact single-row address pill & balanced 5-action navigation bar (configurable bottom/top placement) with zero redundant header logos.
  - **Chrome / Brave-style Hierarchical Settings**: Searchable Settings home opening dedicated subpages (`Search engine`, `Homepage and appearance`, `Toolbar and navigation`, `Tabs`, `Extensions`, `Privacy and security`, `Site settings`, `Downloads`, `Performance`, `Accessibility`, `Advanced`, and live runtime `About Helix`).
  - Zero pre-seeded demo data on fresh installs (clean empty states for shortcuts, bookmarks, history, downloads, and extensions).
- **Browsing & Tabs**:
  - Multi-tab engine preserving live tab state, color-coded **Tab Groups**, **Pinned Tabs**, **Duplicate Tab**, **Recently Closed recovery**, **Session Restoration**, and isolated **Private Tabs**.
  - **Reader Mode**, **Find in Page**, **Desktop Site Mode** (derived cleanly from live runtime UA), **Page Translation**, **Voice Search**, offline **ISO/IEC 18004 QR Code sharing**, and **Android DownloadManager** integration.
- **Local Privacy Shield**:
  - Pre-fetch network request blocking (`shouldInterceptRequest`) for ads, trackers, cryptominers/malware, custom filter rules, and per-site allowlist—100% local on device.
  - HTTPS-First upgrades, Third-Party Cookie controls, `DNT: 1` / `Sec-GPC: 1` headers, Pop-up blocking, Fingerprinting hardening, and Clear Browsing Data.
- **Themes & Homepage**:
  - Light, Dark, System, **AMOLED True Black**, 5 Accent Palettes, high-resolution astronomy wallpapers + zero-permission Android Photo Picker custom wallpapers, and Android reduced-motion support.

---

## Documentation
- [`chromium/pin.json`](chromium/pin.json) & [`chromium/args.gn`](chromium/args.gn) — Pinned Chromium `159.0.8154.58` revision & GN flags.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — Engine status, module layout, and CI verification gates.
- [`docs/MUSE_COMPATIBILITY.md`](docs/MUSE_COMPATIBILITY.md) — Exact API requirements and current test status for **Muse from Meta** (`jnakhhjmpmoohbjgfccbccfoifnmbdjd`).
