package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BrowserTab
import com.example.data.model.RecentlyClosedTab
import com.example.data.model.TabGroup
import com.example.data.model.TabGroupColor
import com.example.data.model.TabGroupSection
import com.example.data.model.groupTabSections
import com.example.data.model.visibleTabsInSection
import com.example.ui.components.HelixMark

/**
 * Organized tab switcher: two-column preview cards with real page thumbnails,
 * tidy Normal and Private sections, group chips, and animated switching.
 */
@Composable
fun TabSwitcherScreen(
    tabs: List<BrowserTab>,
    activeTabId: String,
    tabGroups: List<TabGroup>,
    recentlyClosed: List<RecentlyClosedTab>,
    thumbnails: Map<String, Bitmap> = emptyMap(),
    animationsEnabled: Boolean = true,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onTogglePinTab: (String) -> Unit,
    onCloseOtherTabs: (String) -> Unit,
    onCreateNewTab: (Boolean) -> Unit,
    onReopenLastClosed: () -> Unit,
    onCreateTabGroup: (String, TabGroupColor, String?) -> Unit,
    onAssignTabToGroup: (String, String?) -> Unit,
    onBack: () -> Unit,
    highlightGroupId: String? = null,
    onToggleGroupCollapsed: (String) -> Unit = {},
    onUpdateTabGroup: (String, String, TabGroupColor) -> Unit = { _, _, _ -> },
    onUngroupTabs: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var showPrivateOnly by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var groupTargetTabId by remember { mutableStateOf<String?>(null) }
    var editingGroup by remember { mutableStateOf<TabGroup?>(null) }

    val filteredTabs = remember(tabs, showPrivateOnly) {
        tabs.filter { it.isPrivate == showPrivateOnly }
            .sortedWith(compareByDescending<BrowserTab> { it.isPinned }
                .thenByDescending { it.lastAccessedAt })
    }
    val animMs = if (animationsEnabled) 240 else 0

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tabs_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to browser")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your tabs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${tabs.size} open, tap a card to jump in",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { showNewGroupDialog = true },
                    modifier = Modifier.testTag("tabs_new_group_btn")
                ) {
                    Icon(Icons.Filled.FolderOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Group")
                }
                IconButton(
                    onClick = { onCreateNewTab(showPrivateOnly) },
                    modifier = Modifier.testTag("tabs_add_new_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "New Tab")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !showPrivateOnly,
                    onClick = { showPrivateOnly = false },
                    label = { Text("Normal (${tabs.count { !it.isPrivate }})") },
                    modifier = Modifier.testTag("tabs_filter_normal")
                )
                FilterChip(
                    selected = showPrivateOnly,
                    onClick = { showPrivateOnly = true },
                    leadingIcon = { Icon(Icons.Filled.VisibilityOff, null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Private (${tabs.count { it.isPrivate }})") },
                    modifier = Modifier.testTag("tabs_filter_private")
                )
                Spacer(Modifier.weight(1f))
                if (recentlyClosed.isNotEmpty() && !showPrivateOnly) {
                    TextButton(
                        onClick = onReopenLastClosed,
                        modifier = Modifier.testTag("tabs_reopen_closed_btn")
                    ) {
                        Icon(Icons.Filled.History, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reopen")
                    }
                }
            }

            AnimatedContent(
                targetState = showPrivateOnly,
                transitionSpec = {
                    val dir = if (targetState) 1 else -1
                    (slideInHorizontally(tween(animMs)) { dir * it / 3 } + fadeIn(tween(animMs)))
                        .togetherWith(
                            slideOutHorizontally(tween(animMs)) { -dir * it / 3 } + fadeOut(tween(animMs))
                        )
                },
                label = "tab_sections",
                modifier = Modifier.weight(1f)
            ) { privateOnly ->
                val sectionTabs = filteredTabs.filter { it.isPrivate == privateOnly }
                if (sectionTabs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            HelixMark(modifier = Modifier.size(96.dp), animate = animationsEnabled)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (privateOnly) "No private tabs yet" else "No tabs open",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (privateOnly) "Private tabs leave no history behind"
                                else "Start a fresh tab and explore",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { onCreateNewTab(privateOnly) }) {
                                Text(if (privateOnly) "Open Private Tab" else "Open New Tab")
                            }
                        }
                    }
                } else {
                    // Chrome-style sections: each group gets a colored
                    // header pill with name and count, member cards
                    // carry the group color, groups collapse, and
                    // ungrouped tabs sit in their own section last.
                    val sections = remember(sectionTabs, tabGroups, activeTabId) {
                        groupTabSections(sectionTabs, tabGroups, activeTabId)
                    }
                    val gridState = rememberLazyGridState()
                    LaunchedEffect(highlightGroupId, sections) {
                        val target = highlightGroupId ?: return@LaunchedEffect
                        var index = 0
                        for (section in sections) {
                            if (section.group?.id == target) {
                                runCatching { gridState.animateScrollToItem(index) }
                                break
                            }
                            index += 1 + visibleTabsInSection(section).size
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        sections.forEach { section ->
                            item(
                                key = "header_${section.group?.id ?: "ungrouped"}",
                                span = { GridItemSpan(2) }
                            ) {
                                GroupSectionHeader(
                                    section = section,
                                    highlighted = section.group?.id == highlightGroupId,
                                    onToggleCollapsed = {
                                        section.group?.let {
                                            onToggleGroupCollapsed(it.id)
                                        }
                                    },
                                    onEditGroup = { editingGroup = section.group }
                                )
                            }
                            items(
                                visibleTabsInSection(section),
                                key = { it.id }
                            ) { tab ->
                                TabPreviewCard(
                                    tab = tab,
                                    isActive = tab.id == activeTabId,
                                    group = section.group,
                                    thumbnail = thumbnails[tab.id],
                                    showGroupAction = tabGroups.isNotEmpty(),
                                    canCloseOthers = tabs.size > 1,
                                    animationsEnabled = animationsEnabled,
                                    modifier = Modifier.animateItem(),
                                    onSelect = {
                                        onSelectTab(tab.id)
                                        onBack()
                                    },
                                    onClose = { onCloseTab(tab.id) },
                                    onTogglePin = { onTogglePinTab(tab.id) },
                                    onDuplicate = { onDuplicateTab(tab.id) },
                                    onAssignGroup = { groupTargetTabId = tab.id },
                                    onCloseOthers = { onCloseOtherTabs(tab.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewGroupDialog) {
        var groupName by remember { mutableStateOf("") }
        var selectedColor by remember { mutableStateOf(TabGroupColor.CYAN) }
        AlertDialog(
            onDismissRequest = { showNewGroupDialog = false },
            title = { Text("Create Tab Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Group Name (e.g. Astronomy, Research)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TabGroupColor.entries.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(color.colorHex))
                                    .clickable { selectedColor = color }
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedColor == color) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateTabGroup(groupName, selectedColor, activeTabId)
                    showNewGroupDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewGroupDialog = false }) { Text("Cancel") }
            }
        )
    }

    editingGroup?.let { group ->
        var editedName by remember(group.id) { mutableStateOf(group.name) }
        var editedColor by remember(group.id) { mutableStateOf(group.color) }
        AlertDialog(
            onDismissRequest = { editingGroup = null },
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
                                    .clip(CircleShape)
                                    .background(Color(color.colorHex))
                                    .clickable { editedColor = color },
                                contentAlignment = Alignment.Center
                            ) {
                                if (editedColor == color) {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            editingGroup = null
                            onUngroupTabs(group.id)
                        }
                    ) {
                        Text("Ungroup tabs")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        editingGroup = null
                        onUpdateTabGroup(group.id, editedName, editedColor)
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingGroup = null }) { Text("Cancel") }
            }
        )
    }

    groupTargetTabId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { groupTargetTabId = null },
            title = { Text("Assign Tab to Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = {
                        onAssignTabToGroup(targetId, null)
                        groupTargetTabId = null
                    }) { Text("No Group") }
                    tabGroups.forEach { grp ->
                        TextButton(onClick = {
                            onAssignTabToGroup(targetId, grp.id)
                            groupTargetTabId = null
                        }) {
                            Text(grp.name, color = Color(grp.color.colorHex))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { groupTargetTabId = null }) { Text("Close") }
            }
        )
    }
}

/**
 * Chrome-style group header: colored pill with dot, name and count
 * badge, collapse chevron, and a clear marker on the group holding
 * the active tab. Long-press edits the group. Ungrouped tabs get a
 * quiet label instead.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupSectionHeader(
    section: TabGroupSection,
    highlighted: Boolean,
    onToggleCollapsed: () -> Unit,
    onEditGroup: () -> Unit
) {
    val group = section.group
    if (group == null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Ungrouped",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${section.tabs.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (section.containsActiveTab) {
                Text(
                    text = "Current tab here",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        return
    }
    val groupColor = Color(group.color.colorHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = groupColor.copy(alpha = if (highlighted) 0.38f else 0.22f),
            border = BorderStroke(
                width = if (highlighted || section.containsActiveTab) 2.dp else 1.2.dp,
                color = groupColor
            ),
            modifier = Modifier
                .combinedClickable(
                    onClick = onToggleCollapsed,
                    onLongClick = onEditGroup
                )
                .testTag("group_header_${group.id}")
        ) {
            Row(
                modifier = Modifier.padding(
                    start = 12.dp, end = 5.dp, top = 5.dp, bottom = 5.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(groupColor)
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
                    color = groupColor
                ) {
                    Text(
                        text = "${section.tabs.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = if (group.isCollapsed) {
                        Icons.Outlined.KeyboardArrowDown
                    } else {
                        Icons.Outlined.KeyboardArrowUp
                    },
                    contentDescription = if (group.isCollapsed) {
                        "Expand group"
                    } else {
                        "Collapse group"
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (section.containsActiveTab) {
            Text(
                text = "Current group",
                style = MaterialTheme.typography.labelSmall,
                color = groupColor,
                fontWeight = FontWeight.Bold
            )
        }
        if (group.isCollapsed) {
            Text(
                text = "Collapsed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TabPreviewCard(
    tab: BrowserTab,
    isActive: Boolean,
    group: TabGroup?,
    thumbnail: Bitmap?,
    showGroupAction: Boolean,
    canCloseOthers: Boolean,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onTogglePin: () -> Unit,
    onDuplicate: () -> Unit,
    onAssignGroup: () -> Unit,
    onCloseOthers: () -> Unit
) {
    val host = remember(tab.url) {
        if (tab.isHomepage) "Cosmic Homepage"
        else runCatching {
            android.net.Uri.parse(tab.url).host?.removePrefix("www.") ?: tab.url
        }.getOrDefault(tab.url)
    }
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(20.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.2.dp,
            color = when {
                group != null -> Color(group.color.colorHex)
                isActive -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
            }
        ),
        modifier = modifier.testTag("tab_card_${tab.id}")
    ) {
        Column {
            if (group != null) {
                // Group color strip across the top of the card, the
                // way Chrome tints grouped tabs.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Color(group.color.colorHex))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnail != null && !tab.isPrivate) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = "Preview of ${tab.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (tab.isPrivate) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(34.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Private preview hidden",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    HelixMark(modifier = Modifier.size(72.dp), animate = animationsEnabled)
                }
                if (isActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            "Now open",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .clickable(onClick = onClose)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close tab",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (tab.isPinned) {
                        Icon(
                            Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    if (group != null) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(group.color.colorHex))
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = tab.title.ifBlank { "New Tab" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = host,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.PushPin, contentDescription = if (tab.isPinned) "Unpin" else "Pin", modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(17.dp))
                    }
                    if (showGroupAction) {
                        TextButton(onClick = onAssignGroup) {
                            Text(group?.name ?: "Group", maxLines = 1)
                        }
                    }
                    if (canCloseOthers) {
                        IconButton(onClick = onCloseOthers, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Outlined.ClearAll, contentDescription = "Close others", modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}
