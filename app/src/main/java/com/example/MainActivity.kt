package com.example

import android.Manifest
import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.speech.RecognizerIntent
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserViewModel
import com.example.core.CrashGuard
import com.example.core.SafeCall
import com.example.core.ShortcutHelper
import com.example.data.model.BrowserTab
import com.example.data.model.YOUTUBE_URL
import com.example.data.model.FullscreenOrientation
import com.example.data.model.fullscreenOrientationToApply
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.TabGroupColor
import com.example.data.model.TabOpenSource
import com.example.ui.components.HelixMark
import com.example.ui.components.PlayfulEmptyState
import com.example.data.model.OverlayScreen
import com.example.data.model.ToolbarPosition
import com.example.data.model.WallpaperPreset
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserMenuSheet
import com.example.ui.screens.CosmicHomepageScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.AddOnManagerScreen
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ShortcutHelper.publishDynamicShortcuts(this)

        handleIncomingIntent(intent)

        setContent {
            HelixBrowserRoot(viewModel = viewModel)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Fullscreen video shrinks into picture in picture instead of
        // stopping. Fullscreen state ends here: orientation and bars are
        // restored, and expanding PiP returns to a normal portrait page
        // instead of a stuck landscape one. The video keeps playing.
        if (viewModel.fullscreenState.value.isFullscreen &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
        ) {
            val aspect = viewModel.fullscreenState.value.aspect
            val entered = SafeCall.safeRun("enter-pip") {
                val ratio = if (aspect != null) {
                    android.util.Rational(aspect.first, aspect.second)
                } else {
                    android.util.Rational(16, 9)
                }
                enterPictureInPictureMode(
                    android.app.PictureInPictureParams.Builder()
                        .setAspectRatio(ratio)
                        .build()
                )
            }
            if (entered) viewModel.onAppBackgrounded()
        }
    }

    override fun onPause() {
        super.onPause()
        // Backgrounding ends fullscreen (PiP is handled above and keeps
        // playing). This covers Home, recents, calls and app switches.
        if (!isInPictureInPictureMode) {
            viewModel.onAppBackgrounded()
        }
    }

    override fun onResume() {
        super.onResume()
        // Safety reset: inconsistent fullscreen state ends, and when not
        // in fullscreen the default orientation and bars are restored
        // unconditionally, whatever path got us here.
        viewModel.safetyResetFullscreen()
        if (!viewModel.fullscreenState.value.isFullscreen) {
            SafeCall.safeRun("resume-restore-orientation") {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        SafeCall.safeRun("incoming-intent") {
            val dataUrl = intent?.dataString
            if (SafeCall.isSafeWebUrl(dataUrl)) {
                viewModel.createNewTab(url = dataUrl.orEmpty(), isPrivate = false, switchTo = true)
            }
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
    val addOns by viewModel.addOns.collectAsStateWithLifecycle()
    val addOnsLoading by viewModel.addOnsLoading.collectAsStateWithLifecycle()
    val pendingPrompt by viewModel.pendingPrompt.collectAsStateWithLifecycle()
    val fullscreenState by viewModel.fullscreenState.collectAsStateWithLifecycle()
    val fullscreen = fullscreenState.isFullscreen &&
        fullscreenState.tabId == activeTabId
    val chromeVisible by viewModel.chromeVisible.collectAsStateWithLifecycle()
    val contextMenu by viewModel.contextMenu.collectAsStateWithLifecycle()
    val overlayScreen by viewModel.overlayScreen.collectAsStateWithLifecycle()
    val readerArticle by viewModel.readerArticle.collectAsStateWithLifecycle()
    val findBarVisible by viewModel.findBarVisible.collectAsStateWithLifecycle()
    val findMatchInfo by viewModel.findMatchInfo.collectAsStateWithLifecycle()
    val qrDialogUrl by viewModel.qrDialogUrl.collectAsStateWithLifecycle()
    val pendingPermission by viewModel.pendingPermission.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val tabThumbnails by viewModel.tabThumbnails.collectAsStateWithLifecycle()
    val omniboxFocusEvent by viewModel.omniboxFocusEvent.collectAsStateWithLifecycle()

    val systemReducedMotion = remember(context) {
        runCatching {
            AndroidSettings.Global.getFloat(context.contentResolver, AndroidSettings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val effectiveAnimations = settings.animationsEnabled && !systemReducedMotion
    val effectiveSettings = remember(settings, effectiveAnimations) {
        settings.copy(animationsEnabled = effectiveAnimations)
    }

    val activeTab = remember(tabs, activeTabId) {
        tabs.firstOrNull { it.id == activeTabId }
            ?: tabs.firstOrNull()
            ?: BrowserTab(id = "tab_fallback")
    }
    val isBookmarked = remember(bookmarks, activeTab.url) {
        bookmarks.any { it.url == activeTab.url }
    }
    val activeGroup = remember(tabGroups, activeTab.groupId) {
        tabGroups.firstOrNull { it.id == activeTab.groupId }
    }
    val activeGroupTabCount = remember(tabs, activeTab.groupId) {
        if (activeTab.groupId == null) 0 else tabs.count { it.groupId == activeTab.groupId }
    }

    var showMenuSheet by remember { mutableStateOf(false) }
    var highlightGroupId by remember { mutableStateOf<String?>(null) }
    var engineFailed by remember { mutableStateOf(false) }
    var engineRetry by remember { mutableStateOf(0) }
    var showSplash by remember { mutableStateOf(true) }
    var crashReport by remember { mutableStateOf(CrashGuard.consumeReport(context)) }
    LaunchedEffect(Unit) {
        delay(950)
        showSplash = false
    }
    val snackbarHostState = remember { SnackbarHostState() }

    // File upload: Gecko asks, Android document picker answers.
    var filePromptResult by remember { mutableStateOf<((List<android.net.Uri>) -> Unit)?>(null) }
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        filePromptResult?.invoke(uris)
        filePromptResult = null
    }
    LaunchedEffect(Unit) {
        viewModel.engineManager.onFilePromptRequested = { mimeTypes, _, result ->
            filePromptResult = result
            runCatching { filePickerLauncher.launch(mimeTypes) }
                .onFailure {
                    filePromptResult = null
                    result(emptyList())
                }
        }
        // Add-ons load lazily when the add-on screen opens. Touching the
        // engine during startup only adds crash risk for no benefit.
    }

    // Screenshot protection while a private tab is active.
    val activity = context as? android.app.Activity
    DisposableEffect(activeTab.isPrivate) {
        if (activeTab.isPrivate) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    // Fullscreen video behaves like the YouTube app on every site, and
    // ONLY while truly in fullscreen: chrome and system bars hide
    // (immersive, swipe to peek), orientation locks by video aspect,
    // the screen stays on. In every other state the default orientation
    // and bars are restored unconditionally and idempotently. There is
    // no remembered "previous orientation" to lose, which is how the
    // app previously got stuck in landscape outside fullscreen.
    var wasFullscreen by remember { mutableStateOf(false) }
    LaunchedEffect(fullscreenState, activeTab.id, activeTab.url) {
        val window = activity?.window ?: return@LaunchedEffect
        val orientation = if (fullscreenState.tabId == activeTab.id) {
            fullscreenOrientationToApply(fullscreenState, activeTab.url)
        } else {
            null
        }
        if (orientation != null) {
            wasFullscreen = true
            SafeCall.safeRun("fullscreen-immersive") {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                activity.requestedOrientation = when (orientation) {
                    FullscreenOrientation.LANDSCAPE ->
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    FullscreenOrientation.PORTRAIT ->
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    FullscreenOrientation.SENSOR ->
                        ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                }
            }
        } else {
            SafeCall.safeRun("fullscreen-restore") {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                // Snap back to portrait on exit, like the YouTube app, so
                // the watch page is never left stretched in landscape.
                // Then release to the default sensor orientation so the
                // user can still rotate deliberately afterwards.
                activity.requestedOrientation = if (wasFullscreen) {
                    ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
            if (wasFullscreen) {
                wasFullscreen = false
                delay(700)
                if (!viewModel.fullscreenState.value.isFullscreen) {
                    SafeCall.safeRun("fullscreen-restore-release") {
                        activity.requestedOrientation =
                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                }
            }
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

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
            viewModel.showToast("Wallpaper updated")
        }
    }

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

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            viewModel.navigateActiveTab(spoken)
        }
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        viewModel.resolveWebPermission(grants.values.all { it })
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
            SafeCall.safeRun("copy-url") {
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("URL", activeTab.url))
                viewModel.showToast("Link copied")
            }
        }
    }

    val shareUrl: (String) -> Unit = { url ->
        if (url.isNotBlank()) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, url)
            }
            SafeCall.safeRun("share-url") {
                context.startActivity(Intent.createChooser(sendIntent, "Share link"))
            }
        }
    }

    BackHandler(enabled = fullscreen || (!activeTab.isHomepage && overlayScreen == OverlayScreen.NONE)) {
        if (fullscreen) {
            viewModel.exitFullscreen()
        } else if (!viewModel.engineManager.goBack(activeTab.id)) {
            viewModel.navigateToHome()
        }
    }

    HelixBrowserTheme(
        themeMode = effectiveSettings.themeMode,
        amoledBlack = effectiveSettings.amoledBlack,
        accentPalette = effectiveSettings.accentPalette,
        isPrivateMode = activeTab.isPrivate,
        dynamicColor = effectiveSettings.dynamicColor
    ) {

        val isBottomBar = effectiveSettings.toolbarPosition == ToolbarPosition.BOTTOM

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column(modifier = if (fullscreen) Modifier else Modifier.statusBarsPadding()) {
                    AnimatedVisibility(
                        visible = !isBottomBar && !fullscreen && chromeVisible &&
                            overlayScreen == OverlayScreen.NONE,
                        enter = slideInVertically(tween(220)) { -it } + fadeIn(tween(220)),
                        exit = slideOutVertically(tween(180)) { -it } + fadeOut(tween(180))
                    ) {
                        HelixBrowserBar(
                            activeTab = activeTab,
                            tabCount = tabs.size,
                            adBlockEnabled = effectiveSettings.adBlockEnabled,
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
                            onToggleExtensionPanel = { viewModel.setOverlay(OverlayScreen.EXTENSIONS) },
                            onOpenMenu = { showMenuSheet = true },
                            onVoiceSearch = { triggerVoiceSearch() },
                            group = activeGroup,
                            groupTabCount = activeGroupTabCount,
                            onCycleGroupTab = { viewModel.cycleGroupTab() },
                            omniboxFocusEvent = if (!isBottomBar) {
                                omniboxFocusEvent
                            } else {
                                null
                            },
                            onOpenGroupTabs = {
                                highlightGroupId = activeGroup?.id
                                viewModel.setOverlay(OverlayScreen.TABS)
                            },
                            onUpdateGroup = { name, color ->
                                activeGroup?.let {
                                    viewModel.updateTabGroup(it.id, name, color)
                                }
                            },
                            onUngroupGroup = {
                                activeGroup?.let { viewModel.ungroupTabs(it.id) }
                            }
                        )
                    }
                    AnimatedVisibility(
                        visible = findBarVisible && !fullscreen &&
                            overlayScreen == OverlayScreen.NONE
                    ) {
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
                AnimatedVisibility(
                    visible = isBottomBar && !fullscreen && chromeVisible &&
                        overlayScreen == OverlayScreen.NONE,
                    enter = slideInVertically(tween(220)) { it } + fadeIn(tween(220)),
                    exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(180))
                ) {
                    HelixBrowserBar(
                        activeTab = activeTab,
                        tabCount = tabs.size,
                        adBlockEnabled = effectiveSettings.adBlockEnabled,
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
                        onToggleExtensionPanel = { viewModel.setOverlay(OverlayScreen.EXTENSIONS) },
                        onOpenMenu = { showMenuSheet = true },
                        onVoiceSearch = { triggerVoiceSearch() },
                        group = activeGroup,
                        groupTabCount = activeGroupTabCount,
                        onCycleGroupTab = { viewModel.cycleGroupTab() },
                        omniboxFocusEvent = if (isBottomBar) {
                            omniboxFocusEvent
                        } else {
                            null
                        },
                        onOpenGroupTabs = {
                            highlightGroupId = activeGroup?.id
                            viewModel.setOverlay(OverlayScreen.TABS)
                        },
                        onUpdateGroup = { name, color ->
                            activeGroup?.let {
                                viewModel.updateTabGroup(it.id, name, color)
                            }
                        },
                        onUngroupGroup = {
                            activeGroup?.let { viewModel.ungroupTabs(it.id) }
                        }
                    )
                }
            }
        ) { innerPadding ->
            val tabEnterScale = remember { Animatable(1f) }
            val tabEnterAlpha = remember { Animatable(1f) }
            LaunchedEffect(activeTab.id) {
                if (effectiveAnimations) {
                    tabEnterScale.snapTo(0.97f)
                    tabEnterAlpha.snapTo(0.55f)
                    launch { tabEnterScale.animateTo(1f, tween(260)) }
                    launch { tabEnterAlpha.animateTo(1f, tween(220)) }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .graphicsLayer {
                        scaleX = tabEnterScale.value
                        scaleY = tabEnterScale.value
                        alpha = tabEnterAlpha.value
                    }
            ) {
                if (activeTab.isHomepage) {
                    CosmicHomepageScreen(
                        settings = effectiveSettings,
                        isPrivateMode = activeTab.isPrivate,
                        shortcuts = shortcuts,
                        recentHistory = history,
                        frequentSites = frequentSites,
                        bookmarks = bookmarks,
                        onNavigateUrl = { viewModel.navigateActiveTab(it) },
                        onVoiceSearch = { triggerVoiceSearch() },
                        onOpenOverlay = { viewModel.setOverlay(it) },
                        onNewPrivateTab = {
                            viewModel.createNewTab(
                                isPrivate = true,
                                source = TabOpenSource.EXPLICIT_NEW_TAB
                            )
                        },
                        onSaveShortcut = { id, title, url, cat -> viewModel.addOrUpdateShortcut(id, title, url, cat) },
                        onDeleteShortcut = { viewModel.deleteShortcut(it) }
                    )
                } else if (engineFailed) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlayfulEmptyState(
                            title = "The engine needs a moment",
                            message = viewModel.engineManager.lastEngineError
                                ?: "Helix could not start its Firefox engine. Your tabs and bookmarks are safe.",
                            modifier = Modifier.weight(1f),
                            animate = effectiveAnimations
                        )
                        Button(onClick = {
                            engineFailed = false
                            engineRetry++
                        }) { Text("Try again") }
                        TextButton(onClick = { viewModel.navigateToHome() }) {
                            Text("Back to home")
                        }
                        Spacer(modifier = Modifier.padding(bottom = 24.dp))
                    }
                } else {
                    key(engineRetry) {
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                val geckoView = viewModel.engineManager.getOrCreateView(
                                    ctx, activeTab.id, activeTab.isPrivate, activeTab.isDesktopMode
                                )
                                if (geckoView == null) {
                                    engineFailed = true
                                } else {
                                    (geckoView.parent as? ViewGroup)?.removeView(geckoView)
                                    addView(geckoView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                                    if (!viewModel.engineManager.hasLoaded(activeTab.id) && activeTab.url.isNotBlank()) {
                                        viewModel.engineManager.loadUrl(activeTab.id, activeTab.url)
                                    }
                                }
                            }
                        },
                        update = { container ->
                            val geckoView = viewModel.engineManager.getOrCreateView(
                                container.context, activeTab.id, activeTab.isPrivate, activeTab.isDesktopMode
                            )
                            if (geckoView == null) {
                                engineFailed = true
                            } else {
                                if (container.getChildAt(0) !== geckoView) {
                                    container.removeAllViews()
                                    (geckoView.parent as? ViewGroup)?.removeView(geckoView)
                                    container.addView(geckoView, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
                                }
                                if (!viewModel.engineManager.hasLoaded(activeTab.id) && activeTab.url.isNotBlank()) {
                                    viewModel.engineManager.loadUrl(activeTab.id, activeTab.url)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    }
                }

                readerArticle?.let { article ->
                    ReaderModeOverlay(
                        article = article,
                        onClose = { viewModel.closeReaderMode() }
                    )
                }
            }
        }

        // Full-screen Overlay Navigation with smooth fade transitions respecting reduced motion
        val animDuration = if (effectiveAnimations) 240 else 0
        AnimatedContent(
            targetState = overlayScreen,
            transitionSpec = {
                (slideInVertically(tween(animDuration)) { it / 6 } + fadeIn(tween(animDuration)))
                    .togetherWith(slideOutVertically(tween(animDuration)) { it / 6 } + fadeOut(tween(animDuration)))
            },
            label = "overlay_screens"
        ) { target ->
            when (target) {
                OverlayScreen.NONE -> Unit
                OverlayScreen.TABS -> TabSwitcherScreen(
                    tabs = tabs,
                    activeTabId = activeTab.id,
                    tabGroups = tabGroups,
                    recentlyClosed = recentlyClosed,
                    thumbnails = tabThumbnails,
                    animationsEnabled = effectiveAnimations,
                    onSelectTab = { viewModel.selectTab(it) },
                    onCloseTab = { viewModel.closeTab(it) },
                    onDuplicateTab = { viewModel.duplicateTab(it) },
                    onTogglePinTab = { viewModel.togglePinTab(it) },
                    onCloseOtherTabs = { viewModel.closeOtherTabs(it) },
                    onCreateNewTab = { isPriv ->
                        viewModel.createNewTab(
                            isPrivate = isPriv,
                            source = TabOpenSource.EXPLICIT_NEW_TAB
                        )
                    },
                    onReopenLastClosed = { viewModel.reopenLastClosedTab() },
                    onCreateTabGroup = { name, color, tabId -> viewModel.createTabGroup(name, color, tabId) },
                    onAssignTabToGroup = { tabId, grpId -> viewModel.assignTabToGroup(tabId, grpId) },
                    onBack = {
                        highlightGroupId = null
                        viewModel.setOverlay(OverlayScreen.NONE)
                    },
                    highlightGroupId = highlightGroupId,
                    onToggleGroupCollapsed = { viewModel.toggleGroupCollapsed(it) },
                    onUpdateTabGroup = { id, name, color ->
                        viewModel.updateTabGroup(id, name, color)
                    },
                    onUngroupTabs = { viewModel.ungroupTabs(it) }
                )
                OverlayScreen.BOOKMARKS -> BookmarksScreen(
                    bookmarks = bookmarks,
                    onOpenUrl = { viewModel.navigateActiveTab(it) },
                    onAddBookmark = { t, u, f -> viewModel.addBookmark(t, u, f) },
                    onDeleteBookmark = { viewModel.deleteBookmark(it) },
                    onExportBookmarks = { SafeCall.safeRun("export-bookmarks") { exportBookmarksLauncher.launch("helix_bookmarks.json") } },
                    onImportBookmarks = { SafeCall.safeRun("import-bookmarks") { importBookmarksLauncher.launch(arrayOf("application/json", "*/*")) } },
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
                OverlayScreen.EXTENSIONS -> {
                    LaunchedEffect(Unit) { viewModel.refreshAddOns() }
                    AddOnManagerScreen(
                    addOns = addOns,
                    isLoading = addOnsLoading,
                    onInstallUBlock = { viewModel.installUBlockOrigin() },
                    onInstallFromUrl = { viewModel.installAddOnFromUrl(it) },
                    onOpenAmo = {
                        viewModel.createNewTab(
                            url = BrowserViewModel.AMO_URL,
                            isPrivate = false,
                            switchTo = true
                        )
                    },
                    onToggleEnabled = { id, en -> viewModel.setAddOnEnabled(id, en) },
                    onOpenOptions = { url ->
                        viewModel.createNewTab(url = url, isPrivate = false, switchTo = true)
                    },
                    onUninstall = { viewModel.uninstallAddOn(it) },
                    onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                }
                OverlayScreen.PRIVACY_SHIELD -> {
                    val activeHost = runCatching { android.net.Uri.parse(activeTab.url).host.orEmpty() }.getOrDefault("")
                    PrivacyShieldScreen(
                        activeUrl = activeTab.url,
                        isCurrentSiteAllowlisted = viewModel.adBlockEngine.isHostAllowlisted(activeHost),
                        settings = effectiveSettings,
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
                OverlayScreen.SETTINGS -> {
                    val engineInfo = remember { viewModel.engineManager.inspectRuntimeEngineInfo() }
                    SettingsScreen(
                        settings = effectiveSettings,
                        engineInfo = engineInfo,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onOpenOverlay = { viewModel.setOverlay(it) },
                        onClearBrowsingData = { h, c, ca, s -> viewModel.clearBrowsingData(h, c, ca, s) },
                        onExportSettings = { SafeCall.safeRun("export-settings") { exportSettingsLauncher.launch("helix_settings.json") } },
                        onImportSettings = { SafeCall.safeRun("import-settings") { importSettingsLauncher.launch(arrayOf("application/json", "*/*")) } },
                        onResetSettings = { viewModel.resetSettings() },
                        onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                    )
                }
                OverlayScreen.WALLPAPER_STUDIO -> WallpaperStudioScreen(
                    settings = effectiveSettings,
                    onUpdateSettings = { viewModel.updateSettings(it) },
                    onPickCustomWallpaper = {
                        SafeCall.safeRun("wallpaper-picker") { wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    },
                    onBack = { viewModel.setOverlay(OverlayScreen.NONE) }
                )
            }
        }

        if (showMenuSheet) {
            BrowserMenuSheet(
                activeTab = activeTab,
                isBookmarked = isBookmarked,
                onDismiss = { showMenuSheet = false },
                onNewTab = {
                    viewModel.createNewTab(
                        isPrivate = false,
                        source = TabOpenSource.EXPLICIT_NEW_TAB
                    )
                },
                onNewPrivateTab = {
                    viewModel.createNewTab(
                        isPrivate = true,
                        source = TabOpenSource.EXPLICIT_NEW_TAB
                    )
                },
                onToggleBookmark = { viewModel.toggleBookmarkActivePage() },
                onToggleDesktopSite = { viewModel.toggleDesktopSiteForActiveTab() },
                onOpenReaderMode = { viewModel.openReaderMode() },
                onOpenFindInPage = { viewModel.toggleFindBar(true) },
                onTranslatePage = { viewModel.translateActivePage() },
                onSharePage = { shareUrl(activeTab.url) },
                onCopyUrl = copyActiveUrl,
                onShowQrCode = { viewModel.openQrDialogForActivePage() },
                onOpenYouTube = {
                    viewModel.createNewTab(url = YOUTUBE_URL, isPrivate = false, switchTo = true)
                },
                onCreateYouTubeShortcut = {
                    val ok = ShortcutHelper.requestPinYouTube(context)
                    viewModel.showToast(
                        if (ok) "YouTube shortcut requested, check your home screen"
                        else "This launcher does not support pinned shortcuts"
                    )
                },
                onAddToHomeScreen = {
                    if (activeTab.isHomepage) {
                        viewModel.showToast("Open a site first, then add it to home screen")
                    } else {
                        val ok = ShortcutHelper.requestPinSite(context, activeTab.title, activeTab.url)
                        viewModel.showToast(
                            if (ok) "Shortcut requested, check your home screen"
                            else "This launcher does not support pinned shortcuts"
                        )
                    }
                },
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

        pendingPermission?.let { req ->
            AlertDialog(
                onDismissRequest = { viewModel.resolveWebPermission(false) },
                title = { Text("Permission request") },
                text = {
                    val readable = req.resources.joinToString(", ") {
                        when (it) {
                            "CAMERA" -> "Camera"
                            "MICROPHONE" -> "Microphone"
                            "LOCATION" -> "Location"
                            "NOTIFICATIONS" -> "Notifications"
                            else -> it
                        }
                    }
                    Text("${req.origin} wants to use your $readable.")
                },
                confirmButton = {
                    Button(onClick = {
                        val androidPerms = mutableListOf<String>()
                        if (req.resources.contains("CAMERA")) {
                            androidPerms.add(Manifest.permission.CAMERA)
                        }
                        if (req.resources.contains("MICROPHONE")) {
                            androidPerms.add(Manifest.permission.RECORD_AUDIO)
                        }
                        if (req.resources.contains("LOCATION")) {
                            androidPerms.add(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                        if (req.resources.contains("NOTIFICATIONS") &&
                            android.os.Build.VERSION.SDK_INT >= 33
                        ) {
                            androidPerms.add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        if (androidPerms.isNotEmpty()) {
                            SafeCall.safeRun("runtime-permissions") { runtimePermLauncher.launch(androidPerms.toTypedArray()) }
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

        pendingPrompt?.let { prompt ->
            var input by remember(prompt) { mutableStateOf(prompt.defaultValue) }
            AlertDialog(
                onDismissRequest = { viewModel.resolvePrompt(false) },
                title = { Text(prompt.title) },
                text = {
                    Column {
                        if (prompt.message.isNotBlank()) {
                            Text(prompt.message)
                        }
                        when (prompt.kind) {
                            com.example.browser.PendingPrompt.Kind.TEXT,
                            com.example.browser.PendingPrompt.Kind.DATE_TIME,
                            com.example.browser.PendingPrompt.Kind.COLOR -> {
                                OutlinedTextField(
                                    value = input,
                                    onValueChange = { input = it },
                                    singleLine = true,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                            com.example.browser.PendingPrompt.Kind.AUTH -> {
                                OutlinedTextField(
                                    value = input,
                                    onValueChange = { input = it },
                                    label = { Text("Password") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                            com.example.browser.PendingPrompt.Kind.CHOICE -> {
                                prompt.options.forEach { option ->
                                    TextButton(
                                        onClick = { viewModel.resolvePrompt(true, option) }
                                    ) { Text(option) }
                                }
                            }
                            else -> Unit
                        }
                    }
                },
                confirmButton = {
                    if (prompt.kind != com.example.browser.PendingPrompt.Kind.CHOICE) {
                        Button(onClick = { viewModel.resolvePrompt(true, input) }) {
                            Text(
                                when (prompt.kind) {
                                    com.example.browser.PendingPrompt.Kind.ALERT -> "OK"
                                    com.example.browser.PendingPrompt.Kind.BEFORE_UNLOAD -> "Leave"
                                    else -> "OK"
                                }
                            )
                        }
                    }
                },
                dismissButton = {
                    if (prompt.kind != com.example.browser.PendingPrompt.Kind.ALERT) {
                        TextButton(onClick = { viewModel.resolvePrompt(false) }) {
                            Text(
                                if (prompt.kind ==
                                    com.example.browser.PendingPrompt.Kind.BEFORE_UNLOAD
                                ) "Stay" else "Cancel"
                            )
                        }
                    }
                }
            )
        }

        contextMenu?.let { menu ->
            var showGroupPicker by remember(menu) { mutableStateOf(false) }
            val copyText: (String, String) -> Unit = { label, value ->
                SafeCall.safeRun("copy-link") {
                    val cb = context.getSystemService(
                        Context.CLIPBOARD_SERVICE
                    ) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText(label, value))
                    viewModel.showToast("Link copied")
                }
            }
            AlertDialog(
                onDismissRequest = { viewModel.dismissContextMenu() },
                title = {
                    Column {
                        Text(menu.linkText?.takeIf { it.isNotBlank() } ?: "Link options")
                        Text(
                            text = menu.linkUri ?: menu.srcUri.orEmpty(),
                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                },
                text = {
                    Column {
                        if (!showGroupPicker) {
                            if (menu.linkUri != null) {
                                ContextMenuRow("Open in new tab") {
                                    viewModel.dismissContextMenu()
                                    viewModel.createNewTab(
                                        url = menu.linkUri,
                                        isPrivate = activeTab.isPrivate,
                                        switchTo = true,
                                        source = TabOpenSource.LINK
                                    )
                                }
                                ContextMenuRow("Open in new tab in group") {
                                    viewModel.dismissContextMenu()
                                    viewModel.openLinkInCurrentGroup(menu.linkUri, menu.tabId)
                                }
                                ContextMenuRow("Open in another group...") { showGroupPicker = true }
                                ContextMenuRow("Open in private tab") {
                                    viewModel.dismissContextMenu()
                                    viewModel.createNewTab(
                                        url = menu.linkUri,
                                        isPrivate = true,
                                        switchTo = true,
                                        source = TabOpenSource.LINK
                                    )
                                }
                                ContextMenuRow("Copy link") {
                                    viewModel.dismissContextMenu()
                                    copyText("URL", menu.linkUri)
                                }
                                ContextMenuRow("Share link") {
                                    viewModel.dismissContextMenu()
                                    shareUrl(menu.linkUri)
                                }
                                ContextMenuRow("Download link") {
                                    viewModel.dismissContextMenu()
                                    viewModel.downloadLink(menu.linkUri)
                                }
                            }
                            if (menu.srcUri != null) {
                                ContextMenuRow("Open image in new tab in group") {
                                    viewModel.dismissContextMenu()
                                    viewModel.openLinkInCurrentGroup(menu.srcUri, menu.tabId)
                                }
                                ContextMenuRow("Open image in new tab") {
                                    viewModel.dismissContextMenu()
                                    viewModel.createNewTab(
                                        url = menu.srcUri,
                                        isPrivate = activeTab.isPrivate,
                                        switchTo = true,
                                        source = TabOpenSource.LINK
                                    )
                                }
                                ContextMenuRow("Copy image link") {
                                    viewModel.dismissContextMenu()
                                    copyText("Image URL", menu.srcUri)
                                }
                                ContextMenuRow("Share image link") {
                                    viewModel.dismissContextMenu()
                                    shareUrl(menu.srcUri)
                                }
                                ContextMenuRow("Download image") {
                                    viewModel.dismissContextMenu()
                                    viewModel.downloadLink(menu.srcUri)
                                }
                            }
                        } else {
                            Text(
                                "Choose a group for this tab",
                                style = androidx.compose.material3.MaterialTheme.typography.labelLarge
                            )
                            tabGroups.forEach { grp ->
                                ContextMenuRow(grp.name) {
                                    viewModel.dismissContextMenu()
                                    menu.linkUri?.let { viewModel.openLinkInGroup(it, grp.id, menu.tabId) }
                                }
                            }
                            ContextMenuRow("New group with this tab") {
                                viewModel.dismissContextMenu()
                                menu.linkUri?.let {
                                    viewModel.createGroupAndOpenLink("Group", TabGroupColor.CYAN, it, menu.tabId)
                                }
                            }
                            ContextMenuRow("Back") { showGroupPicker = false }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissContextMenu() }) { Text("Close") }
                }
            )
        }

        // Playful startup splash: brief, animated, never blocks touches.
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(320))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HelixMark(
                        modifier = Modifier.padding(8.dp).size(150.dp),
                        animate = effectiveAnimations
                    )
                    Text(
                        text = "Helix Browser",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Fast, private, a little bit playful",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Friendly note after a crash restart, with the short report.
        crashReport?.let { report ->
            AlertDialog(
                onDismissRequest = { crashReport = null },
                title = { Text("Helix stumbled, then got back up") },
                text = {
                    Column {
                        Text(
                            "Sorry about that. The app restarted safely and your " +
                                "tabs and bookmarks should still be here."
                        )
                        Spacer(modifier = Modifier.padding(top = 10.dp))
                        Text(
                            text = report,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { crashReport = null }) { Text("Keep browsing") }
                }
            )
        }
    }
}

@Composable
private fun ContextMenuRow(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(label, modifier = Modifier.fillMaxWidth())
    }
}
