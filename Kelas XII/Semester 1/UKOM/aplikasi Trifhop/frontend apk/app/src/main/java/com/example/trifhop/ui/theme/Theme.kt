package com.example.trifhop.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Trifhop "Obsidian Studio" shapes: compact inputs, soft panels, tall sheets.
 */
private val TrifhopShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val DarkColorScheme = darkColorScheme(
    primary = ObsidianLavender,
    onPrimary = Color(0xFF24134F),
    primaryContainer = Color(0xFF2D2452),
    onPrimaryContainer = Color(0xFFEDE7FF),

    secondary = ObsidianMint,
    onSecondary = Color(0xFF042117),
    secondaryContainer = Color(0xFF123F32),
    onSecondaryContainer = Color(0xFFCFFCEB),

    tertiary = ObsidianAmber,
    onTertiary = Color(0xFF2B1B00),
    tertiaryContainer = Color(0xFF4A3300),
    onTertiaryContainer = Color(0xFFFFE7A3),

    background = ObsidianBg,
    onBackground = ObsidianText,
    surface = ObsidianPanel,
    onSurface = ObsidianText,
    surfaceVariant = ObsidianPanel2,
    onSurfaceVariant = ObsidianMuted,
    surfaceTint = ObsidianLavender,
    surfaceDim = Color(0xFF010F1F),
    surfaceBright = Color(0xFF2C3A4C),
    surfaceContainerLowest = Color(0xFF010F1F),
    surfaceContainerLow = ObsidianPanel,
    surfaceContainer = ObsidianPanel2,
    surfaceContainerHigh = ObsidianPanel3,
    surfaceContainerHighest = Color(0xFF273647),

    inverseSurface = Color(0xFFEAF1FA),
    inverseOnSurface = Color(0xFF0B1F33),
    inversePrimary = StudioVioletLight,

    outline = Color(0xFF647C96),
    outlineVariant = ObsidianLine,

    error = ObsidianRose,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),

    scrim = Color(0xCC000000)
)

private val LightColorScheme = lightColorScheme(
    primary = StudioVioletLight,
    onPrimary = Color.White,
    primaryContainer = StudioLavenderLight,
    onPrimaryContainer = Color(0xFF2B1A6B),

    secondary = StudioMintLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8F7EC),
    onSecondaryContainer = Color(0xFF043F2D),

    tertiary = StudioAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF1C9),
    onTertiaryContainer = Color(0xFF4A3300),

    background = StudioCanvasLight,
    onBackground = StudioTextLight,
    surface = StudioPanelLight,
    onSurface = StudioTextLight,
    surfaceVariant = StudioPanel2Light,
    onSurfaceVariant = StudioMutedLight,
    surfaceTint = StudioVioletLight,
    surfaceDim = Color(0xFFE5EBF3),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFCFF),
    surfaceContainer = Color(0xFFF1F5FA),
    surfaceContainerHigh = Color(0xFFE9EFF7),
    surfaceContainerHighest = Color(0xFFE1E8F2),

    inverseSurface = ObsidianPanel,
    inverseOnSurface = Color(0xFFF2F7FF),
    inversePrimary = ObsidianLavender,

    outline = Color(0xFFB8C4D4),
    outlineVariant = StudioLineLight,

    error = StudioRoseLight,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E9),
    onErrorContainer = Color(0xFF5C0A24),

    scrim = Color(0x99000000)
)

@Composable
fun TrifhopTheme(
    darkTheme: Boolean = true, // Obsidian dark is the studio default.
    dynamicColor: Boolean = false, // Brand consistency.
    content: @Composable () -> Unit
) {
    // Repaint the legacy palette before descendants compose, so the first
    // frame after a theme switch already uses the correct tokens.
    applyTrifhopPalette(darkTheme)

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TrifhopShapes,
        content = content
    )
}