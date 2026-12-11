package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.extensions.ExtensionRecord
import com.example.extensions.ExtensionRuntimeBridge
import com.example.extensions.SidePanelDisplayMode
import com.example.extensions.SidePanelUiState
import java.io.File
import kotlin.math.roundToInt

/**
 * Mobile Extension Side Panel Host:
 * - Hosts real unpacked local extension side_panel/popup HTML alongside the webpage.
 * - Supports compact sheet, expanded split, and minimized draggable floating bubble.
 * - Shows a restrained, factual empty state when no extension HTML page is open (never a fake demo screen).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExtensionSidePanelOverlay(
    panelState: SidePanelUiState,
    animationsEnabled: Boolean,
    floatingBubbleEnabled: Boolean,
    installedExtensions: List<ExtensionRecord>,
    extensionBridge: ExtensionRuntimeBridge,
    onSetMode: (SidePanelDisplayMode) -> Unit,
    onOpenExtensionManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (panelState.mode == SidePanelDisplayMode.MINIMIZED_FLOATING && floatingBubbleEnabled) {
        var offsetX by remember { mutableFloatStateOf(-20f) }
        var offsetY by remember { mutableFloatStateOf(-160f) }

        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomEnd
        ) {
            Surface(
                onClick = { onSetMode(SidePanelDisplayMode.COMPACT_SHEET) },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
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
                    .shadow(10.dp, CircleShape)
                    .size(52.dp)
                    .testTag("floating_extension_panel_bubble")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = "Restore extension panel",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }

    val isExpanded = panelState.mode == SidePanelDisplayMode.EXPANDED_SPLIT
    val isVisible = panelState.mode == SidePanelDisplayMode.COMPACT_SHEET || isExpanded
    val duration = if (animationsEnabled) 200 else 0

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(duration)) + fadeIn(tween(duration)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(duration)) + fadeOut(tween(duration)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(if (isExpanded) 0.78f else 0.45f)
                    .testTag("extension_side_panel_sheet")
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = panelState.activeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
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
                                imageVector = if (isExpanded) Icons.Outlined.UnfoldLess else Icons.Outlined.OpenInFull,
                                contentDescription = if (isExpanded) "Compact panel" else "Expand panel"
                            )
                        }
                        if (floatingBubbleEnabled) {
                            IconButton(
                                onClick = { onSetMode(SidePanelDisplayMode.MINIMIZED_FLOATING) },
                                modifier = Modifier.testTag("panel_minimize_button")
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = "Minimize panel")
                            }
                        }
                        IconButton(
                            onClick = { onSetMode(SidePanelDisplayMode.HIDDEN) },
                            modifier = Modifier.testTag("panel_close_button")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close panel")
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Extension,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (installedExtensions.isEmpty()) "No extensions installed" else "No extension panel open",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "This WebView build supports local .crx/.zip packages with HTML panels. Native Chrome Web Store MV3 extensions (including Muse from Meta) require the compiled native Chromium build.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = onOpenExtensionManager,
                                    modifier = Modifier.testTag("panel_open_ext_manager_btn")
                                ) {
                                    Text("Open Extensions")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
