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
    val lightTextColor: Color
) {
    LIME("lime", "Acid Lime", Color(0xFFA3E635), Color(0xFF3F6212)),
    CYAN("cyan", "Electric Cyan", Color(0xFF22D3EE), Color(0xFF0E7490)),
    CORAL("coral", "Hyper Coral", Color(0xFFFF6B57), Color(0xFFC2410C)),
    VIOLET("violet", "Soft Violet", Color(0xFFA78BFA), Color(0xFF6D28D9)),
    AMBER("amber", "Solar Amber", Color(0xFFFBBF24), Color(0xFFB45309));

    companion object {
        fun fromKey(key: String?): AccentPreset = entries.firstOrNull { it.key == key } ?: LIME
    }
}

@Immutable
data class TrackerPalette(
    val isLight: Boolean = false,
    val bg: Color = Color(0xFF000000),
    val surface: Color = Color(0xFF14161A),
    val surfaceRaised: Color = Color(0xFF1F2229),
    val surfacePressed: Color = Color(0xFF2A2E37),
    val hairline: Color = Color(0x1AFFFFFF),
    val label: Color = Color(0xFFF8FAFC),
    val labelSecondary: Color = Color(0xFFA6B0C3),
    val labelMuted: Color = Color(0xFF6E7789),
    val accent: Color = AccentPreset.LIME.color,
    val accentText: Color = AccentPreset.LIME.color,
    val onAccent: Color = Color(0xFF0C0E12),
    val accentSoft: Color = Color(0x26A3E635),
    val warning: Color = Color(0xFFFBBF24),
    val danger: Color = Color(0xFFFF5A5F),
    val success: Color = Color(0xFF34D399)
)

private val LocalPalette = staticCompositionLocalOf { TrackerPalette() }

object TrackerTheme {
    val colors: TrackerPalette
        @Composable get() = LocalPalette.current
}

@Composable
fun PhysicalTrackerTheme(
    accentKey: String = "lime",
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isLight = themeMode.resolveIsLight(systemDark)
    val preset = AccentPreset.fromKey(accentKey)
    val accent = preset.color
    val onAccent = if (accent.luminance() > 0.35f) Color(0xFF0C0E12) else Color.White

    val palette = if (isLight) {
        TrackerPalette(
            isLight = true,
            bg = Color(0xFFF4F6F8),
            surface = Color(0xFFFFFFFF),
            surfaceRaised = Color(0xFFEAEEF3),
            surfacePressed = Color(0xFFDCE2EA),
            hairline = Color(0x1A0F172A),
            label = Color(0xFF0F172A),
            labelSecondary = Color(0xFF475569),
            labelMuted = Color(0xFF64748B),
            accent = accent,
            accentText = preset.lightTextColor,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.22f),
            warning = Color(0xFFD97706),
            danger = Color(0xFFDC2626),
            success = Color(0xFF059669)
        )
    } else {
        TrackerPalette(
            isLight = false,
            accent = accent,
            accentText = accent,
            onAccent = onAccent,
            accentSoft = accent.copy(alpha = 0.16f)
        )
    }

    val scheme = if (isLight) {
        lightColorScheme(
            primary = palette.accentText,
            onPrimary = Color.White,
            background = palette.bg,
            onBackground = palette.label,
            surface = palette.surface,
            onSurface = palette.label,
            surfaceVariant = palette.surfaceRaised,
            onSurfaceVariant = palette.labelSecondary,
            error = palette.danger,
            outline = palette.hairline
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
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
            fontSize = 48.sp,
            lineHeight = 52.sp,
            letterSpacing = (-0.035).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.025).sp
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 25.sp,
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

    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = type) {
            Surface(color = palette.bg, contentColor = palette.label, content = content)
        }
    }
}
