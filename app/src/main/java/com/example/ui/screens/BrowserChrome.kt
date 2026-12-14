package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FindInPage
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.data.model.BrowserTab
import com.example.data.model.TabGroup
import com.example.data.model.OverlayScreen
import com.example.data.model.OmniboxFocusEvent
import com.example.data.model.ReaderArticle
import com.example.data.model.TabGroupColor
import com.example.data.model.selectAllRange
import com.example.data.model.shouldKeepSelectAll
import com.example.ui.components.ScannableQrCodeView
import com.example.ui.theme.ShieldEmerald

/**
 * Compact, mainstream-quality browser toolbar with consistent icon sizing,
 * clean omnibox pill, and maximum vertical space for webpages.
 */
@OptIn(ExperimentalFoundationApi::class)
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
    group: TabGroup? = null,
    groupTabCount: Int = 0,
    onCycleGroupTab: () -> Unit = {},
    omniboxFocusEvent: OmniboxFocusEvent? = null,
    onOpenGroupTabs: () -> Unit = onOpenTabs,
    onUpdateGroup: (String, TabGroupColor) -> Unit = { _, _ -> },
    onUngroupGroup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Field and focus state are keyed by tab: switching tabs can never
    // carry a focused, expanded omnibox (and its keyboard) into the
    // newly opened tab.
    var addressField by remember(activeTab.id) {
        mutableStateOf(TextFieldValue(activeTab.url))
    }
    var isFocused by remember(activeTab.id) { mutableStateOf(false) }
    // Set on focus gain; the focusing tap then tries to place the
    // cursor, and that selection-only change must not undo select-all.
    var justFocusedSelectAll by remember(activeTab.id) { mutableStateOf(false) }
    var showGroupEdit by remember(activeTab.id) { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val omniboxFocusRequester = remember { FocusRequester() }
    val addressText = addressField.text

    // Tab-open focus instructions. Link and group opens arrive with
    // focus=false: clear focus so the page loads quietly, keyboard
    // down, no omnibox popup. Only an explicit blank New Tab focuses.
    LaunchedEffect(omniboxFocusEvent?.sequence) {
        val event = omniboxFocusEvent ?: return@LaunchedEffect
        if (event.tabId != activeTab.id) return@LaunchedEffect
        if (event.focus) {
            runCatching { omniboxFocusRequester.requestFocus() }
        } else {
            focusManager.clearFocus()
        }
    }

    val displayHost = remember(activeTab.url) {
        if (activeTab.isHomepage) ""
        else runCatching { Uri.parse(activeTab.url).host?.removePrefix("www.") }.getOrNull() ?: activeTab.url
    }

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
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            // Edge to edge means adjustResize no longer lifts the bar; the IME
            // inset does, and Compose animates it with the keyboard.
            .then(if (isBottomBar) Modifier.imePadding().navigationBarsPadding() else Modifier)
            .animateContentSize(animationSpec = tween(220))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isBottomBar) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
            }

            AnimatedVisibility(
                visible = isBottomBar && matchingSuggestions.isNotEmpty(),
                enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(160))
            ) {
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
                        .height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.Transparent
                )
            }

            // Tab group chip, like Chrome: colored dot, group name and tab
            // count. Tap opens the tab switcher, the arrow cycles tabs
            // inside the group without leaving the page.
            AnimatedVisibility(
                visible = group != null,
                enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(160))
            ) {
                if (group != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Chrome group chip: group color pill, name, and
                        // a filled count badge. Tap opens the switcher
                        // at this group; long-press edits the group.
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(group.color.colorHex).copy(alpha = 0.22f),
                            border = BorderStroke(1.2.dp, Color(group.color.colorHex)),
                            modifier = Modifier
                                .combinedClickable(
                                    onClick = onOpenGroupTabs,
                                    onLongClick = { showGroupEdit = true }
                                )
                                .testTag("group_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    start = 10.dp, end = 5.dp, top = 4.dp, bottom = 4.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(Color(group.color.colorHex), RoundedCornerShape(999.dp))
                                )
                                Text(
                                    text = group.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(group.color.colorHex)
                                ) {
                                    Text(
                                        text = "$groupTabCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (groupTabCount > 1) {
                            IconButton(
                                onClick = onCycleGroupTab,
                                modifier = Modifier.size(34.dp).testTag("group_next_tab_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Next tab in group",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact Omnibox Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val omniboxHeight by animateDpAsState(
                    targetValue = if (isFocused) 50.dp else 42.dp,
                    animationSpec = tween(220),
                    label = "omnibox_height"
                )
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = if (isFocused) BorderStroke(1.4.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(omniboxHeight)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Subtle security / shield icon inside the address pill
                        IconButton(
                            onClick = onOpenShield,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("toolbar_shield_button")
                        ) {
                            val secure = activeTab.url.startsWith("https://")
                            Icon(
                                imageVector = when {
                                    activeTab.isHomepage -> Icons.Outlined.Search
                                    adBlockEnabled -> Icons.Outlined.Shield
                                    else -> Icons.Outlined.Lock
                                },
                                contentDescription = "Site security and Privacy Shield",
                                tint = when {
                                    activeTab.isHomepage -> MaterialTheme.colorScheme.onSurfaceVariant
                                    secure || adBlockEnabled -> ShieldEmerald
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 2.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            val shownText = if (isFocused) addressText else displayHost
                            if (shownText.isEmpty()) {
                                Text(
                                    text = if (activeTab.isPrivate) "Search privately or type URL" else "Search or type URL",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = if (isFocused) {
                                    addressField
                                } else {
                                    TextFieldValue(displayHost)
                                },
                                onValueChange = { newValue ->
                                    addressField = if (
                                        shouldKeepSelectAll(
                                            justFocusedSelectAll,
                                            addressField.text,
                                            newValue.text
                                        )
                                    ) {
                                        // The focusing tap tried to drop
                                        // the cursor where it landed.
                                        // Chrome selects the whole URL
                                        // instead, so typing replaces it.
                                        justFocusedSelectAll = false
                                        val (start, end) =
                                            selectAllRange(newValue.text.length)
                                        newValue.copy(
                                            selection = TextRange(start, end)
                                        )
                                    } else {
                                        justFocusedSelectAll = false
                                        newValue
                                    }
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        focusManager.clearFocus()
                                        onNavigate(addressText)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(omniboxFocusRequester)
                                    .onFocusChanged { focusState ->
                                        val gained = focusState.isFocused && !isFocused
                                        isFocused = focusState.isFocused
                                        if (gained) {
                                            // Select the whole URL on tap,
                                            // like Chrome. Programmatic URL
                                            // updates while typing never
                                            // touch the field; only focus
                                            // gain and tab change do.
                                            val url = activeTab.url
                                            val (start, end) =
                                                selectAllRange(url.length)
                                            addressField = TextFieldValue(
                                                text = url,
                                                selection = TextRange(start, end)
                                            )
                                            justFocusedSelectAll = url.isNotEmpty()
                                        }
                                        if (!focusState.isFocused) {
                                            justFocusedSelectAll = false
                                        }
                                    }
                                    .testTag("address_bar_input")
                            )
                        }

                        if (isFocused && addressText.isNotEmpty()) {
                            IconButton(
                                onClick = { addressField = TextFieldValue("") },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                            }
                        } else if (activeTab.isHomepage) {
                            IconButton(
                                onClick = onVoiceSearch,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Outlined.Mic, contentDescription = "Voice search", modifier = Modifier.size(18.dp))
                            }
                        } else {
                            IconButton(
                                onClick = onReloadOrStop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("toolbar_reload_button")
                            ) {
                                Icon(
                                    imageVector = if (activeTab.isLoading) Icons.Outlined.Close else Icons.Outlined.Refresh,
                                    contentDescription = if (activeTab.isLoading) "Stop" else "Reload",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Compact Extension Panel Button
                IconButton(
                    onClick = onToggleExtensionPanel,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("toolbar_extension_panel_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = "Add-ons",
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            // Balanced 5-Action Navigation Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onGoBack,
                    enabled = activeTab.canGoBack || !activeTab.isHomepage,
                    modifier = Modifier.testTag("nav_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(22.dp))
                }

                IconButton(
                    onClick = onGoForward,
                    enabled = activeTab.canGoForward,
                    modifier = Modifier.testTag("nav_forward_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(22.dp))
                }

                IconButton(
                    onClick = onGoHome,
                    modifier = Modifier.testTag("nav_home_button")
                ) {
                    Icon(Icons.Outlined.Home, contentDescription = "Home", modifier = Modifier.size(22.dp))
                }

                Surface(
                    onClick = onOpenTabs,
                    shape = RoundedCornerShape(7.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.6.dp, group?.let { Color(it.color.colorHex) } ?: MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier
                        .size(width = 24.dp, height = 24.dp)
                        .testTag("nav_tabs_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (tabCount > 99) "∞" else "$tabCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("nav_menu_button")
                ) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "Menu", modifier = Modifier.size(22.dp))
                }
            }

            if (!isBottomBar) {
                if (matchingSuggestions.isNotEmpty()) {
                    AddressSuggestionsList(
                        suggestions = matchingSuggestions,
                        onSelect = { url ->
                            focusManager.clearFocus()
                            onNavigate(url)
                        }
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
            }
        }
    }

    // Long-press on the group chip: rename, recolor, or ungroup,
    // like Chrome group editing. Tabs stay open when ungrouped.
    if (showGroupEdit && group != null) {
        var editedName by remember(group.id) { mutableStateOf(group.name) }
        var editedColor by remember(group.id) { mutableStateOf(group.color) }
        AlertDialog(
            onDismissRequest = { showGroupEdit = false },
            title = { Text("Edit tab group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Group name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TabGroupColor.entries.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(
                                        Color(color.colorHex),
                                        RoundedCornerShape(999.dp)
                                    )
                                    .clickable { editedColor = color },
                                contentAlignment = Alignment.Center
                            ) {
                                if (editedColor == color) {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .background(
                                                Color.White,
                                                RoundedCornerShape(999.dp)
                                            )
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            showGroupEdit = false
                            onUngroupGroup()
                        }
                    ) {
                        Text("Ungroup tabs")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showGroupEdit = false
                        onUpdateGroup(editedName, editedColor)
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showGroupEdit = false }) { Text("Cancel") }
            }
        )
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
                Icon(Icons.Outlined.History, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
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
        tonalElevation = 4.dp,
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
            IconButton(onClick = onPrev) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Previous") }
            IconButton(onClick = onNext) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Next") }
            IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, contentDescription = "Close find bar") }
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
    onOpenYouTube: () -> Unit = {},
    onCreateYouTubeShortcut: () -> Unit = {},
    onAddToHomeScreen: () -> Unit = {},
    onOpenOverlay: (OverlayScreen) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MenuQuickTile(
                    icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = if (isBookmarked) "Bookmarked" else "Bookmark",
                    active = isBookmarked,
                    onClick = { onToggleBookmark(); onDismiss() }
                )
                MenuQuickTile(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    onClick = { onSharePage(); onDismiss() }
                )
                MenuQuickTile(
                    icon = Icons.Outlined.ContentCopy,
                    label = "Copy link",
                    onClick = { onCopyUrl(); onDismiss() }
                )
                MenuQuickTile(
                    icon = Icons.Outlined.QrCode2,
                    label = "QR code",
                    onClick = { onShowQrCode(); onDismiss() }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            val entries = listOf(
                Triple(Icons.Outlined.Add, "New tab") { onNewTab() },
                Triple(Icons.Outlined.VisibilityOff, "New private tab") { onNewPrivateTab() },
                Triple(Icons.Outlined.BookmarkBorder, "Bookmarks") { onOpenOverlay(OverlayScreen.BOOKMARKS) },
                Triple(Icons.Outlined.History, "History") { onOpenOverlay(OverlayScreen.HISTORY) },
                Triple(Icons.Outlined.Download, "Downloads") { onOpenOverlay(OverlayScreen.DOWNLOADS) },
                Triple(Icons.Outlined.Extension, "Add-ons") { onOpenOverlay(OverlayScreen.EXTENSIONS) },
                Triple(Icons.Outlined.Shield, "Privacy Shield") { onOpenOverlay(OverlayScreen.PRIVACY_SHIELD) },
                Triple(Icons.Outlined.Settings, "Settings") { onOpenOverlay(OverlayScreen.SETTINGS) },
                Triple(Icons.Outlined.DesktopWindows, if (activeTab.isDesktopMode) "Mobile site" else "Desktop site") { onToggleDesktopSite() },
                Triple(Icons.Outlined.MenuBook, "Reader mode") { onOpenReaderMode() },
                Triple(Icons.Outlined.FindInPage, "Find in page") { onOpenFindInPage() },
                Triple(Icons.Outlined.Translate, "Translate") { onTranslatePage() },
                Triple(Icons.Outlined.PlayCircleOutline, "YouTube") { onOpenYouTube() },
                Triple(Icons.Outlined.AddToHomeScreen, "Add YouTube to home screen") { onCreateYouTubeShortcut() },
                Triple(Icons.Outlined.AddToHomeScreen, "Add this site to home screen") { onAddToHomeScreen() }
            )

            entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { (icon, title, action) ->
                        Surface(
                            onClick = {
                                onDismiss()
                                action()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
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
            shape = RoundedCornerShape(12.dp),
            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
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

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Exit Reader Mode", tint = textColor)
                }
                Text("Reader mode", style = MaterialTheme.typography.titleMedium, color = textColor, modifier = Modifier.weight(1f))
                TextButton(onClick = { fontSizeSp = (fontSizeSp - 2f).coerceAtLeast(13f) }) { Text("A-", color = textColor) }
                TextButton(onClick = { fontSizeSp = (fontSizeSp + 2f).coerceAtMost(26f) }) { Text("A+", color = textColor) }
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
                    Text(article.siteName.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(6.dp))
                    Text(article.title, style = MaterialTheme.typography.headlineMedium, color = textColor)
                    if (article.byline.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(article.byline, style = MaterialTheme.typography.bodySmall, color = textColor.copy(alpha = 0.7f))
                    }
                }
                items(article.paragraphs) { para ->
                    Text(para, fontSize = fontSizeSp.sp, lineHeight = (fontSizeSp * 1.55f).sp, color = textColor)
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
        title = { Text("QR code") },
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
        confirmButton = { TextButton(onClick = { onCopy(); onDismiss() }) { Text("Copy link") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
