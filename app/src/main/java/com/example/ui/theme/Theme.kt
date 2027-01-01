package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ZiaraxThemeMode

@Immutable
data class ZiaraxPalette(
    val bgMain: Color,
    val bgSurface: Color,
    val bgSurfaceHover: Color,
    val bgCard: Color,
    val bgComposer: Color,
    val userBubble: Color,
    val textUserBubble: Color,
    val bgThink: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentText: Color,
    val codeBg: Color,
    val codeHeader: Color,
    val codeText: Color,
    val isLight: Boolean,
)

private val LightPalette = ZiaraxPalette(
    bgMain = LightBgMain,
    bgSurface = LightBgSurface,
    bgSurfaceHover = LightBgSurfaceHover,
    bgCard = LightBgCard,
    bgComposer = LightBgComposer,
    userBubble = LightUserBubble,
    textUserBubble = LightTextUserBubble,
    bgThink = LightBgThink,
    border = LightBorder,
    borderStrong = LightBorderStrong,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    accent = ZiaraxPink,
    accentSoft = LightAccentSoft,
    accentText = LightAccentText,
    codeBg = LightCodeBg,
    codeHeader = LightCodeHeader,
    codeText = LightCodeText,
    isLight = true,
)

private val DarkPalette = ZiaraxPalette(
    bgMain = DarkBgMain,
    bgSurface = DarkBgSurface,
    bgSurfaceHover = DarkBgSurfaceHover,
    bgCard = DarkBgCard,
    bgComposer = DarkBgComposer,
    userBubble = DarkUserBubble,
    textUserBubble = DarkTextUserBubble,
    bgThink = DarkBgThink,
    border = DarkBorder,
    borderStrong = DarkBorderStrong,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    accent = ZiaraxPink,
    accentSoft = DarkAccentSoft,
    accentText = DarkAccentText,
    codeBg = DarkCodeBg,
    codeHeader = DarkCodeHeader,
    codeText = DarkCodeText,
    isLight = false,
)

private val GoldPalette = ZiaraxPalette(
    bgMain = GoldBgMain,
    bgSurface = GoldBgSurface,
    bgSurfaceHover = GoldBgSurfaceHover,
    bgCard = GoldBgCard,
    bgComposer = GoldBgComposer,
    userBubble = GoldUserBubble,
    textUserBubble = GoldTextUserBubble,
    bgThink = GoldBgThink,
    border = GoldBorder,
    borderStrong = GoldBorderStrong,
    textPrimary = GoldTextPrimary,
    textSecondary = GoldTextSecondary,
    textMuted = GoldTextMuted,
    accent = GoldAccent,
    accentSoft = GoldAccentSoft,
    accentText = GoldAccentText,
    codeBg = GoldCodeBg,
    codeHeader = GoldCodeHeader,
    codeText = GoldCodeText,
    isLight = false,
)

val LocalZiaraxPalette = staticCompositionLocalOf { LightPalette }

object ZiaraxTheme {
    val palette: ZiaraxPalette
        @Composable get() = LocalZiaraxPalette.current
}

private val ZiaraxLightColorScheme = lightColorScheme(
    primary = ZiaraxPink,
    onPrimary = Color.White,
    primaryContainer = LightAccentSoft,
    onPrimaryContainer = LightAccentText,
    secondary = ZiaraxViolet,
    onSecondary = Color.White,
    background = LightBgMain,
    onBackground = LightTextPrimary,
    surface = LightBgCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightBgSurface,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorderStrong,
)

private val ZiaraxDarkColorScheme = darkColorScheme(
    primary = ZiaraxPink,
    onPrimary = Color.White,
    primaryContainer = DarkAccentSoft,
    onPrimaryContainer = DarkAccentText,
    secondary = ZiaraxCyan,
    onSecondary = Color.Black,
    background = DarkBgMain,
    onBackground = DarkTextPrimary,
    surface = DarkBgCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkBgSurface,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorderStrong,
)

private val ZiaraxGoldColorScheme = darkColorScheme(
    primary = GoldAccent,
    onPrimary = Color(0xFF111111),
    primaryContainer = GoldAccentSoft,
    onPrimaryContainer = GoldAccentText,
    secondary = Color(0xFFFFD166),
    onSecondary = Color(0xFF111111),
    background = GoldBgMain,
    onBackground = GoldTextPrimary,
    surface = GoldBgCard,
    onSurface = GoldTextPrimary,
    surfaceVariant = GoldBgSurface,
    onSurfaceVariant = GoldTextSecondary,
    outline = GoldBorder,
    outlineVariant = GoldBorderStrong,
)

private val ZiaraxShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZiaraxAppTheme(
    themeMode: ZiaraxThemeMode = ZiaraxThemeMode.LIGHT,
    content: @Composable () -> Unit,
) {
    val palette = when (themeMode) {
        ZiaraxThemeMode.LIGHT -> LightPalette
        ZiaraxThemeMode.DARK -> DarkPalette
        ZiaraxThemeMode.GOLD -> GoldPalette
    }
    val colorScheme = when (themeMode) {
        ZiaraxThemeMode.LIGHT -> ZiaraxLightColorScheme
        ZiaraxThemeMode.DARK -> ZiaraxDarkColorScheme
        ZiaraxThemeMode.GOLD -> ZiaraxGoldColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = palette.isLight
                    isAppearanceLightNavigationBars = palette.isLight
                }
            }
        }
    }

    CompositionLocalProvider(LocalZiaraxPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ZiaraxShapes,
            content = content,
        )
    }
}
