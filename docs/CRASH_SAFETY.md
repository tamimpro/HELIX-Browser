# Helix crash-safety rules

These rules exist because the GeckoView build crashed on open. They are
short on purpose. Every new feature should follow them.

## The rules

1. **GeckoView is UI-thread only.** `GeckoRuntime.create`, `GeckoSession`
   creation, `loadUri`, add-on operations and storage clearing must run on
   the main thread. Starting the engine from a background thread can poison
   the native engine and crash the app on open. Use
   `SafeCall.runOnMainThread` or check `SafeCall.isMainThread()` first.
2. **Risky boundaries never throw into the UI.** Engine start, session
   operations, downloads, file access, intent launching, add-on operations
   and delegate callbacks go through `SafeCall.safeRun` or
   `SafeCall.safeCall`. A failure shows a toast or a friendly screen, never
   a dead app.
3. **Engine failure is a screen, not a crash.** If the engine cannot start,
   `getOrCreateView` returns null and the UI shows the error screen with a
   retry button. Tabs, bookmarks and history stay usable.
4. **Untrusted input is validated.** URLs from pages, intents and downloads
   are scheme-checked (`SafeCall.isSafeWebUrl`). Server-supplied file names
   are sanitized (`SafeCall.sanitizeFileName`) before touching storage.
   Add-ons install only from https links.
5. **Background work cannot crash the app.** Database and file work runs
   through the ViewModel `launchIo` helper with an exception handler.
   Settings use a corruption handler and fall back to defaults. Room uses
   destructive migration fallback.
6. **Startup stays light.** Nothing heavy runs in `Application.onCreate`
   (Gecko child processes run it too). The engine warms up on the main
   thread shortly after the first frame. Add-ons load when their screen
   opens, not at startup.
7. **Last resort is friendly.** `CrashGuard` catches anything still
   uncaught, saves a short report, and restarts into a dialog that explains
   what happened. A loop guard stops restart cycles.
8. **Native packaging stays legacy.** `packaging.jniLibs.useLegacyPackaging`
   and `android:extractNativeLibs="true"` stay set, matching how Mozilla
   ships GeckoView APKs, so `libxul.so` always loads.

## Where the helpers live

- `app/src/main/java/com/example/core/SafeCall.kt`: safeRun, safeCall,
  thread helpers, URL and file name validation.
- `app/src/main/java/com/example/core/CrashGuard.kt`: global handler,
  report saving, restart with loop guard.
