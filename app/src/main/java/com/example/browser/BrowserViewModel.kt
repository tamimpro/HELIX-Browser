package com.example.browser

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.webkit.URLUtil
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.SafeCall
import com.example.data.local.AdBlockRuleEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadEntity
import com.example.data.local.HelixDatabase
import com.example.data.local.HistoryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.SavedTabEntity
import com.example.data.local.ShortcutEntity
import com.example.data.local.SiteSettingEntity
import com.example.data.model.BrowserSettings
import com.example.data.model.FullscreenEvent
import com.example.data.model.FullscreenState
import com.example.data.model.reduceFullscreen
import com.example.data.model.BrowserTab
import com.example.data.model.OverlayScreen
import com.example.data.model.ReaderArticle
import com.example.data.model.RecentlyClosedTab
import com.example.data.model.YOUTUBE_NAME
import com.example.data.model.YOUTUBE_URL
import com.example.data.model.isYouTubeUrl
import com.example.data.model.normalizeYouTubeUrl
import com.example.data.model.planOpenInCurrentGroup
import com.example.data.model.SearchEnginePreset
import com.example.data.model.StartupBehavior
import com.example.data.model.TabGroup
import com.example.data.model.TabGroupColor
import com.example.data.model.OmniboxFocusEvent
import com.example.data.model.TabOpenSource
import com.example.data.model.shouldFocusOmniboxOnOpen
import com.example.privacy.AdBlockEngine
import com.example.privacy.PrivacyShieldStats
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val ioErrorHandler = CoroutineExceptionHandler { _, error ->
        android.util.Log.w("HelixViewModel", "Background work failed safely", error)
    }

    private fun launchIo(block: suspend () -> Unit) {
        viewModelScope.launch(Dispatchers.IO + ioErrorHandler) {
            runCatching { block() }
        }
    }

    private val db = HelixDatabase.getInstance(application)
    private val prefsRepo = PreferencesRepository(application)
    val adBlockEngine = AdBlockEngine()
    val engineManager = BrowserEngineManager(application, adBlockEngine)

    val settings: StateFlow<BrowserSettings> = prefsRepo.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        BrowserSettings()
    )

    val shortcuts: StateFlow<List<ShortcutEntity>> = db.shortcutDao().getAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val bookmarks: StateFlow<List<BookmarkEntity>> = db.bookmarkDao().getAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val history: StateFlow<List<HistoryEntity>> = db.historyDao().getRecent().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val frequentSites: StateFlow<List<HistoryEntity>> = db.historyDao().getFrequent().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val downloads: StateFlow<List<DownloadEntity>> = db.downloadDao().getAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val adBlockRules: StateFlow<List<AdBlockRuleEntity>> = db.adBlockRuleDao().getAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _addOns = MutableStateFlow<List<AddOnInfo>>(emptyList())
    val addOns: StateFlow<List<AddOnInfo>> = _addOns.asStateFlow()

    private val _addOnsLoading = MutableStateFlow(false)
    val addOnsLoading: StateFlow<Boolean> = _addOnsLoading.asStateFlow()

    val siteSettings: StateFlow<List<SiteSettingEntity>> = db.siteSettingDao().getAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val shieldStats: StateFlow<PrivacyShieldStats> = adBlockEngine.stats

    private val _tabs = MutableStateFlow<List<BrowserTab>>(listOf(BrowserTab(id = newTabId())))
    val tabs: StateFlow<List<BrowserTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(_tabs.value.first().id)
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    private val _tabGroups = MutableStateFlow<List<TabGroup>>(emptyList())
    val tabGroups: StateFlow<List<TabGroup>> = _tabGroups.asStateFlow()

    private val _recentlyClosed = MutableStateFlow<List<RecentlyClosedTab>>(emptyList())
    val recentlyClosed: StateFlow<List<RecentlyClosedTab>> = _recentlyClosed.asStateFlow()

    private val _overlayScreen = MutableStateFlow(OverlayScreen.NONE)
    val overlayScreen: StateFlow<OverlayScreen> = _overlayScreen.asStateFlow()

    private val _pendingPrompt = MutableStateFlow<PendingPrompt?>(null)
    val pendingPrompt: StateFlow<PendingPrompt?> = _pendingPrompt.asStateFlow()

    /**
     * Single fullscreen state machine (see reduceFullscreen). Orientation,
     * immersive bars and chrome all derive from this, so they cannot
     * disagree with the page or get stuck after an unusual exit path.
     */
    private val _fullscreenState = MutableStateFlow(FullscreenState())
    val fullscreenState: StateFlow<FullscreenState> = _fullscreenState.asStateFlow()

    val fullscreen: StateFlow<Boolean> = _fullscreenState
        .map { it.isFullscreen }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Last reported video size, for orientation and PiP. Stored only. */
    val videoAspect: StateFlow<Pair<Int, Int>?> = _fullscreenState
        .map { it.aspect }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /**
     * Omnibox focus instructions. Opening a link in a new tab or group
     * tab emits focus=false, an active order to clear focus and keep
     * the keyboard down while the page loads. Only an explicit New Tab
     * landing on the blank homepage emits focus=true.
     */
    private val _omniboxFocusEvent = MutableStateFlow<OmniboxFocusEvent?>(null)
    val omniboxFocusEvent: StateFlow<OmniboxFocusEvent?> = _omniboxFocusEvent.asStateFlow()
    private var omniboxFocusSequence = 0L

    private fun emitOmniboxFocus(tabId: String, focus: Boolean) {
        omniboxFocusSequence += 1
        _omniboxFocusEvent.value = OmniboxFocusEvent(tabId, focus, omniboxFocusSequence)
    }

    /** Browser chrome visibility; hides on scroll down on YouTube. */
    private val _chromeVisible = MutableStateFlow(true)
    val chromeVisible: StateFlow<Boolean> = _chromeVisible.asStateFlow()
    private var lastScrollY = 0

    data class ContextMenuRequest(
        val tabId: String,
        val linkUri: String?,
        val srcUri: String?,
        val linkText: String?
    )

    private val _contextMenu = MutableStateFlow<ContextMenuRequest?>(null)
    val contextMenu: StateFlow<ContextMenuRequest?> = _contextMenu.asStateFlow()

    private val _readerArticle = MutableStateFlow<ReaderArticle?>(null)
    val readerArticle: StateFlow<ReaderArticle?> = _readerArticle.asStateFlow()

    private val _findBarVisible = MutableStateFlow(false)
    val findBarVisible: StateFlow<Boolean> = _findBarVisible.asStateFlow()

    private val _findMatchInfo = MutableStateFlow(0 to 0)
    val findMatchInfo: StateFlow<Pair<Int, Int>> = _findMatchInfo.asStateFlow()

    private val _qrDialogUrl = MutableStateFlow<String?>(null)
    val qrDialogUrl: StateFlow<String?> = _qrDialogUrl.asStateFlow()

    private val _pendingPermission = MutableStateFlow<PendingWebPermission?>(null)
    val pendingPermission: StateFlow<PendingWebPermission?> = _pendingPermission.asStateFlow()

    private val _tabThumbnails = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val tabThumbnails: StateFlow<Map<String, Bitmap>> = _tabThumbnails.asStateFlow()

    private val _mediaPlayingTabId = MutableStateFlow<String?>(null)
    val mediaPlayingTabId: StateFlow<String?> = _mediaPlayingTabId.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        wireEngineCallbacks()
        initializeLocalState()
    }

    private fun wireEngineCallbacks() {
        engineManager.onTabStateChanged = { tabId, url, title, isLoading, progress, canBack, canForward ->
            _tabs.update { list ->
                list.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(
                            url = url,
                            title = title.ifBlank { "New Tab" },
                            isLoading = isLoading,
                            loadProgress = progress,
                            canGoBack = canBack,
                            canGoForward = canForward
                        )
                    } else tab
                }
            }
            if (!isLoading) persistSession()
        }

        engineManager.onPageVisited = { _, url, title, isPrivate ->
            if (!isPrivate) {
                launchIo {
                    val existing = db.historyDao().findByUrl(url)
                    if (existing != null) {
                        db.historyDao().insert(
                            existing.copy(
                                title = title.ifBlank { existing.title },
                                visitCount = existing.visitCount + 1,
                                visitedAt = System.currentTimeMillis()
                            )
                        )
                    } else {
                        db.historyDao().insert(
                            HistoryEntity(title = title.ifBlank { url }, url = url)
                        )
                    }
                }
            }
        }

        engineManager.onRequestBlocked = { tabId ->
            _tabs.update { list ->
                list.map { tab ->
                    if (tab.id == tabId) tab.copy(blockedCount = tab.blockedCount + 1) else tab
                }
            }
        }

        engineManager.onDownloadRequested = { url, _, contentDisposition, mimeType, contentLength ->
            enqueueNativeDownload(url, contentDisposition, mimeType, contentLength)
        }

        engineManager.onPermissionRequested = { perm ->
            _pendingPermission.value = perm
        }

        engineManager.onFindMatchesUpdated = { activeOrdinal, totalMatches ->
            _findMatchInfo.value = activeOrdinal to totalMatches
        }

        engineManager.onNewTabRequested = { url, isPrivate ->
            // target=_blank and window.open: load quietly, no omnibox
            // popup and no keyboard, like Chrome.
            createNewTab(
                url = url,
                isPrivate = isPrivate,
                switchTo = true,
                source = TabOpenSource.LINK
            )
        }

        engineManager.onToast = { msg -> showToast(msg) }

        engineManager.onPromptRequested = { prompt -> _pendingPrompt.value = prompt }

        engineManager.onFullscreenChanged = { tabId, full ->
            applyFullscreenEvent(
                FullscreenEvent.DelegateChanged(tabId, full, _activeTabId.value)
            )
        }

        engineManager.onVideoAspect = { width, height ->
            // Store only. An aspect report never rotates the screen and
            // never enters fullscreen by itself.
            applyFullscreenEvent(FullscreenEvent.AspectReported(width, height))
        }

        engineManager.onFullscreenScriptExit = {
            // Safety cross-check: the page says no element is fullscreen.
            // This can only end fullscreen, never start or rotate it, and
            // it unsticks the app if a delegate exit was ever missed.
            applyFullscreenEvent(FullscreenEvent.ScriptReportedExit)
        }

        engineManager.onPageStarted = { tabId ->
            applyFullscreenEvent(FullscreenEvent.PageStarted(tabId))
        }

        engineManager.onScrollChanged = { tabId, scrollY ->
            // YouTube watch pages feel like the app: chrome slides away
            // while scrolling down and comes back on scroll up or at top.
            val tab = _tabs.value.firstOrNull { it.id == tabId }
            if (tabId == _activeTabId.value && tab != null && isYouTubeUrl(tab.url)) {
                when {
                    scrollY < 80 -> _chromeVisible.value = true
                    scrollY > lastScrollY + 24 && scrollY > 240 ->
                        _chromeVisible.value = false
                    scrollY < lastScrollY - 12 -> _chromeVisible.value = true
                }
                lastScrollY = scrollY
            }
        }

        engineManager.onMediaPlaybackChanged = { tabId, isPlaying, title ->
            if (isPlaying) {
                _mediaPlayingTabId.value = tabId
                MediaPlaybackService.onPlayRequested = { engineManager.mediaPlay(tabId) }
                MediaPlaybackService.onPauseRequested = { engineManager.mediaPause(tabId) }
                MediaPlaybackService.start(getApplication(), title, true)
            } else if (_mediaPlayingTabId.value == tabId) {
                _mediaPlayingTabId.value = null
                if (!engineManager.anyMediaPlaying()) {
                    MediaPlaybackService.stop(getApplication())
                }
            }
        }

        engineManager.onContextMenu = { tabId, linkUri, srcUri, linkText ->
            if (linkUri != null || srcUri != null) {
                _contextMenu.value = ContextMenuRequest(tabId, linkUri, srcUri, linkText)
            }
        }
    }

    fun dismissContextMenu() {
        _contextMenu.value = null
    }

    fun resolvePrompt(confirm: Boolean, value: String? = null) {
        val prompt = _pendingPrompt.value ?: return
        _pendingPrompt.value = null
        SafeCall.safeRun("prompt-resolve") {
            if (confirm) prompt.onConfirm(value) else prompt.onDismiss()
        }
    }

    /**
     * Apply one fullscreen event. When the machine leaves fullscreen for
     * any reason, the engine is told to exit DOM fullscreen too and the
     * chrome comes back. Safe to call repeatedly.
     */
    fun applyFullscreenEvent(event: FullscreenEvent) {
        val before = _fullscreenState.value
        val after = reduceFullscreen(before, event)
        if (after == before) return
        _fullscreenState.value = after
        if (before.isFullscreen && !after.isFullscreen) {
            SafeCall.safeRun("fullscreen-exit-engine") {
                engineManager.exitFullscreen(before.tabId ?: activeTab().id)
            }
            _chromeVisible.value = true
            lastScrollY = 0
        }
    }

    fun exitFullscreen() {
        applyFullscreenEvent(FullscreenEvent.ExitRequested)
    }

    /** App backgrounded or entering PiP: fullscreen does not survive. */
    fun onAppBackgrounded() {
        applyFullscreenEvent(FullscreenEvent.AppBackgrounded)
    }

    /**
     * Safety reset for activity resume: if fullscreen state points at a
     * tab that is no longer active, end it. Orientation and bars are
     * restored by the activity whenever state is not fullscreen.
     */
    fun safetyResetFullscreen() {
        val state = _fullscreenState.value
        if (state.isFullscreen && state.tabId != _activeTabId.value) {
            applyFullscreenEvent(FullscreenEvent.ExitRequested)
        }
    }

    private fun initializeLocalState() {
        launchIo {
            prefsRepo.applyRound2DefaultsOnce()
            loadTabGroups()
            seedDefaultShortcutsOnce()
            renameYouTubeShortcutOnce()
            val initialSettings = prefsRepo.settingsFlow.first()
            adBlockEngine.updateSettings(initialSettings)
            engineManager.currentSettings = initialSettings

            if (initialSettings.startupBehavior == StartupBehavior.RESTORE_SESSION) {
                val saved = db.savedTabDao().getAllOnce()
                if (saved.isNotEmpty()) {
                    val restored = saved.map {
                        BrowserTab(
                            id = it.id,
                            url = it.url,
                            title = it.title,
                            isPinned = it.isPinned,
                            groupId = it.groupId,
                            isDesktopMode = it.isDesktopMode
                        )
                    }
                    _tabs.value = restored
                    _activeTabId.value = restored.first().id
                }
            }
        }

        viewModelScope.launch(ioErrorHandler) {
            settings.collect { s ->
                adBlockEngine.updateSettings(s)
                engineManager.currentSettings = s
                engineManager.applySettingsToAll(
                    desktopByTabId = _tabs.value.associate { it.id to it.isDesktopMode },
                    privateByTabId = _tabs.value.associate { it.id to it.isPrivate }
                )
            }
        }

        viewModelScope.launch(ioErrorHandler) {
            adBlockRules.collect { rules ->
                adBlockEngine.updateUserRules(rules)
            }
        }

        // The engine starts lazily on the first page view, on the main
        // thread. GeckoRuntime.create is UI-thread only; the old code warmed
        // it up from Dispatchers.IO, which can poison the native engine and
        // crash the app on open. Lazy start also means the homepage,
        // bookmarks and history always open even if the engine cannot.
    }

    fun activeTab(): BrowserTab {
        val current = _tabs.value
        return current.firstOrNull { it.id == _activeTabId.value }
            ?: current.firstOrNull()
            ?: BrowserTab(id = newTabId()).also { fresh ->
                _tabs.value = listOf(fresh)
                _activeTabId.value = fresh.id
            }
    }

    fun navigateActiveTab(rawInput: String) {
        val tab = activeTab()
        val s = settings.value
        val template = if (s.searchEngine == SearchEnginePreset.CUSTOM) {
            s.customSearchUrl
        } else {
            s.searchEngine.searchUrlTemplate
        }
        val resolved = normalizeYouTubeUrl(
            BrowserEngineManager.resolveInputToUrl(rawInput, template, s.httpsFirstEnabled),
            tab.isDesktopMode
        )
        _chromeVisible.value = true
        lastScrollY = 0
        if (resolved.isBlank()) return
        if (_fullscreenState.value.tabId == tab.id) exitFullscreen()

        _readerArticle.value = null
        _overlayScreen.value = OverlayScreen.NONE
        _tabs.update { list ->
            list.map {
                if (it.id == tab.id) it.copy(url = resolved, title = resolved, isLoading = true, loadProgress = 0, blockedCount = 0)
                else it
            }
        }
        engineManager.loadUrl(tab.id, resolved)
        persistSession()
    }

    fun navigateToHome() {
        val tab = activeTab()
        if (_fullscreenState.value.tabId == tab.id) exitFullscreen()
        _readerArticle.value = null
        _findBarVisible.value = false
        _tabs.update { list ->
            list.map {
                if (it.id == tab.id) it.copy(url = "", title = "New Tab", isLoading = false, loadProgress = 0)
                else it
            }
        }
        persistSession()
    }

    fun createNewTab(
        url: String = "",
        isPrivate: Boolean = false,
        groupId: String? = null,
        switchTo: Boolean = true,
        insertAfterTabId: String? = null,
        source: TabOpenSource = TabOpenSource.OTHER
    ) {
        val desktop = settings.value.defaultDesktopMode
        val cleanUrl = normalizeYouTubeUrl(url, desktop)
        val tab = BrowserTab(
            id = newTabId(),
            url = cleanUrl,
            title = if (cleanUrl.isBlank()) (if (isPrivate) "Private Tab" else "New Tab") else cleanUrl,
            isPrivate = isPrivate,
            groupId = groupId,
            isDesktopMode = desktop
        )
        _tabs.update { list ->
            val afterIndex = insertAfterTabId?.let { id -> list.indexOfFirst { it.id == id } } ?: -1
            if (afterIndex >= 0) {
                list.toMutableList().apply { add(afterIndex + 1, tab) }
            } else {
                list + tab
            }
        }
        _chromeVisible.value = true
        lastScrollY = 0
        if (switchTo) {
            selectTab(tab.id)
            // Emitted after selectTab so this instruction wins: link and
            // group opens clear focus and keep the keyboard down; only
            // an explicit blank New Tab may focus search.
            emitOmniboxFocus(
                tab.id,
                shouldFocusOmniboxOnOpen(source, cleanUrl.isBlank())
            )
        }
        _overlayScreen.value = OverlayScreen.NONE
        persistSession()
    }

    fun selectTab(tabId: String) {
        // Switching tabs never pops the omnibox or keyboard up. An
        // explicit blank New Tab re-emits focus=true right after this.
        emitOmniboxFocus(tabId, focus = false)
        applyFullscreenEvent(FullscreenEvent.TabSwitched(tabId))
        _chromeVisible.value = true
        lastScrollY = 0
        captureTabThumbnail(_activeTabId.value)
        _activeTabId.value = tabId
        _readerArticle.value = null
        _findBarVisible.value = false
        engineManager.pauseInactiveTabs(tabId)
    }

    fun closeTab(tabId: String) {
        val target = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (_fullscreenState.value.tabId == tabId) exitFullscreen()
        if (!target.isPrivate && !target.isHomepage) {
            _recentlyClosed.update { (listOf(RecentlyClosedTab(target.url, target.title)) + it).take(15) }
        }
        engineManager.destroyTab(tabId)
        _tabThumbnails.update { it - tabId }
        val remaining = _tabs.value.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(id = newTabId(), isPrivate = false)
            _tabs.value = listOf(fresh)
            _activeTabId.value = fresh.id
        } else {
            _tabs.value = remaining
            if (_activeTabId.value == tabId) {
                _activeTabId.value = remaining.last().id
            }
        }
        if (target.isPrivate && _tabs.value.none { it.isPrivate } && settings.value.autoClearPrivateOnExit) {
            engineManager.clearPrivateSessionData()
        }
        persistSession()
    }

    fun closeOtherTabs(keepTabId: String) {
        if (_fullscreenState.value.tabId != null &&
            _fullscreenState.value.tabId != keepTabId
        ) {
            exitFullscreen()
        }
        val toClose = _tabs.value.filter { it.id != keepTabId && !it.isPinned }
        toClose.forEach { tab ->
            if (!tab.isPrivate && !tab.isHomepage) {
                _recentlyClosed.update { (listOf(RecentlyClosedTab(tab.url, tab.title)) + it).take(15) }
            }
            engineManager.destroyTab(tab.id)
        }
        _tabs.update { list -> list.filter { it.id == keepTabId || it.isPinned } }
        _activeTabId.value = keepTabId
        persistSession()
    }

    fun duplicateTab(tabId: String) {
        val src = _tabs.value.firstOrNull { it.id == tabId } ?: return
        createNewTab(url = src.url, isPrivate = src.isPrivate, groupId = src.groupId, switchTo = true)
    }

    fun togglePinTab(tabId: String) {
        _tabs.update { list ->
            list.map { if (it.id == tabId) it.copy(isPinned = !it.isPinned) else it }
                .sortedByDescending { it.isPinned }
        }
        persistSession()
    }

    fun reopenLastClosedTab() {
        val last = _recentlyClosed.value.firstOrNull() ?: return
        _recentlyClosed.update { it.drop(1) }
        createNewTab(url = last.url, isPrivate = false, switchTo = true)
    }

    fun createTabGroup(name: String, color: TabGroupColor, initialTabId: String? = null) {
        val group = TabGroup(id = "grp_${UUID.randomUUID().toString().take(8)}", name = name.trim().ifBlank { "Group" }, color = color)
        _tabGroups.update { it + group }
        persistTabGroups()
        if (initialTabId != null) {
            assignTabToGroup(initialTabId, group.id)
        }
    }

    fun assignTabToGroup(tabId: String, groupId: String?) {
        _tabs.update { list -> list.map { if (it.id == tabId) it.copy(groupId = groupId) else it } }
        persistSession()
    }

    /** Rename and recolor a group, like Chrome group editing. */
    fun updateTabGroup(groupId: String, name: String, color: TabGroupColor) {
        _tabGroups.update { list ->
            list.map {
                if (it.id == groupId) {
                    it.copy(name = name.trim().ifBlank { it.name }, color = color)
                } else it
            }
        }
        persistTabGroups()
    }

    /** Remove a group; its tabs stay open, ungrouped, like Chrome. */
    fun ungroupTabs(groupId: String) {
        _tabs.update { list ->
            list.map { if (it.groupId == groupId) it.copy(groupId = null) else it }
        }
        _tabGroups.update { list -> list.filterNot { it.id == groupId } }
        persistTabGroups()
        persistSession()
    }

    fun toggleGroupCollapsed(groupId: String) {
        _tabGroups.update { list -> list.map { if (it.id == groupId) it.copy(isCollapsed = !it.isCollapsed) else it } }
        persistTabGroups()
    }

    /** Groups survive restarts, like Chrome tab groups. */
    private fun persistTabGroups() {
        val groups = _tabGroups.value
        launchIo {
            val arr = JSONArray()
            groups.forEach { g ->
                arr.put(JSONObject().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("color", g.color.name)
                    put("collapsed", g.isCollapsed)
                })
            }
            getApplication<Application>()
                .getSharedPreferences("helix_groups", Context.MODE_PRIVATE)
                .edit().putString("groups_json", arr.toString()).apply()
        }
    }

    private fun loadTabGroups() {
        runCatching {
            val raw = getApplication<Application>()
                .getSharedPreferences("helix_groups", Context.MODE_PRIVATE)
                .getString("groups_json", null) ?: return
            val arr = JSONArray(raw)
            val groups = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TabGroup(
                    id = o.optString("id"),
                    name = o.optString("name", "Group"),
                    color = runCatching {
                        TabGroupColor.valueOf(o.optString("color"))
                    }.getOrDefault(TabGroupColor.CYAN),
                    isCollapsed = o.optBoolean("collapsed", false)
                )
            }.filter { it.id.isNotBlank() }
            if (groups.isNotEmpty()) _tabGroups.value = groups
        }
    }

    /** Switch to the next tab in the active tab group, wrapping around. */
    fun cycleGroupTab() {
        val current = activeTab()
        val groupId = current.groupId ?: return
        val members = _tabs.value.filter { it.groupId == groupId }
        if (members.size < 2) return
        val index = members.indexOfFirst { it.id == current.id }
        val next = members[(index + 1).mod(members.size)]
        selectTab(next.id)
    }

    fun toggleDesktopSiteForActiveTab() {
        val tab = activeTab()
        val next = !tab.isDesktopMode
        _tabs.update { list -> list.map { if (it.id == tab.id) it.copy(isDesktopMode = next) else it } }
        engineManager.applySettingsToAll(
            desktopByTabId = _tabs.value.associate { it.id to it.isDesktopMode },
            privateByTabId = _tabs.value.associate { it.id to it.isPrivate }
        )
        if (!tab.isHomepage) engineManager.reload(tab.id)
        showToast(if (next) "Desktop site enabled" else "Mobile site enabled")
    }

    fun openReaderMode() {
        val tab = activeTab()
        if (tab.isHomepage) {
            showToast("Open an article webpage to use Reader Mode")
            return
        }
        engineManager.extractReaderArticle(tab.id, tab.url) { article ->
            if (article != null) {
                _readerArticle.value = article
            } else {
                showToast("No readable article text found on this page")
            }
        }
    }

    fun closeReaderMode() {
        _readerArticle.value = null
    }

    fun toggleFindBar(show: Boolean) {
        _findBarVisible.value = show
        if (!show) {
            engineManager.clearFind(activeTab().id)
        }
    }

    fun performFindInPage(query: String) {
        engineManager.findInPage(activeTab().id, query)
    }

    fun findNext(forward: Boolean) {
        engineManager.findNext(activeTab().id, forward)
    }

    fun translateActivePage() {
        val tab = activeTab()
        if (tab.isHomepage) return
        val lang = java.util.Locale.getDefault().language.ifBlank { "en" }
        val translateUrl =
            "https://translate.google.com/translate?sl=auto&tl=$lang&u=${Uri.encode(tab.url)}"
        createNewTab(url = translateUrl, isPrivate = tab.isPrivate, switchTo = true)
    }

    fun openQrDialogForActivePage() {
        val tab = activeTab()
        if (!tab.isHomepage) {
            _qrDialogUrl.value = tab.url
        } else {
            showToast("Open a webpage to generate a QR code")
        }
    }

    fun dismissQrDialog() {
        _qrDialogUrl.value = null
    }

    fun setOverlay(screen: OverlayScreen) {
        if (screen == OverlayScreen.TABS) captureTabThumbnail(_activeTabId.value)
        _overlayScreen.value = screen
    }

    /** Refresh the stored page preview for one tab. Bounded cache, private tabs skipped. */
    fun captureTabThumbnail(tabId: String) {
        val tab = _tabs.value.firstOrNull { it.id == tabId } ?: return
        if (tab.isPrivate || tab.isHomepage) return
        engineManager.captureThumbnail(tabId) { bitmap ->
            if (bitmap != null) {
                _tabThumbnails.update { current ->
                    val next = LinkedHashMap(current)
                    next.remove(tabId)
                    next[tabId] = bitmap
                    while (next.size > 12) next.remove(next.keys.first())
                    next
                }
            }
        }
    }

    /**
     * Chrome behavior for "Open in new tab in group": the new tab opens
     * right after the source tab, inside the source tab group. If the
     * source tab has no group, one is created and both tabs join it.
     */
    fun openLinkInCurrentGroup(url: String, sourceTabId: String) {
        val source = _tabs.value.firstOrNull { it.id == sourceTabId } ?: activeTab()
        val host = runCatching { Uri.parse(source.url).host.orEmpty() }.getOrDefault("")
        val plan = planOpenInCurrentGroup(
            sourceGroupId = source.groupId,
            existingGroupIds = _tabGroups.value.map { it.id }.toSet(),
            sourceHost = host,
            existingGroupCount = _tabGroups.value.size
        )
        val groupId = if (plan.createGroupName != null) {
            val group = TabGroup(
                id = "grp_${UUID.randomUUID().toString().take(8)}",
                name = plan.createGroupName,
                color = plan.createGroupColor ?: TabGroupColor.CYAN
            )
            _tabGroups.update { it + group }
            persistTabGroups()
            if (plan.assignSourceToGroup) {
                _tabs.update { list ->
                    list.map { if (it.id == source.id) it.copy(groupId = group.id) else it }
                }
            }
            group.id
        } else {
            plan.groupId
        }
        createNewTab(
            url = url,
            isPrivate = source.isPrivate,
            groupId = groupId,
            switchTo = true,
            insertAfterTabId = source.id,
            source = TabOpenSource.LINK
        )
    }

    /** Open a long-pressed link in a chosen group (secondary picker). */
    fun openLinkInGroup(url: String, groupId: String?, sourceTabId: String? = null) {
        val source = sourceTabId?.let { id -> _tabs.value.firstOrNull { it.id == id } }
        createNewTab(
            url = url,
            isPrivate = source?.isPrivate ?: false,
            groupId = groupId,
            switchTo = true,
            insertAfterTabId = source?.id,
            source = TabOpenSource.LINK
        )
    }

    fun createGroupAndOpenLink(
        name: String,
        color: TabGroupColor,
        url: String,
        sourceTabId: String? = null
    ) {
        val source = sourceTabId?.let { id -> _tabs.value.firstOrNull { it.id == id } }
        val group = TabGroup(
            id = "grp_${UUID.randomUUID().toString().take(8)}",
            name = name.trim().ifBlank { "Group" },
            color = color
        )
        _tabGroups.update { it + group }
        persistTabGroups()
        if (source != null) {
            _tabs.update { list ->
                list.map { if (it.id == source.id) it.copy(groupId = group.id) else it }
            }
        }
        createNewTab(
            url = url,
            isPrivate = source?.isPrivate ?: false,
            groupId = group.id,
            switchTo = true,
            insertAfterTabId = source?.id,
            source = TabOpenSource.LINK
        )
    }

    /** Download a long-pressed link through the normal download path. */
    fun downloadLink(url: String) {
        if (url.isBlank()) return
        enqueueNativeDownload(url, "", "", -1L)
        showToast("Download started")
    }

    private suspend fun seedDefaultShortcutsOnce() {
        val prefs = getApplication<Application>()
            .getSharedPreferences("helix_home", Context.MODE_PRIVATE)
        if (prefs.getBoolean("shortcuts_seeded", false)) return
        prefs.edit().putBoolean("shortcuts_seeded", true).apply()
        if (db.shortcutDao().count() > 0) return
        db.shortcutDao().insertAll(
            listOf(
                ShortcutEntity(title = YOUTUBE_NAME, url = YOUTUBE_URL, category = "Everyday", sortOrder = 0),
                ShortcutEntity(title = "Google", url = "https://www.google.com", category = "Everyday", sortOrder = 1),
                ShortcutEntity(title = "Facebook", url = "https://m.facebook.com", category = "Everyday", sortOrder = 2),
                ShortcutEntity(title = "Messenger", url = "https://www.messenger.com", category = "Everyday", sortOrder = 3),
                ShortcutEntity(title = "Daraz", url = "https://www.daraz.com.bd", category = "Everyday", sortOrder = 4),
                ShortcutEntity(title = "Wikipedia", url = "https://en.wikipedia.org", category = "Everyday", sortOrder = 5)
            )
        )
    }

    /** Existing installs: the seeded HelixTube shortcut becomes YouTube. */
    private suspend fun renameYouTubeShortcutOnce() {
        val prefs = getApplication<Application>()
            .getSharedPreferences("helix_home", Context.MODE_PRIVATE)
        if (prefs.getBoolean("youtube_renamed", false)) return
        prefs.edit().putBoolean("youtube_renamed", true).apply()
        runCatching {
            db.shortcutDao().getAllOnce()
                .filter { it.title == "HelixTube" && isYouTubeUrl(it.url) }
                .forEach { db.shortcutDao().update(it.copy(title = YOUTUBE_NAME)) }
        }
    }

    // --- Shortcuts ---
    fun addOrUpdateShortcut(id: Long = 0L, title: String, url: String, category: String = "Custom") {
        val cleanUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        launchIo {
            db.shortcutDao().insert(ShortcutEntity(id = id, title = title.trim(), url = cleanUrl.trim(), category = category))
        }
    }

    fun deleteShortcut(id: Long) {
        launchIo { db.shortcutDao().deleteById(id) }
    }

    // --- Bookmarks ---
    fun toggleBookmarkActivePage() {
        val tab = activeTab()
        if (tab.isHomepage) {
            showToast("Cannot bookmark the homepage")
            return
        }
        launchIo {
            val existing = db.bookmarkDao().findByUrl(tab.url)
            if (existing != null) {
                db.bookmarkDao().deleteById(existing.id)
                showToast("Bookmark removed")
            } else {
                db.bookmarkDao().insert(BookmarkEntity(title = tab.title, url = tab.url, folder = "General"))
                showToast("Bookmarked ${tab.title.take(28)}")
            }
        }
    }

    fun addBookmark(title: String, url: String, folder: String) {
        val cleanUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        launchIo {
            db.bookmarkDao().insert(BookmarkEntity(title = title.trim(), url = cleanUrl.trim(), folder = folder.trim().ifBlank { "General" }))
        }
    }

    fun deleteBookmark(id: Long) {
        launchIo { db.bookmarkDao().deleteById(id) }
    }

    fun exportBookmarksJson(): String {
        val arr = JSONArray()
        bookmarks.value.forEach { b ->
            arr.put(JSONObject().apply {
                put("title", b.title)
                put("url", b.url)
                put("folder", b.folder)
            })
        }
        return JSONObject().put("helix_bookmarks", arr).toString(2)
    }

    fun importBookmarksJson(rawJson: String) {
        launchIo {
            val imported = runCatching {
                val root = JSONObject(rawJson)
                val arr = root.optJSONArray("helix_bookmarks") ?: JSONArray()
                List(arr.length()) { idx ->
                    val o = arr.getJSONObject(idx)
                    BookmarkEntity(
                        title = o.optString("title", "Bookmark"),
                        url = o.optString("url", ""),
                        folder = o.optString("folder", "Imported")
                    )
                }.filter { it.url.isNotBlank() }
            }.getOrDefault(emptyList())

            if (imported.isNotEmpty()) {
                db.bookmarkDao().insertAll(imported)
                showToast("Imported ${imported.size} bookmarks")
            } else {
                showToast("No valid bookmarks found in file")
            }
        }
    }

    // --- History ---
    fun deleteHistoryItem(id: Long) {
        launchIo { db.historyDao().deleteById(id) }
    }

    fun clearHistory() {
        launchIo { db.historyDao().clearAll() }
    }

    // --- Downloads ---
    private fun enqueueNativeDownload(url: String, contentDisposition: String, mimeType: String, contentLength: Long) {
        val context = getApplication<Application>()
        val fileName = SafeCall.sanitizeFileName(URLUtil.guessFileName(url, contentDisposition, mimeType))
        if (url.startsWith("file://")) {
            launchIo {
                db.downloadDao().insert(
                    DownloadEntity(
                        systemDownloadId = -1L,
                        fileName = fileName,
                        url = url,
                        mimeType = mimeType.ifBlank { "application/octet-stream" },
                        status = "Downloaded",
                        bytesTotal = contentLength.coerceAtLeast(0L)
                    )
                )
                showToast("Downloaded $fileName")
            }
            return
        }
        launchIo {
            val sysId = runCatching {
                val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val req = DownloadManager.Request(Uri.parse(url)).apply {
                    setTitle(fileName)
                    setDescription("Downloading via Helix Browser")
                    setMimeType(mimeType)
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }
                dm.enqueue(req)
            }.getOrDefault(-1L)

            db.downloadDao().insert(
                DownloadEntity(
                    systemDownloadId = sysId,
                    fileName = fileName,
                    url = url,
                    mimeType = mimeType.ifBlank { "application/octet-stream" },
                    status = if (sysId > 0) "Queued in Android Downloads" else "Saved Link",
                    bytesTotal = contentLength.coerceAtLeast(0L)
                )
            )
            showToast("Downloading $fileName")
        }
    }

    fun deleteDownloadRecord(id: Long) {
        launchIo { db.downloadDao().deleteById(id) }
    }

    fun clearDownloads() {
        launchIo { db.downloadDao().clearAll() }
    }

    // --- Adblock & Privacy ---
    fun addAdBlockRule(pattern: String, isAllowlist: Boolean) {
        val clean = pattern.trim().lowercase()
        if (clean.isBlank()) return
        launchIo {
            db.adBlockRuleDao().insert(AdBlockRuleEntity(pattern = clean, isAllowlist = isAllowlist))
        }
    }

    fun deleteAdBlockRule(id: Long) {
        launchIo { db.adBlockRuleDao().deleteById(id) }
    }

    fun toggleAllowlistForHost(host: String) {
        val clean = host.trim().lowercase().removePrefix("www.")
        if (clean.isBlank()) return
        launchIo {
            if (adBlockEngine.isHostAllowlisted(clean)) {
                db.adBlockRuleDao().removeAllowlistHost(clean)
                showToast("Helix Shield re-enabled on $clean")
            } else {
                db.adBlockRuleDao().insert(AdBlockRuleEntity(pattern = clean, isAllowlist = true))
                showToast("Shield paused on $clean")
            }
        }
    }

    fun clearBrowsingData(history: Boolean, cookies: Boolean, cache: Boolean, storage: Boolean) {
        launchIo {
            if (history) db.historyDao().clearAll()
        }
        engineManager.clearAllWebData(clearCookies = cookies, clearCache = cache, clearStorage = storage)
        if (history) adBlockEngine.resetStats()
        showToast("Selected browsing data cleared")
    }

    // --- Firefox Add-ons (real WebExtensions via GeckoView) ---
    fun refreshAddOns() {
        _addOnsLoading.value = true
        engineManager.listAddOns { list ->
            _addOns.value = list
            _addOnsLoading.value = false
        }
    }

    fun installAddOnFromUrl(url: String) {
        val clean = url.trim()
        if (!clean.startsWith("https://")) {
            showToast("Paste an https add-on (.xpi) link from addons.mozilla.org")
            return
        }
        _addOnsLoading.value = true
        engineManager.installAddOn(clean) { ok, message ->
            showToast(message)
            _addOnsLoading.value = false
            if (ok) refreshAddOns()
        }
    }

    fun installUBlockOrigin() {
        installAddOnFromUrl(UBLOCK_ORIGIN_XPI_URL)
    }

    fun setAddOnEnabled(id: String, enabled: Boolean) {
        engineManager.setAddOnEnabled(id, enabled) { refreshAddOns() }
    }

    fun uninstallAddOn(id: String) {
        engineManager.uninstallAddOn(id) {
            showToast("Add-on removed")
            refreshAddOns()
        }
    }

    // --- Settings ---
    fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        viewModelScope.launch { prefsRepo.updateSettings(transform) }
    }

    fun resetSettings() {
        viewModelScope.launch {
            prefsRepo.resetToDefaults()
            showToast("Settings restored to defaults")
        }
    }

    suspend fun exportSettingsJson(): String = prefsRepo.exportSettingsJson()

    fun importSettingsJson(json: String) {
        viewModelScope.launch {
            val ok = prefsRepo.importSettingsJson(json)
            showToast(if (ok) "Settings imported" else "Invalid settings JSON file")
        }
    }

    // --- Web Permissions ---
    fun resolveWebPermission(granted: Boolean) {
        val pending = _pendingPermission.value ?: return
        _pendingPermission.value = null
        SafeCall.safeRun("permission-resolve") { pending.onResult(granted) }
    }

    // --- Session Persistence ---
    private fun persistSession() {
        val normalTabs = _tabs.value.filterNot { it.isPrivate }
        launchIo {
            db.savedTabDao().clearAll()
            db.savedTabDao().insertAll(
                normalTabs.mapIndexed { idx, t ->
                    SavedTabEntity(
                        id = t.id,
                        url = t.url,
                        title = t.title,
                        isPinned = t.isPinned,
                        groupId = t.groupId,
                        isDesktopMode = t.isDesktopMode,
                        sortOrder = idx
                    )
                }
            )
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun newTabId(): String = "tab_${UUID.randomUUID().toString().take(8)}"

    companion object {
        // uBlock Origin on Mozilla Add-ons (AMO), the recommended Firefox build.
        const val UBLOCK_ORIGIN_XPI_URL =
            "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi"
        const val AMO_URL = "https://addons.mozilla.org/android/"
    }
}
