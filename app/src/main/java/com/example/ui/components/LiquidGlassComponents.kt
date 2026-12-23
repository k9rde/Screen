package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CursorSizeOption
import com.example.model.CursorStyle
import com.example.model.MainTab
import com.example.model.RecordedVideo
import com.example.model.RecordingStatus
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AmbientAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val boost = if (glass.glassBlurBoost) 1f else 0.55f

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height

                val bgBrush = Brush.verticalGradient(
                    colors = listOf(
                        glass.canvasTop,
                        glass.canvasMid,
                        glass.canvasBottom
                    )
                )

                val orb1Center = Offset(w * 0.16f, h * 0.12f)
                val orb1Radius = w * 0.85f
                val orb1Brush = Brush.radialGradient(
                    colors = listOf(
                        glass.accentPrimary.copy(alpha = 0.50f * boost),
                        glass.accentPrimary.copy(alpha = 0.18f * boost),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = orb1Radius
                )

                val orb2Center = Offset(w * 0.86f, h * 0.34f)
                val orb2Radius = w * 0.78f
                val orb2Brush = Brush.radialGradient(
                    colors = listOf(
                        glass.accentSecondary.copy(alpha = 0.44f * boost),
                        glass.accentSecondary.copy(alpha = 0.16f * boost),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = orb2Radius
                )

                val orb3Center = Offset(w * 0.20f, h * 0.62f)
                val orb3Radius = w * 0.76f
                val orb3Brush = Brush.radialGradient(
                    colors = listOf(
                        glass.accentTertiary.copy(alpha = 0.40f * boost),
                        glass.accentPrimary.copy(alpha = 0.14f * boost),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = orb3Radius
                )

                val orb4Center = Offset(w * 0.72f, h * 0.88f)
                val orb4Radius = w * 0.72f
                val orb4Brush = Brush.radialGradient(
                    colors = listOf(
                        glass.accentPrimary.copy(alpha = 0.42f * boost),
                        glass.accentSecondary.copy(alpha = 0.18f * boost),
                        Color.Transparent
                    ),
                    center = orb4Center,
                    radius = orb4Radius
                )

                val wave1 = Path().apply {
                    moveTo(-w * 0.1f, h * 0.24f)
                    cubicTo(w * 0.25f, h * 0.08f, w * 0.65f, h * 0.40f, w * 1.1f, h * 0.22f)
                    lineTo(w * 1.1f, h * 0.36f)
                    cubicTo(w * 0.65f, h * 0.54f, w * 0.25f, h * 0.20f, -w * 0.1f, h * 0.38f)
                    close()
                }
                val wave1Brush = Brush.linearGradient(
                    colors = listOf(
                        glass.accentPrimary.copy(alpha = 0.22f * boost),
                        glass.accentSecondary.copy(alpha = 0.28f * boost),
                        glass.accentTertiary.copy(alpha = 0.16f * boost)
                    ),
                    start = Offset(0f, h * 0.14f),
                    end = Offset(w, h * 0.44f)
                )
                val crest1 = Path().apply {
                    moveTo(-w * 0.1f, h * 0.24f)
                    cubicTo(w * 0.25f, h * 0.08f, w * 0.65f, h * 0.40f, w * 1.1f, h * 0.22f)
                }
                val crest1Brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.34f * boost),
                        glass.accentSecondary.copy(alpha = 0.42f * boost),
                        Color.Transparent
                    )
                )

                val wave2 = Path().apply {
                    moveTo(-w * 0.1f, h * 0.68f)
                    cubicTo(w * 0.32f, h * 0.84f, w * 0.68f, h * 0.48f, w * 1.1f, h * 0.72f)
                    lineTo(w * 1.1f, h * 0.86f)
                    cubicTo(w * 0.68f, h * 0.62f, w * 0.32f, h * 0.96f, -w * 0.1f, h * 0.80f)
                    close()
                }
                val wave2Brush = Brush.linearGradient(
                    colors = listOf(
                        glass.accentTertiary.copy(alpha = 0.24f * boost),
                        glass.accentPrimary.copy(alpha = 0.22f * boost),
                        glass.accentSecondary.copy(alpha = 0.26f * boost)
                    ),
                    start = Offset(0f, h * 0.52f),
                    end = Offset(w, h * 0.88f)
                )
                val crest2 = Path().apply {
                    moveTo(-w * 0.1f, h * 0.68f)
                    cubicTo(w * 0.32f, h * 0.84f, w * 0.68f, h * 0.48f, w * 1.1f, h * 0.72f)
                }
                val crest2Brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        glass.accentTertiary.copy(alpha = 0.44f * boost),
                        glass.accentPrimary.copy(alpha = 0.40f * boost),
                        Color.Transparent
                    )
                )

                val stroke1 = Stroke(width = 2.6f * density, cap = StrokeCap.Round)
                val stroke2 = Stroke(width = 2.4f * density, cap = StrokeCap.Round)

                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawCircle(brush = orb1Brush, center = orb1Center, radius = orb1Radius)
                    drawCircle(brush = orb2Brush, center = orb2Center, radius = orb2Radius)
                    drawCircle(brush = orb3Brush, center = orb3Center, radius = orb3Radius)
                    drawCircle(brush = orb4Brush, center = orb4Center, radius = orb4Radius)
                    drawPath(path = wave1, brush = wave1Brush)
                    drawPath(path = crest1, brush = crest1Brush, style = stroke1)
                    drawPath(path = wave2, brush = wave2Brush)
                    drawPath(path = crest2, brush = crest2Brush, style = stroke2)
                }
            }
    ) {
        content()
    }
}

/**
 * Authentic iOS 26 Liquid Glass Optical Surface:
 * Ultra-translucent crystal pane with smooth opacity slider interpolation,
 * bright top-left specular rim refraction, and bottom-edge lens bounce.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val t = ((glass.cardFillAlpha - 0.04f) / 0.86f).coerceIn(0f, 1f)
    val specularTint = accentTint ?: glass.accentPrimary
    val tiltState = LocalGyroTilt.current

    val topFill = remember(accentTint, t) {
        if (accentTint != null) {
            lerp(accentTint, Color(0xFF07182B), t * 0.88f)
                .copy(alpha = (0.06f + t * 0.88f).coerceIn(0.05f, 0.94f))
        } else {
            lerp(Color(0xFF38BDF8), Color(0xFF071626), t)
                .copy(alpha = (0.04f + t * 0.91f).coerceIn(0.03f, 0.95f))
        }
    }

    val bottomFill = remember(accentTint, t) {
        if (accentTint != null) {
            lerp(accentTint, Color(0xFF040D1A), t * 0.92f)
                .copy(alpha = (0.03f + t * 0.89f).coerceIn(0.02f, 0.92f))
        } else {
            lerp(Color(0xFF2DD4BF), Color(0xFF040C17), t)
                .copy(alpha = (0.02f + t * 0.91f).coerceIn(0.015f, 0.93f))
        }
    }

    val topSheenAlpha = (0.24f * (1f - t * 0.82f)).coerceIn(0.04f, 0.24f)
    val bottomBounceAlpha = (0.16f * (1f - t * 0.80f)).coerceIn(0.03f, 0.16f)
    val borderWidth = (1.35f - t * 0.40f).dp
    val borderTopAlpha = glass.borderTopAlpha
    val borderBottomAlpha = glass.borderBottomAlpha

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = specularTint.copy(alpha = 0.24f)),
            onClick = onClick
        )
    } else Modifier

    val shadowMod = if (t > 0.65f) {
        val sT = ((t - 0.65f) / 0.35f).coerceIn(0f, 1f)
        Modifier.shadow(
            elevation = (8f * sT).dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.45f * sT),
            spotColor = specularTint.copy(alpha = 0.20f * sT)
        )
    } else Modifier

    Column(
        modifier = modifier
            .then(shadowMod)
            .clip(shape)
            .drawWithCache {
                val rPx = cornerRadius.toPx()
                val cr = androidx.compose.ui.geometry.CornerRadius(rPx, rPx)
                val fillBrush = Brush.verticalGradient(listOf(topFill, bottomFill))
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = topSheenAlpha), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.28f
                )
                val bounceBrush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, specularTint.copy(alpha = bottomBounceAlpha)),
                    startY = size.height * 0.72f,
                    endY = size.height
                )
                val borderStroke = Stroke(width = borderWidth.toPx())
                val staticBorderBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = borderTopAlpha),
                        specularTint.copy(alpha = borderTopAlpha * 0.78f),
                        Color.White.copy(alpha = borderBottomAlpha)
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )

                onDrawWithContent {
                    drawRect(brush = fillBrush)
                    drawContent()
                    drawRect(brush = sheenBrush)
                    drawRect(brush = bounceBrush)
                    val tilt = tiltState.value
                    val borderBrush = if (tilt == Offset.Zero) {
                        staticBorderBrush
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = borderTopAlpha),
                                specularTint.copy(alpha = borderTopAlpha * 0.85f),
                                Color.White.copy(alpha = borderBottomAlpha)
                            ),
                            start = Offset(tilt.x * 220f, tilt.y * 160f),
                            end = Offset(size.width + tilt.x * 220f, size.height + tilt.y * 160f)
                        )
                    }
                    drawRoundRect(brush = borderBrush, cornerRadius = cr, style = borderStroke)
                }
            }
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Iconic frosted squircle badge for icons across Settings & Dashboard cards.
 */
@Composable
fun GlassIconBadge(
    icon: ImageVector,
    tint: Color = LiquidGlassPalette.AccentSky,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    val shape = remember { RoundedCornerShape(12.dp) }
    val fillBrush = remember(tint) {
        Brush.linearGradient(
            listOf(
                tint.copy(alpha = 0.16f),
                tint.copy(alpha = 0.06f)
            )
        )
    }
    val borderBrush = remember(tint) {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.24f), tint.copy(alpha = 0.28f))
        )
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(fillBrush)
            .border(
                width = 0.9.dp,
                brush = borderBrush,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
fun CyanTealCtaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 20.dp,
    content: @Composable RowScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val gradient = remember(enabled, glass.accentPrimary, glass.accentSecondary) {
        Brush.linearGradient(
            colors = if (enabled) {
                listOf(glass.accentPrimary, glass.accentSecondary)
            } else {
                listOf(Color(0xFF334155), Color(0xFF475569))
            }
        )
    }
    val borderColor = remember { Color.White.copy(alpha = 0.38f) }

    Row(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 16.dp else 0.dp,
                shape = shape,
                ambientColor = glass.accentPrimary.copy(alpha = 0.45f),
                spotColor = glass.accentSecondary.copy(alpha = 0.60f)
            )
            .clip(shape)
            .drawWithCache {
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.5f
                )
                onDrawWithContent {
                    drawRect(brush = gradient)
                    drawContent()
                    if (enabled) {
                        drawRect(brush = sheenBrush)
                    }
                }
            }
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun GlowingCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    glowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = glowColor.copy(alpha = 0.45f),
                spotColor = glowColor.copy(alpha = 0.62f)
            )
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(glowColor.copy(alpha = 0.18f), glowColor.copy(alpha = 0.08f))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), glowColor.copy(alpha = 0.42f))),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = glowColor,
            modifier = Modifier.size(size * 0.48f)
        )
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 3.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy),
        label = "switch_thumb"
    )
    val trackShape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(56.dp)
            .height(32.dp)
            .shadow(
                elevation = if (checked) 12.dp else 2.dp,
                shape = trackShape,
                ambientColor = LiquidGlassPalette.AccentMint.copy(alpha = 0.45f),
                spotColor = LiquidGlassPalette.AccentSky.copy(alpha = 0.55f)
            )
            .clip(trackShape)
            .background(
                if (checked) {
                    Brush.linearGradient(listOf(LiquidGlassPalette.AccentSky, LiquidGlassPalette.AccentTeal))
                } else {
                    Brush.linearGradient(listOf(Color(0xFF1A324D), Color(0xFF0E2036)))
                }
            )
            .border(
                1.dp,
                if (checked) Color.White.copy(alpha = 0.55f) else Color(0xFF38BDF8).copy(alpha = 0.24f),
                trackShape
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 3.dp)
            ) {
                // Dark-mode iOS 26 elongated pearl-glass pill thumb
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .width(29.dp)
                        .height(24.dp)
                        .shadow(4.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFFE2E8F0),
                                    Color(0xFFCBD5E1)
                                )
                            )
                        )
                        .border(0.9.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(50))
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = Color(0xFFE2E8F0),
            activeTrackColor = LiquidGlassPalette.AccentSky,
            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
        ),
        thumb = {
            // Dark-mode iOS 26 elongated pearl-glass pill slider thumb
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(22.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(50),
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = LiquidGlassPalette.AccentSky.copy(alpha = 0.40f)
                    )
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFE2E8F0),
                                Color(0xFF94A3B8)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(50))
            )
        }
    )
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(50),
    selected: Boolean = false,
    accentColor: Color = LiquidGlassPalette.AccentSky,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val t = ((glass.cardFillAlpha - 0.04f) / 0.86f).coerceIn(0f, 1f)
    val fillBrush = remember(selected, accentColor, t) {
        if (selected) {
            Brush.verticalGradient(
                listOf(
                    lerp(accentColor, Color(0xFF0E2B47), 0.35f + t * 0.40f).copy(alpha = (0.28f + t * 0.58f).coerceIn(0.28f, 0.86f)),
                    accentColor.copy(alpha = (0.14f + t * 0.30f).coerceIn(0.14f, 0.46f))
                )
            )
        } else {
            val pillTop = lerp(Color(0xFF1F4B73), Color(0xFF081829), t)
            val pillBottom = lerp(Color(0xFF113554), Color(0xFF040C17), t)
            Brush.verticalGradient(
                listOf(
                    pillTop.copy(alpha = (0.05f + t * 0.85f).coerceIn(0.05f, 0.90f)),
                    pillBottom.copy(alpha = (0.02f + t * 0.86f).coerceIn(0.02f, 0.88f))
                )
            )
        }
    }

    val borderBrush = remember(selected, accentColor, t, glass.borderTopAlpha, glass.borderBottomAlpha) {
        if (selected) {
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = (0.72f - t * 0.32f).coerceIn(0.38f, 0.72f)), accentColor.copy(alpha = 0.75f))
            )
        } else {
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = glass.borderTopAlpha * 0.88f), Color.White.copy(alpha = glass.borderBottomAlpha))
            )
        }
    }

    val clickableMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White.copy(alpha = 0.16f)),
                onClick = onClick
            )
    } else Modifier

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(1.dp, borderBrush, shape)
            .then(clickableMod),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * iOS 26 Continuous Translucent Capsule Segmented Control.
 * Houses options inside an outer glass track with raised optical crystal pills for the active option.
 */
@Composable
fun <T> LiquidGlassSegmentedBar(
    items: List<T>,
    selectedItem: T,
    onSelect: (T) -> Unit,
    labelProvider: (T) -> String,
    modifier: Modifier = Modifier,
    badgeCountProvider: ((T) -> Int)? = null,
    testTagPrefix: String = "segmented"
) {
    val glass = LocalLiquidGlass.current
    val t = ((glass.cardFillAlpha - 0.04f) / 0.86f).coerceIn(0f, 1f)
    val pillShape = remember { RoundedCornerShape(50) }
    val trackFillBrush = remember(t) {
        val trackTop = lerp(Color(0xFF1A4266), Color(0xFF071626), t)
        val trackBottom = lerp(Color(0xFF0F2D4A), Color(0xFF040C17), t)
        Brush.verticalGradient(
            listOf(
                trackTop.copy(alpha = (0.06f + t * 0.84f).coerceIn(0.06f, 0.90f)),
                trackBottom.copy(alpha = (0.03f + t * 0.86f).coerceIn(0.03f, 0.89f))
            )
        )
    }
    val trackBorderBrush = remember(glass.borderTopAlpha) {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = glass.borderTopAlpha * 0.86f), LiquidGlassPalette.AccentSky.copy(alpha = 0.24f))
        )
    }
    val activeBrush = remember(t) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF1F4F75).copy(alpha = (0.30f + t * 0.60f).coerceIn(0.28f, 0.90f)),
                LiquidGlassPalette.AccentTeal.copy(alpha = (0.16f + t * 0.24f).coerceIn(0.16f, 0.42f))
            )
        )
    }
    val activeBorderBrush = remember(t) {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = (0.72f - t * 0.30f).coerceIn(0.38f, 0.72f)), LiquidGlassPalette.AccentTeal.copy(alpha = 0.56f))
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(trackFillBrush)
            .border(1.dp, trackBorderBrush, pillShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, item ->
            val selected = item == selectedItem
            val count = badgeCountProvider?.invoke(item) ?: 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(42.dp)
                    .clip(pillShape)
                    .then(if (selected) Modifier.background(activeBrush) else Modifier)
                    .then(if (selected) Modifier.border(1.dp, activeBorderBrush, pillShape) else Modifier)
                    .clickable { onSelect(item) }
                    .testTag("${testTagPrefix}_$idx"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = labelProvider(item),
                        color = if (selected) Color.White else glass.secondaryText,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (count > 0) {
                        BidiLtrText(
                            text = "$count",
                            color = if (selected) Color.White else LiquidGlassPalette.AccentSky,
                            style = TabularNumberStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LiquidGlassPalette.AccentSky,
                        LiquidGlassPalette.AccentTeal
                    )
                )
            )
            .border(0.8.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Diamond,
            contentDescription = "PRO",
            tint = LiquidGlassPalette.DarkOnCta,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = "PRO",
            color = LiquidGlassPalette.DarkOnCta,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun BidiLtrText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalLiquidGlass.current.primaryText,
    style: TextStyle = TabularNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    maxLines: Int = 1
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = style,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp
) {
    val glass = LocalLiquidGlass.current
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )
    val base = Color(0xFF0A1220).copy(alpha = 0.84f)
    val highlight = LiquidGlassPalette.AccentSky.copy(alpha = 0.14f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(shift, 0f),
                    end = Offset(shift + 320f, 220f)
                )
            )
            .border(1.dp, Color.White.copy(alpha = glass.borderBottomAlpha), RoundedCornerShape(cornerRadius))
    )
}

@Composable
fun GlassEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = 24.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .shadow(16.dp, CircleShape, spotColor = LiquidGlassPalette.AccentSky.copy(alpha = 0.45f))
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                LiquidGlassPalette.AccentSky.copy(alpha = 0.18f),
                                LiquidGlassPalette.AccentTeal.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = LiquidGlassPalette.AccentSky,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                color = glass.primaryText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                color = glass.secondaryText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            CyanTealCtaButton(
                onClick = onCtaClick,
                cornerRadius = 20.dp,
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_state_cta_button")
            ) {
                Text(
                    text = ctaLabel,
                    color = LiquidGlassPalette.DarkOnCta,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

/**
 * iOS 26 Floating Liquid Glass Capsule Dock with luminous crystal active pill and optical Record Orb.
 */
@Composable
fun GlassBottomNavigationBar(
    selectedTab: MainTab,
    recordingStatus: RecordingStatus,
    onSelectTab: (MainTab) -> Unit,
    onCenterRecordClick: () -> Unit,
    audioLevel: Float = 0f,
    audioRingEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val isRecording = recordingStatus is RecordingStatus.Recording
    val isReplay = recordingStatus is RecordingStatus.ReplayActive
    val isBusy = recordingStatus is RecordingStatus.Countdown || recordingStatus is RecordingStatus.Saving

    val dockT = ((glass.cardFillAlpha - 0.04f) / 0.86f).coerceIn(0f, 1f)
    val dockShape = remember { RoundedCornerShape(34.dp) }
    val dockFillBrush = remember(dockT) {
        val dockTop = lerp(Color(0xFF1E4970), Color(0xFF061322), dockT)
        val dockBottom = lerp(Color(0xFF103252), Color(0xFF030A14), dockT)
        Brush.verticalGradient(
            listOf(
                dockTop.copy(alpha = (0.06f + dockT * 0.88f).coerceIn(0.06f, 0.94f)),
                dockBottom.copy(alpha = (0.03f + dockT * 0.90f).coerceIn(0.03f, 0.93f))
            )
        )
    }
    val dockBorderBrush = remember(dockT) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = (0.66f - dockT * 0.38f).coerceIn(0.26f, 0.68f)),
                LiquidGlassPalette.AccentSky.copy(alpha = (0.48f - dockT * 0.20f).coerceIn(0.26f, 0.48f)),
                LiquidGlassPalette.AccentTeal.copy(alpha = (0.34f - dockT * 0.16f).coerceIn(0.16f, 0.36f))
            )
        )
    }
    val dockSheenAlpha = (0.26f * (1f - dockT * 0.78f)).coerceIn(0.05f, 0.26f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val dockShadowMod = if (dockT > 0.60f) {
            val sT = ((dockT - 0.60f) / 0.40f).coerceIn(0f, 1f)
            Modifier.shadow(
                elevation = (12f * sT).dp,
                shape = dockShape,
                ambientColor = Color.Black.copy(alpha = 0.55f * sT),
                spotColor = LiquidGlassPalette.AccentSky.copy(alpha = 0.26f * sT)
            )
        } else Modifier

        Row(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .height(66.dp)
                .then(dockShadowMod)
                .clip(dockShape)
                .drawWithCache {
                    val sheenBrush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = dockSheenAlpha), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.38f
                    )
                    onDrawWithContent {
                        drawRect(brush = dockFillBrush)
                        drawContent()
                        drawRect(brush = sheenBrush)
                    }
                }
                .border(1.15.dp, dockBorderBrush, dockShape)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavTabItem(
                label = MainTab.VIDEOS.label(strings.language),
                icon = Icons.Rounded.VideoLibrary,
                selected = selectedTab == MainTab.VIDEOS,
                onClick = { onSelectTab(MainTab.VIDEOS) },
                testTag = "nav_videos",
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(82.dp))

            BottomNavTabItem(
                label = MainTab.SETTINGS.label(strings.language),
                icon = Icons.Rounded.Settings,
                selected = selectedTab == MainTab.SETTINGS,
                onClick = { onSelectTab(MainTab.SETTINGS) },
                testTag = "nav_settings",
                modifier = Modifier.weight(1f)
            )
        }

        // Orbital Double-Ring Crystal Liquid Glass Center Record / Stop Button
        val centerScale by animateFloatAsState(
            targetValue = if (isRecording || isReplay) 1.07f else 1.0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "center_btn_scale"
        )
        val centerBrush = when {
            isRecording || isReplay -> Brush.linearGradient(
                listOf(LiquidGlassPalette.RecordRed, LiquidGlassPalette.RecordRedGlow)
            )
            else -> Brush.linearGradient(
                listOf(Color(0xFF7CE2FF), LiquidGlassPalette.AccentBlue)
            )
        }
        val glowSpot = if (isRecording || isReplay) LiquidGlassPalette.RecordRed else glass.accentPrimary

        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(84.dp),
            contentAlignment = Alignment.Center
        ) {
            LiveAudioVisualizerRing(
                audioLevel = audioLevel,
                active = audioRingEnabled && (isRecording || isReplay),
                size = 78.dp
            )
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .graphicsLayer {
                        scaleX = centerScale
                    scaleY = centerScale
                }
                .clip(CircleShape)
                .background(Color(0xFF0E253D).copy(alpha = (0.18f + dockT * 0.72f).coerceIn(0.18f, 0.90f)))
                .border(
                    1.15.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = (0.72f - dockT * 0.34f).coerceIn(0.36f, 0.72f)),
                            glowSpot.copy(alpha = 0.58f)
                        )
                    ),
                    CircleShape
                )
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = 16.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.50f),
                        spotColor = glowSpot.copy(alpha = 0.75f)
                    )
                    .clip(CircleShape)
                    .background(centerBrush)
                    .border(1.5.dp, Color.White.copy(alpha = 0.58f), CircleShape)
                    .clickable(enabled = !isBusy, onClick = onCenterRecordClick)
                    .testTag("fab_record_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRecording || isReplay) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                    contentDescription = if (isRecording || isReplay) strings.stopAndSaveAction else strings.startRecordCta,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.95f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tab_scale"
    )

    Row(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(26.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1D4D73).copy(alpha = 0.78f),
                            LiquidGlassPalette.AccentTeal.copy(alpha = 0.28f)
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .then(
                if (selected) Modifier.border(
                    1.dp,
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.52f), LiquidGlassPalette.AccentTeal.copy(alpha = 0.52f))
                    ),
                    RoundedCornerShape(26.dp)
                ) else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color.White else glass.secondaryText,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) Color.White else glass.secondaryText,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DeleteConfirmationDialog(
    video: RecordedVideo?,
    onConfirm: (RecordedVideo) -> Unit,
    onDismiss: () -> Unit
) {
    if (video == null) return
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF010306).copy(alpha = 0.82f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("delete_confirmation_dialog"),
                cornerRadius = 28.dp,
                accentTint = LiquidGlassPalette.RecordRedGlow,
                contentPadding = 22.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassIconBadge(
                        icon = Icons.Rounded.DeleteForever,
                        tint = LiquidGlassPalette.RecordRedGlow,
                        size = 54.dp
                    )
                    Text(
                        text = strings.confirmDeleteTitle,
                        color = glass.primaryText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.confirmDeleteMessage(video.displayName),
                        color = glass.secondaryText,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(strings.cancel, color = glass.primaryText, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .shadow(12.dp, RoundedCornerShape(18.dp), spotColor = LiquidGlassPalette.RecordRed.copy(alpha = 0.55f))
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(LiquidGlassPalette.RecordRed, LiquidGlassPalette.RecordRedGlow)
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
                                .clickable { onConfirm(video) }
                                .testTag("confirm_delete_button"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.confirmDeleteAction,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 120Hz in-app live pointer host. Tracks pointer coordinates on the parent container using
 * [PointerEventPass.Initial] without consuming events, then renders the pointer on a
 * pointer-transparent [Canvas] overlay so all child controls remain 100% interactive.
 */
@Composable
fun InAppCursorHost(
    enabled: Boolean,
    style: CursorStyle,
    sizeOption: CursorSizeOption,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var pointerPos by remember { mutableStateOf<Offset?>(null) }
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(enabled) {
        if (!enabled) {
            pointerPos = null
            isPressed = false
        }
    }

    val trackModifier = if (enabled) {
        Modifier.pointerInput(style, sizeOption) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pointerPos = down.position
                isPressed = true
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change != null) {
                        pointerPos = change.position
                    }
                } while (event.changes.any { it.pressed })
                isPressed = false
            }
        }
    } else Modifier

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(trackModifier)
    ) {
        content()

        val pos = pointerPos
        val reusableArrow = remember { Path() }
        if (enabled && pos != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val s = sizeOption.scaleFactor * density
                val haloAlpha = if (isPressed) 0.42f else 0.24f
                when (style) {
                    CursorStyle.CLASSIC_ARROW -> {
                        drawCircle(
                            color = LiquidGlassPalette.AccentSky.copy(alpha = haloAlpha),
                            radius = (if (isPressed) 20f else 15f) * s,
                            center = Offset(pos.x + 5f * s, pos.y + 7f * s)
                        )
                        reusableArrow.reset()
                        reusableArrow.moveTo(pos.x, pos.y)
                        reusableArrow.lineTo(pos.x, pos.y + 24f * s)
                        reusableArrow.lineTo(pos.x + 6f * s, pos.y + 19f * s)
                        reusableArrow.lineTo(pos.x + 11f * s, pos.y + 28f * s)
                        reusableArrow.lineTo(pos.x + 14.5f * s, pos.y + 26.5f * s)
                        reusableArrow.lineTo(pos.x + 9.5f * s, pos.y + 17.5f * s)
                        reusableArrow.lineTo(pos.x + 17.5f * s, pos.y + 17f * s)
                        reusableArrow.close()
                        drawPath(reusableArrow, color = Color.White)
                        drawPath(
                            reusableArrow,
                            color = LiquidGlassPalette.DarkOnCta,
                            style = Stroke(width = 1.8f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    CursorStyle.NEON_RING -> {
                        drawCircle(
                            color = LiquidGlassPalette.AccentSky.copy(alpha = haloAlpha),
                            radius = (if (isPressed) 23f else 18f) * s,
                            center = pos
                        )
                        drawCircle(
                            color = LiquidGlassPalette.AccentSky,
                            radius = 13f * s,
                            center = pos,
                            style = Stroke(width = 2.8f * s)
                        )
                        drawCircle(
                            color = LiquidGlassPalette.AccentTeal,
                            radius = 4f * s,
                            center = pos
                        )
                    }
                    CursorStyle.LASER_DOT -> {
                        drawCircle(
                            color = LiquidGlassPalette.AccentTeal.copy(alpha = haloAlpha + 0.08f),
                            radius = (if (isPressed) 21f else 16f) * s,
                            center = pos
                        )
                        drawCircle(
                            color = LiquidGlassPalette.AccentSky,
                            radius = 7.5f * s,
                            center = pos
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 7.5f * s,
                            center = pos,
                            style = Stroke(width = 1.8f * s)
                        )
                    }
                }
            }
        }
    }
}

private val CELEBRATION_COLORS = listOf(
    LiquidGlassPalette.AccentSky,
    LiquidGlassPalette.AccentTeal,
    LiquidGlassPalette.ProGoldStart,
    LiquidGlassPalette.RecordRedGlow,
    Color.White
)

@Composable
fun CelebrationParticlesOverlay(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.9f),
        exit = fadeOut(tween(250)) + scaleOut(targetScale = 0.92f),
        modifier = modifier
    ) {
        val transition = rememberInfiniteTransition(label = "particles")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_progress"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.24f
                val alpha = (1f - progress).coerceIn(0f, 1f)
                for (i in 0 until 26) {
                    val angle = (i * (360.0 / 26.0)) * (Math.PI / 180.0)
                    val radius = (40f + progress * 340f) * (0.7f + (i % 4) * 0.14f)
                    val px = cx + (cos(angle) * radius).toFloat()
                    val py = cy + (sin(angle) * radius).toFloat() + (progress * progress * 90f)
                    drawCircle(
                        color = CELEBRATION_COLORS[i % CELEBRATION_COLORS.size].copy(alpha = alpha),
                        radius = (6f + (i % 3) * 3f) * (1f - progress * 0.4f),
                        center = Offset(px, py)
                    )
                }
            }

            if (message != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 74.dp, start = 24.dp, end = 24.dp)
                ) {
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        accentTint = LiquidGlassPalette.AccentTeal,
                        contentPadding = 14.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = LiquidGlassPalette.AccentTeal,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = message,
                                color = LocalLiquidGlass.current.primaryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactDeveloperCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("contact_developer_card"),
        cornerRadius = 24.dp,
        contentPadding = 18.dp
    ) {
        Text(
            text = strings.contactDeveloperTitle,
            color = LiquidGlassPalette.AccentSky,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Enforce explicit Left (WhatsApp) and Right (Instagram) order regardless of RTL/LTR
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    WhatsAppBrandButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/9647746088000"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.testTag("contact_whatsapp_button")
                    )
                    Text(
                        text = "WhatsApp",
                        color = glass.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    InstagramBrandButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://instagram.com/0nusn"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.testTag("contact_instagram_button")
                    )
                    Text(
                        text = "Instagram",
                        color = glass.secondaryText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
