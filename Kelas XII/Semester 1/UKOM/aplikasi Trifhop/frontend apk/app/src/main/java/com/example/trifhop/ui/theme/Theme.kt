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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Trifhop shape system: 12dp inputs, 16dp cards, 28dp sheets.
 */
private val TrifhopShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF0B1220),
    primaryContainer = IndigoDark,
    onPrimaryContainer = Color(0xFFE0E7FF),

    secondary = SlateDark,
    onSecondary = Color.White,
    secondaryContainer = SlateDark,
    onSecondaryContainer = Color(0xFFE2E8F0),

    tertiary = IndigoLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = IndigoDark,

    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceTint = Emerald,

    inverseSurface = SurfaceLight,
    inverseOnSurface = TextPrimaryLight,
    inversePrimary = EmeraldDark,

    outline = Gray600,
    outlineVariant = Gray700,

    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorDark,
    onErrorContainer = ErrorLight,

    scrim = Color(0xCC000000)
)

private val LightColorScheme = lightColorScheme(
    // Primary action
    primary = Emerald,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF312E81),

    // Strong slate secondary
    secondary = SlateDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = SlateDark,

    tertiary = IndigoLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E7FF),
    onTertiaryContainer = IndigoDark,

    // Neutral window
    background = SoftNeutral,
    onBackground = Charcoal,
    surface = Color.White,
    onSurface = Charcoal,
    surfaceVariant = CardBorder,
    onSurfaceVariant = MutedSlate,
    surfaceTint = Emerald,

    inverseSurface = SlateDark,
    inverseOnSurface = Color(0xFFF8FAFC),
    inversePrimary = EmeraldLight,

    outline = Color(0xFFCBD5E1),
    outlineVariant = CardBorder,

    error = ErrorRed,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = ErrorDark,

    scrim = Color(0x99000000)
)

@Composable
fun TrifhopTheme(
    darkTheme: Boolean = false, // Minimalist light theme is the default.
    dynamicColor: Boolean = false, // Brand consistency.
    content: @Composable () -> Unit
) {
    LaunchedEffect(darkTheme) { applyTrifhopPalette(darkTheme) }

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
