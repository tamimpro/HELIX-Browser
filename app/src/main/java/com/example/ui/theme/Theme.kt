package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.model.AccentPalette
import com.example.data.model.ThemeMode

@Composable
fun HelixBrowserTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    amoledBlack: Boolean = false,
    accentPalette: AccentPalette = AccentPalette.COSMIC_CYAN,
    isPrivateMode: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    } || isPrivateMode

    val (darkPrimary, lightPrimary, secondaryAccent) = when {
        isPrivateMode -> Triple(PrivateAccent, VioletPrimaryDark, CyanPrimary)
        accentPalette == AccentPalette.COSMIC_CYAN -> Triple(CyanPrimary, CyanPrimaryDark, VioletPrimary)
        accentPalette == AccentPalette.NEBULA_VIOLET -> Triple(VioletPrimary, VioletPrimaryDark, CyanPrimary)
        accentPalette == AccentPalette.STELLAR_AMBER -> Triple(AmberPrimary, AmberPrimaryDark, RosePrimary)
        accentPalette == AccentPalette.AURORA_EMERALD -> Triple(EmeraldPrimary, EmeraldPrimaryDark, CyanPrimary)
        else -> Triple(RosePrimary, RosePrimaryDark, VioletPrimary)
    }

    val context = LocalContext.current
    val colorScheme = if (dynamicColor && !isPrivateMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (useDark) {
        val bg = when {
            isPrivateMode -> Color(0xFF0D0817)
            amoledBlack -> AmoledBlack
            else -> CosmicVoid
        }
        val surface = when {
            isPrivateMode -> PrivateSurface
            amoledBlack -> AmoledSurface
            else -> CosmicMidnight
        }
        val surfaceVar = when {
            isPrivateMode -> Color(0xFF231838)
            amoledBlack -> AmoledSurfaceHigh
            else -> CosmicSurface
        }
        darkColorScheme(
            primary = darkPrimary,
            onPrimary = Color(0xFF06101C),
            primaryContainer = darkPrimary.copy(alpha = 0.20f),
            onPrimaryContainer = darkPrimary,
            secondary = secondaryAccent,
            onSecondary = Color(0xFF080D1A),
            secondaryContainer = secondaryAccent.copy(alpha = 0.18f),
            onSecondaryContainer = secondaryAccent,
            background = bg,
            onBackground = CosmicOnDark,
            surface = surface,
            onSurface = CosmicOnDark,
            surfaceVariant = surfaceVar,
            onSurfaceVariant = CosmicOnDarkMuted,
            surfaceContainerHigh = if (amoledBlack) AmoledSurfaceHigh else CosmicSurfaceHigh,
            outline = CosmicOutline,
            error = DangerRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = lightPrimary,
            onPrimary = Color.White,
            primaryContainer = lightPrimary.copy(alpha = 0.14f),
            onPrimaryContainer = lightPrimary,
            secondary = VioletPrimaryDark,
            onSecondary = Color.White,
            secondaryContainer = VioletPrimaryDark.copy(alpha = 0.12f),
            onSecondaryContainer = VioletPrimaryDark,
            background = CelestialBg,
            onBackground = CelestialOnLight,
            surface = CelestialSurface,
            onSurface = CelestialOnLight,
            surfaceVariant = CelestialSurfaceHigh,
            onSurfaceVariant = CelestialOnLightMuted,
            surfaceContainerHigh = CelestialSurfaceHigh,
            outline = CelestialOutline,
            error = DangerRed,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HelixTypography,
        content = content
    )
}
