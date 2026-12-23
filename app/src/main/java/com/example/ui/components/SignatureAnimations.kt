package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.abs

/**
 * Zero-recomposition tilt state (-1f..1f) driven by accelerometer only when gyroShimmerEnabled
 * is active. Read ONLY inside draw phase (drawWithContent / graphicsLayer) so cards never recompose.
 */
val LocalGyroTilt = staticCompositionLocalOf<androidx.compose.runtime.State<Offset>> {
    mutableStateOf(Offset.Zero)
}

@Composable
fun GyroShimmerHost(
    enabled: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tiltState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(enabled, lifecycleOwner) {
        if (!enabled) {
            tiltState.value = Offset.Zero
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val displayManager = context.getSystemService(DisplayManager::class.java)
        var lastUpdateMs = 0L
        var smoothX = 0f
        var smoothY = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val e = event ?: return
                val now = System.currentTimeMillis()
                if (now - lastUpdateMs < 50L) return // ~20Hz low-overhead feed read only in draw phase
                lastUpdateMs = now

                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
                val rawX = when (rotation) {
                    Surface.ROTATION_90 -> e.values[1]
                    Surface.ROTATION_270 -> -e.values[1]
                    Surface.ROTATION_180 -> -e.values[0]
                    else -> e.values[0]
                }
                val rawY = when (rotation) {
                    Surface.ROTATION_90 -> -e.values[0]
                    Surface.ROTATION_270 -> e.values[0]
                    Surface.ROTATION_180 -> -e.values[1]
                    else -> e.values[1]
                }

                val targetX = (-rawX / 7.5f).coerceIn(-1f, 1f)
                val targetY = ((rawY - 4.5f) / 7.5f).coerceIn(-1f, 1f)
                smoothX += (targetX - smoothX) * 0.25f
                smoothY += (targetY - smoothY) * 0.25f
                val prev = tiltState.value
                if (abs(smoothX - prev.x) > 0.03f || abs(smoothY - prev.y) > 0.03f) {
                    tiltState.value = Offset(smoothX, smoothY)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && sensor != null) {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                sensorManager?.unregisterListener(listener)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (sensor != null && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager?.unregisterListener(listener)
        }
    }

    CompositionLocalProvider(LocalGyroTilt provides tiltState) {
        content()
    }
}

/**
 * Full-screen cinematic Orbital Liquid Glass Countdown (3 → 2 → 1) with shrinking rings.
 */
@Composable
fun OrbitalLiquidCountdownOverlay(
    remainingSeconds: Int?,
    enabled: Boolean
) {
    val visible = enabled && remainingSeconds != null && remainingSeconds > 0
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(220))
    ) {
        val sec = remainingSeconds ?: 0
        val sweepAnim = remember { Animatable(1f) }
        val scaleAnim = remember { Animatable(0.75f) }

        LaunchedEffect(sec) {
            sweepAnim.snapTo(1f)
            scaleAnim.snapTo(1.25f)
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy)
            )
        }
        LaunchedEffect(sec) {
            sweepAnim.animateTo(0f, animationSpec = tween(920))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030710).copy(alpha = 0.62f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val strokeW = 10.dp.toPx()
                                val ringRadius = size.minDimension * 0.42f
                                val glowColor = glass.accentPrimary.copy(alpha = 0.16f)
                                val trackColor = Color.White.copy(alpha = 0.10f)
                                val trackStroke = Stroke(width = strokeW)
                                val arcStroke = Stroke(width = strokeW, cap = StrokeCap.Round)
                                val sweepBrush = Brush.sweepGradient(
                                    listOf(glass.accentPrimary, glass.accentSecondary, glass.accentTertiary, glass.accentPrimary)
                                )
                                onDrawBehind {
                                    drawCircle(color = glowColor, radius = ringRadius * 1.15f)
                                    drawCircle(color = trackColor, radius = ringRadius, style = trackStroke)
                                    drawArc(
                                        brush = sweepBrush,
                                        startAngle = -90f,
                                        sweepAngle = 360f * sweepAnim.value,
                                        useCenter = false,
                                        style = arcStroke
                                    )
                                }
                            }
                    )
                    BidiLtrText(
                        text = "$sec",
                        color = Color.White,
                        style = TabularNumberStyle.copy(fontSize = 72.sp, fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.graphicsLayer {
                            scaleX = scaleAnim.value
                            scaleY = scaleAnim.value
                        }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.countdownStarting,
                    color = glass.accentPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Lightweight GPU-composited audio level ring wrapping the center Record button.
 */
@Composable
fun LiveAudioVisualizerRing(
    audioLevel: Float,
    active: Boolean,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    if (!active) return
    val glass = LocalLiquidGlass.current
    val smoothed by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioLowBouncy),
        label = "audio_ring"
    )
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                val s = 1f + smoothed * 0.24f
                scaleX = s
                scaleY = s
                alpha = 0.28f + smoothed * 0.62f
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val ringStroke = Stroke(width = 3.2.dp.toPx())
                    val sweepBrush = Brush.sweepGradient(
                        listOf(glass.accentPrimary, glass.accentSecondary, glass.accentTertiary, glass.accentPrimary)
                    )
                    onDrawBehind {
                        drawCircle(brush = sweepBrush, style = ringStroke)
                    }
                }
        )
    }
}
