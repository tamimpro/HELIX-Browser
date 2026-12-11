package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BrowserTab
import com.example.data.model.RecentlyClosedTab
import com.example.data.model.TabGroup
import com.example.data.model.TabGroupColor

@Composable
fun TabSwitcherScreen(
    tabs: List<BrowserTab>,
    activeTabId: String,
    tabGroups: List<TabGroup>,
    recentlyClosed: List<RecentlyClosedTab>,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onDuplicateTab: (String) -> Unit,
    onTogglePinTab: (String) -> Unit,
    onCloseOtherTabs: (String) -> Unit,
    onCreateNewTab: (Boolean) -> Unit,
    onReopenLastClosed: () -> Unit,
    onCreateTabGroup: (String, TabGroupColor, String?) -> Unit,
    onAssignTabToGroup: (String, String?) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showPrivateOnly by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var groupTargetTabId by remember { mutableStateOf<String?>(null) }

    val filteredTabs = remember(tabs, showPrivateOnly) {
        tabs.filter { it.isPrivate == showPrivateOnly }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("tabs_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to browser")
                }
                Text(
                    text = "Tabs (${tabs.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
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

            // Normal / Private segmented filter + Reopen Recently Closed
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

            // Tab Groups strip
            if (tabGroups.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tabGroups, key = { it.id }) { grp ->
                        val count = tabs.count { it.groupId == grp.id }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(grp.color.colorHex).copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color(grp.color.colorHex))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(grp.color.colorHex))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("${grp.name} ($count)", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (filteredTabs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            if (showPrivateOnly) Icons.Filled.VisibilityOff else Icons.Outlined.Public,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (showPrivateOnly) "No private tabs open" else "No tabs open",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { onCreateNewTab(showPrivateOnly) }) {
                            Text(if (showPrivateOnly) "Open Private Tab" else "Open New Tab")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredTabs, key = { it.id }) { tab ->
                        val isActive = tab.id == activeTabId
                        val grp = tabGroups.firstOrNull { it.id == tab.groupId }
                        Surface(
                            onClick = {
                                onSelectTab(tab.id)
                                onBack()
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                width = if (isActive) 1.8.dp else 1.dp,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tab_card_${tab.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (tab.isPinned) {
                                        Icon(
                                            Icons.Filled.PushPin,
                                            contentDescription = "Pinned",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    if (grp != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(grp.color.colorHex))
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tab.title.ifBlank { "New Tab" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (tab.isHomepage) "Cosmic Homepage" else tab.url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onCloseTab(tab.id) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Close tab")
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TextButton(onClick = { onTogglePinTab(tab.id) }) {
                                        Icon(Icons.Filled.PushPin, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (tab.isPinned) "Unpin" else "Pin")
                                    }
                                    TextButton(onClick = { onDuplicateTab(tab.id) }) {
                                        Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Duplicate")
                                    }
                                    if (tabGroups.isNotEmpty()) {
                                        TextButton(onClick = { groupTargetTabId = tab.id }) {
                                            Text(grp?.name ?: "Assign Group")
                                        }
                                    }
                                    if (tabs.size > 1) {
                                        TextButton(onClick = { onCloseOtherTabs(tab.id) }) {
                                            Icon(Icons.Outlined.ClearAll, null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Close Others")
                                        }
                                    }
                                }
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
