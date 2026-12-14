package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.ShortcutEntity
import com.example.data.model.BrowserSettings
import com.example.data.model.OverlayScreen
import com.example.data.model.WallpaperPreset
import com.example.data.model.selectAllRange
import com.example.data.model.shouldKeepSelectAll
import com.example.ui.components.CosmicBackground

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CosmicHomepageScreen(
    settings: BrowserSettings,
    isPrivateMode: Boolean,
    shortcuts: List<ShortcutEntity>,
    recentHistory: List<HistoryEntity>,
    frequentSites: List<HistoryEntity>,
    bookmarks: List<BookmarkEntity>,
    onNavigateUrl: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenOverlay: (OverlayScreen) -> Unit,
    onNewPrivateTab: () -> Unit,
    onSaveShortcut: (id: Long, title: String, url: String, category: String) -> Unit,
    onDeleteShortcut: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchField by remember { mutableStateOf(TextFieldValue("")) }
    var searchFocused by remember { mutableStateOf(false) }
    var searchJustFocused by remember { mutableStateOf(false) }
    var editingShortcut by remember { mutableStateOf<ShortcutEntity?>(null) }
    var showAddShortcutDialog by remember { mutableStateOf(false) }

    val glassColor = Color(0xFF0C1222).copy(alpha = settings.cardOpacity.coerceIn(0.40f, 0.92f))
    val glassBorder = Color.White.copy(alpha = 0.14f)

    Box(modifier = modifier.fillMaxSize()) {
        CosmicBackground(settings = settings, isPrivateMode = isPrivateMode)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Restrained top utility strip (no duplicate logos or promotional badges)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isPrivateMode) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = glassColor,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Outlined.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Private tab",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }

                        Surface(
                            onClick = { onOpenOverlay(OverlayScreen.WALLPAPER_STUDIO) },
                            shape = CircleShape,
                            color = glassColor,
                            border = BorderStroke(1.dp, glassBorder),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("home_wallpaper_studio_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Customize homepage wallpaper",
                                    tint = Color.White.copy(alpha = 0.88f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Clean Search Pill
                item {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = glassColor,
                        border = BorderStroke(1.dp, glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .size(20.dp)
                            )
                            OutlinedTextField(
                                value = searchField,
                                onValueChange = { newValue ->
                                    searchField = if (
                                        shouldKeepSelectAll(
                                            searchJustFocused,
                                            searchField.text,
                                            newValue.text
                                        )
                                    ) {
                                        searchJustFocused = false
                                        val (start, end) =
                                            selectAllRange(newValue.text.length)
                                        newValue.copy(
                                            selection = TextRange(start, end)
                                        )
                                    } else {
                                        searchJustFocused = false
                                        newValue
                                    }
                                },
                                placeholder = {
                                    Text(
                                        text = "Search ${settings.searchEngine.displayName} or type URL",
                                        color = Color.White.copy(alpha = 0.65f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        if (searchField.text.isNotBlank()) {
                                            onNavigateUrl(searchField.text)
                                            searchField = TextFieldValue("")
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    cursorColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        val gained =
                                            focusState.isFocused && !searchFocused
                                        searchFocused = focusState.isFocused
                                        if (gained && searchField.text.isNotEmpty()) {
                                            // Same select-all as the
                                            // omnibox when text is present.
                                            val (start, end) = selectAllRange(
                                                searchField.text.length
                                            )
                                            searchField = searchField.copy(
                                                selection = TextRange(start, end)
                                            )
                                            searchJustFocused = true
                                        }
                                        if (!focusState.isFocused) {
                                            searchJustFocused = false
                                        }
                                    }
                                    .testTag("homepage_search_input")
                            )
                            IconButton(
                                onClick = onVoiceSearch,
                                modifier = Modifier.testTag("homepage_voice_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Voice search",
                                    tint = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Compact Quick Access Strip
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            HomepageUtilityChip(
                                icon = Icons.Outlined.BookmarkBorder,
                                label = "Bookmarks",
                                glassColor = glassColor,
                                testTag = "home_bookmarks_chip",
                                onClick = { onOpenOverlay(OverlayScreen.BOOKMARKS) }
                            )
                        }
                        item {
                            HomepageUtilityChip(
                                icon = Icons.Outlined.History,
                                label = "History",
                                glassColor = glassColor,
                                testTag = "home_history_chip",
                                onClick = { onOpenOverlay(OverlayScreen.HISTORY) }
                            )
                        }
                        item {
                            HomepageUtilityChip(
                                icon = Icons.Outlined.Download,
                                label = "Downloads",
                                glassColor = glassColor,
                                testTag = "home_downloads_chip",
                                onClick = { onOpenOverlay(OverlayScreen.DOWNLOADS) }
                            )
                        }
                        item {
                            HomepageUtilityChip(
                                icon = Icons.Outlined.Extension,
                                label = "Add-ons",
                                glassColor = glassColor,
                                testTag = "home_extensions_chip",
                                onClick = { onOpenOverlay(OverlayScreen.EXTENSIONS) }
                            )
                        }
                        item {
                            HomepageUtilityChip(
                                icon = Icons.Outlined.VisibilityOff,
                                label = "Private",
                                glassColor = glassColor,
                                testTag = "home_private_chip",
                                onClick = onNewPrivateTab
                            )
                        }
                        item {
                            HomepageUtilityChip(
                                icon = Icons.Outlined.Settings,
                                label = "Settings",
                                glassColor = glassColor,
                                testTag = "home_settings_chip",
                                onClick = { onOpenOverlay(OverlayScreen.SETTINGS) }
                            )
                        }
                    }
                }

                // User Shortcuts Section (clean empty state when no shortcuts exist)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Shortcuts",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(alpha = 0.90f),
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { showAddShortcutDialog = true },
                            modifier = Modifier.testTag("home_add_shortcut_btn")
                        ) {
                            Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                            Text("Add", color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    if (shortcuts.isEmpty()) {
                        Surface(
                            onClick = { showAddShortcutDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            color = glassColor,
                            border = BorderStroke(1.dp, glassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "No shortcuts yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Text(
                                    text = "Add shortcut",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    } else {
                        val rows = shortcuts.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    pair.forEach { item ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = glassColor,
                                            border = BorderStroke(1.dp, glassBorder),
                                            modifier = Modifier
                                                .weight(1f)
                                                .combinedClickable(
                                                    onClick = { onNavigateUrl(item.url) },
                                                    onLongClick = { editingShortcut = item }
                                                )
                                                .testTag("shortcut_card_${item.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = item.title.take(1).uppercase(),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = item.url.removePrefix("https://").removePrefix("http://"),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White.copy(alpha = 0.60f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Frequent & Recently Visited (only shown once real history exists)
                if (settings.showRecentOnHomepage && !isPrivateMode && (frequentSites.isNotEmpty() || recentHistory.isNotEmpty())) {
                    item {
                        Text(
                            text = if (frequentSites.isNotEmpty()) "Most visited" else "Recently visited",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.90f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        val displayList = (if (frequentSites.isNotEmpty()) frequentSites else recentHistory).take(6)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(displayList, key = { it.id }) { hist ->
                                Surface(
                                    onClick = { onNavigateUrl(hist.url) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = glassColor,
                                    border = BorderStroke(1.dp, glassBorder),
                                    modifier = Modifier.width(164.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Outlined.Public,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = hist.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = hist.url.removePrefix("https://").removePrefix("http://"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.62f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bookmarks Strip (only shown once real bookmarks exist)
                if (settings.showBookmarksOnHomepage && bookmarks.isNotEmpty()) {
                    item {
                        Text(
                            text = "Bookmarks",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.90f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(bookmarks.take(8), key = { it.id }) { bm ->
                                Surface(
                                    onClick = { onNavigateUrl(bm.url) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = glassColor,
                                    border = BorderStroke(1.dp, glassBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.BookmarkBorder,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = bm.title.take(22),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }

    if (showAddShortcutDialog) {
        ShortcutEditorDialog(
            initial = null,
            onDismiss = { showAddShortcutDialog = false },
            onSave = { title, url, category ->
                onSaveShortcut(0L, title, url, category)
                showAddShortcutDialog = false
            },
            onDelete = null
        )
    }

    editingShortcut?.let { existing ->
        ShortcutEditorDialog(
            initial = existing,
            onDismiss = { editingShortcut = null },
            onSave = { title, url, category ->
                onSaveShortcut(existing.id, title, url, category)
                editingShortcut = null
            },
            onDelete = {
                onDeleteShortcut(existing.id)
                editingShortcut = null
            }
        )
    }
}

@Composable
private fun HomepageUtilityChip(
    icon: ImageVector,
    label: String,
    glassColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = glassColor,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
    }
}

@Composable
private fun ShortcutEditorDialog(
    initial: ShortcutEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var url by remember { mutableStateOf(initial?.url ?: "https://") }
    var category by remember { mutableStateOf(initial?.category ?: "Web") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add shortcut" else "Edit shortcut") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank() && url.isNotBlank()) onSave(title, url, category) },
                enabled = title.isNotBlank() && url.length > 4
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
fun WallpaperStudioScreen(
    settings: BrowserSettings,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicBackground(settings = settings, isPrivateMode = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.50f))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("wallpaper_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Homepage Wallpaper",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                wallpaperPreset = WallpaperPreset.HELIX_NEBULA,
                                customWallpaperUri = null,
                                wallpaperDimAlpha = 0.42f,
                                wallpaperBlurDp = 0f,
                                cardOpacity = 0.78f,
                                animatedStarfield = false
                            )
                        }
                    },
                    modifier = Modifier.testTag("wallpaper_restore_default_btn")
                ) {
                    Icon(Icons.Outlined.Restore, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", color = MaterialTheme.colorScheme.primary)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(WallpaperPreset.entries.filter { it.drawableRes != null }) { preset ->
                            val selected = settings.wallpaperPreset == preset
                            Card(
                                onClick = { onUpdateSettings { it.copy(wallpaperPreset = preset) } },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .width(136.dp)
                                    .height(196.dp)
                                    .testTag("wallpaper_preset_${preset.id}")
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Image(
                                        painter = painterResource(id = preset.drawableRes!!),
                                        contentDescription = preset.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                            .background(Color.Black.copy(alpha = 0.62f))
                                            .padding(10.dp)
                                    ) {
                                        Text(preset.title, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onPickCustomWallpaper,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_custom_wallpaper_btn")
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Choose custom image", color = Color.White)
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Dim intensity (${(settings.wallpaperDimAlpha * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = settings.wallpaperDimAlpha,
                                onValueChange = { v -> onUpdateSettings { it.copy(wallpaperDimAlpha = v) } },
                                valueRange = 0.05f..0.80f
                            )

                            Text("Blur (${settings.wallpaperBlurDp.toInt()} dp)", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = settings.wallpaperBlurDp,
                                onValueChange = { v -> onUpdateSettings { it.copy(wallpaperBlurDp = v) } },
                                valueRange = 0f..20f
                            )

                            Text("Card opacity (${(settings.cardOpacity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = settings.cardOpacity,
                                onValueChange = { v -> onUpdateSettings { it.copy(cardOpacity = v) } },
                                valueRange = 0.40f..0.92f
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Subtle starfield animation", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Optional twinkling star overlay on homepage",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = settings.animatedStarfield,
                                    onCheckedChange = { checked -> onUpdateSettings { it.copy(animatedStarfield = checked) } }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
