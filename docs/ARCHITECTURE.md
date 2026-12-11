# Helix Browser — Architecture & Native Chromium Integration

## 1. Honest Current Engine Status

Helix Browser's UI shell, tab state management, local storage (Room + DataStore), request-level Privacy Shield, and hierarchical Settings are built in Kotlin and Jetpack Compose.

### Current Build Limitation
- Compiling upstream Chromium `159.0.8154.58` (`refs/branch-heads/8154`, branch base `5abc82b75a12aba2070f008c93349d463e81dc10`) requires `depot_tools`, ~100–150 GB disk space, 32–64 GB RAM, and several hours of Linux x64 `gn`/`ninja` compilation.
- Because those resources are unavailable in standard Gradle containers and GitHub-hosted runners, the Gradle APK currently runs on **Android System WebView** and is explicitly labeled `webview-dev` in `BuildConfig.BUILD_CHANNEL` and in CI artifacts.
- **No Silent Misrepresentation**:
  - `About Helix` inspects live runtime values via `WebView.getCurrentWebViewPackage()` and `WebSettings.getDefaultUserAgent()`.
  - Tagged production releases in `.github/workflows/android-apk-release.yml` intentionally **fail** unless compiled native Chromium `.so` libraries are present in the APK.

## 2. Reproducible Native Chromium Pipeline

1. **Source Pinning**: [`chromium/pin.json`](../chromium/pin.json) pins the latest generally released Android Stable revision (`159.0.8154.58` as of `2026-12-11`; `160.0.8195.35` is excluded while in Early Stable rollout).
2. **GN Build Arguments**: [`chromium/args.gn`](../chromium/args.gn) enables `enable_desktop_android_extensions = true` and `enable_guest_view = true`.
3. **Self-Hosted CI**: [`.github/workflows/chromium-native-engine-staged.yml`](../.github/workflows/chromium-native-engine-staged.yml) checks out `refs/tags/159.0.8154.58`, verifies `chrome/VERSION` against `chromium/pin.json`, compiles `chrome_public_apk`, verifies bundled `libchrome.so`/`libmonochrome.so`, and attaches SHA-256 checksums.
4. **Update Process**: When a new general Android Stable release is announced on `chromereleases.googleblog.com` / `chromiumdash.appspot.com`, update `chromium/pin.json` and `app/build.gradle.kts` (`PINNED_CHROMIUM_*` fields); CI verifies both files stay strictly in sync.

## 3. Clean Production Install Policy

- Production installs start with **zero** seeded demo tabs, shortcuts, history, bookmarks, downloads, or mock extensions.
- Default search engine is **Google** (`https://www.google.com/search?q=%s`).
- All privacy filtering runs locally on-device with zero telemetry.
