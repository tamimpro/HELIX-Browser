package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccentPalette
import com.example.data.model.BrowserSettings
import com.example.data.model.DohProvider
import com.example.data.model.PrivacyLevel
import com.example.data.model.SearchEnginePreset
import com.example.data.model.StartupBehavior
import com.example.data.model.ThemeMode
import com.example.data.model.ToolbarPosition
import com.example.data.model.WallpaperPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

// A corrupted settings file resets to defaults instead of crashing startup.
private val Context.helixDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "helix_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val TOOLBAR_POSITION = stringPreferencesKey("toolbar_position")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")
        val WALLPAPER_BLUR_DP = floatPreferencesKey("wallpaper_blur_dp")
        val CARD_OPACITY = floatPreferencesKey("card_opacity")
        val ANIMATED_STARFIELD = booleanPreferencesKey("animated_starfield")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val CUSTOM_SEARCH_URL = stringPreferencesKey("custom_search_url")
        val STARTUP_BEHAVIOR = stringPreferencesKey("startup_behavior")
        val DEFAULT_DESKTOP_MODE = booleanPreferencesKey("default_desktop_mode")
        val TEXT_SCALE_PERCENT = intPreferencesKey("text_scale_percent")
        val CUSTOM_USER_AGENT = stringPreferencesKey("custom_user_agent")
        val ADBLOCK_ENABLED = booleanPreferencesKey("adblock_enabled")
        val TRACKER_BLOCK_ENABLED = booleanPreferencesKey("tracker_block_enabled")
        val MALWARE_BLOCK_ENABLED = booleanPreferencesKey("malware_block_enabled")
        val HTTPS_FIRST = booleanPreferencesKey("https_first")
        val DO_NOT_TRACK = booleanPreferencesKey("do_not_track")
        val BLOCK_THIRD_PARTY_COOKIES = booleanPreferencesKey("block_third_party_cookies")
        val BLOCK_POPUPS = booleanPreferencesKey("block_popups")
        val BLOCK_WEBRTC_AUTO = booleanPreferencesKey("block_webrtc_auto")
        val WEBRTC_ENABLED = booleanPreferencesKey("webrtc_enabled")
        val FINGERPRINTING_HARDENING = booleanPreferencesKey("fingerprinting_hardening")
        val PRIVACY_LEVEL = stringPreferencesKey("privacy_level")
        val ROUND2_DEFAULTS_APPLIED = booleanPreferencesKey("round2_defaults_applied")
        val SECURE_DNS_LABEL = stringPreferencesKey("secure_dns_label")
        val DOH_PROVIDER = stringPreferencesKey("doh_provider")
        val DOH_CUSTOM_URL = stringPreferencesKey("doh_custom_url")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val AUTO_CLEAR_PRIVATE = booleanPreferencesKey("auto_clear_private")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val BG_TAB_THROTTLING = booleanPreferencesKey("bg_tab_throttling")
        val HW_ACCEL_HINT = booleanPreferencesKey("hw_accel_hint")
        val PRELOAD_PAGES = booleanPreferencesKey("preload_pages")
        val FLOATING_EXT_BTN = booleanPreferencesKey("floating_ext_btn")
        val KEEP_PANEL_ALIVE = booleanPreferencesKey("keep_panel_alive")
        val SHOW_RECENT_HOME = booleanPreferencesKey("show_recent_home")
        val SHOW_BOOKMARKS_HOME = booleanPreferencesKey("show_bookmarks_home")
    }

    val settingsFlow: Flow<BrowserSettings> = context.helixDataStore.data.map { prefs ->
        BrowserSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let { runCatching { AccentPalette.valueOf(it) }.getOrNull() } ?: AccentPalette.COSMIC_CYAN,
            toolbarPosition = prefs[Keys.TOOLBAR_POSITION]?.let { runCatching { ToolbarPosition.valueOf(it) }.getOrNull() } ?: ToolbarPosition.BOTTOM,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            wallpaperPreset = prefs[Keys.WALLPAPER_PRESET]?.let { runCatching { WallpaperPreset.valueOf(it) }.getOrNull() } ?: WallpaperPreset.HELIX_NEBULA,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI]?.takeIf { it.isNotBlank() },
            wallpaperDimAlpha = prefs[Keys.WALLPAPER_DIM_ALPHA] ?: 0.42f,
            wallpaperBlurDp = prefs[Keys.WALLPAPER_BLUR_DP] ?: 0f,
            cardOpacity = prefs[Keys.CARD_OPACITY] ?: 0.78f,
            animatedStarfield = prefs[Keys.ANIMATED_STARFIELD] ?: false,
            searchEngine = prefs[Keys.SEARCH_ENGINE]?.let { runCatching { SearchEnginePreset.valueOf(it) }.getOrNull() } ?: SearchEnginePreset.GOOGLE,
            customSearchUrl = prefs[Keys.CUSTOM_SEARCH_URL] ?: "https://www.google.com/search?q=%s",
            startupBehavior = prefs[Keys.STARTUP_BEHAVIOR]?.let { runCatching { StartupBehavior.valueOf(it) }.getOrNull() } ?: StartupBehavior.RESTORE_SESSION,
            defaultDesktopMode = prefs[Keys.DEFAULT_DESKTOP_MODE] ?: false,
            textScalePercent = prefs[Keys.TEXT_SCALE_PERCENT] ?: 100,
            customUserAgent = prefs[Keys.CUSTOM_USER_AGENT] ?: "",
            adBlockEnabled = prefs[Keys.ADBLOCK_ENABLED] ?: true,
            trackerBlockEnabled = prefs[Keys.TRACKER_BLOCK_ENABLED] ?: true,
            malwareBlockEnabled = prefs[Keys.MALWARE_BLOCK_ENABLED] ?: true,
            httpsFirstEnabled = prefs[Keys.HTTPS_FIRST] ?: true,
            doNotTrackEnabled = prefs[Keys.DO_NOT_TRACK] ?: true,
            blockThirdPartyCookies = prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] ?: true,
            blockPopups = prefs[Keys.BLOCK_POPUPS] ?: true,
            blockWebRtcMediaAuto = prefs[Keys.BLOCK_WEBRTC_AUTO] ?: false,
            webRtcEnabled = prefs[Keys.WEBRTC_ENABLED] ?: false,
            fingerprintingHardening = prefs[Keys.FINGERPRINTING_HARDENING] ?: false,
            privacyLevel = prefs[Keys.PRIVACY_LEVEL]?.let { runCatching { PrivacyLevel.valueOf(it) }.getOrNull() } ?: PrivacyLevel.BALANCED,
            secureDnsLabel = prefs[Keys.SECURE_DNS_LABEL] ?: "Cloudflare (1.1.1.1)",
            dohProvider = prefs[Keys.DOH_PROVIDER]?.let { runCatching { DohProvider.valueOf(it) }.getOrNull() } ?: DohProvider.CLOUDFLARE,
            dohCustomUrl = prefs[Keys.DOH_CUSTOM_URL] ?: "",
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            autoClearPrivateOnExit = prefs[Keys.AUTO_CLEAR_PRIVATE] ?: true,
            javascriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            backgroundTabThrottling = prefs[Keys.BG_TAB_THROTTLING] ?: true,
            hardwareAccelerationHint = prefs[Keys.HW_ACCEL_HINT] ?: true,
            preloadPages = prefs[Keys.PRELOAD_PAGES] ?: false,
            floatingExtensionButtonEnabled = prefs[Keys.FLOATING_EXT_BTN] ?: true,
            keepPanelAliveAcrossTabs = prefs[Keys.KEEP_PANEL_ALIVE] ?: true,
            showRecentOnHomepage = prefs[Keys.SHOW_RECENT_HOME] ?: true,
            showBookmarksOnHomepage = prefs[Keys.SHOW_BOOKMARKS_HOME] ?: true
        )
    }.catch { emit(BrowserSettings()) }

    suspend fun updateSettings(transform: (BrowserSettings) -> BrowserSettings) {
        val current = settingsFlow.first()
        val updated = transform(current)
        saveSettings(updated)
    }

    suspend fun saveSettings(s: BrowserSettings) {
        context.helixDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = s.themeMode.name
            prefs[Keys.AMOLED_BLACK] = s.amoledBlack
            prefs[Keys.ACCENT_PALETTE] = s.accentPalette.name
            prefs[Keys.TOOLBAR_POSITION] = s.toolbarPosition.name
            prefs[Keys.ANIMATIONS_ENABLED] = s.animationsEnabled
            prefs[Keys.WALLPAPER_PRESET] = s.wallpaperPreset.name
            prefs[Keys.CUSTOM_WALLPAPER_URI] = s.customWallpaperUri.orEmpty()
            prefs[Keys.WALLPAPER_DIM_ALPHA] = s.wallpaperDimAlpha
            prefs[Keys.WALLPAPER_BLUR_DP] = s.wallpaperBlurDp
            prefs[Keys.CARD_OPACITY] = s.cardOpacity
            prefs[Keys.ANIMATED_STARFIELD] = s.animatedStarfield
            prefs[Keys.SEARCH_ENGINE] = s.searchEngine.name
            prefs[Keys.CUSTOM_SEARCH_URL] = s.customSearchUrl
            prefs[Keys.STARTUP_BEHAVIOR] = s.startupBehavior.name
            prefs[Keys.DEFAULT_DESKTOP_MODE] = s.defaultDesktopMode
            prefs[Keys.TEXT_SCALE_PERCENT] = s.textScalePercent
            prefs[Keys.CUSTOM_USER_AGENT] = s.customUserAgent
            prefs[Keys.ADBLOCK_ENABLED] = s.adBlockEnabled
            prefs[Keys.TRACKER_BLOCK_ENABLED] = s.trackerBlockEnabled
            prefs[Keys.MALWARE_BLOCK_ENABLED] = s.malwareBlockEnabled
            prefs[Keys.HTTPS_FIRST] = s.httpsFirstEnabled
            prefs[Keys.DO_NOT_TRACK] = s.doNotTrackEnabled
            prefs[Keys.BLOCK_THIRD_PARTY_COOKIES] = s.blockThirdPartyCookies
            prefs[Keys.BLOCK_POPUPS] = s.blockPopups
            prefs[Keys.BLOCK_WEBRTC_AUTO] = s.blockWebRtcMediaAuto
            prefs[Keys.WEBRTC_ENABLED] = s.webRtcEnabled
            prefs[Keys.FINGERPRINTING_HARDENING] = s.fingerprintingHardening
            prefs[Keys.PRIVACY_LEVEL] = s.privacyLevel.name
            prefs[Keys.SECURE_DNS_LABEL] = s.secureDnsLabel
            prefs[Keys.DOH_PROVIDER] = s.dohProvider.name
            prefs[Keys.DOH_CUSTOM_URL] = s.dohCustomUrl
            prefs[Keys.DYNAMIC_COLOR] = s.dynamicColor
            prefs[Keys.AUTO_CLEAR_PRIVATE] = s.autoClearPrivateOnExit
            prefs[Keys.JAVASCRIPT_ENABLED] = s.javascriptEnabled
            prefs[Keys.BG_TAB_THROTTLING] = s.backgroundTabThrottling
            prefs[Keys.HW_ACCEL_HINT] = s.hardwareAccelerationHint
            prefs[Keys.PRELOAD_PAGES] = s.preloadPages
            prefs[Keys.FLOATING_EXT_BTN] = s.floatingExtensionButtonEnabled
            prefs[Keys.KEEP_PANEL_ALIVE] = s.keepPanelAliveAcrossTabs
            prefs[Keys.SHOW_RECENT_HOME] = s.showRecentOnHomepage
            prefs[Keys.SHOW_BOOKMARKS_HOME] = s.showBookmarksOnHomepage
        }
    }

    /**
     * One-time move to the new defaults the user asked for: Google search
     * and Balanced privacy. Runs once; later choices are never overridden.
     */
    suspend fun applyRound2DefaultsOnce() {
        runCatching {
            context.helixDataStore.edit { prefs ->
                if (prefs[Keys.ROUND2_DEFAULTS_APPLIED] != true) {
                    prefs[Keys.SEARCH_ENGINE] = SearchEnginePreset.GOOGLE.name
                    prefs[Keys.PRIVACY_LEVEL] = PrivacyLevel.BALANCED.name
                    prefs[Keys.FINGERPRINTING_HARDENING] = false
                    prefs[Keys.ROUND2_DEFAULTS_APPLIED] = true
                }
            }
        }
    }

    suspend fun resetToDefaults() {
        saveSettings(BrowserSettings())
    }

    suspend fun exportSettingsJson(): String {
        val s = settingsFlow.first()
        return JSONObject().apply {
            put("themeMode", s.themeMode.name)
            put("amoledBlack", s.amoledBlack)
            put("accentPalette", s.accentPalette.name)
            put("toolbarPosition", s.toolbarPosition.name)
            put("animationsEnabled", s.animationsEnabled)
            put("wallpaperPreset", s.wallpaperPreset.name)
            put("wallpaperDimAlpha", s.wallpaperDimAlpha.toDouble())
            put("wallpaperBlurDp", s.wallpaperBlurDp.toDouble())
            put("cardOpacity", s.cardOpacity.toDouble())
            put("animatedStarfield", s.animatedStarfield)
            put("searchEngine", s.searchEngine.name)
            put("customSearchUrl", s.customSearchUrl)
            put("startupBehavior", s.startupBehavior.name)
            put("defaultDesktopMode", s.defaultDesktopMode)
            put("textScalePercent", s.textScalePercent)
            put("customUserAgent", s.customUserAgent)
            put("adBlockEnabled", s.adBlockEnabled)
            put("trackerBlockEnabled", s.trackerBlockEnabled)
            put("malwareBlockEnabled", s.malwareBlockEnabled)
            put("httpsFirstEnabled", s.httpsFirstEnabled)
            put("doNotTrackEnabled", s.doNotTrackEnabled)
            put("blockThirdPartyCookies", s.blockThirdPartyCookies)
            put("blockPopups", s.blockPopups)
            put("fingerprintingHardening", s.fingerprintingHardening)
            put("privacyLevel", s.privacyLevel.name)
            put("webRtcEnabled", s.webRtcEnabled)
            put("javascriptEnabled", s.javascriptEnabled)
            put("dohProvider", s.dohProvider.name)
            put("dohCustomUrl", s.dohCustomUrl)
            put("dynamicColor", s.dynamicColor)
        }.toString(2)
    }

    suspend fun importSettingsJson(jsonStr: String): Boolean = runCatching {
        val obj = JSONObject(jsonStr)
        val base = settingsFlow.first()
        val imported = base.copy(
            themeMode = obj.optString("themeMode").let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: base.themeMode,
            amoledBlack = obj.optBoolean("amoledBlack", base.amoledBlack),
            accentPalette = obj.optString("accentPalette").let { runCatching { AccentPalette.valueOf(it) }.getOrNull() } ?: base.accentPalette,
            toolbarPosition = obj.optString("toolbarPosition").let { runCatching { ToolbarPosition.valueOf(it) }.getOrNull() } ?: base.toolbarPosition,
            animationsEnabled = obj.optBoolean("animationsEnabled", base.animationsEnabled),
            wallpaperPreset = obj.optString("wallpaperPreset").let { runCatching { WallpaperPreset.valueOf(it) }.getOrNull() } ?: base.wallpaperPreset,
            wallpaperDimAlpha = obj.optDouble("wallpaperDimAlpha", base.wallpaperDimAlpha.toDouble()).toFloat().coerceIn(0f, 0.85f),
            wallpaperBlurDp = obj.optDouble("wallpaperBlurDp", base.wallpaperBlurDp.toDouble()).toFloat().coerceIn(0f, 24f),
            cardOpacity = obj.optDouble("cardOpacity", base.cardOpacity.toDouble()).toFloat().coerceIn(0.25f, 0.95f),
            animatedStarfield = obj.optBoolean("animatedStarfield", base.animatedStarfield),
            searchEngine = obj.optString("searchEngine").let { runCatching { SearchEnginePreset.valueOf(it) }.getOrNull() } ?: base.searchEngine,
            customSearchUrl = obj.optString("customSearchUrl", base.customSearchUrl),
            startupBehavior = obj.optString("startupBehavior").let { runCatching { StartupBehavior.valueOf(it) }.getOrNull() } ?: base.startupBehavior,
            defaultDesktopMode = obj.optBoolean("defaultDesktopMode", base.defaultDesktopMode),
            textScalePercent = obj.optInt("textScalePercent", base.textScalePercent).coerceIn(75, 200),
            customUserAgent = obj.optString("customUserAgent", base.customUserAgent),
            adBlockEnabled = obj.optBoolean("adBlockEnabled", base.adBlockEnabled),
            trackerBlockEnabled = obj.optBoolean("trackerBlockEnabled", base.trackerBlockEnabled),
            malwareBlockEnabled = obj.optBoolean("malwareBlockEnabled", base.malwareBlockEnabled),
            httpsFirstEnabled = obj.optBoolean("httpsFirstEnabled", base.httpsFirstEnabled),
            doNotTrackEnabled = obj.optBoolean("doNotTrackEnabled", base.doNotTrackEnabled),
            blockThirdPartyCookies = obj.optBoolean("blockThirdPartyCookies", base.blockThirdPartyCookies),
            blockPopups = obj.optBoolean("blockPopups", base.blockPopups),
            fingerprintingHardening = obj.optBoolean("fingerprintingHardening", base.fingerprintingHardening),
            privacyLevel = obj.optString("privacyLevel").let { runCatching { PrivacyLevel.valueOf(it) }.getOrNull() } ?: base.privacyLevel,
            webRtcEnabled = obj.optBoolean("webRtcEnabled", base.webRtcEnabled),
            javascriptEnabled = obj.optBoolean("javascriptEnabled", base.javascriptEnabled),
            dohProvider = obj.optString("dohProvider").let { runCatching { DohProvider.valueOf(it) }.getOrNull() } ?: base.dohProvider,
            dohCustomUrl = obj.optString("dohCustomUrl", base.dohCustomUrl),
            dynamicColor = obj.optBoolean("dynamicColor", base.dynamicColor)
        )
        saveSettings(imported)
        true
    }.getOrDefault(false)
}
