package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

val LocalAyzenixGlassMood = compositionLocalOf { AyzenixGlassMood.FLASHMIND_NOVA }

@Composable
private fun buildAyzenixGlassColorScheme(mood: AyzenixGlassMood): ColorScheme {
    val animPrimary by animateColorAsState(mood.accentPrimary, tween(450), label = "theme_primary")
    val animSecondary by animateColorAsState(mood.accentSecondary, tween(450), label = "theme_secondary")
    val animTertiary by animateColorAsState(mood.orbSecondary, tween(450), label = "theme_tertiary")
    val animGlassSurface by animateColorAsState(mood.glassTint, tween(450), label = "theme_surface")
    val animGlassElevated by animateColorAsState(mood.glassElevatedTint, tween(450), label = "theme_surface_var")
    val animGlassChrome by animateColorAsState(mood.glassChromeTint, tween(450), label = "theme_surface_low")
    val animBg by animateColorAsState(mood.backdropBaseStart, tween(450), label = "theme_bg")

    return darkColorScheme(
        primary = animPrimary,
        onPrimary = CyberVoid,
        primaryContainer = animPrimary.copy(alpha = 0.20f),
        onPrimaryContainer = Color(0xFFE0F2FE),
        secondary = animSecondary,
        onSecondary = CyberVoid,
        secondaryContainer = animSecondary.copy(alpha = 0.22f),
        onSecondaryContainer = Color(0xFFE0F2FE),
        tertiary = animTertiary,
        onTertiary = Color.White,
        tertiaryContainer = animTertiary.copy(alpha = 0.22f),
        onTertiaryContainer = Color(0xFFEDE9FE),
        background = animBg,
        onBackground = TextPrimaryDark,
        surface = animGlassSurface,
        onSurface = TextPrimaryDark,
        surfaceVariant = animGlassElevated,
        onSurfaceVariant = TextSecondaryDark,
        surfaceContainerLowest = animBg.copy(alpha = 0.78f),
        surfaceContainerLow = animGlassChrome,
        surfaceContainer = animGlassSurface,
        surfaceContainerHigh = animGlassElevated,
        surfaceContainerHighest = animGlassElevated.copy(alpha = 0.78f),
        outline = animPrimary.copy(alpha = 0.34f),
        outlineVariant = Color.White.copy(alpha = 0.16f),
        error = CoralError,
        onError = Color.White,
        errorContainer = CoralErrorSoft.copy(alpha = 0.72f),
        onErrorContainer = Color(0xFFFFD6DE)
    )
}

val SlideCraftShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SlideCraftTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    glassMood: AyzenixGlassMood = AyzenixGlassMood.FLASHMIND_NOVA,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            dynamicDarkColorScheme(LocalContext.current)
        }
        else -> buildAyzenixGlassColorScheme(glassMood)
    }

    CompositionLocalProvider(LocalAyzenixGlassMood provides glassMood) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = SlideCraftShapes,
            content = content
        )
    }
}
