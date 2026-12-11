package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.extensions.ApiSupportLevel
import com.example.extensions.ExtensionRecord
import com.example.extensions.ExtensionRuntimeBridge
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun ExtensionManagerScreen(
    extensions: List<ExtensionRecord>,
    onInstallCrxOrZip: () -> Unit,
    onOpenChromeWebStore: () -> Unit,
    onOpenMuseListing: () -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onToggleAllSites: (String, Boolean) -> Unit,
    onOpenInSidePanel: (ExtensionRecord) -> Unit,
    onUninstall: (ExtensionRecord) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("ext_manager_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Extensions", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Button(
                    onClick = onInstallCrxOrZip,
                    modifier = Modifier.testTag("ext_install_crx_btn")
                ) {
                    Icon(Icons.Filled.FolderZip, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Install .CRX / .ZIP")
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Honest Muse from Meta Compatibility Banner
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Extension, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Muse from Meta Compatibility", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Extension ID: ${ExtensionRecord.MUSE_EXTENSION_ID}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                "Transparency Notice: Android System WebView cannot execute Chrome Manifest V3 Service Workers, chrome.sidePanel, chrome.tabGroups, or privileged Chrome Web Store APIs required by official Muse from Meta. Helix provides a real local .crx/.zip parser, content-script bridge, and mobile Side Panel UI host in this APK—and ships the exact upstream Chromium args.gn (enable_desktop_android_extensions = true) and staged self-hosted CI workflow for full native Chromium compilation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = onOpenMuseListing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ext_open_muse_store_btn")
                                ) {
                                    Icon(Icons.Filled.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Muse Store Page")
                                }
                                OutlinedButton(
                                    onClick = onOpenChromeWebStore,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ext_open_webstore_btn")
                                ) {
                                    Icon(Icons.Filled.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Web Store")
                                }
                            }
                        }
                    }
                }

                // Installed Local Extensions
                item {
                    Text(
                        "Installed Packages (${extensions.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (extensions.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("No local extension packages installed", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Tap 'Install .CRX / .ZIP' to inspect and load any Chrome extension package. Compatible content scripts and side_panel/popup HTML pages run inside Helix's mobile panel.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(extensions, key = { it.entity.id }) { ext ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ext.entity.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "v${ext.entity.version} • Manifest V${ext.entity.manifestVersion}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Switch(
                                        checked = ext.entity.enabled,
                                        onCheckedChange = { onToggleEnabled(ext.entity.id, it) }
                                    )
                                }

                                Text(ext.entity.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                if (ext.permissions.isNotEmpty()) {
                                    Text(
                                        "Permissions: ${ext.permissions.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (ext.requiresNativeChromium) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.WarningAmber, null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Uses MV3 Service Worker or privileged APIs requiring the native Chromium build.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarningAmber
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Allow on all websites", style = MaterialTheme.typography.bodySmall)
                                    Switch(
                                        checked = ext.entity.allowOnAllSites,
                                        onCheckedChange = { onToggleAllSites(ext.entity.id, it) }
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onOpenInSidePanel(ext) }) {
                                        Icon(Icons.Filled.ViewSidebar, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Side Panel")
                                    }
                                    TextButton(onClick = { onUninstall(ext) }) {
                                        Icon(Icons.Filled.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Uninstall", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                // Detailed API Readiness Matrix
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Chromium Extension API Matrix", style = MaterialTheme.typography.titleMedium)
                }

                items(ExtensionRuntimeBridge.MUSE_API_MATRIX) { cap ->
                    val (icon, tint) = when (cap.status) {
                        ApiSupportLevel.SUPPORTED_WEBVIEW_SHELL -> Icons.Outlined.CheckCircle to ShieldEmerald
                        ApiSupportLevel.PARTIAL_BRIDGE -> Icons.Outlined.Info to MaterialTheme.colorScheme.primary
                        ApiSupportLevel.REQUIRES_NATIVE_CHROMIUM -> Icons.Outlined.WarningAmber to WarningAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                            Icon(icon, contentDescription = cap.status.label, tint = tint, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cap.apiName, style = MaterialTheme.typography.titleSmall)
                                Text(cap.status.label, style = MaterialTheme.typography.labelSmall, color = tint)
                                Spacer(Modifier.height(2.dp))
                                Text(cap.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
