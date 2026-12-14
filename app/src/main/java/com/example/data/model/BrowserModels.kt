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
 * isolation, encrypted DNS and WebRTC host obfuscation stay on, but the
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
    val webRtcObfuscateHostAddresses: Boolean,
    val webRtcDefaultAddressOnly: Boolean,
    val webRtcNoHost: Boolean
)

fun privacyPrefsFor(level: PrivacyLevel, blockWebRtcMediaAuto: Boolean): PrivacyPrefs =
    when (level) {
        PrivacyLevel.BALANCED -> PrivacyPrefs(
            resistFingerprinting = false,
            resistFingerprintingPrivate = true,
            fingerprintingProtection = true,
            webRtcObfuscateHostAddresses = true,
            webRtcDefaultAddressOnly = true,
            webRtcNoHost = blockWebRtcMediaAuto
        )
        PrivacyLevel.STRICT -> PrivacyPrefs(
            resistFingerprinting = true,
            resistFingerprintingPrivate = true,
            fingerprintingProtection = true,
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

const val HELIX_TUBE_URL = "https://m.youtube.com"
const val HELIX_TUBE_NAME = "HelixTube"
