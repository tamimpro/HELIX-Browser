# Muse from Meta (`jnakhhjmpmoohbjgfccbccfoifnmbdjd`) — Android Compatibility Analysis

**Policy of Honesty**: Helix Browser never mocks, alters, or claims false compatibility with the official **Muse from Meta** Chrome Extension (`https://chromewebstore.google.com/detail/muse-from-meta/jnakhhjmpmoohbjgfccbccfoifnmbdjd`). This document details the exact APIs Muse requires, what works in the current Android WebView APK shell, and the exact native Chromium build required for full Muse execution.

---

## 1. What Official Muse from Meta Requires

Based on technical investigation of the official Chrome Web Store listing and Meta's architecture documentation for Muse:

1. **Manifest V3 Service Worker (`background.service_worker`)**: Persistent event-driven background orchestration on a privileged `chrome-extension://<id>/` origin.
2. **Chrome Side Panel API (`chrome.sidePanel`)**: Muse renders its interactive agent workspace inside Chrome's native side panel alongside the live webpage, preserving session state across navigations.
3. **Tab Groups Isolation (`chrome.tabGroups` + `chrome.tabs`)**: Muse creates and isolates its automated browsing actions inside a dedicated Chrome Tab Group, restricting its active control boundary to tabs in that group.
4. **Page Reading & Interaction (`chrome.scripting`, Content Scripts, DOM/Automation hooks)**: Injects isolated-world scripts into authorized tabs to read page state and execute user-approved multi-step workflows.
5. **Account Auth & Secure Storage (`chrome.storage`, Chrome Identity / Session Cookies)**: Maintains Meta account authentication and user approval preferences without leaking raw browser autofill passwords.

---

## 2. Exact Compatibility Matrix: WebView APK Shell vs. Native Chromium Engine

| Required Capability | Helix Gradle APK (Android System WebView) | Helix Native Chromium Build (`chromium/args.gn`) | Notes |
|---|---|---|---|
| **CRX2 / CRX3 & ZIP Unpacking + Manifest V3 Validation** | **Implemented** | **Implemented** | Real binary `Cr24` parser in `CrxPackageParser.kt` with Zip-Slip protection. |
| **Mobile Side Panel UI Host (Expand / Collapse / Floating Bubble)** | **Implemented** | **Implemented** | Compose panel host in `ExtensionSidePanelHost.kt` preserves state across tab switches. |
| **Content Script Pattern Matching & `chrome.storage.local` Bridge** | **Partial (JS Bridge)** | **Full (Isolated Worlds)** | Runs in page context via `ExtensionRuntimeBridge.kt`; lacks Blink isolated worlds. |
| **MV3 `background.service_worker` (`chrome-extension://` origin)** | **Not Supported by Android WebView** | **Supported** | Requires Chromium C++ `ExtensionSystem` compiled with `enable_desktop_android_extensions = true`. |
| **`chrome.sidePanel` C++ Lifecycle Binding** | **Not Supported by Android WebView** | **Supported (requires Android SidePanelCoordinator patch)** | Desktop Chromium's `SidePanelCoordinator` must bind its `WebContents` to Helix's mobile bottom/side sheet view. |
| **`chrome.tabGroups` & `chrome.scripting` Native APIs** | **Not Supported by Android WebView** | **Supported** | Exposed natively by upstream Chromium Desktop-Android extension builds (similar to Ultimatum Browser). |
| **Official Muse Acceptance Test (Login + Live Agent Tasks)** | **NOT PASSED (Blocked by WebView Engine)** | **Target Architecture** | Cannot pass on stock Android WebView without compiling native Chromium C++. |

---

## 3. Why Android WebView Cannot Run Official Muse

Android's `android.webkit.WebView` strips out the entire `//chrome/browser/extensions` and `//extensions` C++ subsystems. Specifically:
- It does not register the `chrome-extension://` URL scheme or extension process isolation.
- It cannot spawn Manifest V3 Service Workers with extension permissions.
- It does not implement `chrome.sidePanel`, `chrome.tabGroups`, `chrome.scripting`, or Chrome Web Store CRX verification/update pipelines.

Any Android browser claiming to run official Muse inside a plain Android WebView without native Chromium extension compilation is either mocking Muse or breaking its security model.

---

## 4. Genuine Path to Full Muse Compatibility (Native Chromium Desktop-Android)

Following the modern upstream Chromium approach pioneered by Chromium's `AndroidDesktop_arm64` builds and open-source Android extension forks (such as **Ultimatum**, superseding the deprecated **Kiwi Browser**):

1. **Pinned Upstream Chromium Release**: `135.0.7049.111` (stable security-patched branch).
2. **GN Build Flags** (see [`chromium/args.gn`](../chromium/args.gn)):
   - `target_os = "android"`
   - `target_cpu = "arm64"`
   - `enable_desktop_android_extensions = true`
   - `enable_guest_view = true`
3. **Mobile Side Panel Bridge**:
   - Hook Chromium's `SidePanelRegistry` / `SidePanelWebUIView` `WebContents` into Helix's Compose `ExtensionSidePanelOverlay` container so `chrome.sidePanel.open()` opens Helix's expandable/minimizable mobile panel without reloading Muse's `WebContents` during tab switches or minimization.
4. **Build Infrastructure**:
   - See [`.github/workflows/chromium-native-engine-staged.yml`](../.github/workflows/chromium-native-engine-staged.yml) for the self-hosted Linux x64 runner pipeline (32+ GB RAM, 150+ GB NVMe SSD required).
