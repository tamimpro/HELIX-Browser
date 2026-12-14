package com.example.browser

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.URLUtil
import com.example.BuildConfig
import com.example.core.SafeCall
import com.example.data.model.BrowserSettings
import com.example.data.model.DohProvider
import com.example.data.model.isYouTubeUrl
import com.example.data.model.normalizeYouTubeUrl
import com.example.data.model.privacyPrefsFor
import com.example.data.model.ReaderArticle
import com.example.data.model.RuntimeEngineInfo
import com.example.privacy.AdBlockEngine
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoPreferenceController
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.MediaSession
import org.mozilla.geckoview.PageExtractionController
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebRequestError
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/** A web permission (camera, mic, location, notifications) awaiting the user's answer. */
data class PendingWebPermission(
    val tabId: String,
    val origin: String,
    val resources: List<String>,
    val onResult: (Boolean) -> Unit
)

/** A page prompt (alert, confirm, text, choice, auth, date, color) awaiting the user. */
data class PendingPrompt(
    val title: String,
    val message: String,
    val kind: Kind,
    val options: List<String> = emptyList(),
    val defaultValue: String = "",
    val onConfirm: (String?) -> Unit,
    val onDismiss: () -> Unit
) {
    enum class Kind { ALERT, CONFIRM, TEXT, CHOICE, AUTH, DATE_TIME, COLOR, BEFORE_UNLOAD }
}

data class AddOnInfo(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val enabled: Boolean,
    val optionsPageUrl: String?,
    val homepageUrl: String?
)

/**
 * GeckoView engine: one GeckoRuntime for the app, one GeckoSession per tab.
 * Private tabs use Gecko private mode, so cookies and site data are fully
 * isolated from normal tabs. Tracking protection, HTTPS-Only mode and
 * DNS-over-HTTPS are applied from [BrowserSettings].
 */
class BrowserEngineManager(
    private val appContext: Context,
    private val adBlockEngine: AdBlockEngine
) {
    private class TabState(
        val session: GeckoSession,
        val isPrivate: Boolean,
        var isDesktopMode: Boolean
    ) {
        var url: String = ""
        var title: String = ""
        var isLoading: Boolean = false
        var progress: Int = 0
        var canBack: Boolean = false
        var canForward: Boolean = false
        var loadedOnce: Boolean = false
        var view: GeckoView? = null
        var isMediaPlaying: Boolean = false
        var mediaTitle: String = ""
        var mediaSession: MediaSession? = null
    }

    private val tabs = ConcurrentHashMap<String, TabState>()
    private val sessionToTabId = ConcurrentHashMap<GeckoSession, String>()

    @Volatile
    var currentSettings: BrowserSettings = BrowserSettings()

    @Volatile
    private var runtime: GeckoRuntime? = null

    var onTabStateChanged: ((tabId: String, url: String, title: String, isLoading: Boolean, progress: Int, canBack: Boolean, canForward: Boolean) -> Unit)? = null
    var onPageVisited: ((tabId: String, url: String, title: String, isPrivate: Boolean) -> Unit)? = null
    var onRequestBlocked: ((tabId: String) -> Unit)? = null
    var onDownloadRequested: ((url: String, userAgent: String, contentDisposition: String, mimeType: String, contentLength: Long) -> Unit)? = null
    var onPermissionRequested: ((PendingWebPermission) -> Unit)? = null
    var onFullscreenChanged: ((tabId: String, fullScreen: Boolean) -> Unit)? = null
    var onScrollChanged: ((tabId: String, scrollY: Int) -> Unit)? = null
    var onVideoAspect: ((width: Int, height: Int) -> Unit)? = null
    var onFullscreenScriptExit: (() -> Unit)? = null
    var onPageStarted: ((tabId: String) -> Unit)? = null
    var onFindMatchesUpdated: ((activeOrdinal: Int, totalMatches: Int) -> Unit)? = null
    var onNewTabRequested: ((url: String, isPrivate: Boolean) -> Unit)? = null
    var onToast: ((String) -> Unit)? = null
    var onPromptRequested: ((PendingPrompt) -> Unit)? = null
    var onFilePromptRequested: ((mimeTypes: Array<String>, multiple: Boolean, result: (List<Uri>) -> Unit) -> Unit)? = null
    var onContextMenu: ((tabId: String, linkUri: String?, srcUri: String?, linkText: String?) -> Unit)? = null
    var onEngineError: ((String) -> Unit)? = null
    var onMediaPlaybackChanged: ((tabId: String, isPlaying: Boolean, title: String) -> Unit)? = null

    /** Last engine start failure, shown on the friendly error screen. */
    @Volatile
    var lastEngineError: String? = null
        private set

    // ------------------------------------------------------------ runtime

    /**
     * The one GeckoRuntime, or null when it cannot start. GeckoRuntime.create
     * is UI-thread only; calling it from a background thread can poison the
     * native engine and crash the app on open, so off-main calls refuse here
     * instead of touching Gecko at all.
     */
    fun runtimeOrNull(): GeckoRuntime? {
        runtime?.let { return it }
        if (!SafeCall.isMainThread()) {
            lastEngineError = "Engine start was requested off the main thread."
            return null
        }
        synchronized(this) {
            runtime?.let { return it }
            val created = SafeCall.safeCall<GeckoRuntime?>("engine-create", null) {
                GeckoRuntime.create(appContext, buildRuntimeSettings(currentSettings))
            }
            if (created == null) {
                lastEngineError =
                    "The Firefox engine could not start on this device. " +
                        "It needs a 64-bit (arm64) phone and enough free storage."
                SafeCall.safeRun("engine-error-callback") {
                    onEngineError?.invoke(lastEngineError.orEmpty())
                }
                return null
            }
            runtime = created
            lastEngineError = null
            applyGeckoPrefs(currentSettings)
            installYouTubeHelper(created)
            return created
        }
    }

    /** Warm the engine early so the first page feels instant. Safe from any thread. */
    fun warmUp() {
        SafeCall.runOnMainThread("engine-warmup") {
            runtimeOrNull()?.let { rt -> SafeCall.safeRun("engine-warmup-run") { rt.warmUp() } }
        }
    }

    private fun buildRuntimeSettings(s: BrowserSettings): GeckoRuntimeSettings {
        val cb = ContentBlocking.Settings.Builder()
            .antiTracking(
                if (s.trackerBlockEnabled) ContentBlocking.AntiTracking.STRICT
                else ContentBlocking.AntiTracking.NONE
            )
            .enhancedTrackingProtectionLevel(
                if (s.trackerBlockEnabled) ContentBlocking.EtpLevel.STRICT
                else ContentBlocking.EtpLevel.DEFAULT
            )
            .cookieBehavior(
                if (s.blockThirdPartyCookies) {
                    ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS
                } else {
                    ContentBlocking.CookieBehavior.ACCEPT_ALL
                }
            )
            .cookieBehaviorPrivateMode(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS)
            .safeBrowsing(
                if (s.malwareBlockEnabled) ContentBlocking.SafeBrowsing.DEFAULT
                else ContentBlocking.SafeBrowsing.NONE
            )
            .strictSocialTrackingProtection(s.trackerBlockEnabled)
            .queryParameterStrippingEnabled(s.trackerBlockEnabled)
            .queryParameterStrippingPrivateBrowsingEnabled(true)
            .build()

        val builder = GeckoRuntimeSettings.Builder()
            .contentBlocking(cb)
            .javaScriptEnabled(s.javascriptEnabled)
            .globalPrivacyControlEnabled(s.doNotTrackEnabled)
            .allowInsecureConnections(
                if (s.httpsFirstEnabled) GeckoRuntimeSettings.HTTPS_ONLY
                else GeckoRuntimeSettings.ALLOW_ALL
            )
            .fontSizeFactor(s.textScalePercent.coerceIn(75, 200) / 100f)
            .automaticFontSizeAdjustment(false)
            .extensionsProcessEnabled(true)
            .extensionsWebAPIEnabled(true)
            .loginAutofillEnabled(true)
            .fissionEnabled(true)

        val dohUri = resolveDohUri(s)
        if (dohUri != null) {
            builder.trustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_FIRST)
            builder.trustedRecursiveResolverUri(dohUri)
            builder.defaultRecursiveResolverUri(dohUri)
        } else {
            builder.trustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_OFF)
        }
        return builder.build()
    }

    private fun resolveDohUri(s: BrowserSettings): String? = when (s.dohProvider) {
        DohProvider.OFF -> null
        DohProvider.CUSTOM -> s.dohCustomUrl.trim().takeIf { it.startsWith("https://") }
        else -> s.dohProvider.uri
    }

    /** Re-apply settings to the live runtime and every open session. */
    fun applySettingsToAll(desktopByTabId: Map<String, Boolean>, privateByTabId: Map<String, Boolean>) {
        if (!SafeCall.isMainThread()) {
            SafeCall.runOnMainThread("engine-apply-settings") {
                applySettingsToAll(desktopByTabId, privateByTabId)
            }
            return
        }
        val s = currentSettings
        runtime?.let { rt ->
            runCatching {
                val cb = rt.settings.contentBlocking
                cb.setAntiTracking(
                    if (s.trackerBlockEnabled) ContentBlocking.AntiTracking.STRICT
                    else ContentBlocking.AntiTracking.NONE
                )
                cb.setEnhancedTrackingProtectionLevel(
                    if (s.trackerBlockEnabled) ContentBlocking.EtpLevel.STRICT
                    else ContentBlocking.EtpLevel.DEFAULT
                )
                cb.setCookieBehavior(
                    if (s.blockThirdPartyCookies) {
                        ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS
                    } else {
                        ContentBlocking.CookieBehavior.ACCEPT_ALL
                    }
                )
                cb.setSafeBrowsing(
                    if (s.malwareBlockEnabled) ContentBlocking.SafeBrowsing.DEFAULT
                    else ContentBlocking.SafeBrowsing.NONE
                )
                rt.settings.setJavaScriptEnabled(s.javascriptEnabled)
                rt.settings.setGlobalPrivacyControl(s.doNotTrackEnabled)
                rt.settings.setAllowInsecureConnections(
                    if (s.httpsFirstEnabled) GeckoRuntimeSettings.HTTPS_ONLY
                    else GeckoRuntimeSettings.ALLOW_ALL
                )
                rt.settings.setFontSizeFactor(s.textScalePercent.coerceIn(75, 200) / 100f)
                val dohUri = resolveDohUri(s)
                if (dohUri != null) {
                    rt.settings.setTrustedRecursiveResolverUri(dohUri)
                    rt.settings.setDefaultRecursiveResolverUri(dohUri)
                    rt.settings.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_FIRST)
                } else {
                    rt.settings.setTrustedRecursiveResolverMode(GeckoRuntimeSettings.TRR_MODE_OFF)
                }
            }
            applyGeckoPrefs(s)
        }
        tabs.forEach { (tabId, state) ->
            state.isDesktopMode = desktopByTabId[tabId] ?: state.isDesktopMode
            applySessionSettings(state)
        }
    }

    private fun applyGeckoPrefs(s: BrowserSettings) {
        val branch = GeckoPreferenceController.PREF_BRANCH_USER
        fun boolPref(name: String, value: Boolean) {
            runCatching { GeckoPreferenceController.setGeckoPref(name, value, branch) }
        }
        fun intPref(name: String, value: Int) {
            runCatching { GeckoPreferenceController.setGeckoPref(name, value, branch) }
        }
        // Encrypted Client Hello: hides the site name from the network (anti SNI blocking).
        boolPref("network.dns.echconfig.enabled", true)
        boolPref("network.dns.http3_echconfig.enabled", true)
        // Back/forward cache for instant back navigation.
        intPref("browser.sessionhistory.max_total_viewers", 4)
        // Privacy level. Balanced keeps the real timezone and natural canvas
        // so Google rarely shows a captcha and score sites do not flag the
        // disguise; Strict spoofs timezone and randomizes canvas.
        val privacy = privacyPrefsFor(s.privacyLevel, s.webRtcEnabled)
        boolPref("privacy.resistFingerprinting", privacy.resistFingerprinting)
        boolPref("privacy.resistFingerprinting.pbmode", privacy.resistFingerprintingPrivate)
        boolPref("privacy.fingerprintingProtection", privacy.fingerprintingProtection)
        boolPref("privacy.fingerprintingProtection.pbmode", true)
        intPref("network.http.referer.trimmingPolicy", 2)
        intPref("network.http.referer.XOriginTrimmingPolicy", 2)
        // Autoplay with sound off by default (0 allow, 1 block audible, 5 block all).
        // YouTube gets an audible exception in the permission delegate.
        intPref("media.autoplay.default", 1)
        // Do Not Track header follows the same toggle as Global Privacy Control.
        boolPref("privacy.donottrackheader.enabled", s.doNotTrackEnabled)
        // WebRTC is off by default in both privacy levels. Host obfuscation
        // alone was not enough: on dual-stack networks the public (srflx)
        // candidate can differ from the connection IP, which privacy score
        // sites flag as an IP leak. With peerconnection disabled, sites
        // cannot gather any candidate at all. When the user turns WebRTC
        // on for video calls, host obfuscation and default-route-only
        // still apply, and Strict still removes host candidates.
        // These prefs apply to new peer connections; open pages may need
        // a reload after toggling, which the Settings copy says.
        boolPref("media.peerconnection.enabled", privacy.webRtcEnabled)
        boolPref("media.peerconnection.ice.obfuscate_host_addresses", privacy.webRtcObfuscateHostAddresses)
        boolPref("media.peerconnection.ice.default_address_only", privacy.webRtcDefaultAddressOnly)
        boolPref("media.peerconnection.ice.no_host", privacy.webRtcNoHost)
        boolPref("media.peerconnection.ice.proxy_only_if_behind_proxy", true)
        boolPref("media.peerconnection.use_document_iceservers", privacy.webRtcEnabled)
    }

    // ------------------------------------------------------------ tabs

    /**
     * The GeckoView for a tab, or null when the engine cannot start. The UI
     * shows a friendly error screen with retry instead of crashing.
     */
    fun getOrCreateView(
        context: Context,
        tabId: String,
        isPrivate: Boolean,
        isDesktopMode: Boolean
    ): GeckoView? {
        if (runtimeOrNull() == null) return null
        return SafeCall.safeCall<GeckoView?>("engine-view", null) {
            val state = tabs.getOrPut(tabId) { createTabState(tabId, isPrivate, isDesktopMode) }
            state.isDesktopMode = isDesktopMode
            applySessionSettings(state)
            val existing = state.view
            if (existing != null && existing.context == context) {
                existing
            } else {
                val view = GeckoView(context)
                view.setSession(state.session)
                state.view = view
                view
            }
        }.also { view ->
            if (view == null && lastEngineError == null) {
                lastEngineError = "The page view could not be created. Please try again."
            }
        }
    }

    private fun createTabState(tabId: String, isPrivate: Boolean, isDesktopMode: Boolean): TabState {
        val session = GeckoSession(
            GeckoSessionSettings.Builder()
                .usePrivateMode(isPrivate)
                .useTrackingProtection(currentSettings.trackerBlockEnabled)
                .allowJavascript(currentSettings.javascriptEnabled)
                .suspendMediaWhenInactive(false)
                .build()
        )
        val state = TabState(session, isPrivate, isDesktopMode)
        sessionToTabId[session] = tabId
        wireDelegates(tabId, state)
        session.open(runtimeOrNull() ?: throw IllegalStateException("Engine unavailable"))
        return state
    }

    fun hasLoaded(tabId: String): Boolean = tabs[tabId]?.loadedOnce == true

    fun currentUrl(tabId: String): String = tabs[tabId]?.url.orEmpty()

    private fun applySessionSettings(state: TabState) {
        runCatching {
            val settings = state.session.settings
            settings.setUseTrackingProtection(currentSettings.trackerBlockEnabled)
            settings.setAllowJavascript(currentSettings.javascriptEnabled)
            // YouTube keeps playing when the tab or app goes to background.
            settings.setSuspendMediaWhenInactive(!isYouTubeUrl(state.url))
            val customUa = currentSettings.customUserAgent.trim()
            when {
                customUa.isNotBlank() -> {
                    settings.setUserAgentMode(GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
                    settings.setUserAgentOverride(customUa)
                }
                state.isDesktopMode -> {
                    settings.setUserAgentMode(GeckoSessionSettings.USER_AGENT_MODE_DESKTOP)
                    settings.setUserAgentOverride(null)
                }
                else -> {
                    settings.setUserAgentMode(GeckoSessionSettings.USER_AGENT_MODE_MOBILE)
                    settings.setUserAgentOverride(null)
                }
            }
        }
    }

    private fun emitState(tabId: String, state: TabState) {
        SafeCall.safeRun("engine-emit-state") {
        onTabStateChanged?.invoke(
            tabId,
            state.url,
            state.title.ifBlank { state.url },
            state.isLoading,
            state.progress,
            state.canBack,
            state.canForward
        )
        }
    }

    // ------------------------------------------------------------ delegates

    private fun wireDelegates(tabId: String, state: TabState) {
        val session = state.session

        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                val safeUrl = url.orEmpty()
                if (safeUrl.isNotBlank() && !safeUrl.startsWith("about:")) {
                    state.url = safeUrl
                    state.loadedOnce = true
                    applySessionSettings(state)
                }
                emitState(tabId, state)
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                state.canBack = canGoBack
                emitState(tabId, state)
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                state.canForward = canGoForward
                emitState(tabId, state)
            }

            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest
            ): GeckoResult<AllowOrDeny>? {
                val uri = request.uri
                val scheme = runCatching { Uri.parse(uri).scheme?.lowercase() }.getOrNull()
                if (scheme != null && scheme !in WEB_SCHEMES) {
                    openExternalScheme(uri)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                // Prefer mobile YouTube on phones; desktop mode opts out.
                val mobileYouTube = normalizeYouTubeUrl(uri, state.isDesktopMode)
                if (mobileYouTube != uri) {
                    SafeCall.safeRun("youtube-mobile-redirect") {
                        state.session.loadUri(mobileYouTube)
                    }
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                if (request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_NEW &&
                    !request.isDirectNavigation
                ) {
                    if (currentSettings.blockPopups && !request.hasUserGesture) {
                        onToast?.invoke("Popup blocked")
                        return GeckoResult.fromValue(AllowOrDeny.DENY)
                    }
                    onNewTabRequested?.invoke(uri, state.isPrivate)
                    return GeckoResult.fromValue(AllowOrDeny.DENY)
                }
                return null
            }

            override fun onNewSession(
                session: GeckoSession,
                uri: String
            ): GeckoResult<GeckoSession>? {
                // window.open() / target=_blank that Gecko routes here: open a Helix tab.
                onNewTabRequested?.invoke(uri, state.isPrivate)
                return null
            }

            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError
            ): GeckoResult<String> {
                state.isLoading = false
                emitState(tabId, state)
                return GeckoResult.fromValue(errorPageDataUri(uri.orEmpty(), error))
            }
        }

        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                SafeCall.safeRun("page-start-callback") {
                    onPageStarted?.invoke(tabId)
                }
                state.isLoading = true
                state.progress = 5
                if (!url.startsWith("about:") && !url.startsWith("data:")) {
                    state.url = url
                    state.loadedOnce = true
                }
                emitState(tabId, state)
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                state.isLoading = false
                state.progress = 100
                emitState(tabId, state)
                val url = state.url
                if (success && (url.startsWith("http://") || url.startsWith("https://"))) {
                    onPageVisited?.invoke(tabId, url, state.title.ifBlank { url }, state.isPrivate)
                }
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                state.progress = progress
                state.isLoading = progress < 100
                emitState(tabId, state)
            }

            override fun onSecurityChange(
                session: GeckoSession,
                securityInfo: GeckoSession.ProgressDelegate.SecurityInformation
            ) {
                emitState(tabId, state)
            }
        }

        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                if (!title.isNullOrBlank()) state.title = title
                emitState(tabId, state)
            }

            override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                SafeCall.safeRun("fullscreen-callback") {
                    onFullscreenChanged?.invoke(tabId, fullScreen)
                }
            }

            override fun onContextMenu(
                session: GeckoSession,
                screenX: Int,
                screenY: Int,
                element: GeckoSession.ContentDelegate.ContextElement
            ) {
                onContextMenu?.invoke(tabId, element.linkUri, element.srcUri, element.linkText)
            }

            override fun onExternalResponse(
                session: GeckoSession,
                response: org.mozilla.geckoview.WebResponse
            ) {
                handleDownload(tabId, state, response)
            }

            override fun onCrash(session: GeckoSession) {
                recoverSession(tabId, state)
            }

            override fun onKill(session: GeckoSession) {
                recoverSession(tabId, state)
            }

            override fun onCloseRequest(session: GeckoSession) {
                // Page asked to close itself; keep the tab, go home instead.
                state.url = ""
                state.loadedOnce = false
                emitState(tabId, state)
            }
        }

        session.scrollDelegate = object : GeckoSession.ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                SafeCall.safeRun("scroll-callback") {
                    onScrollChanged?.invoke(tabId, scrollY)
                }
            }
        }

        session.contentBlockingDelegate = object : ContentBlocking.Delegate {
            override fun onContentBlocked(session: GeckoSession, event: ContentBlocking.BlockEvent) {
                onRequestBlocked?.invoke(tabId)
            }
        }

        session.permissionDelegate = object : GeckoSession.PermissionDelegate {
            override fun onAndroidPermissionsRequest(
                session: GeckoSession,
                permissions: Array<out String>?,
                callback: GeckoSession.PermissionDelegate.Callback
            ) {
                // The app requests Android runtime permissions through the
                // content/media prompt flow; grant here so Gecko can proceed
                // to ask the user through those prompts.
                callback.grant()
            }

            override fun onContentPermissionRequest(
                session: GeckoSession,
                perm: GeckoSession.PermissionDelegate.ContentPermission
            ): GeckoResult<Int> {
                val resource = when (perm.permission) {
                    GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> "LOCATION"
                    GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "NOTIFICATIONS"
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE ->
                        return GeckoResult.fromValue(
                            if (isYouTubeUrl(perm.uri) || isYouTubeUrl(state.url)) {
                                GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                            } else {
                                GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                            }
                        )
                    GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE ->
                        return GeckoResult.fromValue(
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        )
                    else -> return GeckoResult.fromValue(
                        GeckoSession.PermissionDelegate.ContentPermission.VALUE_PROMPT
                    )
                }
                val result = GeckoResult<Int>()
                val origin = runCatching { Uri.parse(perm.uri).host ?: perm.uri }.getOrDefault(perm.uri)
                onPermissionRequested?.invoke(
                    PendingWebPermission(tabId, origin, listOf(resource)) { granted ->
                        result.completeSafely(
                            if (granted) {
                                GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                            } else {
                                GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                            }
                        )
                    }
                ) ?: result.completeSafely(GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY)
                return result
            }

            override fun onMediaPermissionRequest(
                session: GeckoSession,
                uri: String,
                video: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                audio: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                callback: GeckoSession.PermissionDelegate.MediaCallback
            ) {
                if (!currentSettings.webRtcEnabled || currentSettings.blockWebRtcMediaAuto) {
                    callback.reject()
                    return
                }
                val resources = mutableListOf<String>()
                if (!video.isNullOrEmpty()) resources.add("CAMERA")
                if (!audio.isNullOrEmpty()) resources.add("MICROPHONE")
                val origin = runCatching { Uri.parse(uri).host ?: uri }.getOrDefault(uri)
                onPermissionRequested?.invoke(
                    PendingWebPermission(tabId, origin, resources) { granted ->
                        if (granted) {
                            callback.grant(video?.firstOrNull(), audio?.firstOrNull())
                        } else {
                            callback.reject()
                        }
                    }
                ) ?: callback.reject()
            }
        }

        session.promptDelegate = createPromptDelegate(tabId, state)
        session.setMediaSessionDelegate(object : MediaSession.Delegate {
            override fun onActivated(session: GeckoSession, mediaSession: MediaSession) {
                state.mediaSession = mediaSession
            }

            override fun onDeactivated(session: GeckoSession, mediaSession: MediaSession) {
                if (state.mediaSession === mediaSession) state.mediaSession = null
                setMediaPlaying(tabId, state, false)
            }

            override fun onMetadata(
                session: GeckoSession,
                mediaSession: MediaSession,
                meta: MediaSession.Metadata
            ) {
                state.mediaSession = mediaSession
                if (!meta.title.isNullOrBlank()) state.mediaTitle = meta.title.orEmpty()
                if (state.isMediaPlaying) notifyMedia(tabId, state)
            }

            override fun onPlay(session: GeckoSession, mediaSession: MediaSession) {
                state.mediaSession = mediaSession
                setMediaPlaying(tabId, state, true)
            }

            override fun onPause(session: GeckoSession, mediaSession: MediaSession) {
                setMediaPlaying(tabId, state, false)
            }

            override fun onStop(session: GeckoSession, mediaSession: MediaSession) {
                setMediaPlaying(tabId, state, false)
            }
        })
    }

    private fun setMediaPlaying(tabId: String, state: TabState, playing: Boolean) {
        if (state.isMediaPlaying == playing && playing) {
            notifyMedia(tabId, state)
            return
        }
        state.isMediaPlaying = playing
        if (playing) {
            // Keep the playing session active so audio survives tab switches
            // and the app going to background.
            SafeCall.safeRun("media-keep-active") {
                state.session.setActive(true)
                state.session.setPriorityHint(GeckoSession.PRIORITY_HIGH)
            }
        }
        notifyMedia(tabId, state)
    }

    private fun notifyMedia(tabId: String, state: TabState) {
        SafeCall.safeRun("media-callback") {
            onMediaPlaybackChanged?.invoke(
                tabId,
                state.isMediaPlaying,
                state.mediaTitle.ifBlank { state.title }
            )
        }
    }

    fun isMediaPlaying(tabId: String): Boolean = tabs[tabId]?.isMediaPlaying == true

    fun anyMediaPlaying(): Boolean = tabs.values.any { it.isMediaPlaying }

    fun mediaPlay(tabId: String) {
        SafeCall.safeRun("media-play") { tabs[tabId]?.mediaSession?.play() }
    }

    fun mediaPause(tabId: String) {
        SafeCall.safeRun("media-pause") { tabs[tabId]?.mediaSession?.pause() }
    }

    /**
     * Capture a small page preview for the tab switcher. Returns null through
     * the callback when the view is not rendered yet; never throws.
     */
    fun captureThumbnail(tabId: String, onResult: (Bitmap?) -> Unit) {
        val view = tabs[tabId]?.view
        if (view == null || view.width <= 0 || view.height <= 0) {
            onResult(null)
            return
        }
        SafeCall.safeRun("capture-thumbnail") {
            view.capturePixels().accept(
                { bitmap ->
                    val scaled = bitmap?.let { bmp ->
                        runCatching {
                            val targetWidth = 360
                            if (bmp.width <= targetWidth) bmp
                            else Bitmap.createScaledBitmap(
                                bmp,
                                targetWidth,
                                (bmp.height * targetWidth / bmp.width).coerceAtLeast(1),
                                true
                            )
                        }.getOrNull()
                    }
                    SafeCall.runOnMainThread("thumbnail-result") { onResult(scaled) }
                },
                { SafeCall.runOnMainThread("thumbnail-result") { onResult(null) } }
            )
        }
    }

    private fun recoverSession(tabId: String, state: TabState) {
        val url = state.url
        runCatching {
            if (!state.session.isOpen) runtimeOrNull()?.let { state.session.open(it) }
            state.view?.setSession(state.session)
            if (url.isNotBlank()) state.session.loadUri(url)
        }
        onToast?.invoke("Page crashed and was restored")
        emitState(tabId, state)
    }

    private fun createPromptDelegate(
        tabId: String,
        state: TabState
    ): GeckoSession.PromptDelegate = object : GeckoSession.PromptDelegate {

        private fun show(
            prompt: PendingPrompt,
            result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
        ) {
            if (onPromptRequested == null) {
                prompt.onDismiss()
                return
            }
            onPromptRequested?.invoke(prompt)
        }

        override fun onAlertPrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.AlertPrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            show(
                PendingPrompt(
                    title = prompt.title ?: state.title.ifBlank { "Helix Browser" },
                    message = prompt.message.orEmpty(),
                    kind = PendingPrompt.Kind.ALERT,
                    onConfirm = { result.completeSafely(prompt.dismiss()) },
                    onDismiss = { result.completeSafely(prompt.dismiss()) }
                ), result
            )
            return result
        }

        override fun onButtonPrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.ButtonPrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            show(
                PendingPrompt(
                    title = prompt.title ?: "Confirm",
                    message = prompt.message.orEmpty(),
                    kind = PendingPrompt.Kind.CONFIRM,
                    onConfirm = {
                        result.completeSafely(
                            prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.POSITIVE)
                        )
                    },
                    onDismiss = {
                        result.completeSafely(
                            prompt.confirm(GeckoSession.PromptDelegate.ButtonPrompt.Type.NEGATIVE)
                        )
                    }
                ), result
            )
            return result
        }

        override fun onTextPrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.TextPrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            show(
                PendingPrompt(
                    title = prompt.title ?: "Input",
                    message = prompt.message.orEmpty(),
                    kind = PendingPrompt.Kind.TEXT,
                    defaultValue = prompt.defaultValue.orEmpty(),
                    onConfirm = { result.completeSafely(prompt.confirm(it.orEmpty())) },
                    onDismiss = { result.completeSafely(prompt.dismiss()) }
                ), result
            )
            return result
        }

        override fun onAuthPrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.AuthPrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            show(
                PendingPrompt(
                    title = "Sign in required",
                    message = prompt.message ?: "Enter password for ${state.url}",
                    kind = PendingPrompt.Kind.AUTH,
                    onConfirm = { result.completeSafely(prompt.confirm(it.orEmpty())) },
                    onDismiss = { result.completeSafely(prompt.dismiss()) }
                ), result
            )
            return result
        }

        override fun onChoicePrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.ChoicePrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            val choices = prompt.choices.toList()
            show(
                PendingPrompt(
                    title = prompt.title ?: "Choose",
                    message = prompt.message.orEmpty(),
                    kind = PendingPrompt.Kind.CHOICE,
                    options = choices.map { it.label },
                    onConfirm = { picked ->
                        val choice = choices.firstOrNull { it.label == picked }
                        if (choice != null) {
                            result.completeSafely(prompt.confirm(choice.id))
                        } else {
                            result.completeSafely(prompt.dismiss())
                        }
                    },
                    onDismiss = { result.completeSafely(prompt.dismiss()) }
                ), result
            )
            return result
        }

        override fun onColorPrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.ColorPrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            show(
                PendingPrompt(
                    title = "Pick a color",
                    message = "Enter a color like #38bdf8",
                    kind = PendingPrompt.Kind.COLOR,
                    defaultValue = prompt.defaultValue ?: "#38bdf8",
                    onConfirm = { result.completeSafely(prompt.confirm(it?.ifBlank { "#38bdf8" } ?: "#38bdf8")) },
                    onDismiss = { result.completeSafely(prompt.dismiss()) }
                ), result
            )
            return result
        }

        override fun onDateTimePrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.DateTimePrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            show(
                PendingPrompt(
                    title = "Pick date / time",
                    message = "Format depends on the field, for example 2026-12-14 or 14:30",
                    kind = PendingPrompt.Kind.DATE_TIME,
                    defaultValue = prompt.defaultValue.orEmpty(),
                    onConfirm = { result.completeSafely(prompt.confirm(it.orEmpty())) },
                    onDismiss = { result.completeSafely(prompt.dismiss()) }
                ), result
            )
            return result
        }

        override fun onBeforeUnloadPrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.BeforeUnloadPrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            show(
                PendingPrompt(
                    title = "Leave this page?",
                    message = "Changes you made may not be saved.",
                    kind = PendingPrompt.Kind.BEFORE_UNLOAD,
                    onConfirm = { result.completeSafely(prompt.confirm(AllowOrDeny.ALLOW)) },
                    onDismiss = { result.completeSafely(prompt.confirm(AllowOrDeny.DENY)) }
                ), result
            )
            return result
        }

        override fun onFilePrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.FilePrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
            val mimeTypes = prompt.mimeTypes?.takeIf { it.isNotEmpty() } ?: arrayOf("*/*")
            val multiple = prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE
            val handler = onFilePromptRequested
            if (handler == null) {
                result.completeSafely(prompt.dismiss())
                return result
            }
            handler(mimeTypes, multiple) { uris ->
                if (uris.isEmpty()) {
                    result.completeSafely(prompt.dismiss())
                } else {
                    runCatching {
                        result.completeSafely(prompt.confirm(appContext, uris.toTypedArray()))
                    }.onFailure { result.completeSafely(prompt.dismiss()) }
                }
            }
            return result
        }

        override fun onPopupPrompt(
            session: GeckoSession,
            prompt: GeckoSession.PromptDelegate.PopupPrompt
        ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
            val target = prompt.targetUri
            return if (!target.isNullOrBlank() && (!currentSettings.blockPopups)) {
                onNewTabRequested?.invoke(target, state.isPrivate)
                GeckoResult.fromValue(prompt.confirm(AllowOrDeny.ALLOW))
            } else {
                onToast?.invoke("Popup blocked")
                GeckoResult.fromValue(prompt.confirm(AllowOrDeny.DENY))
            }
        }
    }

    // ------------------------------------------------------------ downloads & external

    private fun handleDownload(
        tabId: String,
        state: TabState,
        response: org.mozilla.geckoview.WebResponse
    ) {
        val url = response.uri
        val headers = response.headers
        val contentType = headers["Content-Type"] ?: headers["content-type"] ?: ""
        val disposition = headers["Content-Disposition"] ?: headers["content-disposition"] ?: ""
        val length = (headers["Content-Length"] ?: headers["content-length"])
            ?.toLongOrNull() ?: -1L
        val body = response.body
        if (body != null) {
            // Stream already carries the session cookies; save it directly.
            Thread {
                runCatching {
                    val name = SafeCall.sanitizeFileName(
                        URLUtil.guessFileName(url, disposition, contentType)
                    )
                    val baseDir = appContext.getExternalFilesDir(null) ?: appContext.filesDir
                    val dir = File(baseDir, "Downloads").apply { mkdirs() }
                    var file = File(dir, name)
                    var suffix = 1
                    while (file.exists()) {
                        val dot = name.lastIndexOf('.')
                        val stem = if (dot > 0) name.substring(0, dot) else name
                        val ext = if (dot > 0) name.substring(dot) else ""
                        file = File(dir, "$stem ($suffix)$ext")
                        suffix++
                    }
                    body.use { input -> file.outputStream().use { input.copyTo(it) } }
                    onDownloadRequested?.invoke(
                        file.toURI().toString(), "", disposition, contentType, file.length()
                    )
                }.onFailure { onToast?.invoke("Download failed") }
            }.start()
            return
        }
        runCatching { body?.close() }
        onDownloadRequested?.invoke(
            url,
            GeckoSession.getDefaultUserAgent(),
            disposition,
            contentType,
            length
        )
    }

    private fun openExternalScheme(uri: String) {
        val parsed = runCatching { Uri.parse(uri) }.getOrNull()
        if (parsed == null) {
            onToast?.invoke("Cannot open link")
            return
        }
        if (parsed.scheme == "intent") {
            val fallback = runCatching {
                Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
                    .getStringExtra("browser_fallback_url")
            }.getOrNull()
            val intent = runCatching { Intent.parseUri(uri, Intent.URI_INTENT_SCHEME) }.getOrNull()
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val launched = runCatching { appContext.startActivity(intent) }.isSuccess
                if (launched) return
            }
            if (SafeCall.isSafeWebUrl(fallback)) {
                onNewTabRequested?.invoke(fallback.orEmpty(), false)
                return
            }
            onToast?.invoke("No app found for this link")
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, parsed).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
            .onFailure { onToast?.invoke("No app found for this link") }
    }

    private fun errorPageDataUri(failedUrl: String, error: WebRequestError): String {
        val safeUrl = failedUrl.replace("<", "").replace(">", "").replace("\"", "")
        val html = """
            <!DOCTYPE html><html><head><meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Page could not load</title>
            <style>
              body{font-family:sans-serif;background:#0b1020;color:#e8ecff;margin:0;
                   display:flex;align-items:center;justify-content:center;min-height:100vh}
              .card{max-width:420px;padding:32px;text-align:center}
              h1{font-size:24px} p{color:#aab4d8;line-height:1.5;word-break:break-all}
              a.btn{display:inline-block;margin-top:16px;padding:12px 28px;border-radius:999px;
                    background:#38bdf8;color:#06101c;text-decoration:none;font-weight:bold}
            </style></head><body><div class="card">
            <h1>✦ This page took a wrong turn</h1>
            <p>$safeUrl</p>
            <p>No worries, it happens. The connection may be blocked or offline.
               Helix already uses encrypted DNS to slip past most blocks.
               Check your connection, take a breath, and try again.</p>
            <a class="btn" href="$safeUrl">Try again</a>
            </div></body></html>
        """.trimIndent()
        return "data:text/html;charset=utf-8," + URLEncoder.encode(html, "UTF-8").replace("+", "%20")
    }

    // ------------------------------------------------------------ navigation ops

    fun loadUrl(tabId: String, rawUrl: String) {
        val scheme = rawUrl.substringBefore(':', "").lowercase()
        if (scheme !in WEB_SCHEMES && scheme != "helix") {
            SafeCall.safeRun("engine-load-blocked") { onToast?.invoke("That link type is not supported") }
            return
        }
        val state = tabs[tabId] ?: return
        val url = normalizeYouTubeUrl(rawUrl, state.isDesktopMode)
        state.url = url
        state.loadedOnce = true
        state.isLoading = true
        state.progress = 0
        emitState(tabId, state)
        runCatching { state.session.loadUri(url) }
    }

    fun goBack(tabId: String): Boolean {
        val state = tabs[tabId] ?: return false
        if (!state.canBack) return false
        return SafeCall.safeRun("engine-go-back") { state.session.goBack() }
    }

    fun goForward(tabId: String) {
        val state = tabs[tabId] ?: return
        if (state.canForward) SafeCall.safeRun("engine-go-forward") { state.session.goForward() }
    }

    fun reload(tabId: String) {
        SafeCall.safeRun("engine-reload") { tabs[tabId]?.session?.reload() }
    }

    fun stopLoading(tabId: String) {
        SafeCall.safeRun("engine-stop") { tabs[tabId]?.session?.stop() }
    }

    fun exitFullscreen(tabId: String) {
        runCatching { tabs[tabId]?.session?.exitFullScreen() }
    }

    fun pauseInactiveTabs(activeTabId: String) {
        tabs.forEach { (id, state) ->
            runCatching {
                // A tab playing media stays active for background play.
                state.session.setActive(id == activeTabId || state.isMediaPlaying)
                if (id == activeTabId || state.isMediaPlaying) {
                    state.session.setPriorityHint(GeckoSession.PRIORITY_HIGH)
                } else {
                    state.session.setPriorityHint(GeckoSession.PRIORITY_DEFAULT)
                }
            }
        }
    }

    fun findInPage(tabId: String, query: String) {
        val state = tabs[tabId] ?: return
        if (query.isBlank()) {
            clearFind(tabId)
            return
        }
        runCatching {
            state.session.finder.setDisplayFlags(GeckoSession.FINDER_DISPLAY_HIGHLIGHT_ALL)
            state.session.finder.find(query, GeckoSession.FINDER_FIND_FORWARD)
                .accept { result ->
                    if (result != null) {
                        onFindMatchesUpdated?.invoke(
                            (result.current - 1).coerceAtLeast(0), result.total
                        )
                    }
                }
        }
    }

    fun findNext(tabId: String, forward: Boolean) {
        val state = tabs[tabId] ?: return
        runCatching {
            val flags = if (forward) {
                GeckoSession.FINDER_FIND_FORWARD
            } else {
                GeckoSession.FINDER_FIND_BACKWARDS
            }
            state.session.finder.find(null, flags).accept { result ->
                if (result != null) {
                    onFindMatchesUpdated?.invoke(
                        (result.current - 1).coerceAtLeast(0), result.total
                    )
                }
            }
        }
    }

    fun clearFind(tabId: String) {
        runCatching { tabs[tabId]?.session?.finder?.clear() }
        onFindMatchesUpdated?.invoke(0, 0)
    }

    fun extractReaderArticle(tabId: String, fallbackUrl: String, onResult: (ReaderArticle?) -> Unit) {
        val state = tabs[tabId]
        if (state == null) {
            onResult(null)
            return
        }
        runCatching {
            PageExtractionController.SessionPageExtractor(state.session)
                .getPageContent(PageExtractionController.ContentParams(true, true))
                .accept({ text ->
                    val paragraphs = text.orEmpty()
                        .split(Regex("\\n\\s*\\n"))
                        .map { it.trim() }
                        .filter { it.length >= 28 }
                        .take(80)
                    if (paragraphs.isEmpty()) {
                        onResult(null)
                    } else {
                        onResult(
                            ReaderArticle(
                                title = state.title.ifBlank { "Article" },
                                byline = "",
                                siteName = runCatching {
                                    Uri.parse(fallbackUrl).host.orEmpty()
                                }.getOrDefault(""),
                                paragraphs = paragraphs,
                                sourceUrl = fallbackUrl
                            )
                        )
                    }
                }, { onResult(null) })
        }.onFailure { onResult(null) }
    }

    fun destroyTab(tabId: String) {
        val state = tabs.remove(tabId) ?: return
        sessionToTabId.remove(state.session)
        runCatching {
            state.session.stop()
            state.session.close()
        }
        state.view = null
    }

    fun clearAllWebData(clearCookies: Boolean, clearCache: Boolean, clearStorage: Boolean) {
        if (!SafeCall.isMainThread()) {
            SafeCall.runOnMainThread("engine-clear-data") {
                clearAllWebData(clearCookies, clearCache, clearStorage)
            }
            return
        }
        val rt = runtime ?: return
        var flags = 0L
        if (clearCookies) flags = flags or StorageController.ClearFlags.COOKIES
        if (clearCache) flags = flags or StorageController.ClearFlags.ALL_CACHES
        if (clearStorage) {
            flags = flags or StorageController.ClearFlags.DOM_STORAGES or
                StorageController.ClearFlags.SITE_DATA
        }
        if (flags != 0L) {
            runCatching { rt.storageController.clearData(flags) }
        }
    }

    fun clearPrivateSessionData() {
        // Gecko private mode data lives only in memory and is dropped when the
        // last private session closes; nothing extra to flush.
    }

    fun inspectRuntimeEngineInfo(): RuntimeEngineInfo = RuntimeEngineInfo(
        engineType = "Mozilla GeckoView (Firefox engine)",
        geckoviewVersion = BuildConfig.GECKOVIEW_VERSION,
        userAgent = runCatching { GeckoSession.getDefaultUserAgent() }.getOrDefault(""),
        buildChannel = BuildConfig.BUILD_CHANNEL,
        buildDate = BuildConfig.BUILD_DATE,
        appVersion = BuildConfig.VERSION_NAME
    )

    // ------------------------------------------------------------ add-ons

    /**
     * Built-in YouTube helper extension (assets/helix-youtube): hides the
     * "Open App" promo banner with CSS and reports the fullscreen video
     * size so the activity can orient like the YouTube app. Failure is
     * silent; browsing never depends on it.
     */
    private fun installYouTubeHelper(rt: GeckoRuntime) {
        SafeCall.safeRun("youtube-helper-install") {
            rt.webExtensionController
                .ensureBuiltIn("resource://android/assets/helix-youtube/", YOUTUBE_HELPER_ID)
                .accept({ ext ->
                    if (ext != null) {
                        SafeCall.safeRun("youtube-helper-delegate") {
                            ext.setMessageDelegate(
                                object : WebExtension.MessageDelegate {
                                    override fun onMessage(
                                        nativeApp: String,
                                        message: Any,
                                        sender: WebExtension.MessageSender
                                    ): GeckoResult<Any>? {
                                        SafeCall.safeRun("youtube-helper-message") {
                                            val json = message as? org.json.JSONObject
                                            when (json?.optString("type")) {
                                                "helix-fullscreen-video" -> {
                                                    val w = json.optInt("width", 0)
                                                    val h = json.optInt("height", 0)
                                                    if (w > 0 && h > 0) {
                                                        SafeCall.runOnMainThread("video-aspect") {
                                                            onVideoAspect?.invoke(w, h)
                                                        }
                                                    }
                                                }
                                                "helix-fullscreen-exit" -> {
                                                    SafeCall.runOnMainThread("fullscreen-script-exit") {
                                                        onFullscreenScriptExit?.invoke()
                                                    }
                                                }
                                            }
                                        }
                                        return null
                                    }
                                },
                                "helix"
                            )
                            rt.webExtensionController
                                .setAllowedInPrivateBrowsing(ext, true)
                                .accept({ }, { })
                        }
                    }
                }, { })
        }
    }

    fun listAddOns(onResult: (List<AddOnInfo>) -> Unit) {
        SafeCall.runOnMainThread("addons-list") {
        val rt = runtimeOrNull()
        if (rt == null) {
            onResult(emptyList())
            return@runOnMainThread
        }
        runCatching {
            rt.webExtensionController.list()
                .accept({ list ->
                    onResult(list.orEmpty().filter { it.id != YOUTUBE_HELPER_ID }.map { it.toAddOnInfo() })
                }, { onResult(emptyList()) })
        }.onFailure { onResult(emptyList()) }
        }
    }

    fun installAddOn(uri: String, onResult: (Boolean, String) -> Unit) {
        if (!uri.startsWith("https://", ignoreCase = true)) {
            onResult(false, "Add-ons must come from an https link")
            return
        }
        SafeCall.runOnMainThread("addons-install") {
        val rt = runtimeOrNull()
        if (rt == null) {
            onResult(false, "Engine is not ready yet, try again in a moment")
            return@runOnMainThread
        }
        runCatching {
            rt.webExtensionController.install(uri)
                .accept({ ext ->
                    onResult(true, "Installed ${ext?.metaData?.name ?: "add-on"}")
                }, { e ->
                    onResult(false, "Install failed: ${e?.message ?: "unknown error"}")
                })
        }.onFailure { onResult(false, "Install failed: ${it.message}") }
        }
    }

    fun setAddOnEnabled(id: String, enabled: Boolean, onDone: () -> Unit) {
        SafeCall.runOnMainThread("addons-toggle") {
        val controller = runtimeOrNull()?.webExtensionController
        if (controller == null) {
            onDone()
            return@runOnMainThread
        }
        controller.list().accept({ list ->
            val ext = list.orEmpty().firstOrNull { it.id == id }
            if (ext == null) {
                onDone()
                return@accept
            }
            val op = if (enabled) {
                controller.enable(ext, org.mozilla.geckoview.WebExtensionController.EnableSource.USER)
            } else {
                controller.disable(ext, org.mozilla.geckoview.WebExtensionController.EnableSource.USER)
            }
            op.accept({ onDone() }, { onDone() })
        }, { onDone() })
        }
    }

    fun uninstallAddOn(id: String, onDone: () -> Unit) {
        SafeCall.runOnMainThread("addons-uninstall") {
        val controller = runtimeOrNull()?.webExtensionController
        if (controller == null) {
            onDone()
            return@runOnMainThread
        }
        controller.list().accept({ list ->
            val ext = list.orEmpty().firstOrNull { it.id == id }
            if (ext == null) {
                onDone()
                return@accept
            }
            controller.uninstall(ext).accept({ onDone() }, { onDone() })
        }, { onDone() })
        }
    }

    private fun WebExtension.toAddOnInfo(): AddOnInfo = AddOnInfo(
        id = id,
        name = metaData.name ?: id,
        version = metaData.version,
        description = metaData.description.orEmpty(),
        enabled = metaData.enabled,
        optionsPageUrl = metaData.optionsPageUrl,
        homepageUrl = metaData.homepageUrl
    )

    companion object {
        const val YOUTUBE_HELPER_ID = "helix-youtube@helix.browser"
        private val WEB_SCHEMES = setOf("http", "https", "about", "data", "blob", "file", "view-source")

        fun resolveInputToUrl(input: String, searchTemplate: String, httpsFirst: Boolean): String {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return ""
            if (trimmed.startsWith("helix://")) return trimmed
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://") ||
                trimmed.startsWith("about:") || trimmed.startsWith("data:")
            ) return trimmed
            val looksLikeDomain = !trimmed.contains(" ") &&
                (trimmed.contains(".") || trimmed.startsWith("localhost")) &&
                !trimmed.startsWith(".")
            return if (looksLikeDomain) {
                val scheme = if (httpsFirst && !trimmed.startsWith("localhost")) "https://" else "http://"
                "$scheme$trimmed"
            } else {
                val encoded = java.net.URLEncoder.encode(trimmed, "UTF-8")
                    .replace("+", "%20")
                if (searchTemplate.contains("%s")) {
                    searchTemplate.replace("%s", encoded)
                } else {
                    "https://duckduckgo.com/?q=$encoded"
                }
            }
        }
    }
}

/** Completing a GeckoResult twice throws; prompts must never crash the app. */
private fun <T> GeckoResult<T>.completeSafely(value: T) {
    SafeCall.safeRun("gecko-result-complete") { complete(value) }
}
