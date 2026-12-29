package com.physicaltracker.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsControllerCompat

enum class ThemeMode(val key: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    fun resolveIsLight(systemIsDark: Boolean): Boolean = when (this) {
        DARK -> false
        LIGHT -> true
        SYSTEM -> !systemIsDark
    }

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DARK
    }
}

enum class AccentPreset(
    val key: String,
    val label: String,
    val color: Color,
    val pressedColor: Color,
    val lightColor: Color
) {
    EMBER("ember", "REVO Ember", Color(0xFFFF7849), Color(0xFFE8683C), Color(0xFFC64B24)),
    TEAL("teal", "Recovery Teal", Color(0xFF59C7B0), Color(0xFF42AF99), Color(0xFF1F7A68)),
    SLATE_BLUE("blue", "Sleep Indigo", Color(0xFF8C9CFF), Color(0xFF7081EB), Color(0xFF4655B8)),
    LIME("lime", "Signal Lime", Color(0xFFA3E635), Color(0xFF8BC825), Color(0xFF3F6212));

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: EMBER
    }
}

/** Semantic REVO Human spacing scale (4, 8, 12, 16, 20, 24, 32 dp). */
object RevoSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val section = 32.dp
}

/** Semantic REVO Human corner radius tokens. */
object RevoRadius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val hero = 20.dp
    val sheet = 24.dp
}

@Immutable
data class TrackerPalette(
    val isLight: Boolean = false,
    // Surfaces
    val bg: Color = Color(0xFF10151D),
    val surface: Color = Color(0xFF1B2430),
    val surfaceSecondary: Color = Color(0xFF202A36),
    val surfaceRaised: Color = Color(0xFF24303D),
    val surfacePressed: Color = Color(0xFF2C3A4A),
    val hairline: Color = Color(0xFF303B49),
    val inactiveViz: Color = Color(0xFF394554),
    // Text
    val label: Color = Color(0xFFEDF1F5),
    val labelSecondary: Color = Color(0xFF8794A5),
    val labelMuted: Color = Color(0xFF6B7888),
    // Primary accent (Ember orange by default)
    val accent: Color = Color(0xFFFF7849),
    val accentPressed: Color = Color(0xFFE8683C),
    val accentText: Color = Color(0xFFFF7849),
    val onAccent: Color = Color(0xFF10151D),
    val accentSoft: Color = Color(0x26FF7849),
    // Semantic data colors
    val movement: Color = Color(0xFFFF7849),
    val training: Color = Color(0xFFFF7849),
    val heart: Color = Color(0xFFF06A80),
    val sleep: Color = Color(0xFF8C9CFF),
    val recovery: Color = Color(0xFF59C7B0),
    val hydration: Color = Color(0xFF55B8E8),
    val success: Color = Color(0xFF64C98A),
    val warning: Color = Color(0xFFE9B65D),
    val danger: Color = Color(0xFFEF6666),
    // Anatomy silhouette tokens
    val anatomyBody: Color = Color(0xFF232E3C),
    val anatomyMuscleBase: Color = Color(0xFF313F51),
    val anatomyOutline: Color = Color(0xFF10151D)
)

private val LocalPalette = staticCompositionLocalOf { TrackerPalette() }
val LocalReducedMotion = staticCompositionLocalOf { false }

object TrackerTheme {
    val colors: TrackerPalette
        @Composable get() = LocalPalette.current
    val reducedMotion: Boolean
        @Composable get() = LocalReducedMotion.current
}

@Composable
fun PhysicalTrackerTheme(
    accentKey: String = "ember",
    themeMode: ThemeMode = ThemeMode.DARK,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isLight = themeMode.resolveIsLight(systemDark)
    val preset = AccentPreset.fromKey(accentKey)
    val accent = if (isLight) preset.lightColor else preset.color
    val onAccent = if (accent.luminance() > 0.42f) Color(0xFF10151D) else Color.White

    val palette = if (isLight) {
        TrackerPalette(
            isLight = true,
            bg = Color(0xFFF3F5F7),
            surface = Color(0xFFFFFFFF),
            surfaceSecondary = Color(0xFFE8EDF2),
            surfaceRaised = Color(0xFFEFF3F7),
            surfacePressed = Color(0xFFDDE4EC),
            hairline = Color(0xFFD9E0E7),
            inactiveViz = Color(0xFFC8D2DC),
            label = Color(0xFF10151D),
            labelSecondary = Color(0xFF566575),
            labelMuted = Color(0xFF667585),
            accent = accent,
            accentPressed = preset.pressedColor,
            accentText = preset.lightColor,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.14f),
            movement = Color(0xFFC64B24),
            training = Color(0xFFC64B24),
            heart = Color(0xFFC7435B),
            sleep = Color(0xFF4F5FD4),
            recovery = Color(0xFF1F8773),
            hydration = Color(0xFF1D7FAE),
            success = Color(0xFF1E824C),
            warning = Color(0xFFB57C14),
            danger = Color(0xFFC93838),
            anatomyBody = Color(0xFFD6DEE7),
            anatomyMuscleBase = Color(0xFFBCC7D4),
            anatomyOutline = Color(0xFFF3F5F7)
        )
    } else {
        TrackerPalette(
            isLight = false,
            accent = preset.color,
            accentPressed = preset.pressedColor,
            accentText = preset.color,
            onAccent = if (preset.color.luminance() > 0.42f) Color(0xFF10151D) else Color(0xFF10151D),
            accentSoft = preset.color.copy(alpha = 0.16f)
        )
    }

    val scheme = if (isLight) {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bg,
            onBackground = palette.label,
            surface = palette.surface,
            onSurface = palette.label,
            surfaceVariant = palette.surfaceSecondary,
            onSurfaceVariant = palette.labelSecondary,
            error = palette.danger,
            outline = palette.hairline
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bg,
            onBackground = palette.label,
            surface = palette.surface,
            onSurface = palette.label,
            surfaceVariant = palette.surfaceRaised,
            onSurfaceVariant = palette.labelSecondary,
            error = palette.danger,
            outline = palette.hairline
        )
    }

    val type = Typography(
        displayLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 46.sp,
            lineHeight = 50.sp,
            letterSpacing = (-0.03).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.025).sp
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.015).sp
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 21.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 21.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 18.sp
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp
        )
    )

    val view = LocalView.current
    DisposableEffect(isLight) {
        (view.context as? Activity)?.window?.let { window ->
            WindowInsetsControllerCompat(window, view).apply {
                isAppearanceLightStatusBars = isLight
                isAppearanceLightNavigationBars = isLight
            }
        }
        onDispose {}
    }

    CompositionLocalProvider(
        LocalPalette provides palette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(colorScheme = scheme, typography = type) {
            Surface(color = palette.bg, contentColor = palette.label, content = content)
        }
    }
}
