package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AdBlockRuleEntity
import com.example.data.model.BrowserSettings
import com.example.data.model.PrivacyLevel
import com.example.privacy.PrivacyShieldStats
import com.example.ui.theme.ShieldEmerald

@Composable
fun PrivacyShieldScreen(
    activeUrl: String,
    isCurrentSiteAllowlisted: Boolean,
    settings: BrowserSettings,
    stats: PrivacyShieldStats,
    customRules: List<AdBlockRuleEntity>,
    onUpdateSettings: ((BrowserSettings) -> BrowserSettings) -> Unit,
    onToggleCurrentSiteAllowlist: (String) -> Unit,
    onAddRule: (String, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onClearBrowsingData: (history: Boolean, cookies: Boolean, cache: Boolean, storage: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val activeHost = remember(activeUrl) { runCatching { Uri.parse(activeUrl).host.orEmpty() }.getOrDefault("") }
    var newRuleText by remember { mutableStateOf("") }
    var newRuleIsAllowlist by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showWebRtcWarning by remember { mutableStateOf(false) }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("shield_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Helix Privacy Shield", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("shield_clear_data_btn")
                ) {
                    Icon(Icons.Outlined.DeleteSweep, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear Data")
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Stats Card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ShieldEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ShieldEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Shield, null, tint = ShieldEmerald, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("${stats.totalBlocked} Requests Blocked", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Pre-fetch network blocking • 100% local on device",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ShieldEmerald
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ShieldMetric("Ads", stats.adsBlocked)
                                ShieldMetric("Trackers", stats.trackersBlocked)
                                ShieldMetric("Malware", stats.malwareBlocked)
                                ShieldMetric("Custom", stats.customBlocked)
                            }
                            if (activeHost.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onToggleCurrentSiteAllowlist(activeHost) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        if (isCurrentSiteAllowlisted) "Resume Shield on $activeHost"
                                        else "Pause Shield on $activeHost (Allowlist)"
                                    )
                                }
                            }
                        }
                    }
                }

                // Core Blocking Toggles
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Request-Level Protection", style = MaterialTheme.typography.titleMedium)
                            PrivacySwitchRow(
                                title = "Block Advertisements",
                                subtitle = "Stops ad-network requests before download",
                                checked = settings.adBlockEnabled,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(adBlockEnabled = c) } }
                            )
                            PrivacySwitchRow(
                                title = "Block Trackers & Analytics",
                                subtitle = "Blocks third-party behavioral telemetry scripts",
                                checked = settings.trackerBlockEnabled,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(trackerBlockEnabled = c) } }
                            )
                            PrivacySwitchRow(
                                title = "Block Malicious & Cryptomining Domains",
                                subtitle = "Blocks known browser cryptominers and phishing hosts",
                                checked = settings.malwareBlockEnabled,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(malwareBlockEnabled = c) } }
                            )
                            PrivacySwitchRow(
                                title = "HTTPS-First Mode",
                                subtitle = "Automatically upgrades insecure HTTP links to HTTPS",
                                checked = settings.httpsFirstEnabled,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(httpsFirstEnabled = c) } }
                            )
                            PrivacySwitchRow(
                                title = "Block Third-Party Cookies",
                                subtitle = "Limits cross-site tracking (may affect embedded logins)",
                                checked = settings.blockThirdPartyCookies,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(blockThirdPartyCookies = c) } }
                            )
                            PrivacySwitchRow(
                                title = "Send Do Not Track & GPC Headers",
                                subtitle = "Sends DNT: 1 and Sec-GPC: 1 headers with requests",
                                checked = settings.doNotTrackEnabled,
                                onCheckedChange = { c -> onUpdateSettings { it.copy(doNotTrackEnabled = c) } }
                            )
                            PrivacySwitchRow(
                                title = "Strict privacy level",
                                subtitle = "Off is Balanced: strong protection, normal timezone and canvas, fewer captchas. On spoofs timezone and randomizes canvas.",
                                checked = settings.privacyLevel == PrivacyLevel.STRICT,
                                onCheckedChange = { c ->
                                    onUpdateSettings {
                                        it.copy(
                                            privacyLevel = if (c) PrivacyLevel.STRICT else PrivacyLevel.BALANCED,
                                            fingerprintingHardening = c
                                        )
                                    }
                                }
                            )
                            PrivacySwitchRow(
                                title = "WebRTC (video calls)",
                                subtitle = "Off by default. On lets sites use video calls, " +
                                    "but WebRTC can reveal your IP address to sites. " +
                                    "Reload open pages after changing this.",
                                checked = settings.webRtcEnabled,
                                onCheckedChange = { c ->
                                    if (c) showWebRtcWarning = true
                                    else onUpdateSettings { it.copy(webRtcEnabled = false) }
                                }
                            )
                        }
                    }
                }

                // Custom Filter List & Website Allowlist
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Custom Filter Rules & Allowlist", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newRuleText,
                                    onValueChange = { newRuleText = it },
                                    placeholder = { Text("domain.com or ||ads.site^") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (newRuleText.isNotBlank()) {
                                            onAddRule(newRuleText, newRuleIsAllowlist)
                                            newRuleText = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("shield_add_rule_btn")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add rule")
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = newRuleIsAllowlist, onCheckedChange = { newRuleIsAllowlist = it })
                                Text("Add as website allowlist (pause blocking on this domain)", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                items(customRules, key = { it.id }) { rule ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.pattern, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    if (rule.isAllowlist) "Allowlisted Host" else "Custom Block Rule",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rule.isAllowlist) ShieldEmerald else MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete rule")
                            }
                        }
                    }
                }

                // Transparent Privacy Model Note
                item {
                    Text(
                        "Privacy Model Note: Browser-side blocking prevents blocked third-party scripts and ad resources from being requested, but cannot prevent first-party servers from logging data you explicitly submit or transmit to them. All Helix filter lists stay locally on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showClearDialog) {
        var clearHist by remember { mutableStateOf(true) }
        var clearCook by remember { mutableStateOf(true) }
        var clearCache by remember { mutableStateOf(true) }
        var clearStor by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear Browsing Data") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearHist, onCheckedChange = { clearHist = it })
                        Text("Browsing History & Shield Counters")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearCook, onCheckedChange = { clearCook = it })
                        Text("Cookies & Active Logins")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearCache, onCheckedChange = { clearCache = it })
                        Text("Cached Images & Files")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = clearStor, onCheckedChange = { clearStor = it })
                        Text("Site WebStorage & Databases")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onClearBrowsingData(clearHist, clearCook, clearCache, clearStor)
                    showClearDialog = false
                }) { Text("Clear Selected") }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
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
}

@Composable
private fun ShieldMetric(label: String, count: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PrivacySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}


/** Warning shown before turning WebRTC on, shared by Settings and Shield. */
@Composable
internal fun WebRtcEnableDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Turn on WebRTC?") },
        text = {
            Text(
                "WebRTC is needed for video calls in the browser, but it can " +
                    "reveal your IP address to websites, even with tracking " +
                    "protection on. Privacy score sites will rate you lower. " +
                    "Keep it off unless a call site needs it, and reload open " +
                    "pages after changing this."
            )
        },
        confirmButton = {
            Button(onClick = onConfirm) { Text("Turn on") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep off") }
        }
    )
}
