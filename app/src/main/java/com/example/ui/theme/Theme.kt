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
        glassOpacity = 0.20f,
        glassBlurBoost = true,
        primaryText = Color(0xFFF8FAFC),
        secondaryText = Color(0xFFB5CAE0),
        cardFillAlpha = 0.20f,
        borderTopAlpha = 0.44f,
        borderBottomAlpha = 0.14f
    )
}

private val LiquidGlassColorScheme = darkColorScheme(
    primary = LiquidGlassPalette.AccentSky,
    onPrimary = LiquidGlassPalette.DarkOnCta,
    secondary = LiquidGlassPalette.AccentTeal,
    onSecondary = LiquidGlassPalette.DarkOnCta,
    tertiary = LiquidGlassPalette.OrbElectricBlue,
    background = LiquidGlassPalette.DarkCanvasTop,
    surface = Color(0xFF0A1B2E),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    error = LiquidGlassPalette.RecordRed
)

@Composable
fun ScreenTheme(
    language: AppLanguage = AppLanguage.ARABIC,
    glassOpacity: Float = 0.20f,
    glassBlurBoost: Boolean = true,
    content: @Composable () -> Unit
) {
    val clampedOpacity = glassOpacity.coerceIn(0.04f, 0.90f)
    val t = ((clampedOpacity - 0.04f) / 0.86f).coerceIn(0f, 1f)
    val tokens = LiquidGlassTokens(
        glassOpacity = clampedOpacity,
        glassBlurBoost = glassBlurBoost,
        primaryText = Color(0xFFF8FAFC),
        secondaryText = Color(0xFFB5CAE0),
        cardFillAlpha = clampedOpacity,
        // Crystal-clear liquid glass catches sharper bright rims; dark frosted glass softens to satin
        borderTopAlpha = (0.68f - t * 0.42f).coerceIn(0.24f, 0.70f),
        borderBottomAlpha = (0.26f - t * 0.16f).coerceIn(0.08f, 0.26f)
    )

    val layoutDirection = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalLiquidGlass provides tokens,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = LiquidGlassColorScheme,
            typography = ScreenTypography,
            content = content
        )
    }
}
