package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccentPalette
import com.example.data.model.BrowserSettings
import com.example.data.model.OverlayScreen
import com.example.data.model.SearchEnginePreset
import com.example.data.model.StartupBehavior
import com.example.data.model.ThemeMode
import com.example.data.model.ToolbarPosition
import com.example.extensions.ExtensionRuntimeBridge

@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    engineVersionInfo: String,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onOpenOverlay: (OverlayScreen) -> Unit,
    onExportSettings: () -> Unit,
    onImportSettings: () -> Unit,
    onResetSettings: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var searchQuery by remember { mutableStateOf("") }
    var customSearchDraft by remember(settings.customSearchUrl) { mutableStateOf(settings.customSearchUrl) }
    var customUaDraft by remember(settings.customUserAgent) { mutableStateOf(settings.customUserAgent) }

    fun matches(vararg keywords: String): Boolean {
        if (searchQuery.isBlank()) return true
        return keywords.any { it.contains(searchQuery, ignoreCase = true) }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Settings", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search settings (theme, search, privacy, UA...)") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("settings_search_input")
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // APPEARANCE
                if (matches("appearance", "theme", "dark", "light", "amoled", "accent", "wallpaper", "toolbar", "animation")) {
                    item {
                        SettingsSectionCard("Appearance & Cosmic Theme") {
                            Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = settings.themeMode == mode,
                                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                                    )
                                }
                            }

                            SettingsToggle(
                                title = "AMOLED True Black",
                                subtitle = "Pure #000000 surfaces in dark mode for OLED screens",
                                checked = settings.amoledBlack,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(amoledBlack = v) } }
                            )

                            Text("Accent Colour", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(AccentPalette.entries) { palette ->
                                    val selected = settings.accentPalette == palette
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clickable { onUpdateSettings { it.copy(accentPalette = palette) } }
                                            .padding(4.dp)
                                            .testTag("accent_${palette.name.lowercase()}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Color(palette.primaryHex)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color(0xFF06101C), modifier = Modifier.size(20.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(palette.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            Text("Toolbar Position", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ToolbarPosition.entries.forEach { pos ->
                                    FilterChip(
                                        selected = settings.toolbarPosition == pos,
                                        onClick = { onUpdateSettings { it.copy(toolbarPosition = pos) } },
                                        label = { Text(pos.name.lowercase().replaceFirstChar { it.uppercase() }) }
                                    )
                                }
                            }

                            SettingsToggle(
                                title = "Interface & Starfield Animations",
                                subtitle = "Disable for reduced motion and maximum battery savings",
                                checked = settings.animationsEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(animationsEnabled = v) } }
                            )

                            OutlinedButton(
                                onClick = { onOpenOverlay(OverlayScreen.WALLPAPER_STUDIO) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Cosmic Wallpaper Studio")
                            }
                        }
                    }
                }

                // BROWSER
                if (matches("browser", "search engine", "startup", "desktop", "text scaling", "homepage", "tabs")) {
                    item {
                        SettingsSectionCard("Browser & Search") {
                            Text("Default Search Engine", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(SearchEnginePreset.entries) { engine ->
                                    FilterChip(
                                        selected = settings.searchEngine == engine,
                                        onClick = { onUpdateSettings { it.copy(searchEngine = engine) } },
                                        label = { Text(engine.displayName) }
                                    )
                                }
                            }

                            if (settings.searchEngine == SearchEnginePreset.CUSTOM) {
                                OutlinedTextField(
                                    value = customSearchDraft,
                                    onValueChange = { customSearchDraft = it },
                                    label = { Text("Custom Search URL (use %s for query)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                TextButton(onClick = { onUpdateSettings { it.copy(customSearchUrl = customSearchDraft) } }) {
                                    Text("Save Custom Search Engine")
                                }
                            }

                            Text("Startup Behaviour", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StartupBehavior.entries.forEach { sb ->
                                    FilterChip(
                                        selected = settings.startupBehavior == sb,
                                        onClick = { onUpdateSettings { it.copy(startupBehavior = sb) } },
                                        label = { Text(if (sb == StartupBehavior.RESTORE_SESSION) "Restore Tabs" else "Homepage") }
                                    )
                                }
                            }

                            SettingsToggle(
                                title = "Desktop Site by Default",
                                subtitle = "Request desktop layouts on new tabs",
                                checked = settings.defaultDesktopMode,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(defaultDesktopMode = v) } }
                            )

                            Text("Webpage Text Scaling (${settings.textScalePercent}%)", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = settings.textScalePercent.toFloat(),
                                onValueChange = { v -> onUpdateSettings { it.copy(textScalePercent = v.toInt()) } },
                                valueRange = 75f..200f,
                                steps = 9
                            )

                            SettingsToggle(
                                title = "Show Recently Visited on Homepage",
                                subtitle = "Display quick cards for frequent sites",
                                checked = settings.showRecentOnHomepage,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(showRecentOnHomepage = v) } }
                            )
                        }
                    }
                }

                // EXTENSIONS
                if (matches("extensions", "muse", "side panel", "floating")) {
                    item {
                        SettingsSectionCard("Extensions & Mobile Side Panel") {
                            SettingsToggle(
                                title = "Keep Side Panel Alive Across Tabs",
                                subtitle = "Retains panel state when switching between active tabs",
                                checked = settings.keepPanelAliveAcrossTabs,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(keepPanelAliveAcrossTabs = v) } }
                            )
                            SettingsToggle(
                                title = "Floating Minimized Extension Bubble",
                                subtitle = "Allow minimizing extension side panels into a draggable floating icon",
                                checked = settings.floatingExtensionButtonEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(floatingExtensionButtonEnabled = v) } }
                            )
                            OutlinedButton(
                                onClick = { onOpenOverlay(OverlayScreen.EXTENSIONS) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Extension Manager & Muse Diagnostics")
                            }
                        }
                    }
                }

                // PRIVACY & SECURITY
                if (matches("privacy", "security", "adblock", "cookies", "dns", "private", "popups", "javascript")) {
                    item {
                        SettingsSectionCard("Privacy & Security") {
                            SettingsToggle(
                                title = "Block Pop-up Windows",
                                subtitle = "Prevents unsolicited script-opened windows",
                                checked = settings.blockPopups,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(blockPopups = v) } }
                            )
                            SettingsToggle(
                                title = "Auto-Clear Private Session Data",
                                subtitle = "Flushes temporary state when closing all private tabs",
                                checked = settings.autoClearPrivateOnExit,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(autoClearPrivateOnExit = v) } }
                            )
                            SettingsToggle(
                                title = "Enable JavaScript",
                                subtitle = "Required by modern web apps; disable for strict static browsing",
                                checked = settings.javascriptEnabled,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(javascriptEnabled = v) } }
                            )
                            Text("Secure DNS: ${settings.secureDnsLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            OutlinedButton(
                                onClick = { onOpenOverlay(OverlayScreen.PRIVACY_SHIELD) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Open Full Privacy Shield & Filter Lists")
                            }
                        }
                    }
                }

                // PERFORMANCE
                if (matches("performance", "memory", "battery", "background", "hardware", "preload")) {
                    item {
                        SettingsSectionCard("Performance & Battery") {
                            SettingsToggle(
                                title = "Throttle Background Tabs",
                                subtitle = "Pauses timers and rendering on inactive tabs to save RAM & battery",
                                checked = settings.backgroundTabThrottling,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(backgroundTabThrottling = v) } }
                            )
                            SettingsToggle(
                                title = "Hardware Acceleration",
                                subtitle = "GPU-accelerated compositing enabled in AndroidManifest",
                                checked = settings.hardwareAccelerationHint,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(hardwareAccelerationHint = v) } }
                            )
                            SettingsToggle(
                                title = "Preload Hints",
                                subtitle = "Prefetch hints for faster subsequent navigation (uses slightly more data)",
                                checked = settings.preloadPages,
                                onCheckedChange = { v -> onUpdateSettings { it.copy(preloadPages = v) } }
                            )
                        }
                    }
                }

                // ADVANCED
                if (matches("advanced", "user agent", "export", "import", "reset", "chromium", "version", "info")) {
                    item {
                        SettingsSectionCard("Advanced & Browser Info") {
                            OutlinedTextField(
                                value = customUaDraft,
                                onValueChange = { customUaDraft = it },
                                label = { Text("Custom User-Agent (blank = default)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onUpdateSettings { it.copy(customUserAgent = customUaDraft) } }) {
                                    Text("Apply UA")
                                }
                                TextButton(onClick = {
                                    customUaDraft = ""
                                    onUpdateSettings { it.copy(customUserAgent = "") }
                                }) {
                                    Text("Reset UA")
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onExportSettings, modifier = Modifier.weight(1f)) {
                                    Text("Export JSON")
                                }
                                OutlinedButton(onClick = onImportSettings, modifier = Modifier.weight(1f)) {
                                    Text("Import JSON")
                                }
                            }

                            Button(
                                onClick = onResetSettings,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Reset All Browser Settings")
                            }

                            Spacer(Modifier.height(6.dp))
                            Text("Helix Browser v1.0.0", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Active Web Engine: $engineVersionInfo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Pinned Native Chromium Target: ${ExtensionRuntimeBridge.PINNED_CHROMIUM_TARGET}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun SettingsToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
