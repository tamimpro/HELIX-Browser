# Helix Browser — Software Architecture

## 1. Two-Tier Engine Strategy

Helix Browser cleanly separates the **Android UI Shell & Data Layer** (Kotlin + Jetpack Compose + Room + DataStore) from the **Web & Extension Runtime Engine**:

```
┌────────────────────────────────────────────────────────────────────┐
│                    Helix Compose UI Shell                          │
│  Cosmic Homepage • Tab Switcher & Groups • Mobile Side Panel Host  │
│  Privacy Shield • Bookmarks/History/Downloads • Searchable Settings│
└───────────────────────────────┬────────────────────────────────────┘
                                │ MVVM StateFlow (BrowserViewModel)
┌───────────────────────────────▼────────────────────────────────────┐
│                     BrowserEngineManager                           │
│  Tab Pool • Pre-Fetch AdBlock • Reader Extractor • Find-in-Page    │
│  CRX2/CRX3 Parser • Extension Content Bridge • DownloadManager     │
└───────────────────────┬──────────────────────────┬─────────────────┘
                        │                          │
        ┌───────────────▼─────────────┐  ┌─────────▼──────────────────────┐
        │ Tier 1 (Gradle APK Default) │  │ Tier 2 (Native Chromium Build) │
        │ Android System WebView      │  │ Upstream Chromium 135.0.7049.111│
        │ - Real modern web rendering │  │ - enable_desktop_android_      │
        │ - Request-level AdBlock     │  │   extensions = true            │
        │ - Local CRX/ZIP unpacking   │  │ - MV3 Service Workers          │
        │ - Content-script injection  │  │ - Native chrome.sidePanel      │
        │ - Local side-panel HTML host│  │ - Native chrome.tabGroups      │
        └─────────────────────────────┘  └────────────────────────────────┘
```

## 2. Package Structure

- `com.example.data.model`: Immutable UI, Tab, TabGroup, Wallpaper, SearchEngine, and Settings models.
- `com.example.data.local`:
  - `HelixDatabase` (Room SQLite, local-only): `shortcuts`, `bookmarks`, `history`, `downloads`, `saved_tabs`, `adblock_rules`, `installed_extensions`, `site_settings`.
  - `PreferencesRepository` (Jetpack DataStore): Theme, AMOLED black, accent palette, wallpaper atmosphere sliders, privacy & performance switches, JSON export/import.
- `com.example.privacy`:
  - `AdBlockEngine`: Lock-free concurrent domain & URL fragment matcher evaluated synchronously inside `shouldInterceptRequest()` before any bytes are downloaded over the network.
- `com.example.extensions`:
  - `CrxPackageParser`: Reads binary CRX2/CRX3 headers (`Cr24`), skips header/signature offsets, extracts ZIP payloads safely into app-private storage (`filesDir/helix_extensions/`) with canonical-path Zip-Slip protection, resolves `_locales/*/messages.json`, and parses `manifest.json`.
  - `ExtensionRuntimeBridge`: Matches `content_scripts.matches` rules against active URLs, injects extension CSS/JS, exposes a `chrome.storage.local` + `chrome.runtime` JS bridge, and publishes the honest `MUSE_API_MATRIX`.
- `com.example.browser`:
  - `BrowserEngineManager`: Maintains per-tab WebView instances (preserving scroll/DOM across tab switches), throttles inactive tabs (`onPause`), applies private tab cookie/storage isolation, enforces HTTPS-First upgrades, injects `DNT: 1` / `Sec-GPC: 1`, and forwards WebRTC/Geolocation requests to Android runtime permissions.
  - `BrowserViewModel`: Coordinates all Flows, session restoration, downloads, bookmarks, history, extensions, and side panel modes.
- `com.example.ui.*`: Material 3 theme engine, bundled Google Fonts (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`), GPU-friendly twinkling starfield canvas, pure-Kotlin ISO/IEC 18004 QR code matrix encoder, and full Compose screens.

## 3. Privacy & Security Model

- **Zero Telemetry**: Helix does not phone home, sync browsing history to third-party servers, or query external ad-blocking APIs.
- **Zero-Permission Media & File Access**: Uses Android Photo Picker (`PickVisualMedia`) for custom wallpapers and Storage Access Framework (`OpenDocument` / `CreateDocument`) for `.crx`/`.zip` packages and JSON export/import—requiring no broad storage permissions.
- **Archive Extraction Safety**: All `.crx`/`.zip` archive entries are validated against `targetDir.canonicalPath` before writing to prevent Zip-Slip directory traversal.
- **Private Session Separation**: Private tabs disable cookies, DOM storage, and disk caching, skip history/session persistence, and flush temporary session state when closed.
- **Known Limitation**: Browser-side ad blocking prevents blocked third-party network requests from being fetched, but cannot prevent first-party websites from storing data directly submitted to their own servers.
