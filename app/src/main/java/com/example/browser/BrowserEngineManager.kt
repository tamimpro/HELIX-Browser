package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.View
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.BuildConfig
import com.example.data.model.BrowserSettings
import com.example.data.model.ReaderArticle
import com.example.data.model.RuntimeEngineInfo
import com.example.extensions.ExtensionRecord
import com.example.extensions.ExtensionRuntimeBridge
import com.example.privacy.AdBlockEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap

data class PendingWebPermission(
    val tabId: String,
    val origin: String,
    val resources: List<String>,
    val permissionRequest: PermissionRequest? = null,
    val geoCallback: GeolocationPermissions.Callback? = null
)

/**
 * Manages live WebView instances per tab with pre-fetch request blocking,
 * content-script bridge injection, Reader Mode extraction, Find-in-Page,
 * fullscreen video callbacks, and native DownloadManager hooks.
 */
class BrowserEngineManager(
    private val appContext: Context,
    private val adBlockEngine: AdBlockEngine,
    private val extensionBridge: ExtensionRuntimeBridge
) {
    private val webViews = ConcurrentHashMap<String, WebView>()
    private val tabCurrentHost = ConcurrentHashMap<String, String>()
    private var defaultMobileUa: String = ""

    @Volatile
    var currentSettings: BrowserSettings = BrowserSettings()

    @Volatile
    var activeExtensions: List<ExtensionRecord> = emptyList()

    var onTabStateChanged: ((tabId: String, url: String, title: String, isLoading: Boolean, progress: Int, canBack: Boolean, canForward: Boolean) -> Unit)? = null
    var onPageVisited: ((tabId: String, url: String, title: String, isPrivate: Boolean) -> Unit)? = null
    var onRequestBlocked: ((tabId: String) -> Unit)? = null
    var onDownloadRequested: ((url: String, userAgent: String, contentDisposition: String, mimeType: String, contentLength: Long) -> Unit)? = null
    var onPermissionRequested: ((PendingWebPermission) -> Unit)? = null
    var onFullscreenChanged: ((View?, WebChromeClient.CustomViewCallback?) -> Unit)? = null
    var onFindMatchesUpdated: ((activeOrdinal: Int, totalMatches: Int) -> Unit)? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreateWebView(
        context: Context,
        tabId: String,
        isPrivate: Boolean,
        isDesktopMode: Boolean
    ): WebView {
        webViews[tabId]?.let { existing ->
            applySettingsToWebView(existing, isPrivate, isDesktopMode)
            return existing
        }

        val webView = WebView(context).apply {
            if (defaultMobileUa.isBlank()) {
                defaultMobileUa = settings.userAgentString
            }
            addJavascriptInterface(extensionBridge.createJsInterface(), "HelixExtBridge")
            setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
                onFindMatchesUpdated?.invoke(activeMatchOrdinal, numberOfMatches)
            }
            setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                onDownloadRequested?.invoke(url, userAgent, contentDisposition, mimeType, contentLength)
            }
            webViewClient = createWebViewClient(tabId, isPrivate)
            webChromeClient = createWebChromeClient(tabId)
        }
        applySettingsToWebView(webView, isPrivate, isDesktopMode)
        webViews[tabId] = webView
        return webView
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applySettingsToWebView(webView: WebView, isPrivate: Boolean, isDesktopMode: Boolean) {
        val s = currentSettings
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(!isPrivate)
        cookieManager.setAcceptThirdPartyCookies(webView, !isPrivate && !s.blockThirdPartyCookies)

        webView.settings.apply {
            javaScriptEnabled = s.javascriptEnabled
            domStorageEnabled = !isPrivate
            databaseEnabled = !isPrivate
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = isDesktopMode
            setSupportMultipleWindows(!s.blockPopups)
            javaScriptCanOpenWindowsAutomatically = !s.blockPopups
            mediaPlaybackRequiresUserGesture = false
            textZoom = s.textScalePercent.coerceIn(75, 200)
            cacheMode = if (isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
            mixedContentMode = if (s.httpsFirstEnabled) {
                WebSettings.MIXED_CONTENT_NEVER_ALLOW
            } else {
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = s.malwareBlockEnabled
            }
            userAgentString = resolveUserAgent(isDesktopMode, s.customUserAgent)
        }
    }

    fun applySettingsToAll(desktopByTabId: Map<String, Boolean>, privateByTabId: Map<String, Boolean>) {
        webViews.forEach { (tabId, wv) ->
            applySettingsToWebView(
                wv,
                isPrivate = privateByTabId[tabId] ?: false,
                isDesktopMode = desktopByTabId[tabId] ?: false
            )
        }
    }

    private fun resolveUserAgent(isDesktopMode: Boolean, customUa: String): String {
        if (customUa.isNotBlank()) return customUa.trim()
        val baseUa = defaultMobileUa.ifBlank {
            runCatching { WebSettings.getDefaultUserAgent(appContext) }.getOrDefault("")
        }
        if (!isDesktopMode) return baseUa
        // Derive desktop UA cleanly from the device's actual runtime UA without spoofing a fake Chromium version
        val chromeMatch = Regex("Chrome/[0-9.]+").find(baseUa)?.value ?: "Chrome/0.0.0.0"
        val webkitMatch = Regex("AppleWebKit/[0-9.]+").find(baseUa)?.value ?: "AppleWebKit/537.36"
        return "Mozilla/5.0 (X11; Linux x86_64) $webkitMatch (KHTML, like Gecko) $chromeMatch Safari/537.36"
    }

    private fun createWebViewClient(tabId: String, isPrivate: Boolean): WebViewClient = object : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
            val url = request?.url?.toString() ?: return null
            if (request.isForMainFrame) return null
            val decision = adBlockEngine.evaluateRequest(url, tabCurrentHost[tabId])
            if (decision.blocked) {
                onRequestBlocked?.invoke(tabId)
                return WebResourceResponse(
                    "text/plain",
                    "UTF-8",
                    204,
                    "Blocked by Helix Shield",
                    mapOf("X-Helix-Blocked" to (decision.category?.name ?: "SHIELD")),
                    ByteArrayInputStream(ByteArray(0))
                )
            }
            return super.shouldInterceptRequest(view, request)
        }

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            val uri = request?.url ?: return false
            val scheme = uri.scheme?.lowercase() ?: return false
            if (scheme == "http" && currentSettings.httpsFirstEnabled) {
                val host = uri.host?.lowercase().orEmpty()
                if (host.isNotBlank() && host != "localhost" && !host.startsWith("127.") && !host.startsWith("192.168.")) {
                    val upgraded = uri.buildUpon().scheme("https").build().toString()
                    loadUrl(tabId, upgraded)
                    return true
                }
            }
            return scheme != "http" && scheme != "https" && scheme != "about" && scheme != "data"
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            val safeUrl = url.orEmpty()
            tabCurrentHost[tabId] = runCatching { Uri.parse(safeUrl).host.orEmpty() }.getOrDefault("")
            onTabStateChanged?.invoke(
                tabId,
                safeUrl,
                view?.title?.takeIf { it.isNotBlank() } ?: safeUrl,
                true,
                view?.progress ?: 0,
                view?.canGoBack() ?: false,
                view?.canGoForward() ?: false
            )
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            val safeUrl = url.orEmpty()
            val title = view?.title?.takeIf { it.isNotBlank() } ?: safeUrl
            onTabStateChanged?.invoke(
                tabId,
                safeUrl,
                title,
                false,
                100,
                view?.canGoBack() ?: false,
                view?.canGoForward() ?: false
            )
            if (safeUrl.startsWith("http://") || safeUrl.startsWith("https://")) {
                onPageVisited?.invoke(tabId, safeUrl, title, isPrivate)
                view?.let { injectActiveExtensionsAndHardening(it, safeUrl, title) }
            }
        }
    }

    private fun injectActiveExtensionsAndHardening(view: WebView, url: String, title: String) {
        if (currentSettings.fingerprintingHardening) {
            val hardeningJs = """
                (function() {
                    try {
                        Object.defineProperty(navigator, 'hardwareConcurrency', { get: () => 4 });
                        Object.defineProperty(navigator, 'deviceMemory', { get: () => 4 });
                    } catch(e) {}
                })();
            """.trimIndent()
            view.evaluateJavascript(hardeningJs, null)
        }

        val enabledExts = activeExtensions.filter { it.entity.enabled }
        if (enabledExts.isEmpty()) return

        val (cssList, jsList) = extensionBridge.collectMatchingScripts(url, enabledExts)
        if (cssList.isEmpty() && jsList.isEmpty()) return

        view.evaluateJavascript(extensionBridge.buildChromePolyfillScript(url, title), null)
        cssList.forEach { css ->
            val quotedCss = JSONObject.quote(css)
            view.evaluateJavascript(
                "(function(){var s=document.createElement('style');s.textContent=$quotedCss;document.head&&document.head.appendChild(s);})();",
                null
            )
        }
        jsList.forEach { js ->
            view.evaluateJavascript("try { $js } catch(e) { console.warn('Helix ext script:', e); }", null)
        }
    }

    private fun createWebChromeClient(tabId: String): WebChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView?, newProgress: Int) {
            val safeUrl = view?.url.orEmpty()
            onTabStateChanged?.invoke(
                tabId,
                safeUrl,
                view?.title?.takeIf { it.isNotBlank() } ?: safeUrl,
                newProgress < 100,
                newProgress,
                view?.canGoBack() ?: false,
                view?.canGoForward() ?: false
            )
        }

        override fun onReceivedTitle(view: WebView?, title: String?) {
            val safeUrl = view?.url.orEmpty()
            onTabStateChanged?.invoke(
                tabId,
                safeUrl,
                title?.takeIf { it.isNotBlank() } ?: safeUrl,
                (view?.progress ?: 100) < 100,
                view?.progress ?: 100,
                view?.canGoBack() ?: false,
                view?.canGoForward() ?: false
            )
        }

        override fun onPermissionRequest(request: PermissionRequest?) {
            if (request == null) return
            if (currentSettings.blockWebRtcMediaAuto) {
                request.deny()
                return
            }
            onPermissionRequested?.invoke(
                PendingWebPermission(
                    tabId = tabId,
                    origin = request.origin?.toString() ?: "This website",
                    resources = request.resources?.toList() ?: emptyList(),
                    permissionRequest = request
                )
            )
        }

        override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: GeolocationPermissions.Callback?) {
            if (callback == null) return
            onPermissionRequested?.invoke(
                PendingWebPermission(
                    tabId = tabId,
                    origin = origin ?: "This website",
                    resources = listOf("LOCATION"),
                    geoCallback = callback
                )
            )
        }

        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
            onFullscreenChanged?.invoke(view, callback)
        }

        override fun onHideCustomView() {
            onFullscreenChanged?.invoke(null, null)
        }
    }

    fun loadUrl(tabId: String, rawUrl: String) {
        val wv = webViews[tabId] ?: return
        val headers = mutableMapOf<String, String>()
        if (currentSettings.doNotTrackEnabled) {
            headers["DNT"] = "1"
            headers["Sec-GPC"] = "1"
        }
        wv.loadUrl(rawUrl, headers)
    }

    fun goBack(tabId: String): Boolean {
        val wv = webViews[tabId] ?: return false
        return if (wv.canGoBack()) {
            wv.goBack()
            true
        } else false
    }

    fun goForward(tabId: String) {
        webViews[tabId]?.let { if (it.canGoForward()) it.goForward() }
    }

    fun reload(tabId: String) {
        webViews[tabId]?.reload()
    }

    fun stopLoading(tabId: String) {
        webViews[tabId]?.stopLoading()
    }

    fun pauseInactiveTabs(activeTabId: String) {
        if (!currentSettings.backgroundTabThrottling) return
        webViews.forEach { (id, wv) ->
            if (id == activeTabId) {
                wv.onResume()
                wv.resumeTimers()
            } else {
                wv.onPause()
            }
        }
    }

    fun findInPage(tabId: String, query: String) {
        val wv = webViews[tabId] ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            onFindMatchesUpdated?.invoke(0, 0)
        } else {
            wv.findAllAsync(query)
        }
    }

    fun findNext(tabId: String, forward: Boolean) {
        webViews[tabId]?.findNext(forward)
    }

    fun clearFind(tabId: String) {
        webViews[tabId]?.clearMatches()
        onFindMatchesUpdated?.invoke(0, 0)
    }

    fun extractReaderArticle(tabId: String, fallbackUrl: String, onResult: (ReaderArticle?) -> Unit) {
        val wv = webViews[tabId] ?: run {
            onResult(null)
            return
        }
        val script = """
            (function() {
                var title = document.title || '';
                var metaAuthor = document.querySelector('meta[name="author"]');
                var byline = metaAuthor ? metaAuthor.content : '';
                var container = document.querySelector('article') || document.querySelector('main') || document.body;
                var nodes = container ? container.querySelectorAll('p, h1, h2, h3, li, blockquote') : [];
                var paras = [];
                for (var i = 0; i < nodes.length && paras.length < 80; i++) {
                    var txt = (nodes[i].innerText || '').trim();
                    if (txt.length >= 28) paras.push(txt);
                }
                return JSON.stringify({
                    title: title,
                    byline: byline,
                    host: location.hostname,
                    paragraphs: paras
                });
            })();
        """.trimIndent()

        wv.evaluateJavascript(script) { raw ->
            if (raw.isNullOrBlank() || raw == "null") {
                onResult(null)
                return@evaluateJavascript
            }
            val parsed = runCatching {
                val unquoted = JSONObject("{\"v\":$raw}").getString("v")
                val obj = JSONObject(unquoted)
                val pArr = obj.optJSONArray("paragraphs") ?: JSONArray()
                val paras = List(pArr.length()) { pArr.optString(it) }.filter { it.isNotBlank() }
                if (paras.isEmpty()) return@runCatching null
                ReaderArticle(
                    title = obj.optString("title").ifBlank { "Article" },
                    byline = obj.optString("byline"),
                    siteName = obj.optString("host").ifBlank { Uri.parse(fallbackUrl).host.orEmpty() },
                    paragraphs = paras,
                    sourceUrl = fallbackUrl
                )
            }.getOrNull()
            onResult(parsed)
        }
    }

    fun destroyTab(tabId: String) {
        tabCurrentHost.remove(tabId)
        webViews.remove(tabId)?.let { wv ->
            wv.stopLoading()
            wv.clearHistory()
            wv.destroy()
        }
    }

    fun clearAllWebData(clearCookies: Boolean, clearCache: Boolean, clearStorage: Boolean) {
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        if (clearCache) {
            webViews.values.forEach { it.clearCache(true) }
        }
        if (clearStorage) {
            WebStorage.getInstance().deleteAllData()
        }
    }

    fun clearPrivateSessionData() {
        CookieManager.getInstance().flush()
    }

    fun inspectRuntimeEngineInfo(): RuntimeEngineInfo {
        val pkg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { WebView.getCurrentWebViewPackage() }.getOrNull()
        } else null
        val defaultUa = runCatching { WebSettings.getDefaultUserAgent(appContext) }.getOrDefault("")
        val chromeVer = Regex("Chrome/([0-9.]+)").find(defaultUa)?.groupValues?.getOrNull(1)
            ?: pkg?.versionName
            ?: "Unavailable"
        val blinkVer = Regex("AppleWebKit/([0-9.]+)").find(defaultUa)?.groupValues?.getOrNull(1)
            ?: "Unavailable"

        return RuntimeEngineInfo(
            engineType = "Android System WebView (Native Chromium engine not linked in this APK)",
            isNativeChromiumLinked = false,
            webViewPackage = pkg?.let { "${it.packageName} (${it.versionName})" }
                ?: "System WebView (Android SDK ${Build.VERSION.SDK_INT})",
            runtimeChromiumVersion = chromeVer,
            blinkVersion = blinkVer,
            v8Version = "Managed by system WebView runtime (not exposed via WebView API)",
            buildChannel = BuildConfig.BUILD_CHANNEL,
            buildDate = BuildConfig.BUILD_DATE,
            pinnedTargetVersion = BuildConfig.PINNED_CHROMIUM_VERSION,
            pinnedTargetBranch = BuildConfig.PINNED_CHROMIUM_BRANCH,
            pinnedTargetBaseCommit = BuildConfig.PINNED_CHROMIUM_BASE_COMMIT
        )
    }

    companion object {
        fun resolveInputToUrl(input: String, searchTemplate: String, httpsFirst: Boolean): String {
            val trimmed = input.trim()
            if (trimmed.isEmpty()) return ""
            if (trimmed.startsWith("helix://")) return trimmed
            if (URLUtil.isValidUrl(trimmed)) return trimmed
            val looksLikeDomain = !trimmed.contains(" ") &&
                (trimmed.contains(".") || trimmed.startsWith("localhost")) &&
                !trimmed.startsWith(".")
            return if (looksLikeDomain) {
                val scheme = if (httpsFirst && !trimmed.startsWith("localhost")) "https://" else "http://"
                "$scheme$trimmed"
            } else {
                val encoded = Uri.encode(trimmed)
                if (searchTemplate.contains("%s")) {
                    searchTemplate.replace("%s", encoded)
                } else {
                    "https://www.google.com/search?q=$encoded"
                }
            }
        }
    }
}
