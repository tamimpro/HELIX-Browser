package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.data.model.BrowserTab
import com.example.data.model.OverlayScreen
import com.example.data.model.ReaderArticle
import com.example.ui.components.ScannableQrCodeView
import com.example.ui.theme.ShieldEmerald

@Composable
fun HelixBrowserBar(
    activeTab: BrowserTab,
    tabCount: Int,
    adBlockEnabled: Boolean,
    isBottomBar: Boolean,
    historySuggestions: List<HistoryEntity>,
    bookmarkSuggestions: List<BookmarkEntity>,
    onNavigate: (String) -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onGoHome: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenShield: () -> Unit,
    onToggleExtensionPanel: () -> Unit,
    onOpenMenu: () -> Unit,
    onVoiceSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var addressText by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val matchingSuggestions = remember(addressText, isFocused, historySuggestions, bookmarkSuggestions) {
        if (!isFocused || addressText.isBlank()) emptyList()
        else {
            val q = addressText.lowercase()
            val bmMatches = bookmarkSuggestions.filter {
                it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
            }.map { it.title to it.url }
            val hMatches = historySuggestions.filter {
                it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
            }.map { it.title to it.url }
            (bmMatches + hMatches).distinctBy { it.second }.take(5)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(if (isBottomBar) Modifier.navigationBarsPadding() else Modifier)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Suggestions dropdown (above bar when bottom-positioned, below when top-positioned)
            if (isBottomBar && matchingSuggestions.isNotEmpty()) {
                AddressSuggestionsList(
                    suggestions = matchingSuggestions,
                    onSelect = { url ->
                        focusManager.clearFocus()
                        onNavigate(url)
                    }
                )
            }

            if (activeTab.isLoading && activeTab.loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { activeTab.loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }

            // Address Pill Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Privacy Shield / Security Badge
                Surface(
                    onClick = onOpenShield,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("toolbar_shield_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val secure = activeTab.url.startsWith("https://")
                        Icon(
                            imageVector = if (adBlockEnabled) Icons.Filled.Shield else Icons.Filled.Lock,
                            contentDescription = "Privacy Shield and security info",
                            tint = if (adBlockEnabled || secure) ShieldEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        if (activeTab.blockedCount > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${activeTab.blockedCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ShieldEmerald
                            )
                        }
                    }
                }

                // Editable Address Bar
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = if (isFocused) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = addressText,
                            onValueChange = { addressText = it },
                            placeholder = {
                                Text(
                                    text = if (activeTab.isPrivate) "Private search or URL" else "Search or enter URL",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    focusManager.clearFocus()
                                    onNavigate(addressText)
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .onFocusChanged { isFocused = it.isFocused }
                                .testTag("address_bar_input")
                        )

                        if (isFocused && addressText.isNotEmpty()) {
                            IconButton(
                                onClick = { addressText = "" },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear URL", modifier = Modifier.size(18.dp))
                            }
                        } else if (activeTab.isHomepage) {
                            IconButton(
                                onClick = onVoiceSearch,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Filled.Mic, contentDescription = "Voice search", modifier = Modifier.size(18.dp))
                            }
                        } else {
                            IconButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("toolbar_reload_button")
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isLoading) Icons.Filled.Close else Icons.Filled.Refresh,
                                    contentDescription = if (activeTab.isLoading) "Stop loading" else "Reload page",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Extension Side Panel quick toggle
                IconButton(
                    onClick = onToggleExtensionPanel,
                    modifier = Modifier.testTag("toolbar_extension_panel_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Extension,
                        contentDescription = "Toggle Extension Side Panel",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Navigation Controls Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onGoBack,
                    enabled = activeTab.canGoBack || !activeTab.isHomepage,
                    modifier = Modifier.testTag("nav_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }

                IconButton(
                    onClick = onGoForward,
                    enabled = activeTab.canGoForward,
                    modifier = Modifier.testTag("nav_forward_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
                }

                IconButton(
                    onClick = onGoHome,
                    modifier = Modifier.testTag("nav_home_button")
                ) {
                    Icon(Icons.Filled.Home, contentDescription = "Cosmic Homepage")
                }

                // Tab Switcher Counter Pill
                Surface(
                    onClick = onOpenTabs,
                    shape = RoundedCornerShape(9.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.8.dp, MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .size(width = 32.dp, height = 28.dp)
                        .testTag("nav_tabs_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (tabCount > 99) "∞" else "$tabCount",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("nav_menu_button")
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Browser Menu")
                }
            }

            if (!isBottomBar && matchingSuggestions.isNotEmpty()) {
                AddressSuggestionsList(
                    suggestions = matchingSuggestions,
                    onSelect = { url ->
                        focusManager.clearFocus()
                        onNavigate(url)
                    }
                )
            }
        }
    }
}

@Composable
private fun AddressSuggestionsList(
    suggestions: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        suggestions.forEach { (title, url) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(url) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.History, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    }
}

@Composable
fun FindInPageBar(
    matchInfo: Pair<Int, Int>,
    onQueryChanged: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("find_in_page_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onQueryChanged(it)
                },
                placeholder = { Text("Find in page") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (matchInfo.second > 0) "${matchInfo.first + 1}/${matchInfo.second}" else "0/0",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(onClick = onPrev) { Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Previous match") }
            IconButton(onClick = onNext) { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Next match") }
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close find bar") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMenuSheet(
    activeTab: BrowserTab,
    isBookmarked: Boolean,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktopSite: () -> Unit,
    onOpenReaderMode: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onTranslatePage: () -> Unit,
    onSharePage: () -> Unit,
    onCopyUrl: () -> Unit,
    onShowQrCode: () -> Unit,
    onOpenOverlay: (OverlayScreen) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top quick action icon strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MenuQuickTile(
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    label = if (isBookmarked) "Saved" else "Bookmark",
                    active = isBookmarked,
                    onClick = { onToggleBookmark(); onDismiss() }
                )
                MenuQuickTile(
                    icon = Icons.Filled.Share,
                    label = "Share",
                    onClick = { onSharePage(); onDismiss() }
                )
                MenuQuickTile(
                    icon = Icons.Filled.ContentCopy,
                    label = "Copy URL",
                    onClick = { onCopyUrl(); onDismiss() }
                )
                MenuQuickTile(
                    icon = Icons.Filled.QrCode2,
                    label = "QR Code",
                    onClick = { onShowQrCode(); onDismiss() }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            // Primary Tools Grid (2 columns)
            val entries = listOf(
                Triple(Icons.Filled.Add, "New Tab") { onNewTab() },
                Triple(Icons.Filled.VisibilityOff, "New Private Tab") { onNewPrivateTab() },
                Triple(Icons.Filled.Extension, "Extensions & Muse") { onOpenOverlay(OverlayScreen.EXTENSIONS) },
                Triple(Icons.Filled.Shield, "Privacy Shield") { onOpenOverlay(OverlayScreen.PRIVACY_SHIELD) },
                Triple(Icons.Filled.Bookmark, "Bookmarks") { onOpenOverlay(OverlayScreen.BOOKMARKS) },
                Triple(Icons.Filled.History, "History") { onOpenOverlay(OverlayScreen.HISTORY) },
                Triple(Icons.Filled.Download, "Downloads") { onOpenOverlay(OverlayScreen.DOWNLOADS) },
                Triple(Icons.Filled.Settings, "Settings") { onOpenOverlay(OverlayScreen.SETTINGS) },
                Triple(Icons.Filled.DesktopWindows, if (activeTab.isDesktopMode) "Mobile Site" else "Desktop Site") { onToggleDesktopSite() },
                Triple(Icons.Filled.MenuBook, "Reader Mode") { onOpenReaderMode() },
                Triple(Icons.Filled.FindInPage, "Find in Page") { onOpenFindInPage() },
                Triple(Icons.Filled.Translate, "Translate Page") { onTranslatePage() }
            )

            entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { (icon, title, action) ->
                        Surface(
                            onClick = {
                                onDismiss()
                                action()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun MenuQuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun ReaderModeOverlay(
    article: ReaderArticle,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    var fontSizeSp by remember { mutableFloatStateOf(17f) }
    var sepiaMode by remember { mutableStateOf(false) }

    val bgColor = if (sepiaMode) Color(0xFFF6EFE2) else MaterialTheme.colorScheme.background
    val textColor = if (sepiaMode) Color(0xFF282018) else MaterialTheme.colorScheme.onBackground

    Surface(color = bgColor, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = "Exit Reader Mode", tint = textColor)
                }
                Text(
                    text = "Reader Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(13f) }) {
                    Text("A-", color = textColor)
                }
                TextButton(onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(26f) }) {
                    Text("A+", color = textColor)
                }
                TextButton(onClick = { sepiaMode = !sepiaMode }) {
                    Text(if (sepiaMode) "Theme" else "Sepia", color = MaterialTheme.colorScheme.primary)
                }
            }
            HorizontalDivider(color = textColor.copy(alpha = 0.12f))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = article.siteName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = textColor
                    )
                    if (article.byline.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(article.byline, style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.7f))
                    }
                }
                items(article.paragraphs) { para ->
                    Text(
                        text = para,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.55f).sp,
                        color = textColor
                    )
                }
                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }
}

@Composable
fun UrlQrDialog(
    url: String,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share via QR Code") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                ScannableQrCodeView(content = url)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = url,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onCopy(); onDismiss() }) { Text("Copy URL") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
