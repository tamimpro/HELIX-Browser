package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BrowserSettings
import com.example.data.model.WallpaperPreset
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class StarPoint(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val phaseOffset: Float,
    val tintCyan: Boolean
)

/**
 * Renders the astronomy wallpaper (high-res bundled nebula/galaxy/observatory artwork or custom Photo Picker URI)
 * with adjustable blur, dim intensity, and a lightweight GPU-friendly animated twinkling starfield overlay.
 */
@Composable
fun CosmicBackground(
    settings: BrowserSettings,
    isPrivateMode: Boolean,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        val rng = Random(42079)
        List(58) {
            StarPoint(
                xFraction = rng.nextFloat(),
                yFraction = rng.nextFloat(),
                radius = 1.1f + rng.nextFloat() * 2.2f,
                phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                tintCyan = rng.nextFloat() > 0.72f
            )
        }
    }

    val blurMod = if (settings.wallpaperBlurDp > 0.5f) {
        Modifier.blur(settings.wallpaperBlurDp.dp)
    } else Modifier

    Box(modifier = modifier.fillMaxSize()) {
        if (isPrivateMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF140B24), Color(0xFF0A0614), Color(0xFF06040C))
                        )
                    )
            )
        } else if (settings.wallpaperPreset == WallpaperPreset.CUSTOM_PHOTO && !settings.customWallpaperUri.isNullOrBlank()) {
            AsyncImage(
                model = Uri.parse(settings.customWallpaperUri),
                contentDescription = "Custom homepage wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurMod)
            )
        } else {
            val drawableId = settings.wallpaperPreset.drawableRes ?: R.drawable.img_wallpaper_nebula_1797009681928
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = settings.wallpaperPreset.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(blurMod)
            )
        }

        // Subtle atmospheric readability gradient + user-adjustable intensity dim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF050814).copy(alpha = (settings.wallpaperDimAlpha + 0.15f).coerceIn(0.12f, 0.90f)),
                            Color(0xFF060916).copy(alpha = settings.wallpaperDimAlpha.coerceIn(0.05f, 0.85f)),
                            Color(0xFF050814).copy(alpha = (settings.wallpaperDimAlpha + 0.28f).coerceIn(0.20f, 0.92f))
                        )
                    )
                )
        )

        // Subtle animated starfield that respects animationsEnabled / reduced-motion preference
        if (settings.animatedStarfield && settings.animationsEnabled) {
            val transition = rememberInfiniteTransition(label = "starfield")
            val phase by transition.animateFloat(
                initialValue = 0f,
                targetValue = (2f * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 7200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "twinkle"
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (star in stars) {
                    val twinkle = (0.28f + 0.72f * ((sin(phase + star.phaseOffset) + 1f) * 0.5f))
                    val color = if (star.tintCyan) {
                        Color(0xFF7DD3FC).copy(alpha = twinkle * 0.65f)
                    } else {
                        Color.White.copy(alpha = twinkle * 0.55f)
                    }
                    drawCircle(
                        color = color,
                        radius = star.radius,
                        center = Offset(star.xFraction * size.width, star.yFraction * size.height)
                    )
                }
            }
        }
    }
}
