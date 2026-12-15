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
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_drift"
    )

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            LiquidGlassPalette.DarkCanvasTop,
            LiquidGlassPalette.DarkCanvasMid,
            LiquidGlassPalette.DarkCanvasBottom
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        if (glass.glassBlurBoost) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val orbAlpha = 0.34f

                // Top-left luminous cyan bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LiquidGlassPalette.OrbSky.copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(w * (0.18f + drift * 0.16f), h * 0.14f),
                        radius = w * 0.78f
                    ),
                    center = Offset(w * (0.18f + drift * 0.16f), h * 0.14f),
                    radius = w * 0.78f
                )

                // Mid-right vibrant teal aurora bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LiquidGlassPalette.OrbTeal.copy(alpha = orbAlpha * 0.92f), Color.Transparent),
                        center = Offset(w * (0.84f - drift * 0.14f), h * 0.44f),
                        radius = w * 0.74f
                    ),
                    center = Offset(w * (0.84f - drift * 0.14f), h * 0.44f),
                    radius = w * 0.74f
                )

                // Central diagonal indigo/cyan ribbon so mid-screen glass cards clearly refract light
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LiquidGlassPalette.OrbDeepCyan.copy(alpha = orbAlpha * 0.68f), Color.Transparent),
                        center = Offset(w * (0.28f + drift * 0.12f), h * 0.66f),
                        radius = w * 0.70f
                    ),
                    center = Offset(w * (0.28f + drift * 0.12f), h * 0.66f),
                    radius = w * 0.70f
                )

                // Lower horizon indigo/cyan bloom behind the floating glass dock
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LiquidGlassPalette.OrbIndigo.copy(alpha = orbAlpha * 0.64f), Color.Transparent),
                        center = Offset(w * (0.56f - drift * 0.10f), h * 0.92f),
                        radius = w * 0.72f
                    ),
                    center = Offset(w * (0.56f - drift * 0.10f), h * 0.92f),
                    radius = w * 0.72f
                )
            }
        }
        content()
    }
}

/**
 * Iconic Multi-Layer Dark Liquid Glass 2.0 Surface with internal diagonal specular sheen
 * and crisp illuminated top-edge rim.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(cornerRadius)
    val t = ((glass.cardFillAlpha - 0.04f) / 0.86f).coerceIn(0f, 1f)

    val topFill = if (accentTint != null) {
        val baseTop = lerp(accentTint, Color(0xFF0E2540), t * 0.42f)
        baseTop.copy(alpha = (0.07f + t * 0.72f).coerceIn(0.07f, 0.80f))
    } else {
        val baseTop = lerp(Color(0xFFBFE9FF), Color(0xFF0E2540), t)
        baseTop.copy(alpha = (0.045f + t * 0.855f).coerceIn(0.045f, 0.90f))
    }

    val bottomFill = if (accentTint != null) {
        val baseBottom = lerp(accentTint.copy(alpha = 1f), Color(0xFF061323), 0.35f + t * 0.55f)
        baseBottom.copy(alpha = (0.04f + t * 0.78f).coerceIn(0.04f, 0.84f))
    } else {
        val baseBottom = lerp(Color(0xFF38BDF8), Color(0xFF061323), t)
        baseBottom.copy(alpha = (0.025f + t * 0.855f).coerceIn(0.025f, 0.88f))
    }

    val specularTint = accentTint ?: LiquidGlassPalette.AccentSky
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = glass.borderTopAlpha * 0.90f),
            specularTint.copy(alpha = glass.borderTopAlpha * 0.64f),
            Color.White.copy(alpha = glass.borderBottomAlpha * 0.82f)
        )
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = LiquidGlassPalette.AccentSky.copy(alpha = 0.35f)),
            onClick = onClick
        )
    } else Modifier

    val shadowElevation = 5.dp + (10.dp * t)
    val topSheenAlpha = (0.16f - t * 0.08f).coerceIn(0.06f, 0.18f)

    Column(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.25f + t * 0.28f),
                spotColor = specularTint.copy(alpha = 0.24f)
            )
            .clip(shape)
            .background(Brush.linearGradient(listOf(topFill, bottomFill)))
            .drawWithContent {
                drawContent()
                // Crisp iOS Liquid Glass specular rim along the top edge
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = topSheenAlpha),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.36f
                    )
                )
            }
            .border(width = 1.1.dp, brush = borderBrush, shape = shape)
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
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        tint.copy(alpha = 0.24f),
                        tint.copy(alpha = 0.09f)
                    )
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.45f), tint.copy(alpha = 0.35f))
                ),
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
    val shape = RoundedCornerShape(cornerRadius)
    val gradient = Brush.linearGradient(
        colors = if (enabled) {
            listOf(LiquidGlassPalette.AccentSky, LiquidGlassPalette.AccentTeal)
        } else {
            listOf(Color(0xFF334155), Color(0xFF475569))
        }
    )

    Row(
        modifier = modifier
            .shadow(
                elevation = if (enabled) 16.dp else 0.dp,
                shape = shape,
                ambientColor = LiquidGlassPalette.AccentSky.copy(alpha = 0.45f),
                spotColor = LiquidGlassPalette.AccentTeal.copy(alpha = 0.60f)
            )
            .clip(shape)
            .background(gradient)
            .drawWithContent {
                drawContent()
                if (enabled) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.5f
                        )
                    )
                }
            }
            .border(1.dp, Color.White.copy(alpha = 0.62f), shape)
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
                    listOf(glowColor.copy(alpha = 0.26f), glowColor.copy(alpha = 0.12f))
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), glowColor.copy(alpha = 0.55f))),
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
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switch_thumb"
    )
    val trackShape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .shadow(
                elevation = if (checked) 10.dp else 0.dp,
                shape = trackShape,
                ambientColor = LiquidGlassPalette.AccentSky.copy(alpha = 0.5f),
                spotColor = LiquidGlassPalette.AccentTeal.copy(alpha = 0.55f)
            )
            .clip(trackShape)
            .background(
                if (checked) {
                    Brush.linearGradient(listOf(LiquidGlassPalette.AccentSky, LiquidGlassPalette.AccentTeal))
                } else {
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.08f)))
                }
            )
            .border(
                1.dp,
                if (checked) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.24f),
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
                Box(
                    modifier = Modifier
                        .offset(x = thumbOffset)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.96f),
                                    Color.White.copy(alpha = 0.72f)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.94f), CircleShape)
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
            thumbColor = Color.White,
            activeTrackColor = LiquidGlassPalette.AccentSky,
            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
        ),
        thumb = {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        ambientColor = LiquidGlassPalette.AccentSky,
                        spotColor = LiquidGlassPalette.AccentTeal
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = 0.95f),
                                LiquidGlassPalette.AccentSky.copy(alpha = 0.60f)
                            )
                        )
                    )
                    .border(1.2.dp, Color.White.copy(alpha = 0.95f), CircleShape)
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
    val fillBrush = if (selected) {
        Brush.linearGradient(
            listOf(
                accentColor.copy(alpha = (0.26f + t * 0.16f).coerceIn(0.24f, 0.44f)),
                LiquidGlassPalette.AccentTeal.copy(alpha = (0.18f + t * 0.16f).coerceIn(0.16f, 0.36f))
            )
        )
    } else {
        val pillTop = lerp(Color(0xFFBFE9FF), Color(0xFF0E2540), t)
        val pillBottom = lerp(Color(0xFF38BDF8), Color(0xFF061323), t)
        Brush.linearGradient(
            listOf(
                pillTop.copy(alpha = (0.05f + t * 0.77f).coerceIn(0.05f, 0.82f)),
                pillBottom.copy(alpha = (0.03f + t * 0.73f).coerceIn(0.03f, 0.76f))
            )
        )
    }

    val borderColor = if (selected) {
        accentColor.copy(alpha = 0.88f)
    } else {
        Color.White.copy(alpha = glass.borderTopAlpha * 0.65f)
    }

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = accentColor.copy(alpha = 0.35f)),
            onClick = onClick
        )
    } else Modifier

    Box(
        modifier = modifier
            .then(
                if (selected) Modifier.shadow(
                    elevation = 10.dp,
                    shape = shape,
                    ambientColor = accentColor.copy(alpha = 0.35f),
                    spotColor = LiquidGlassPalette.AccentTeal.copy(alpha = 0.42f)
                ) else Modifier
            )
            .clip(shape)
            .background(fillBrush)
            .border(1.dp, borderColor, shape)
            .then(clickableMod),
        contentAlignment = Alignment.Center,
        content = content
    )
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
            .border(0.8.dp, Color.White.copy(alpha = 0.60f), RoundedCornerShape(50))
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
    val base = Color(0xFF0E2238).copy(alpha = 0.65f)
    val highlight = LiquidGlassPalette.AccentSky.copy(alpha = 0.24f)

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
                                LiquidGlassPalette.AccentSky.copy(alpha = 0.26f),
                                LiquidGlassPalette.AccentTeal.copy(alpha = 0.14f)
                            )
                        )
                    )
                    .border(1.2.dp, Color.White.copy(alpha = 0.55f), CircleShape),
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
 * Floating Dark Liquid Glass capsule dock with glowing orbital center Record/Stop button.
 */
@Composable
fun GlassBottomNavigationBar(
    selectedTab: MainTab,
    recordingStatus: RecordingStatus,
    onSelectTab: (MainTab) -> Unit,
    onCenterRecordClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val isRecording = recordingStatus is RecordingStatus.Recording
    val isReplay = recordingStatus is RecordingStatus.ReplayActive
    val isBusy = recordingStatus is RecordingStatus.Countdown || recordingStatus is RecordingStatus.Saving

    val dockT = ((glass.cardFillAlpha - 0.04f) / 0.86f).coerceIn(0f, 1f)
    val dockTop = lerp(Color(0xFFBFE9FF), Color(0xFF0F2640), dockT)
    val dockBottom = lerp(Color(0xFF38BDF8), Color(0xFF061323), dockT)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 14.dp + (8.dp * dockT),
                    shape = RoundedCornerShape(32.dp),
                    ambientColor = Color.Black.copy(alpha = 0.35f + dockT * 0.30f),
                    spotColor = LiquidGlassPalette.AccentSky.copy(alpha = 0.28f)
                )
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            dockTop.copy(alpha = (0.14f + dockT * 0.78f).coerceIn(0.14f, 0.94f)),
                            dockBottom.copy(alpha = (0.10f + dockT * 0.82f).coerceIn(0.10f, 0.96f))
                        )
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (0.18f - dockT * 0.08f).coerceIn(0.08f, 0.18f)),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.42f
                        )
                    )
                }
                .border(
                    1.1.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.45f),
                            LiquidGlassPalette.AccentSky.copy(alpha = 0.38f),
                            LiquidGlassPalette.AccentTeal.copy(alpha = 0.45f)
                        )
                    ),
                    RoundedCornerShape(32.dp)
                )
                .padding(horizontal = 10.dp),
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

            Spacer(modifier = Modifier.width(80.dp))

            BottomNavTabItem(
                label = MainTab.SETTINGS.label(strings.language),
                icon = Icons.Rounded.Settings,
                selected = selectedTab == MainTab.SETTINGS,
                onClick = { onSelectTab(MainTab.SETTINGS) },
                testTag = "nav_settings",
                modifier = Modifier.weight(1f)
            )
        }

        // Orbital Double-Ring Center Record / Stop Button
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
                listOf(LiquidGlassPalette.AccentSky, LiquidGlassPalette.AccentTeal)
            )
        }
        val glowSpot = if (isRecording || isReplay) LiquidGlassPalette.RecordRed else LiquidGlassPalette.AccentSky

        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(68.dp)
                .graphicsLayer {
                    scaleX = centerScale
                    scaleY = centerScale
                }
                .clip(CircleShape)
                .background(glowSpot.copy(alpha = 0.22f))
                .border(1.dp, glowSpot.copy(alpha = 0.52f), CircleShape)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = 20.dp,
                        shape = CircleShape,
                        ambientColor = glowSpot.copy(alpha = 0.55f),
                        spotColor = glowSpot.copy(alpha = 0.80f)
                    )
                    .clip(CircleShape)
                    .background(centerBrush)
                    .border(1.8.dp, Color.White.copy(alpha = 0.78f), CircleShape)
                    .clickable(enabled = !isBusy, onClick = onCenterRecordClick)
                    .testTag("fab_record_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRecording || isReplay) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                    contentDescription = if (isRecording || isReplay) strings.stopAndSaveAction else strings.startRecordCta,
                    tint = if (isRecording || isReplay) Color.White else LiquidGlassPalette.DarkOnCta,
                    modifier = Modifier.size(28.dp)
                )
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
            .height(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .background(
                if (selected) {
                    Brush.linearGradient(
                        listOf(
                            LiquidGlassPalette.AccentSky.copy(alpha = 0.26f),
                            LiquidGlassPalette.AccentTeal.copy(alpha = 0.20f)
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .then(
                if (selected) Modifier.border(
                    1.dp,
                    LiquidGlassPalette.AccentSky.copy(alpha = 0.68f),
                    RoundedCornerShape(24.dp)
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
            tint = if (selected) LiquidGlassPalette.AccentSky else glass.secondaryText,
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
                .background(Color(0xFF02060D).copy(alpha = 0.74f))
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
                                .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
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
                        val arrow = Path().apply {
                            moveTo(pos.x, pos.y)
                            lineTo(pos.x, pos.y + 24f * s)
                            lineTo(pos.x + 6f * s, pos.y + 19f * s)
                            lineTo(pos.x + 11f * s, pos.y + 28f * s)
                            lineTo(pos.x + 14.5f * s, pos.y + 26.5f * s)
                            lineTo(pos.x + 9.5f * s, pos.y + 17.5f * s)
                            lineTo(pos.x + 17.5f * s, pos.y + 17f * s)
                            close()
                        }
                        drawPath(arrow, color = Color.White)
                        drawPath(
                            arrow,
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
                val colors = listOf(
                    LiquidGlassPalette.AccentSky,
                    LiquidGlassPalette.AccentTeal,
                    LiquidGlassPalette.ProGoldStart,
                    LiquidGlassPalette.RecordRedGlow,
                    Color.White
                )
                for (i in 0 until 26) {
                    val angle = (i * (360.0 / 26.0)) * (Math.PI / 180.0)
                    val radius = (40f + progress * 340f) * (0.7f + (i % 4) * 0.14f)
                    val px = cx + (cos(angle) * radius).toFloat()
                    val py = cy + (sin(angle) * radius).toFloat() + (progress * progress * 90f)
                    val alpha = (1f - progress).coerceIn(0f, 1f)
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = alpha),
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
