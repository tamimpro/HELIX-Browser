package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.extensions.ApiSupportLevel
import com.example.extensions.ExtensionRecord
import com.example.extensions.ExtensionRuntimeBridge
import com.example.extensions.SidePanelDisplayMode
import com.example.extensions.SidePanelUiState
import com.example.ui.theme.ShieldEmerald
import com.example.ui.theme.WarningAmber
import java.io.File
import kotlin.math.roundToInt

/**
 * Mobile Extension Side Panel Host:
 * - Works alongside the active webpage (Compact half-sheet or Expanded split panel).
 * - Can be minimized to a draggable floating icon bubble without losing state.
 * - Renders unpacked local extension side-panel HTML when installed, OR provides
 *   the transparent Muse from Meta & Native Chromium API Compatibility Inspector.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExtensionSidePanelOverlay(
    panelState: SidePanelUiState,
    activePageTitle: String,
    activePageUrl: String,
    installedExtensions: List<ExtensionRecord>,
    extensionBridge: ExtensionRuntimeBridge,
    onSetMode: (SidePanelDisplayMode) -> Unit,
    onOpenExtensionManager: () -> Unit,
    onOpenMuseWebStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Draggable minimized floating bubble
    if (panelState.mode == SidePanelDisplayMode.MINIMIZED_FLOATING) {
        var offsetX by remember { mutableFloatStateOf(-24f) }
        var offsetY by remember { mutableFloatStateOf(-180f) }

        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomEnd
        ) {
            Surface(
                onClick = { onSetMode(SidePanelDisplayMode.COMPACT_SHEET) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount.x
                            offsetY += dragAmount.y
                        }
                    }
                    .shadow(12.dp, CircleShape)
                    .size(56.dp)
                    .testTag("floating_extension_panel_bubble")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Extension,
                        contentDescription = "Restore extension panel",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }

    val isExpanded = panelState.mode == SidePanelDisplayMode.EXPANDED_SPLIT
    val isVisible = panelState.mode == SidePanelDisplayMode.COMPACT_SHEET || isExpanded

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                tonalElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(if (isExpanded) 0.78f else 0.46f)
                    .testTag("extension_side_panel_sheet")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = panelState.activeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activePageUrl.isBlank()) "Ready on Homepage" else activePageUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                onSetMode(
                                    if (isExpanded) SidePanelDisplayMode.COMPACT_SHEET
                                    else SidePanelDisplayMode.EXPANDED_SPLIT
                                )
                            },
                            modifier = Modifier.testTag("panel_toggle_expand_button")
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.UnfoldLess else Icons.Filled.OpenInFull,
                                contentDescription = if (isExpanded) "Compact panel" else "Expand panel"
                            )
                        }
                        IconButton(
                            onClick = { onSetMode(SidePanelDisplayMode.MINIMIZED_FLOATING) },
                            modifier = Modifier.testTag("panel_minimize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "Minimize to floating icon"
                            )
                        }
                        IconButton(
                            onClick = { onSetMode(SidePanelDisplayMode.HIDDEN) },
                            modifier = Modifier.testTag("panel_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close extension panel"
                            )
                        }
                    }

                    // Body: Either live local extension side-panel HTML OR honest Muse & Runtime Inspector
                    val localPath = panelState.localHtmlPath
                    if (!localPath.isNullOrBlank() && File(localPath).exists()) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.allowFileAccess = true
                                    addJavascriptInterface(extensionBridge.createJsInterface(), "HelixExtBridge")
                                    loadUrl("file://$localPath")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    ),
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Muse from Meta — Honest Engine Status",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "This APK runs Helix's Android WebView shell. It parses real .crx/.zip packages, injects content scripts, and hosts local extension side-panel HTML. Full execution of official Muse from Meta (MV3 Service Worker, chrome.sidePanel, chrome.tabGroups, chrome.scripting) requires compiling Helix with upstream Chromium flag enable_desktop_android_extensions = true (see chromium/args.gn & docs/MUSE_COMPATIBILITY.md).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = onOpenExtensionManager,
                                                modifier = Modifier.testTag("panel_open_ext_manager_btn")
                                            ) {
                                                Text("Manage Extensions (${installedExtensions.size})")
                                            }
                                            OutlinedButton(
                                                onClick = onOpenMuseWebStore,
                                                modifier = Modifier.testTag("panel_open_muse_store_btn")
                                            ) {
                                                Icon(Icons.Outlined.Public, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Muse Listing")
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "Active Context: ${activePageTitle.ifBlank { "Homepage" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            items(ExtensionRuntimeBridge.MUSE_API_MATRIX) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    val (icon, tint) = when (item.status) {
                                        ApiSupportLevel.SUPPORTED_WEBVIEW_SHELL -> Icons.Outlined.CheckCircle to ShieldEmerald
                                        ApiSupportLevel.PARTIAL_BRIDGE -> Icons.Outlined.Info to MaterialTheme.colorScheme.primary
                                        ApiSupportLevel.REQUIRES_NATIVE_CHROMIUM -> Icons.Outlined.WarningAmber to WarningAmber
                                    }
                                    Icon(icon, contentDescription = item.status.label, tint = tint, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.apiName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            item.status.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tint
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            item.explanation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
