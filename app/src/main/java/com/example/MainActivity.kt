package com.example

import android.Manifest
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.View
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserViewModel
import com.example.data.model.OverlayScreen
import com.example.data.model.ToolbarPosition
import com.example.data.model.WallpaperPreset
import com.example.extensions.ExtensionRecord
import com.example.ui.components.ExtensionSidePanelOverlay
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserMenuSheet
import com.example.ui.screens.CosmicHomepageScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExtensionManagerScreen
import com.example.ui.screens.FindInPageBar
import com.example.ui.screens.HelixBrowserBar
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PrivacyShieldScreen
import com.example.ui.screens.ReaderModeOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TabSwitcherScreen
import com.example.ui.screens.UrlQrDialog
import com.example.ui.screens.WallpaperStudioScreen
import com.example.ui.theme.HelixBrowserTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleIncomingIntent(intent)

        setContent {
            HelixBrowserRoot(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val dataUrl = intent?.dataString
        if (!dataUrl.isNullOrBlank() && (dataUrl.startsWith("http://") || dataUrl.startsWith("https://"))) {
            viewModel.createNewTab(url = dataUrl, isPrivate = false, switchTo = true)
        }
    }
}

@Composable
private fun HelixBrowserRoot(viewModel: BrowserViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val activeTabId by viewModel.activeTabId.collectAsStateWithLifecycle()
    val tabGroups by viewModel.tabGroups.collectAsStateWithLifecycle()
    val recentlyClosed by viewModel.recentlyClosed.collectAsStateWithLifecycle()
    val shortcuts by viewModel.shortcuts.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val frequentSites by viewModel.frequentSites.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val adBlockRules by viewModel.adBlockRules.collectAsStateWithLifecycle()
    val shieldStats by viewModel.shieldStats.collectAsStateWithLifecycle()
    val extensions by viewModel.installedExtensions.collectAsStateWithLifecycle()
    val overlayScreen by viewModel.overlayScreen.collectAsStateWithLifecycle()
    val sidePanelState by viewModel.sidePanelState.collectAsStateWithLifecycle()
    val readerArticle by viewModel.readerArticle.collectAsStateWithLifecycle()
    val findBarVisible by viewModel.findBarVisible.collectAsStateWithLifecycle()
    val findMatchInfo by viewModel.findMatchInfo.collectAsStateWithLifecycle()
    val qrDialogUrl by viewModel.qrDialogUrl.collectAsStateWithLifecycle()
    val pendingPermission by viewModel.pendingPermission.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val activeTab = remember(tabs, activeTabId) {
        tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    }
    val isBookmarked = remember(bookmarks, activeTab.url) {
        bookmarks.any { it.url == activeTab.url }
    }

    var showMenuSheet by remember { mutableStateOf(false) }
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.engineManager.onFullscreenChanged = { view, cb ->
            fullscreenView = view
            fullscreenCallback = cb
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    // Zero-permission Android Photo Picker for custom homepage wallpaper
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.updateSettings {
                it.copy(
                    wallpaperPreset = WallpaperPreset.CUSTOM_PHOTO,
                    customWallpaperUri = uri.toString()
                )
            }
            viewModel.showToast("Custom cosmic wallpaper applied")
        }
    }

    // SAF package picker for .crx / .zip Chrome extension installation
    val extensionPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.installExtensionPackage(uri)
    }

    // SAF JSON export/import for bookmarks & settings
    val exportBookmarksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(viewModel.exportBookmarksJson().toByteArray())
                }
                viewModel.showToast("Bookmarks exported")
            }
        }
    }

    val importBookmarksLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                viewModel.importBookmarksJson(text)
            }
        }
    }

    val exportSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportSettingsJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    viewModel.showToast("Settings exported")
                }
            }
        }
    }

    val importSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                viewModel.importSettingsJson(text)
            }
        }
    }

    // Voice search launcher
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            viewModel.navigateActiveTab(spoken)
        }
    }

    // Runtime permission launcher for WebRTC Camera/Mic/Location
    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        viewModel.resolveWebPermission(allGranted)
    }

    val triggerVoiceSearch = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your search query")
        }
        runCatching { voiceSearchLauncher.launch(intent) }.onFailure {
            viewModel.showToast("Voice recognition is not available on this device")
        }
    }

    val copyActiveUrl = {
        if (!activeTab.isHomepage) {
            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("URL", activeTab.url))
            viewModel.showToast("URL copied to clipboard")
        }
    }

    val shareUrl: (String) -> Unit = { url ->
        if (url.isNotBlank()) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, url)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Share via Helix Browser"))
        }
    }

    // Back gesture handling inside active webview
    BackHandler(enabled = fullscreenView != null || (!activeTab.isHomepage && overlayScreen == OverlayScreen.NONE)) {
        if (fullscreenView != null) {
            fullscreenCallback?.onCustomViewHidden()
            fullscreenView = null
            fullscreenCallback = null
        } else if (!viewModel.engineManager.goBack(activeTab.id)) {
            viewModel.navigateToHome()
        }
    }

    HelixBrowserTheme(
        themeMode = settings.themeMode,
        amoledBlack = settings.amoledBlack,
        accentPalette = settings.accentPalette,
        isPrivateMode = activeTab.isPrivate
    ) {
        if (fullscreenView != null) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        fullscreenView?.let { v ->
                            (v.parent as? ViewGroup)?.removeView(v)
                            addView(v)
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            return@HelixBrowserTheme
        }

        val isBottomBar = settings.toolbarPosition == ToolbarPosition.BOTTOM

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.statusBarsPadding()) {
                    if (!isBottomBar && overlayScreen == OverlayScreen.NONE) {
                        HelixBrowserBar(
                            activeTab = activeTab,
                            tabCount = tabs.size,
                            adBlockEnabled = settings.adBlockEnabled,
                            isBottomBar = false,
                            historySuggestions = history,
                            bookmarkSuggestions = bookmarks,
                            onNavigate = { viewModel.navigateActiveTab(it) },
                            onGoBack = {
                                if (!viewModel.engineManager.goBack(activeTab.id)) viewModel.navigateToHome()
                            },
                            onGoForward = { viewModel.engineManager.goForward(activeTab.id) },
                            onReloadOrStop = {
                                if (activeTab.isLoading) viewModel.engineManager.stopLoading(activeTab.id)
                                else viewModel.engineManager.reload(activeTab.id)
                            },
                            onGoHome = { viewModel.navigateToHome() },
                            onOpenTabs = { viewModel.setOverlay(OverlayScreen.TABS) },
                            onOpenShield = { viewModel.setOverlay(OverlayScreen.PRIVACY_SHIELD) },
                            onToggleExtensionPanel = { viewModel.openExtensionSidePanel() },
                            onOpenMenu = { showMenuSheet = true },
                            onVoiceSearch = { triggerVoiceSearch() }
                        )
                    }
                    AnimatedVisibility(visible = findBarVisible && overlayScreen == OverlayScreen.NONE) {
                        FindInPageBar(
                            matchInfo = findMatchInfo,
                            onQueryChanged = { viewModel.performFindInPage(it) },
                            onPrev = { viewModel.findNext(false) },
                            onNext = { viewModel.findNext(true) },
                            onClose = { viewModel.toggleFindBar(false) }
                        )
                    }
                }
            },
            bottomBar = {
                if (isBottomBar && overlayScreen == OverlayScreen.NONE) {
                    HelixBrowserBar(
                        activeTab = activeTab,
                        tabCount = tabs.size,
                        adBlockEnabled = settings.adBlockEnabled,
                        isBottomBar = true,
                        historySuggestions = history,
                        bookmarkSuggestions = bookmarks,
                        onNavigate = { viewModel.navigateActiveTab(it) },
                        onGoBack = {
                            if (!viewModel.engineManager.goBack(activeTab.id)) viewModel.navigateToHome()
                        },
                        onGoForward = { viewModel.engineManager.goForward(activeTab.id) },
                        onReloadOrStop = {
                            if (activeTab.isLoading) viewModel.engineManager.stopLoading(activeTab.id)
                            else viewModel.engineManager.reload(activeTab.id)
                        },
                        onGoHome = { viewModel.navigateToHome() },
                        onOpenTabs = { viewModel.setOverlay(OverlayScreen.TABS) },
                        onOpenShield = { viewModel.setOverlay(OverlayScreen.PRIVACY_SHIELD) },
                        onToggleExtensionPanel = { viewModel.openExtensionSidePanel() },
                        onOpenMenu = { showMenuSheet = true },
                        onVoiceSearch = { triggerVoiceSearch() }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Primary Browsing Viewport: Either Cosmic Homepage or Active Tab WebView
                if (activeTab.isHomepage) {
                    CosmicHomepageScreen(
                        settings = settings,
                        isPrivateMode = activeTab.isPrivate,
                        shortcuts = shortcuts,
                        recentHistory = history,
                        frequentSites = frequentSites,
                        bookmarks = bookmarks,
                        shieldStats = shieldStats,
                        onNavigateUrl = { viewModel.navigateActiveTab(it) },
                        onVoiceSearch = { triggerVoiceSearch() },
                        onOpenOverlay = { viewModel.setOverlay(it) },
                        onNewPrivateTab = { viewModel.createNewTab(isPrivate = true) },
                        onSaveShortcut = { id, title, url, cat -> viewModel.addOrUpdateShortcut(id, title, url, cat) },
                        onDeleteShortcut = { viewModel.deleteShortcut(it) }
                    )
                } else {
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                val wv = viewModel.engineManager.getOrCreateWebView(
                                    ctx, activeTab.id, activeTab.isPrivate, activeTab.isDesktopMode
                                )
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                addView(wv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                                if (wv.url.isNullOrBlank() && activeTab.url.isNotBlank()) {
                                    viewModel.engineManager.loadUrl(activeTab.id, activeTab.url)
                                }
                            }
                        },
                        update = { container ->
                            val wv = viewModel.engineManager.getOrCreateWebView(
                                container.context, activeTab.id, activeTab.isPrivate, activeTab.isDesktopMode
                            )
                            if (container.getChildAt(0) !== wv) {
                                container.removeAllViews()
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                container.addView(wv, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                            }
                            if (wv.url.isNullOrBlank() && activeTab.url.isNotBlank()) {
                                viewModel.engineManager.loadUrl(activeTab.id, activeTab.url)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Persistent Mobile Extension Side Panel Overlay (works alongside active webpage & tabs)
                if (overlayScreen == OverlayScreen.NONE) {
                    ExtensionSidePanelOverlay(
                        panelState = sidePanelState,
                        activePageTitle = activeTab.title,
                        activePageUrl = activeTab.url,
                        installedExtensions = extensions,
                        extensionBridge = viewModel.extensionBridge,
                        onSetMode = { viewModel.setSidePanelMode(it) },
                        onOpenExtensionManager = { viewModel.setOverlay(OverlayScreen.EXTENSIONS) },
                        onOpenMuseWebStore = { viewModel.navigateActiveTab(ExtensionRecord.MUSE_WEBSTORE_URL) }
                    )
                }

                // Reader Mode Overlay
                readerArticle?.let { article ->
                    ReaderModeOverlay(
                        article = article,
                        onClose = { viewModel.closeReaderMode() }
                    )
                }

                // Full-screen Overlays (Tabs, Bookmarks, History, Downloads, Extensions, Shield, Settings, Wallpaper)
                when (overlayScreen) {
                    OverlayScreen.NONE -> Unit
                    OverlayScreen.TABS -> TabSwitcherScreen(
                        tabs = tabs,
                        activeTabId = activeTab.id,
                        tabGroups = tabGroups,
                        recentlyClosed = recentlyClosed,
                        onSelectTab = { viewModel.selectTab(it) },
                        onCloseTab = { viewModel.closeTab(it) },
                        onDuplicateTab = { viewModel.duplicateTab(it) },
                        onTogglePinTab = { viewModel.togglePinTab(it) },
                        onCloseOtherTabs = { viewModel.closeOtherTabs(it) },
                        onCreateNewTab = { isPriv -> viewModel.createNewTab(isPrivate = isPriv) },
                        onReopenLastClosed = { viewModel.reopenLastClosedTab() },
                        onCreateTabGroup = { name, color, tabId -> viewModel.createTabGroup(name, color, tabId) },
                        onAssignTabToGroup = { tabId, grpId -> viewModel.assignTabToGroup(tabId, grpId) },
                        onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                    OverlayScreen.BOOKMARKS -> BookmarksScreen(
                        bookmarks = bookmarks,
                        onOpenUrl = { viewModel.navigateActiveTab(it) },
                        onAddBookmark = { t, u, f -> viewModel.addBookmark(t, u, f) },
                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                        onExportBookmarks = { exportBookmarksLauncher.launch("helix_bookmarks.json") },
                        onImportBookmarks = { importBookmarksLauncher.launch(arrayOf("application/json", "*/*")) },
                        onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                    OverlayScreen.HISTORY -> HistoryScreen(
                        history = history,
                        onOpenUrl = { viewModel.navigateActiveTab(it) },
                        onDeleteItem = { viewModel.deleteHistoryItem(it) },
                        onClearAll = { viewModel.clearHistory() },
                        onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                    OverlayScreen.DOWNLOADS -> DownloadsScreen(
                        downloads = downloads,
                        onOpenDownloadsFolder = {
                            runCatching { context.startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)) }
                        },
                        onShareUrl = shareUrl,
                        onDeleteItem = { viewModel.deleteDownloadRecord(it) },
                        onClearAll = { viewModel.clearDownloads() },
                        onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                    OverlayScreen.EXTENSIONS -> ExtensionManagerScreen(
                        extensions = extensions,
                        onInstallCrxOrZip = { extensionPicker.launch(arrayOf("*/*")) },
                        onOpenChromeWebStore = { viewModel.navigateActiveTab(ExtensionRecord.CHROME_WEBSTORE_URL) },
                        onOpenMuseListing = { viewModel.navigateActiveTab(ExtensionRecord.MUSE_WEBSTORE_URL) },
                        onToggleEnabled = { id, en -> viewModel.setExtensionEnabled(id, en) },
                        onToggleAllSites = { id, all -> viewModel.setExtensionAllSites(id, all) },
                        onOpenInSidePanel = { viewModel.openExtensionSidePanel(it) },
                        onUninstall = { viewModel.uninstallExtension(it) },
                        onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                    OverlayScreen.PRIVACY_SHIELD -> {
                        val activeHost = runCatching { android.net.Uri.parse(activeTab.url).host.orEmpty() }.getOrDefault("")
                        PrivacyShieldScreen(
                            activeUrl = activeTab.url,
                            isCurrentSiteAllowlisted = viewModel.adBlockEngine.isHostAllowlisted(activeHost),
                            settings = settings,
                            stats = shieldStats,
                            customRules = adBlockRules,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onToggleCurrentSiteAllowlist = { viewModel.toggleAllowlistForHost(it) },
                            onAddRule = { pat, allow -> viewModel.addAdBlockRule(pat, allow) },
                            onDeleteRule = { viewModel.deleteAdBlockRule(it) },
                            onClearBrowsingData = { h, c, ca, s -> viewModel.clearBrowsingData(h, c, ca, s) },
                            onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                        )
                    }
                    OverlayScreen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        engineVersionInfo = viewModel.engineManager.getEngineVersionInfo(),
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onOpenOverlay = { viewModel.setOverlay(it) },
                        onExportSettings = { exportSettingsLauncher.launch("helix_settings.json") },
                        onImportSettings = { importSettingsLauncher.launch(arrayOf("application/json", "*/*")) },
                        onResetSettings = { viewModel.resetSettings() },
                        onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                    OverlayScreen.WALLPAPER_STUDIO -> WallpaperStudioScreen(
                        settings = settings,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onPickCustomWallpaper = {
                            wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                }
            }
        }

        if (showMenuSheet) {
            BrowserMenuSheet(
                activeTab = activeTab,
                isBookmarked = isBookmarked,
                onDismiss = { showMenuSheet = false },
                onNewTab = { viewModel.createNewTab(isPrivate = false) },
                onNewPrivateTab = { viewModel.createNewTab(isPrivate = true) },
                onToggleBookmark = { viewModel.toggleBookmarkActivePage() },
                onToggleDesktopSite = { viewModel.toggleDesktopSiteForActiveTab() },
                onOpenReaderMode = { viewModel.openReaderMode() },
                onOpenFindInPage = { viewModel.toggleFindBar(true) },
                onTranslatePage = { viewModel.translateActivePage() },
                onSharePage = { shareUrl(activeTab.url) },
                onCopyUrl = copyActiveUrl,
                onShowQrCode = { viewModel.openQrDialogForActivePage() },
                onOpenOverlay = { viewModel.setOverlay(it) }
            )
        }

        qrDialogUrl?.let { url ->
            UrlQrDialog(
                url = url,
                onCopy = copyActiveUrl,
                onDismiss = { viewModel.dismissQrDialog() }
            )
        }

        // Runtime WebRTC Camera / Mic / Geolocation Permission Prompt
        pendingPermission?.let { req ->
            AlertDialog(
                onDismissRequest = { viewModel.resolveWebPermission(false) },
                title = { Text("Website Permission Request") },
                text = {
                    val readable = req.resources.joinToString(", ") {
                        when (it) {
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE -> "Camera"
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> "Microphone"
                            "LOCATION" -> "Location"
                            else -> it
                        }
                    }
                    Text("${req.origin} requests access to: $readable.")
                },
                confirmButton = {
                    Button(onClick = {
                        val androidPerms = mutableListOf<String>()
                        if (req.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) {
                            androidPerms.add(Manifest.permission.CAMERA)
                        }
                        if (req.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) {
                            androidPerms.add(Manifest.permission.RECORD_AUDIO)
                        }
                        if (req.resources.contains("LOCATION")) {
                            androidPerms.add(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                        if (androidPerms.isNotEmpty()) {
                            runtimePermLauncher.launch(androidPerms.toTypedArray())
                        } else {
                            viewModel.resolveWebPermission(true)
                        }
                    }) { Text("Allow") }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.resolveWebPermission(false) }) { Text("Deny") }
                }
            )
        }
    }
}
