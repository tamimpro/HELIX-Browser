# Helix Browser

**Helix Browser** is an astronomy-inspired Android browser built with Kotlin, Jetpack Compose, Material Design 3, Room, and DataStore, architected around privacy-first request blocking, multi-tab workflows, and an honest two-tier Chromium extension architecture.

---

## Core Capabilities

- **Astronomy-Inspired Homepage ("Window into the Universe")**:
  - High-resolution deep-space wallpapers (Helix Nebula, Spiral Galaxy, Alpine Observatory, Cosmic Violet) plus custom user photos via zero-permission Android Photo Picker.
  - Adjustable background dim intensity, blur radius, glass card opacity, and a low-power animated starfield respecting reduced-motion settings.
  - Pre-configured editable astronomy shortcuts: **Stellarium Web**, **NASA Eyes**, **ESA Sky**, **Aladin Lite**, **Astrometry.net**, and **SIMBAD**.
- **Complete Browser Workspace**:
  - Multi-tab engine preserving live DOM state across tab switches, **Tab Groups** (color-coded), **Pinned Tabs**, **Duplicate Tab**, **Close Other Tabs**, **Recently Closed Tab recovery**, **Session Restoration**, and isolated **Private Tabs**.
  - Smart address/search bar with selectable search engines (DuckDuckGo, Google, Brave Search, Startpage, Ecosia, Custom `{query}` URL), live history/bookmark suggestions, Voice Search, native Share, and offline **ISO/IEC 18004 QR Code** sharing.
  - **Desktop Site Mode**, **Custom User-Agent**, **Reader Mode** (JS article extractor with font sizing & Sepia mode), **Find in Page**, **Page Translation**, **Fullscreen Video**, **WebRTC Camera/Mic/Location runtime prompts**, and **Native DownloadManager** integration.
- **Built-In Request-Level Privacy Shield**:
  - Intercepts and blocks ads, trackers, cryptominers/malware, and custom filter rules **before** downloading network bytes (`shouldInterceptRequest`).
  - Per-site allowlist, HTTPS-First mode, Third-Party Cookie controls, `DNT: 1` / `Sec-GPC: 1` headers, Fingerprinting hardening, and Clear Browsing Data.
  - 100% local on-device filter evaluation—zero telemetry.
- **Extension Manager & Mobile Side Panel**:
  - Real local **`.crx` (v2/v3) and `.zip`** Chrome extension package parser with Zip-Slip protection and `manifest.json` inspection.
  - Content-script injection and `chrome.storage.local` / `chrome.runtime` JS bridge for compatible content-script packages.
  - Smooth animated **Mobile Extension Side Panel** (Compact / Expanded split / Draggable minimized floating bubble) that preserves state across tab switches.
  - **Honest Muse from Meta (`jnakhhjmpmoohbjgfccbccfoifnmbdjd`) Readiness Diagnostics** — see [`docs/MUSE_COMPATIBILITY.md`](docs/MUSE_COMPATIBILITY.md) for the exact technical requirements and native Chromium build pipeline.
- **Themes & Searchable Settings**:
  - Light, Dark, Automatic System, **AMOLED True Black**, 5 Accent Palettes, Top/Bottom toolbar layout, JSON Settings & Bookmarks Import/Export, and full searchable Settings hub.

---

## Building the Android Shell APK

### Prerequisites
- JDK 17+
- Android SDK (compileSdk 36, minSdk 24)

### Build Commands
```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build Debug APK
./gradlew :app:assembleDebug

# Build Release APK (uses signing environment variables or GitHub Secrets)
./gradlew :app:assembleRelease
```

The generated APKs are located at:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

---

## Automated GitHub Releases & Staged Chromium Native Engine CI

1. **Android Shell APK Releases** (`.github/workflows/android-apk-release.yml`):
   - Runs automatically on pushes, pull requests, and `v*` version tags (e.g. `git tag v1.0.0 && git push origin v1.0.0`).
   - Runs unit tests, builds Debug & Release APKs, generates SHA-256 checksums, uploads workflow artifacts, and publishes direct downloadable `.apk` assets to GitHub Releases.
   - Required GitHub Secrets for signed release APKs: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`.
2. **Staged Native Chromium Engine Build** (`.github/workflows/chromium-native-engine-staged.yml`):
   - Standard GitHub-hosted runners (14 GB free disk / 7–16 GB RAM) **cannot** compile full upstream Chromium for Android (`~100 GB` checkout + `32–64 GB` RAM + hours of Ninja compilation).
   - This repository therefore includes a dedicated **self-hosted Linux x64 runner workflow** pinned to Chromium `135.0.7049.111` using [`chromium/args.gn`](chromium/args.gn) with `enable_desktop_android_extensions = true` and `enable_guest_view = true`.

---

## Documentation
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — System architecture, storage, engine abstraction, and security model.
- [`docs/MUSE_COMPATIBILITY.md`](docs/MUSE_COMPATIBILITY.md) — Deep technical analysis of **Muse from Meta** (`jnakhhjmpmoohbjgfccbccfoifnmbdjd`) on Android, current Android WebView limitations, and the upstream Chromium `enable_desktop_android_extensions` roadmap.
- [`chromium/args.gn`](chromium/args.gn) — Pinned Chromium GN build arguments for Android Desktop Extensions.
