package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.model.AppLanguage
import com.example.model.AuraAccentTheme
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor

@Immutable
data class LiquidGlassTokens(
    val glassOpacity: Float,
    val glassBlurBoost: Boolean,
    val primaryText: Color,
    val secondaryText: Color,
    val cardFillAlpha: Float,
    val borderTopAlpha: Float,
    val borderBottomAlpha: Float,
    val accentTheme: AuraAccentTheme = AuraAccentTheme.SKY_TEAL,
    val accentPrimary: Color = LiquidGlassPalette.AccentSky,
    val accentSecondary: Color = LiquidGlassPalette.AccentTeal,
    val accentTertiary: Color = LiquidGlassPalette.OrbIndigo,
    val canvasTop: Color = LiquidGlassPalette.DarkCanvasTop,
    val canvasMid: Color = LiquidGlassPalette.DarkCanvasMid,
    val canvasBottom: Color = LiquidGlassPalette.DarkCanvasBottom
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

@Composable
fun ScreenTheme(
    language: AppLanguage = AppLanguage.ARABIC,
    glassOpacity: Float = 0.20f,
    glassBlurBoost: Boolean = true,
    accentTheme: AuraAccentTheme = AuraAccentTheme.SKY_TEAL,
    content: @Composable () -> Unit
) {
    val clampedOpacity = glassOpacity.coerceIn(0.04f, 0.90f)

    val tokens = remember(clampedOpacity, glassBlurBoost, accentTheme) {
        val t = ((clampedOpacity - 0.04f) / 0.86f).coerceIn(0f, 1f)
        LiquidGlassTokens(
            glassOpacity = clampedOpacity,
            glassBlurBoost = glassBlurBoost,
            primaryText = Color(0xFFF8FAFC),
            secondaryText = Color(0xFFB5CAE0),
            cardFillAlpha = clampedOpacity,
            borderTopAlpha = (0.68f - t * 0.42f).coerceIn(0.24f, 0.70f),
            borderBottomAlpha = (0.26f - t * 0.16f).coerceIn(0.08f, 0.26f),
            accentTheme = accentTheme,
            accentPrimary = Color(accentTheme.primaryHex),
            accentSecondary = Color(accentTheme.secondaryHex),
            accentTertiary = Color(accentTheme.tertiaryHex),
            canvasTop = Color(accentTheme.canvasTopHex),
            canvasMid = Color(accentTheme.canvasMidHex),
            canvasBottom = Color(accentTheme.canvasBottomHex)
        )
    }

    val colorScheme = remember(accentTheme) {
        darkColorScheme(
            primary = tokens.accentPrimary,
            onPrimary = LiquidGlassPalette.DarkOnCta,
            secondary = tokens.accentSecondary,
            onSecondary = LiquidGlassPalette.DarkOnCta,
            tertiary = tokens.accentTertiary,
            background = tokens.canvasTop,
            surface = tokens.canvasMid,
            onBackground = Color(0xFFF8FAFC),
            onSurface = Color(0xFFF8FAFC),
            error = LiquidGlassPalette.RecordRed
        )
    }

    val layoutDirection = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = remember(language) { stringsFor(language) }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalLiquidGlass provides tokens,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScreenTypography,
            content = content
        )
    }
}
