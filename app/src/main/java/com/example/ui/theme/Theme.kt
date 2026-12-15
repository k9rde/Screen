package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.model.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor

data class LiquidGlassTokens(
    val glassOpacity: Float,
    val glassBlurBoost: Boolean,
    val primaryText: Color,
    val secondaryText: Color,
    val cardFillAlpha: Float,
    val borderTopAlpha: Float,
    val borderBottomAlpha: Float
)

val LocalLiquidGlass = staticCompositionLocalOf {
    LiquidGlassTokens(
        glassOpacity = 0.26f,
        glassBlurBoost = true,
        primaryText = Color(0xFFF8FAFC),
        secondaryText = Color(0xFFBBD3EA),
        cardFillAlpha = 0.26f,
        borderTopAlpha = 0.56f,
        borderBottomAlpha = 0.20f
    )
}

private val DarkGlassColorScheme = darkColorScheme(
    primary = LiquidGlassPalette.AccentSky,
    onPrimary = LiquidGlassPalette.DarkOnCta,
    secondary = LiquidGlassPalette.AccentTeal,
    onSecondary = LiquidGlassPalette.DarkOnCta,
    tertiary = LiquidGlassPalette.AccentTeal,
    background = LiquidGlassPalette.DarkCanvasTop,
    surface = Color(0xFF0A1D31),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    error = LiquidGlassPalette.RecordRed
)

@Composable
fun ScreenTheme(
    language: AppLanguage = AppLanguage.ARABIC,
    glassOpacity: Float = 0.26f,
    glassBlurBoost: Boolean = true,
    content: @Composable () -> Unit
) {
    val clampedOpacity = glassOpacity.coerceIn(0.04f, 0.90f)
    val tokens = LiquidGlassTokens(
        glassOpacity = clampedOpacity,
        glassBlurBoost = glassBlurBoost,
        primaryText = Color(0xFFF8FAFC),
        secondaryText = Color(0xFFC3D9F0),
        cardFillAlpha = clampedOpacity,
        borderTopAlpha = (0.46f + (1f - clampedOpacity) * 0.34f).coerceIn(0.38f, 0.84f),
        borderBottomAlpha = (0.16f + clampedOpacity * 0.16f).coerceIn(0.14f, 0.36f)
    )

    val layoutDirection = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalLiquidGlass provides tokens,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = DarkGlassColorScheme,
            typography = ScreenTypography,
            content = content
        )
    }
}
