package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCompact
import androidx.compose.material.icons.outlined.WebAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AccentPalette
import com.example.data.model.PrivacyLevel
import com.example.data.model.BrowserSettings
import com.example.data.model.DohProvider
import com.example.data.model.OverlayScreen
import com.example.data.model.RuntimeEngineInfo
import com.example.data.model.SearchEnginePreset
import com.example.data.model.StartupBehavior
import com.example.data.model.ThemeMode
import com.example.data.model.ToolbarPosition
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.WarningAmber

private enum class SettingsPage(val title: String) {
    HOME("Settings"),
    SEARCH_ENGINE("Search engine"),
    APPEARANCE("Homepage and appearance"),
    TOOLBAR("Toolbar and navigation"),
    TABS("Tabs"),
    EXTENSIONS("Add-ons"),
    PRIVACY("Privacy and security"),
    SITE_SETTINGS("Site settings"),
    DOWNLOADS("Downloads"),
    PERFORMANCE("Performance"),
    ACCESSIBILITY("Accessibility"),
    ADVANCED("Advanced"),
    ABOUT("About Helix")
}

private data class SettingsCategoryEntry(
    val page: SettingsPage,
    val icon: ImageVector,
    val title: String,
    val summary: String,
    val group: String,
    val keywords: String
)

@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    engineInfo: RuntimeEngineInfo,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenOverlay: (OverlayScreen) -> Unit,
    onClearBrowsingData: (history: Boolean, cookies: Boolean, cache: Boolean, storage: Boolean) -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit
) {
    var currentPage by remember { mutableStateOf(SettingsPage.HOME) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler {
        if (currentPage != SettingsPage.HOME) {
            currentPage = SettingsPage.HOME
        } else {
            onBack()
        }
    }

    val categories = remember(settings, engineInfo) {
        listOf(
            SettingsCategoryEntry(
                page = SettingsPage.SEARCH_ENGINE,
                icon = Icons.Outlined.Search,
                title = "Search engine",
                summary = settings.searchEngine.displayName,
                group = "Basics",
                keywords = "search engine google duckduckgo brave startpage ecosia custom url"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.APPEARANCE,
                icon = Icons.Outlined.Palette,
                title = "Homepage and appearance",
                summary = "${settings.themeMode.label}${if (settings.amoledBlack) " • AMOLED" else ""} • ${settings.accentPalette.label}",
                group = "Basics",
                keywords = "theme dark light system amoled black accent wallpaper homepage recent bookmarks"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.TOOLBAR,
                icon = Icons.Outlined.ViewCompact,
                title = "Toolbar and navigation",
                summary = if (settings.toolbarPosition == ToolbarPosition.BOTTOM) "Bottom address bar" else "Top address bar",
                group = "Basics",
                keywords = "toolbar bottom top address bar animations motion"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.TABS,
                icon = Icons.Outlined.Tab,
                title = "Tabs",
                summary = if (settings.startupBehavior == StartupBehavior.RESTORE_SESSION) "Restore previous session" else "Open homepage",
                group = "Basics",
                keywords = "tabs startup restore session desktop site"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.EXTENSIONS,
                icon = Icons.Outlined.Extension,
                title = "Add-ons",
                summary = "Firefox add-ons from Mozilla Add-ons",
                group = "Features",
                keywords = "addons add-ons ublock origin mozilla firefox extensions"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.PRIVACY,
                icon = Icons.Outlined.Shield,
                title = "Privacy and security",
                summary = if (settings.adBlockEnabled) "Shield active • HTTPS-First" else "Shield paused",
                group = "Features",
                keywords = "privacy security adblock tracker malware https cookies do not track clear browsing data popups fingerprinting"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.SITE_SETTINGS,
                icon = Icons.Outlined.WebAsset,
                title = "Site settings",
                summary = if (settings.javascriptEnabled) "JavaScript enabled" else "JavaScript blocked",
                group = "Features",
                keywords = "site settings permissions javascript webrtc camera microphone location allowlist"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.DOWNLOADS,
                icon = Icons.Outlined.Download,
                title = "Downloads",
                summary = "Android Downloads folder",
                group = "Features",
                keywords = "downloads folder files manager"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.PERFORMANCE,
                icon = Icons.Outlined.Speed,
                title = "Performance",
                summary = if (settings.backgroundTabThrottling) "Background tab throttling on" else "Standard",
                group = "System",
                keywords = "performance memory battery background tab throttling hardware acceleration preload"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.ACCESSIBILITY,
                icon = Icons.Outlined.AccessibilityNew,
                title = "Accessibility",
                summary = "Text scaling ${settings.textScalePercent}%",
                group = "System",
                keywords = "accessibility text scaling zoom font size"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.ADVANCED,
                icon = Icons.Outlined.Tune,
                title = "Advanced",
                summary = "User-Agent, backup & reset",
                group = "System",
                keywords = "advanced user agent export import json reset settings"
            ),
            SettingsCategoryEntry(
                page = SettingsPage.ABOUT,
                icon = Icons.Outlined.Info,
                title = "About Helix",
                summary = "Version ${engineInfo.appVersion} • GeckoView",
                group = "System",
                keywords = "about helix version geckoview firefox engine build date"
            )
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top app bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (currentPage != SettingsPage.HOME) currentPage = SettingsPage.HOME
                        else onBack()
                    },
                    modifier = Modifier.testTag("settings_back_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = currentPage.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = {
                        if (!settings.animationsEnabled) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else if (targetState == SettingsPage.HOME) {
                            (slideInHorizontally(tween(190)) { -it / 4 } + fadeIn(tween(190))) togetherWith
                                (slideOutHorizontally(tween(190)) { it / 4 } + fadeOut(tween(160)))
                        } else {
                            (slideInHorizontally(tween(190)) { it / 4 } + fadeIn(tween(190))) togetherWith
                                (slideOutHorizontally(tween(190)) { -it / 4 } + fadeOut(tween(160)))
                        }
                    },
                    label = "settings_navigation",
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) { page ->
                    when (page) {
                        SettingsPage.HOME -> SettingsHomeContent(
                            categories = categories,
                            searchQuery = searchQuery,
                            onSearchQueryChanged = { searchQuery = it },
                            onSelectPage = { currentPage = it }
                        )
                        SettingsPage.SEARCH_ENGINE -> SearchEngineSubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )
                        SettingsPage.APPEARANCE -> AppearanceSubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                            onOpenWallpaperStudio = { onOpenOverlay(OverlayScreen.WALLPAPER_STUDIO) }
                        )
                        SettingsPage.TOOLBAR -> ToolbarSubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )
                        SettingsPage.TABS -> TabsSubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )
                        SettingsPage.EXTENSIONS -> ExtensionsSubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                            onOpenExtensionManager = { onOpenOverlay(OverlayScreen.EXTENSIONS) }
                        )
                        SettingsPage.PRIVACY -> PrivacySubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                            onOpenShield = { onOpenOverlay(OverlayScreen.PRIVACY_SHIELD) },
                            onClearBrowsingData = onClearBrowsingData
                        )
                        SettingsPage.SITE_SETTINGS -> SiteSettingsSubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                            onOpenShield = { onOpenOverlay(OverlayScreen.PRIVACY_SHIELD) }
                        )
                        SettingsPage.DOWNLOADS -> DownloadsSubpage(
                            onOpenDownloads = { onOpenOverlay(OverlayScreen.DOWNLOADS) }
                        )
                        SettingsPage.PERFORMANCE -> PerformanceSubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )
                        SettingsPage.ACCESSIBILITY -> AccessibilitySubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings
                        )
                        SettingsPage.ADVANCED -> AdvancedSubpage(
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                            onExportSettings = onExportSettings,
                            onImportSettings = onImportSettings,
                            onResetSettings = onResetSettings
                        )
                        SettingsPage.ABOUT -> AboutHelixSubpage(engineInfo = engineInfo)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHomeContent(
    categories: List<SettingsCategoryEntry>,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onSelectPage: (SettingsPage) -> Unit
) {
    val filtered = remember(categories, searchQuery) {
        if (searchQuery.isBlank()) categories
        else categories.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.summary.contains(searchQuery, ignoreCase = true) ||
                it.keywords.contains(searchQuery, ignoreCase = true)
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.group } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChanged,
                placeholder = { Text("Search settings") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("settings_search_input")
            )
            Spacer(Modifier.height(8.dp))
        }

        if (filtered.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching settings for \"$searchQuery\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            grouped.forEach { (groupName, entries) ->
                item(key = "header_$groupName") {
                    Text(
                        text = groupName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)
                    )
                }
                items(entries, key = { it.page.name }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPage(entry.page) }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("settings_row_${entry.page.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = entry.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchEngineSubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit
) {
    var customUrlDraft by remember(settings.customSearchUrl) { mutableStateOf(settings.customSearchUrl) }

    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            SettingsGroupHeader("Default search engine used in the address bar")
        }
        items(SearchEnginePreset.entries) { engine ->
            val selected = settings.searchEngine == engine
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUpdateSettings { it.copy(searchEngine = engine) } }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("search_engine_${engine.id}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selected,
                    onClick = { onUpdateSettings { it.copy(searchEngine = engine) } }
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(engine.displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (engine == SearchEnginePreset.CUSTOM) settings.customSearchUrl else engine.homepageUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(start = 60.dp, end = 16.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
            )
        }

        if (settings.searchEngine == SearchEnginePreset.CUSTOM) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customUrlDraft,
                        onValueChange = { customUrlDraft = it },
                        label = { Text("Custom search URL template") },
                        supportingText = { Text("Include %s where the search query should be placed") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdateSettings { it.copy(customSearchUrl = customUrlDraft.trim()) } },
                        enabled = customUrlDraft.contains("%s")
                    ) {
                        Text("Save template")
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceSubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenWallpaperStudio: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item { SettingsGroupHeader("Theme") }
        items(ThemeMode.entries) { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUpdateSettings { it.copy(themeMode = mode) } }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("theme_mode_${mode.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = settings.themeMode == mode,
                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } }
                )
                Spacer(Modifier.width(12.dp))
                Text(mode.label, style = MaterialTheme.typography.titleMedium)
            }
        }

        item {
            SettingsSwitchItem(
                title = "Dynamic colour",
                subtitle = "Use colours from your wallpaper (Android 12+)",
                checked = settings.dynamicColor,
                onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicColor = v) } }
            )
            SettingsSwitchItem(
                title = "AMOLED true black",
                subtitle = "Use pure black surfaces in dark theme",
                checked = settings.amoledBlack,
                onCheckedChange = { v -> onUpdateSettings { it.copy(amoledBlack = v) } }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            SettingsGroupHeader("Accent colour")
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(AccentPalette.entries) { palette ->
                    val selected = settings.accentPalette == palette
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onUpdateSettings { it.copy(accentPalette = palette) } }
                            .testTag("accent_${palette.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(palette.primaryHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Color(0xFF06101C))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(palette.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            SettingsGroupHeader("Homepage")
            SettingsNavigationItem(
                title = "Cosmic Wallpaper Studio",
                subtitle = settings.wallpaperPreset.title,
                onClick = onOpenWallpaperStudio
            )
            SettingsSwitchItem(
                title = "Show recently visited sites",
                subtitle = "Display frequently visited sites on the new tab page",
                checked = settings.showRecentOnHomepage,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showRecentOnHomepage = v) } }
            )
            SettingsSwitchItem(
                title = "Show bookmarks strip",
                subtitle = "Display quick access bookmarks on the new tab page",
                checked = settings.showBookmarksOnHomepage,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showBookmarksOnHomepage = v) } }
            )
        }
    }
}

@Composable
private fun ToolbarSubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item { SettingsGroupHeader("Address bar placement") }
        items(ToolbarPosition.entries) { pos ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUpdateSettings { it.copy(toolbarPosition = pos) } }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = settings.toolbarPosition == pos,
                    onClick = { onUpdateSettings { it.copy(toolbarPosition = pos) } }
                )
                Spacer(Modifier.width(12.dp))
                Text(pos.label, style = MaterialTheme.typography.titleMedium)
            }
        }
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            SettingsSwitchItem(
                title = "Interface animations",
                subtitle = "Disable for reduced motion and faster transitions",
                checked = settings.animationsEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(animationsEnabled = v) } }
            )
        }
    }
}

@Composable
private fun TabsSubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item { SettingsGroupHeader("On startup") }
        items(StartupBehavior.entries) { sb ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUpdateSettings { it.copy(startupBehavior = sb) } }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = settings.startupBehavior == sb,
                    onClick = { onUpdateSettings { it.copy(startupBehavior = sb) } }
                )
                Spacer(Modifier.width(12.dp))
                Text(sb.label, style = MaterialTheme.typography.titleMedium)
            }
        }
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            SettingsSwitchItem(
                title = "Desktop site by default",
                subtitle = "Request desktop layouts when opening new tabs",
                checked = settings.defaultDesktopMode,
                onCheckedChange = { v -> onUpdateSettings { it.copy(defaultDesktopMode = v) } }
            )
        }
    }
}

@Composable
private fun ExtensionsSubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenExtensionManager: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            SettingsNavigationItem(
                title = "Manage add-ons",
                subtitle = "Install uBlock Origin and other Firefox add-ons from Mozilla Add-ons",
                onClick = onOpenExtensionManager
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            Text(
                "Helix runs on the Firefox engine, so real Firefox add-ons work here. " +
                    "Chrome extensions cannot run in this engine.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun PrivacySubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenShield: () -> Unit,
    onClearBrowsingData: (history: Boolean, cookies: Boolean, cache: Boolean, storage: Boolean) -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }
    var showWebRtcWarning by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            SettingsNavigationItem(
                title = "Helix Privacy Shield & filter lists",
                subtitle = "Custom rules, per-site allowlist, and blocked request log",
                onClick = onOpenShield
            )
            SettingsNavigationItem(
                title = "Clear browsing data",
                subtitle = "Delete history, cookies, cached files, and site storage",
                onClick = { showClearDialog = true }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            SettingsGroupHeader("Network & tracking protection")
            SettingsSwitchItem(
                title = "Block advertisements",
                subtitle = "Intercept known ad network requests before download",
                checked = settings.adBlockEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(adBlockEnabled = v) } }
            )
            SettingsSwitchItem(
                title = "Block trackers",
                subtitle = "Block third-party analytics and tracking scripts locally",
                checked = settings.trackerBlockEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(trackerBlockEnabled = v) } }
            )
            SettingsSwitchItem(
                title = "Block cryptominers & malware domains",
                subtitle = "Block known malicious hosts and enable Safe Browsing",
                checked = settings.malwareBlockEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(malwareBlockEnabled = v) } }
            )
            SettingsSwitchItem(
                title = "Always use secure connections (HTTPS-First)",
                subtitle = "Automatically upgrade HTTP navigation to HTTPS",
                checked = settings.httpsFirstEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(httpsFirstEnabled = v) } }
            )
            SettingsSwitchItem(
                title = "Block third-party cookies",
                subtitle = "May affect embedded sign-in flows on some websites",
                checked = settings.blockThirdPartyCookies,
                onCheckedChange = { v -> onUpdateSettings { it.copy(blockThirdPartyCookies = v) } }
            )
            SettingsSwitchItem(
                title = "Send Do Not Track & GPC headers",
                subtitle = "Include DNT: 1 and Sec-GPC: 1 headers on requests",
                checked = settings.doNotTrackEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(doNotTrackEnabled = v) } }
            )
            SettingsSwitchItem(
                title = "Block pop-ups",
                subtitle = "Prevent websites from opening unsolicited windows",
                checked = settings.blockPopups,
                onCheckedChange = { v -> onUpdateSettings { it.copy(blockPopups = v) } }
            )
            SettingsGroupHeader("Privacy level")
            Text(
                "Balanced keeps strong tracking protection, WebRTC off, and a " +
                    "normal phone look, so Google rarely " +
                    "shows a captcha. Strict spoofs timezone and randomizes canvas; " +
                    "it protects more, but privacy score sites rate it lower. " +
                    "Neither level hides your IP like a VPN.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
            PrivacyLevel.entries.forEach { level ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdateSettings {
                                it.copy(
                                    privacyLevel = level,
                                    fingerprintingHardening = level == PrivacyLevel.STRICT
                                )
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.privacyLevel == level,
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    privacyLevel = level,
                                    fingerprintingHardening = level == PrivacyLevel.STRICT
                                )
                            }
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(level.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            level.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            SettingsSwitchItem(
                title = "WebRTC (video calls)",
                subtitle = "Off by default in both levels, so sites cannot use " +
                    "WebRTC to reveal your IP address. Turn on only for video " +
                    "call sites, then reload open pages.",
                checked = settings.webRtcEnabled,
                onCheckedChange = { v ->
                    if (v) showWebRtcWarning = true
                    else onUpdateSettings { it.copy(webRtcEnabled = false) }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            SettingsGroupHeader("Encrypted DNS (DNS-over-HTTPS)")
            Text(
                "Encrypted DNS bypasses ISP DNS blocking and hides which sites you look up. " +
                    "It does not hide your IP address like a VPN.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
            DohProvider.entries.forEach { provider ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUpdateSettings {
                                it.copy(dohProvider = provider, secureDnsLabel = provider.label)
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = settings.dohProvider == provider,
                        onClick = {
                            onUpdateSettings {
                                it.copy(dohProvider = provider, secureDnsLabel = provider.label)
                            }
                        }
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(provider.label, style = MaterialTheme.typography.titleMedium)
                }
            }
            if (settings.dohProvider == DohProvider.CUSTOM) {
                OutlinedTextField(
                    value = settings.dohCustomUrl,
                    onValueChange = { v -> onUpdateSettings { it.copy(dohCustomUrl = v) } },
                    label = { Text("Custom DoH URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            SettingsSwitchItem(
                title = "Auto-clear private session data",
                subtitle = "Private tabs are isolated and their data is dropped when they close",
                checked = settings.autoClearPrivateOnExit,
                onCheckedChange = { v -> onUpdateSettings { it.copy(autoClearPrivateOnExit = v) } }
            )
        }
    }

    if (showWebRtcWarning) {
        WebRtcEnableDialog(
            onConfirm = {
                showWebRtcWarning = false
                onUpdateSettings { it.copy(webRtcEnabled = true) }
            },
            onDismiss = { showWebRtcWarning = false }
        )
    }

    if (showClearDialog) {
        var clearHist by remember { mutableStateOf(true) }
        var clearCook by remember { mutableStateOf(true) }
        var clearCache by remember { mutableStateOf(true) }
        var clearStor by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear browsing data") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearHist, onCheckedChange = { clearHist = it })
                        Text("Browsing history")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearCook, onCheckedChange = { clearCook = it })
                        Text("Cookies and site sign-ins")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearCache, onCheckedChange = { clearCache = it })
                        Text("Cached images and files")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearStor, onCheckedChange = { clearStor = it })
                        Text("Site storage and databases")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onClearBrowsingData(clearHist, clearCook, clearCache, clearStor)
                    showClearDialog = false
                }) { Text("Clear data") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SiteSettingsSubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenShield: () -> Unit
) {
    var showSiteWebRtcWarning by remember { mutableStateOf(false) }
    if (showSiteWebRtcWarning) {
        WebRtcEnableDialog(
            onConfirm = {
                showSiteWebRtcWarning = false
                onUpdateSettings { it.copy(webRtcEnabled = true) }
            },
            onDismiss = { showSiteWebRtcWarning = false }
        )
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            SettingsSwitchItem(
                title = "JavaScript",
                subtitle = "Allow websites to run JavaScript",
                checked = settings.javascriptEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(javascriptEnabled = v) } }
            )
            SettingsSwitchItem(
                title = "WebRTC (video calls)",
                subtitle = "Off by default. On lets sites use video calls, but " +
                    "WebRTC can reveal your IP address to sites. Reload open " +
                    "pages after changing this.",
                checked = settings.webRtcEnabled,
                onCheckedChange = { v ->
                    if (v) showSiteWebRtcWarning = true
                    else onUpdateSettings { it.copy(webRtcEnabled = false) }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            SettingsNavigationItem(
                title = "Website shield allowlist",
                subtitle = "View or remove domains where blocking is paused",
                onClick = onOpenShield
            )
        }
    }
}

@Composable
private fun DownloadsSubpage(onOpenDownloads: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            SettingsNavigationItem(
                title = "View downloads",
                subtitle = "Saved via Android DownloadManager into the system Downloads directory",
                onClick = onOpenDownloads
            )
        }
    }
}

@Composable
private fun PerformanceSubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            SettingsSwitchItem(
                title = "Throttle background tabs",
                subtitle = "Pause timers and rendering on inactive tabs to save RAM and battery",
                checked = settings.backgroundTabThrottling,
                onCheckedChange = { v -> onUpdateSettings { it.copy(backgroundTabThrottling = v) } }
            )
            SettingsSwitchItem(
                title = "Preload hints",
                subtitle = "Allow optional page prefetch hints (may use additional data)",
                checked = settings.preloadPages,
                onCheckedChange = { v -> onUpdateSettings { it.copy(preloadPages = v) } }
            )
        }
    }
}

@Composable
private fun AccessibilitySubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Text scaling (${settings.textScalePercent}%)", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = settings.textScalePercent.toFloat(),
                onValueChange = { v -> onUpdateSettings { it.copy(textScalePercent = v.toInt()) } },
                valueRange = 75f..200f,
                steps = 9
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Sample webpage paragraph at ${settings.textScalePercent}% scale.",
                    fontSize = (15f * (settings.textScalePercent / 100f)).sp,
                    lineHeight = (22f * (settings.textScalePercent / 100f)).sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AdvancedSubpage(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onResetSettings: () -> Unit
) {
    var customUaDraft by remember(settings.customUserAgent) { mutableStateOf(settings.customUserAgent) }
    var confirmReset by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Custom User-Agent", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = customUaDraft,
                onValueChange = { customUaDraft = it },
                placeholder = { Text("Leave blank to use default runtime User-Agent") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { onUpdateSettings { it.copy(customUserAgent = customUaDraft.trim()) } }) {
                    Text("Apply")
                }
                OutlinedButton(onClick = {
                    customUaDraft = ""
                    onUpdateSettings { it.copy(customUserAgent = "") }
                }) {
                    Text("Use default")
                }
            }
        }

        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            Spacer(Modifier.height(8.dp))
            Text("Backup & restore", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onExportSettings, modifier = Modifier.weight(1f)) {
                    Text("Export JSON")
                }
                OutlinedButton(onClick = onImportSettings, modifier = Modifier.weight(1f)) {
                    Text("Import JSON")
                }
            }
        }

        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { confirmReset = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Reset all settings to defaults")
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset settings?") },
            text = { Text("This restores search engine, theme, privacy toggles, and toolbar settings to their defaults. Bookmarks and history are kept.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetSettings()
                        confirmReset = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AboutHelixSubpage(engineInfo: RuntimeEngineInfo) {
    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_helix_icon_clean),
                    contentDescription = "Helix Browser icon",
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Helix Browser", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Version ${engineInfo.appVersion} (${engineInfo.buildChannel})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Active Runtime Engine", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    AboutKeyValue("Engine type", engineInfo.engineType, highlightColor = ShieldEmerald)
                    AboutKeyValue("GeckoView version", engineInfo.geckoviewVersion)
                    AboutKeyValue("User agent", engineInfo.userAgent)
                    AboutKeyValue("Build date", engineInfo.buildDate)
                    Text(
                        "Pages render with the same engine as Firefox. Private tabs are fully " +
                            "isolated, tracking protection is strict by default, and DNS is " +
                            "encrypted with DNS-over-HTTPS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutKeyValue(label: String, value: String, highlightColor: Color? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingsGroupHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
    )
}

@Composable
private fun SettingsNavigationItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        )
    }
}

@Composable
private fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
