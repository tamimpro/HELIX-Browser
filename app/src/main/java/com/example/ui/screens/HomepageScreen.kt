package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.ShortcutEntity
import com.example.data.model.BrowserSettings
import com.example.data.model.OverlayScreen
import com.example.data.model.WallpaperPreset
import com.example.privacy.PrivacyShieldStats
import com.example.ui.components.CosmicBackground
import com.example.ui.theme.ShieldEmerald

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CosmicHomepageScreen(
    settings: BrowserSettings,
    isPrivateMode: Boolean,
    shortcuts: List<ShortcutEntity>,
    recentHistory: List<HistoryEntity>,
    frequentSites: List<HistoryEntity>,
    bookmarks: List<BookmarkEntity>,
    shieldStats: PrivacyShieldStats,
    onNavigateUrl: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenOverlay: (OverlayScreen) -> Unit,
    onNewPrivateTab: () -> Unit,
    onSaveShortcut: (id: Long, title: String, url: String, category: String) -> Unit,
    onDeleteShortcut: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchInput by remember { mutableStateOf("") }
    var editingShortcut by remember { mutableStateOf<ShortcutEntity?>(null) }
    var showAddShortcutDialog by remember { mutableStateOf(false) }

    val glassColor = Color(0xFF0C1326).copy(alpha = settings.cardOpacity.coerceIn(0.32f, 0.92f))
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
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Top Brand Header + Wallpaper Studio button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_helix_icon_clean),
                                contentDescription = "Helix Browser Emblem",
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isPrivateMode) "Helix Private" else "Helix",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isPrivateMode) "Zero history • Isolated session" else "Window into the Universe",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = { onOpenOverlay(OverlayScreen.PRIVACY_SHIELD) },
                                shape = RoundedCornerShape(50),
                                color = glassColor,
                                border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("home_shield_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = "Privacy Shield",
                                        tint = ShieldEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "${shieldStats.totalBlocked}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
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
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Customize cosmic wallpaper",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Hero Search / Address Pill
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = glassColor,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(22.dp)
                            )
                            OutlinedTextField(
                                value = searchInput,
                                onValueChange = { searchInput = it },
                                placeholder = {
                                    Text(
                                        text = "Search ${settings.searchEngine.displayName} or enter URL",
                                        color = Color.White.copy(alpha = 0.62f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        if (searchInput.isNotBlank()) {
                                            onNavigateUrl(searchInput)
                                            searchInput = ""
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
                                    .testTag("homepage_search_input")
                            )
                            IconButton(
                                onClick = onVoiceSearch,
                                modifier = Modifier.testTag("homepage_voice_search_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Voice search",
                                    tint = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Quick Access Action Chips (Bookmarks, Downloads, Private, Extensions, Settings)
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            CosmicQuickActionChip(
                                icon = Icons.Filled.Extension,
                                label = "Extensions",
                                glassColor = glassColor,
                                accentTint = MaterialTheme.colorScheme.primary,
                                testTag = "home_extensions_chip",
                                onClick = { onOpenOverlay(OverlayScreen.EXTENSIONS) }
                            )
                        }
                        item {
                            CosmicQuickActionChip(
                                icon = Icons.Filled.Bookmark,
                                label = "Bookmarks",
                                glassColor = glassColor,
                                accentTint = Color(0xFFFBBF24),
                                testTag = "home_bookmarks_chip",
                                onClick = { onOpenOverlay(OverlayScreen.BOOKMARKS) }
                            )
                        }
                        item {
                            CosmicQuickActionChip(
                                icon = Icons.Filled.Download,
                                label = "Downloads",
                                glassColor = glassColor,
                                accentTint = Color(0xFF34D399),
                                testTag = "home_downloads_chip",
                                onClick = { onOpenOverlay(OverlayScreen.DOWNLOADS) }
                            )
                        }
                        item {
                            CosmicQuickActionChip(
                                icon = Icons.Filled.VisibilityOff,
                                label = "Private",
                                glassColor = glassColor,
                                accentTint = Color(0xFFC084FC),
                                testTag = "home_private_chip",
                                onClick = onNewPrivateTab
                            )
                        }
                        item {
                            CosmicQuickActionChip(
                                icon = Icons.Filled.History,
                                label = "History",
                                glassColor = glassColor,
                                accentTint = Color(0xFF93C5FD),
                                testTag = "home_history_chip",
                                onClick = { onOpenOverlay(OverlayScreen.HISTORY) }
                            )
                        }
                        item {
                            CosmicQuickActionChip(
                                icon = Icons.Filled.Settings,
                                label = "Settings",
                                glassColor = glassColor,
                                accentTint = Color(0xFFE2E8F0),
                                testTag = "home_settings_chip",
                                onClick = { onOpenOverlay(OverlayScreen.SETTINGS) }
                            )
                        }
                    }
                }

                // Astronomy & Custom Shortcuts Grid
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Observatory & Shortcuts",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        TextButton(
                            onClick = { showAddShortcutDialog = true },
                            modifier = Modifier.testTag("home_add_shortcut_btn")
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                            Text("Add", color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    val rows = shortcuts.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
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
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = item.title.take(1).uppercase(),
                                                    style = MaterialTheme.typography.titleMedium,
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
                                                    text = item.category,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.62f),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tip: Long-press any shortcut to edit or remove it.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }

                // Frequent & Recently Visited
                if (settings.showRecentOnHomepage && !isPrivateMode && (frequentSites.isNotEmpty() || recentHistory.isNotEmpty())) {
                    item {
                        Text(
                            text = if (frequentSites.isNotEmpty()) "Frequently Visited" else "Recently Visited",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        val displayList = (if (frequentSites.isNotEmpty()) frequentSites else recentHistory).take(6)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(displayList, key = { it.id }) { hist ->
                                Surface(
                                    onClick = { onNavigateUrl(hist.url) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = glassColor,
                                    border = BorderStroke(1.dp, glassBorder),
                                    modifier = Modifier.width(168.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Filled.Public,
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

                // Saved Bookmarks Strip
                if (settings.showBookmarksOnHomepage && bookmarks.isNotEmpty()) {
                    item {
                        Text(
                            text = "Pinned Bookmarks",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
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
                                            Icons.Filled.Bookmark,
                                            contentDescription = null,
                                            tint = Color(0xFFFBBF24),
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

                item { Spacer(Modifier.height(24.dp)) }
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
private fun CosmicQuickActionChip(
    icon: ImageVector,
    label: String,
    glassColor: Color,
    accentTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = glassColor,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = accentTint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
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
    var category by remember { mutableStateOf(initial?.category ?: "Astronomy") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Homepage Shortcut" else "Edit Shortcut") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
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
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank() && url.isNotBlank()) onSave(title, url, category) },
                enabled = title.isNotBlank() && url.length > 4
            ) {
                Text("Save")
            }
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
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.52f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("wallpaper_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Cosmic Wallpaper Studio",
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
                                wallpaperDimAlpha = 0.35f,
                                wallpaperBlurDp = 0f,
                                cardOpacity = 0.72f,
                                animatedStarfield = true
                            )
                        }
                    },
                    modifier = Modifier.testTag("wallpaper_restore_default_btn")
                ) {
                    Icon(Icons.Outlined.Restore, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Default", color = MaterialTheme.colorScheme.primary)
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
                    Text(
                        "Astronomy Collection",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(WallpaperPreset.entries.filter { it.drawableRes != null }) { preset ->
                            val selected = settings.wallpaperPreset == preset
                            Card(
                                onClick = {
                                    onUpdateSettings { it.copy(wallpaperPreset = preset) }
                                },
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier
                                    .width(142.dp)
                                    .height(210.dp)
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
                                        Column {
                                            Text(preset.title, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                            Text(
                                                preset.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.72f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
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
                            .height(50.dp)
                            .testTag("pick_custom_wallpaper_btn")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Upload Custom Wallpaper (Photo Picker)", color = Color.White)
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Atmosphere Controls", style = MaterialTheme.typography.titleMedium)

                            Text("Background Dim Intensity (${(settings.wallpaperDimAlpha * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = settings.wallpaperDimAlpha,
                                onValueChange = { v -> onUpdateSettings { it.copy(wallpaperDimAlpha = v) } },
                                valueRange = 0.05f..0.80f
                            )

                            Text("Wallpaper Blur (${settings.wallpaperBlurDp.toInt()} dp)", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = settings.wallpaperBlurDp,
                                onValueChange = { v -> onUpdateSettings { it.copy(wallpaperBlurDp = v) } },
                                valueRange = 0f..20f
                            )

                            Text("Glass Card Opacity (${(settings.cardOpacity * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium)
                            Slider(
                                value = settings.cardOpacity,
                                onValueChange = { v -> onUpdateSettings { it.copy(cardOpacity = v) } },
                                valueRange = 0.32f..0.92f
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Subtle Animated Starfield", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Low-power twinkling stars over deep-space backdrops",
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
