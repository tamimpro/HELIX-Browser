package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Playful Helix mark: a double helix of dots with two orbiting sparks.
 * Drawn with Canvas only, no emoji, no image assets. When [animate] is
 * false it renders one calm still frame (reduced motion friendly).
 */
@Composable
fun HelixMark(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    dotCount: Int = 14
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val transition = rememberInfiniteTransition(label = "helix_mark")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "helix_phase"
    )
    val t = if (animate) phase else 0.9f
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val top = size.height * 0.08f
        val bottom = size.height * 0.92f
        val amplitude = size.width * 0.30f
        for (i in 0 until dotCount) {
            val f = i / (dotCount - 1).toFloat()
            val y = top + (bottom - top) * f
            val angle = t + f * (Math.PI * 3).toFloat()
            val x1 = cx + amplitude * sin(angle)
            val x2 = cx + amplitude * sin(angle + Math.PI.toFloat())
            val depth1 = (cos(angle) + 1f) / 2f
            val depth2 = (cos(angle + Math.PI.toFloat()) + 1f) / 2f
            // Rung between the two strands.
            drawLine(
                color = primary.copy(alpha = 0.18f + 0.25f * depth1),
                start = Offset(x1, y),
                end = Offset(x2, y),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = primary.copy(alpha = 0.45f + 0.55f * depth1),
                radius = 3.5f + 4.5f * depth1,
                center = Offset(x1, y)
            )
            drawCircle(
                color = secondary.copy(alpha = 0.45f + 0.55f * depth2),
                radius = 3.5f + 4.5f * depth2,
                center = Offset(x2, y)
            )
        }
        // Two orbiting sparks around the helix.
        val orbitR = size.width * 0.46f
        val cy = size.height / 2f
        for (k in 0..1) {
            val a = t * 1.4f + k * Math.PI.toFloat()
            drawCircle(
                color = tertiary,
                radius = 5f,
                center = Offset(cx + orbitR * cos(a), cy + orbitR * 0.42f * sin(a))
            )
        }
        // Soft orbit ring.
        drawArc(
            color = tertiary.copy(alpha = 0.25f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(cx - orbitR, cy - orbitR * 0.42f),
            size = androidx.compose.ui.geometry.Size(orbitR * 2, orbitR * 0.84f),
            style = Stroke(width = 2f)
        )
    }
}

/** Friendly empty state used by bookmarks, history, downloads and tabs. */
@Composable
fun PlayfulEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            HelixMark(modifier = Modifier.size(96.dp), animate = animate)
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
