# Muse from Meta (`jnakhhjmpmoohbjgfccbccfoifnmbdjd`) — Compatibility & Test Status

**Current Acceptance Test Status**: **NOT PASSED (Blocked by Android System WebView Engine)**

Official Chrome Web Store listing:
`https://chromewebstore.google.com/detail/muse-from-meta/jnakhhjmpmoohbjgfccbccfoifnmbdjd`

---

## 1. Exact Blocker

This repository's standard Gradle APK currently runs on **Android System WebView** rather than a compiled native Chromium `159.0.8154.58` binary because full Chromium C++ compilation cannot execute in this Gradle build sandbox (requires Linux x64 host with >= 32 GB RAM, >= 150 GB SSD, `depot_tools`, and live Android device/emulator testing).

Android System WebView strips out `//chrome/browser/extensions` and `//extensions`, so the following APIs required by official **Muse from Meta** are **unavailable** until the native Chromium build is compiled and linked:

- `chrome-extension://` privileged extension origins & CRX3 signature verification via Chromium `ExtensionService`
- Manifest V3 `background.service_worker` lifecycle
- `chrome.sidePanel` C++ `SidePanelCoordinator` integration
- `chrome.tabGroups` isolated agent tab groups
- `chrome.scripting` isolated-world execution
- Direct Chrome Web Store installation & Meta account auth persistence inside extension origins

## 2. What Currently Works in the Android Shell APK

- Local `.crx` (v2/v3) & `.zip` package unpacking with Zip-Slip path validation (`CrxPackageParser.kt`)
- `manifest.json` inspection (version, manifest_version, permissions, host_permissions, content_scripts, side_panel/popup paths)
- Basic page-context content script injection & `chrome.storage.local` bridge for simple local scripts
- Compose Mobile Side Panel UI host (compact, expanded, minimized floating bubble) ready to host native `WebContents` once linked

## 3. Required Steps to Pass Official Muse Acceptance Tests

1. Provision a self-hosted Linux x64 runner (`[self-hosted, linux, x64, chromium-builder]`, >= 32 GB RAM, >= 150 GB NVMe SSD).
2. Run [`.github/workflows/chromium-native-engine-staged.yml`](../.github/workflows/chromium-native-engine-staged.yml) targeting pinned Chromium **`159.0.8154.58`** (`chromium/pin.json`) with `enable_desktop_android_extensions = true` (`chromium/args.gn`).
3. Bind Chromium's `SidePanelWebUIView` `WebContents` into Helix's mobile side panel container so `chrome.sidePanel.open()` preserves Muse state across tab switches and minimization.
4. Install the compiled native APK on a physical Android device or ARM64 emulator and execute end-to-end tests against the live Chrome Web Store Muse extension (install, sign-in, side-panel open, tab-group automation, minimize/restore).
