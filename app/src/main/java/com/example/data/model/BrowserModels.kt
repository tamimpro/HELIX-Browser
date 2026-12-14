package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class AccentPalette(val label: String, val primaryHex: Long, val secondaryHex: Long) {
    COSMIC_CYAN("Cosmic Cyan", 0xFF38BDF8, 0xFF818CF8),
    NEBULA_VIOLET("Nebula Violet", 0xFFA78BFA, 0xFF38BDF8),
    STELLAR_AMBER("Stellar Amber", 0xFFFBBF24, 0xFFF472B6),
    AURORA_EMERALD("Aurora Emerald", 0xFF34D399, 0xFF38BDF8),
    SOLAR_ROSE("Solar Rose", 0xFFFB7185, 0xFFA78BFA)
}

enum class ToolbarPosition(val label: String) {
    BOTTOM("Bottom (Thumb-friendly)"),
    TOP("Top (Classic)")
}

enum class StartupBehavior(val label: String) {
    RESTORE_SESSION("Restore previous session"),
    HOMEPAGE("Open cosmic homepage")
}

enum class SearchEnginePreset(
    val id: String,
    val displayName: String,
    val searchUrlTemplate: String,
    val homepageUrl: String
) {
    GOOGLE("google", "Google", "https://www.google.com/search?q=%s", "https://www.google.com"),
    DUCKDUCKGO("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com"),
    BRAVE("brave", "Brave Search", "https://search.brave.com/search?q=%s", "https://search.brave.com"),
    STARTPAGE("startpage", "Startpage", "https://www.startpage.com/do/search?q=%s", "https://www.startpage.com"),
    ECOSIA("ecosia", "Ecosia", "https://www.ecosia.org/search?q=%s", "https://www.ecosia.org"),
    CUSTOM("custom", "Custom Search", "https://www.google.com/search?q=%s", "https://www.google.com")
}

data class RuntimeEngineInfo(
    val engineType: String,
    val geckoviewVersion: String,
    val userAgent: String,
    val buildChannel: String,
    val buildDate: String,
    val appVersion: String
)

enum class DohProvider(val label: String, val uri: String) {
    CLOUDFLARE("Cloudflare (1.1.1.1)", "https://cloudflare-dns.com/dns-query"),
    QUAD9("Quad9", "https://dns.quad9.net/dns-query"),
    NEXTDNS("NextDNS", "https://dns.nextdns.io/dns-query"),
    CUSTOM("Custom DoH URL", ""),
    OFF("Off (system DNS)", "")
}

enum class WallpaperPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int?
) {
    HELIX_NEBULA(
        "helix_nebula",
        "Helix Nebula",
        "Deep-space ionized sapphire & amber dust",
        R.drawable.img_wallpaper_nebula_1797009681928
    ),
    SPIRAL_GALAXY(
        "spiral_galaxy",
        "Spiral Galaxy",
        "Obsidian deep field with luminous core",
        R.drawable.img_wallpaper_galaxy_1797009680975
    ),
    OBSERVATORY_SKY(
        "observatory_sky",
        "Alpine Observatory",
        "Milky Way arc & subtle aurora horizon",
        R.drawable.img_wallpaper_starfield_1797009682845
    ),
    COSMIC_CLOUDS(
        "cosmic_clouds",
        "Cosmic Violet",
        "Minimal deep blue & violet star cluster",
        R.drawable.img_wallpaper_cosmos_1797009683676
    ),
    CUSTOM_PHOTO(
        "custom_photo",
        "Custom Photo",
        "Your own photo from Android Photo Picker",
        null
    )
}

enum class TabGroupColor(val label: String, val colorHex: Long) {
    CYAN("Cyan", 0xFF38BDF8),
    VIOLET("Violet", 0xFFA78BFA),
    EMERALD("Emerald", 0xFF34D399),
    AMBER("Amber", 0xFFFBBF24),
    ROSE("Rose", 0xFFFB7185)
}

data class TabGroup(
    val id: String,
    val name: String,
    val color: TabGroupColor = TabGroupColor.CYAN,
    val isCollapsed: Boolean = false
)

data class BrowserTab(
    val id: String,
    val url: String = "",
    val title: String = "New Tab",
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false,
    val groupId: String? = null,
    val isDesktopMode: Boolean = false,
    val isLoading: Boolean = false,
    val loadProgress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedCount: Int = 0,
    val lastAccessedAt: Long = System.currentTimeMillis()
) {
    val isHomepage: Boolean get() = url.isBlank() || url == "helix://home"
}

data class RecentlyClosedTab(
    val url: String,
    val title: String,
    val closedAt: Long = System.currentTimeMillis()
)

data class ReaderArticle(
    val title: String,
    val byline: String,
    val siteName: String,
    val paragraphs: List<String>,
    val sourceUrl: String
)

data class BrowserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val amoledBlack: Boolean = false,
    val accentPalette: AccentPalette = AccentPalette.COSMIC_CYAN,
    val toolbarPosition: ToolbarPosition = ToolbarPosition.BOTTOM,
    val animationsEnabled: Boolean = true,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.HELIX_NEBULA,
    val customWallpaperUri: String? = null,
    val wallpaperDimAlpha: Float = 0.42f,
    val wallpaperBlurDp: Float = 0f,
    val cardOpacity: Float = 0.78f,
    val animatedStarfield: Boolean = false,
    val searchEngine: SearchEnginePreset = SearchEnginePreset.GOOGLE,
    val customSearchUrl: String = "https://www.google.com/search?q=%s",
    val startupBehavior: StartupBehavior = StartupBehavior.RESTORE_SESSION,
    val defaultDesktopMode: Boolean = false,
    val textScalePercent: Int = 100,
    val customUserAgent: String = "",
    val adBlockEnabled: Boolean = true,
    val trackerBlockEnabled: Boolean = true,
    val malwareBlockEnabled: Boolean = true,
    val httpsFirstEnabled: Boolean = true,
    val doNotTrackEnabled: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val blockPopups: Boolean = true,
    val blockWebRtcMediaAuto: Boolean = false,
    // WebRTC is off by default in both privacy levels: even with host
    // obfuscation, the public (srflx) candidate can differ from the
    // connection IP on dual-stack networks, which privacy score sites
    // flag as an IP leak. Users can turn it on for video calls.
    val webRtcEnabled: Boolean = false,
    val fingerprintingHardening: Boolean = false,
    val privacyLevel: PrivacyLevel = PrivacyLevel.BALANCED,
    val secureDnsLabel: String = "Cloudflare (1.1.1.1)",
    val dohProvider: DohProvider = DohProvider.CLOUDFLARE,
    val dohCustomUrl: String = "",
    val dynamicColor: Boolean = false,
    val autoClearPrivateOnExit: Boolean = true,
    val javascriptEnabled: Boolean = true,
    val backgroundTabThrottling: Boolean = true,
    val hardwareAccelerationHint: Boolean = true,
    val preloadPages: Boolean = false,
    val floatingExtensionButtonEnabled: Boolean = true,
    val keepPanelAliveAcrossTabs: Boolean = true,
    val showRecentOnHomepage: Boolean = true,
    val showBookmarksOnHomepage: Boolean = true
)

enum class OverlayScreen {
    NONE,
    TABS,
    BOOKMARKS,
    HISTORY,
    DOWNLOADS,
    EXTENSIONS,
    PRIVACY_SHIELD,
    SETTINGS,
    WALLPAPER_STUDIO
}

/**
 * Privacy level. Balanced is the default: strict tracking protection, cookie
 * isolation and encrypted DNS stay on, WebRTC is off by default, but the
 * browser still looks like a normal phone (real timezone, natural canvas),
 * so sites like Google rarely throw a captcha and privacy score sites do
 * not flag the disguise itself. Strict turns on full fingerprinting
 * resistance, which spoofs timezone and randomizes canvas; that protects
 * more, but score sites rate it lower and Google asks "are you a robot"
 * more often. Neither level hides your IP address like a VPN.
 */
enum class PrivacyLevel(val label: String, val subtitle: String) {
    BALANCED(
        "Balanced (recommended)",
        "Strong tracking protection, normal timezone and canvas, fewer captchas"
    ),
    STRICT(
        "Strict",
        "Full fingerprinting resistance, spoofed timezone, more captchas"
    )
}

/** Gecko prefs derived from a [PrivacyLevel]. Pure logic, unit tested. */
data class PrivacyPrefs(
    val resistFingerprinting: Boolean,
    val resistFingerprintingPrivate: Boolean,
    val fingerprintingProtection: Boolean,
    /** media.peerconnection.enabled. False by default in both levels. */
    val webRtcEnabled: Boolean,
    val webRtcObfuscateHostAddresses: Boolean,
    val webRtcDefaultAddressOnly: Boolean,
    val webRtcNoHost: Boolean
)

fun privacyPrefsFor(level: PrivacyLevel, webRtcEnabled: Boolean): PrivacyPrefs =
    when (level) {
        PrivacyLevel.BALANCED -> PrivacyPrefs(
            resistFingerprinting = false,
            resistFingerprintingPrivate = true,
            fingerprintingProtection = true,
            webRtcEnabled = webRtcEnabled,
            webRtcObfuscateHostAddresses = true,
            webRtcDefaultAddressOnly = true,
            webRtcNoHost = !webRtcEnabled
        )
        PrivacyLevel.STRICT -> PrivacyPrefs(
            resistFingerprinting = true,
            resistFingerprintingPrivate = true,
            fingerprintingProtection = true,
            webRtcEnabled = webRtcEnabled,
            webRtcObfuscateHostAddresses = true,
            webRtcDefaultAddressOnly = true,
            webRtcNoHost = true
        )
    }

/** True for YouTube watch, mobile, music and short-link hosts. Pure, unit tested. */
fun isYouTubeUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val host = url.substringAfter("://", url)
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore(':')
        .lowercase()
        .removePrefix("www.")
    return host == "youtube.com" || host.endsWith(".youtube.com") ||
        host == "youtu.be" || host == "youtube-nocookie.com" ||
        host.endsWith(".youtube-nocookie.com")
}

const val YOUTUBE_URL = "https://m.youtube.com"
const val YOUTUBE_NAME = "YouTube"

/**
 * Prefer the mobile YouTube site, which fits phones and keeps background
 * play and fullscreen working well. Desktop mode is left untouched.
 * Pure logic, unit tested.
 */
fun normalizeYouTubeUrl(url: String, desktopMode: Boolean): String {
    if (desktopMode || url.isBlank()) return url
    val lower = url.lowercase()
    return when {
        lower.startsWith("https://www.youtube.com/") ->
            "https://m.youtube.com/" + url.substring("https://www.youtube.com/".length)
        lower == "https://www.youtube.com" -> YOUTUBE_URL
        lower.startsWith("http://www.youtube.com/") ->
            "https://m.youtube.com/" + url.substring("http://www.youtube.com/".length)
        lower == "http://www.youtube.com" -> YOUTUBE_URL
        lower.startsWith("https://youtube.com/") ->
            "https://m.youtube.com/" + url.substring("https://youtube.com/".length)
        lower == "https://youtube.com" -> YOUTUBE_URL
        else -> url
    }
}

fun isYouTubeShortsUrl(url: String?): Boolean =
    isYouTubeUrl(url) && url.orEmpty().contains("/shorts/")

/** How the activity should orient itself for fullscreen video. */
enum class FullscreenOrientation { LANDSCAPE, PORTRAIT, SENSOR }

/**
 * Orientation for fullscreen video, like the YouTube app: a known video
 * aspect ratio wins (landscape video rotates landscape, portrait video and
 * Shorts stay portrait). Without a known aspect, YouTube watch pages are
 * landscape, Shorts portrait, and other sites follow the sensor so the
 * user can rotate either way. Pure logic, unit tested.
 */
fun fullscreenOrientationFor(
    url: String?,
    videoWidth: Int = 0,
    videoHeight: Int = 0
): FullscreenOrientation = when {
    videoWidth > 0 && videoHeight > 0 ->
        if (videoWidth >= videoHeight) FullscreenOrientation.LANDSCAPE
        else FullscreenOrientation.PORTRAIT
    isYouTubeShortsUrl(url) -> FullscreenOrientation.PORTRAIT
    isYouTubeUrl(url) -> FullscreenOrientation.LANDSCAPE
    else -> FullscreenOrientation.SENSOR
}

/**
 * Fullscreen state machine. One source of truth so orientation, immersive
 * bars and browser chrome can never disagree with the page.
 *
 * Rules (round 4, after a stuck-landscape bug):
 * - Only the Gecko delegate can enter fullscreen, and only for the active
 *   tab. A fullscreen event from a background tab is ignored.
 * - Aspect reports from the helper script are stored only. They never
 *   enter fullscreen and never rotate the screen by themselves; the
 *   stored aspect is applied only while truly in fullscreen.
 * - Every exit path (delegate false, back button, script exit report,
 *   tab switch, page load in the fullscreen tab, app background, PiP)
 *   ends fullscreen and clears the aspect. Exiting twice is a no-op.
 * Pure logic, unit tested.
 */
data class FullscreenState(
    val isFullscreen: Boolean = false,
    val tabId: String? = null,
    val aspectWidth: Int = 0,
    val aspectHeight: Int = 0
) {
    val aspect: Pair<Int, Int>?
        get() = if (aspectWidth > 0 && aspectHeight > 0) {
            aspectWidth to aspectHeight
        } else {
            null
        }
}

sealed interface FullscreenEvent {
    /** Gecko ContentDelegate.onFullScreen, the only entry point. */
    data class DelegateChanged(
        val tabId: String,
        val fullScreen: Boolean,
        val activeTabId: String
    ) : FullscreenEvent

    /** Helper script reported a video size. Store only, never rotate. */
    data class AspectReported(val width: Int, val height: Int) : FullscreenEvent

    /** Helper script saw fullscreenchange with no element. Safety exit. */
    data object ScriptReportedExit : FullscreenEvent

    /** Back button or any explicit exit request. */
    data object ExitRequested : FullscreenEvent

    /** User switched tabs; fullscreen belongs to the old tab. */
    data class TabSwitched(val activeTabId: String) : FullscreenEvent

    /** A page started loading; fullscreen does not survive navigation. */
    data class PageStarted(val tabId: String) : FullscreenEvent

    /** App went to background or into picture in picture. */
    data object AppBackgrounded : FullscreenEvent
}

fun reduceFullscreen(
    state: FullscreenState,
    event: FullscreenEvent
): FullscreenState = when (event) {
    is FullscreenEvent.DelegateChanged -> when {
        event.fullScreen && event.tabId == event.activeTabId ->
            state.copy(isFullscreen = true, tabId = event.tabId)
        event.fullScreen -> state // background tab cannot take the screen
        else -> FullscreenState() // delegate exit always wins
    }
    is FullscreenEvent.AspectReported ->
        if (event.width > 0 && event.height > 0) {
            state.copy(aspectWidth = event.width, aspectHeight = event.height)
        } else {
            state
        }
    is FullscreenEvent.ScriptReportedExit ->
        if (state.isFullscreen) FullscreenState() else state
    is FullscreenEvent.ExitRequested ->
        if (state.isFullscreen) FullscreenState() else state
    is FullscreenEvent.TabSwitched ->
        if (state.isFullscreen && state.tabId != event.activeTabId) {
            FullscreenState()
        } else if (!state.isFullscreen) {
            state.copy(aspectWidth = 0, aspectHeight = 0)
        } else {
            state
        }
    is FullscreenEvent.PageStarted ->
        if (state.isFullscreen && state.tabId == event.tabId) {
            FullscreenState()
        } else {
            state
        }
    is FullscreenEvent.AppBackgrounded ->
        if (state.isFullscreen) FullscreenState() else state
}

/**
 * Orientation to lock while in fullscreen, or null when not in
 * fullscreen. Null means: restore the default orientation and bars.
 * Aspect alone, outside fullscreen, always returns null.
 */
fun fullscreenOrientationToApply(
    state: FullscreenState,
    url: String?
): FullscreenOrientation? =
    if (!state.isFullscreen) {
        null
    } else {
        fullscreenOrientationFor(url, state.aspectWidth, state.aspectHeight)
    }

/**
 * Chrome-style "open in new tab in group" plan. When the source tab is
 * already in a group, the new tab joins that same group. When it is not,
 * a new group is created and both the source tab and the new tab join it,
 * exactly like Chrome. Pure logic, unit tested.
 */
data class GroupOpenPlan(
    val groupId: String?,
    val createGroupName: String?,
    val createGroupColor: TabGroupColor?,
    val assignSourceToGroup: Boolean
)

fun planOpenInCurrentGroup(
    sourceGroupId: String?,
    existingGroupIds: Set<String>,
    sourceHost: String,
    existingGroupCount: Int
): GroupOpenPlan {
    if (sourceGroupId != null && sourceGroupId in existingGroupIds) {
        return GroupOpenPlan(
            groupId = sourceGroupId,
            createGroupName = null,
            createGroupColor = null,
            assignSourceToGroup = false
        )
    }
    val colors = TabGroupColor.entries
    return GroupOpenPlan(
        groupId = null,
        createGroupName = sourceHost.removePrefix("www.").ifBlank { "Group" },
        createGroupColor = colors[existingGroupCount.mod(colors.size)],
        assignSourceToGroup = true
    )
}

/**
 * How a tab came to be opened. This decides omnibox focus, like Chrome:
 * a link opened in a new tab or group tab loads quietly and never pops
 * the address bar or keyboard up. Only an explicit New Tab action that
 * lands on the blank homepage may focus search, and an explicit tap on
 * the address bar always can.
 */
enum class TabOpenSource {
    /** Long-press link/image, target=_blank, window.open, group open. */
    LINK,

    /** The user pressed a New Tab / New Private Tab button. */
    EXPLICIT_NEW_TAB,

    /** Duplicate, reopen, translate, add-on pages, shortcuts, intents. */
    OTHER
}

/** True only for an explicit New Tab landing on the blank homepage. */
fun shouldFocusOmniboxOnOpen(source: TabOpenSource, urlBlank: Boolean): Boolean =
    source == TabOpenSource.EXPLICIT_NEW_TAB && urlBlank

/**
 * One omnibox focus instruction for one tab. Sequence makes every event
 * distinct so the bar can react to each one exactly once. A focus=false
 * event is an active instruction to clear focus and keep the keyboard
 * down, not merely the absence of a request.
 */
data class OmniboxFocusEvent(
    val tabId: String,
    val focus: Boolean,
    val sequence: Long
)

/** Selection range that selects the whole text, Chrome omnibox style. */
fun selectAllRange(textLength: Int): Pair<Int, Int> =
    0 to textLength.coerceAtLeast(0)

/**
 * The tap that focuses the omnibox also tries to place the cursor where
 * the finger landed. When that tap arrives as a selection-only change
 * right after focus gain, keep the select-all instead. Real typing
 * (text changed) always wins.
 */
fun shouldKeepSelectAll(
    justFocused: Boolean,
    previousText: String,
    newText: String
): Boolean = justFocused && previousText == newText

/**
 * One decorated section of the tab switcher: a Chrome-style tab group
 * with its member tabs, or the ungrouped remainder (group = null).
 */
data class TabGroupSection(
    val group: TabGroup?,
    val tabs: List<BrowserTab>,
    val containsActiveTab: Boolean
)

/**
 * Group tabs into switcher sections. Groups keep their stored order,
 * empty groups are dropped, tabs whose group no longer exists fall
 * back to ungrouped, and ungrouped tabs always come last.
 */
fun groupTabSections(
    tabs: List<BrowserTab>,
    groups: List<TabGroup>,
    activeTabId: String
): List<TabGroupSection> {
    val knownIds = groups.map { it.id }.toSet()
    val sections = mutableListOf<TabGroupSection>()
    groups.forEach { group ->
        val members = tabs.filter { it.groupId == group.id }
        if (members.isNotEmpty()) {
            sections += TabGroupSection(
                group = group,
                tabs = members,
                containsActiveTab = members.any { it.id == activeTabId }
            )
        }
    }
    val ungrouped = tabs.filter { it.groupId == null || it.groupId !in knownIds }
    if (ungrouped.isNotEmpty()) {
        sections += TabGroupSection(
            group = null,
            tabs = ungrouped,
            containsActiveTab = ungrouped.any { it.id == activeTabId }
        )
    }
    return sections
}

/** Tabs actually shown for a section; collapsed groups hide members. */
fun visibleTabsInSection(section: TabGroupSection): List<BrowserTab> =
    if (section.group?.isCollapsed == true) emptyList() else section.tabs
