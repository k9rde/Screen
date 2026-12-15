package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Official-style WhatsApp glossy rounded-square icon rendered with crisp vector geometry:
 * signature emerald gradient tile + white speech-bubble ring + telephone handset silhouette.
 */
@Composable
fun WhatsAppBrandButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val shape = RoundedCornerShape(19.dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color(0xFF25D366).copy(alpha = 0.55f),
                spotColor = Color(0xFF128C7E).copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF25D366), Color(0xFF128C7E))
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.72f), Color(0xFF86EFAC).copy(alpha = 0.35f))
                ),
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "WhatsApp" }
            .padding(size * 0.18f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.52f
            val cy = h * 0.48f
            val r = minOf(w, h) * 0.44f

            // Speech bubble outer ring with lower-left tail
            val bubblePath = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = cx - r,
                        top = cy - r,
                        right = cx + r,
                        bottom = cy + r
                    )
                )
            }
            drawPath(
                path = bubblePath,
                color = Color.White,
                style = Stroke(width = w * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Speech tail triangle at bottom-left
            val tail = Path().apply {
                moveTo(cx - r * 0.88f, cy + r * 0.55f)
                lineTo(cx - r * 1.15f, cy + r * 1.12f)
                lineTo(cx - r * 0.42f, cy + r * 0.88f)
                close()
            }
            drawPath(path = tail, color = Color.White)

            // Handset silhouette inside bubble
            val handset = Path().apply {
                moveTo(cx - r * 0.38f, cy - r * 0.42f)
                cubicTo(
                    cx - r * 0.52f, cy - r * 0.35f,
                    cx - r * 0.48f, cy + r * 0.04f,
                    cx - r * 0.14f, cy + r * 0.32f
                )
                cubicTo(
                    cx + r * 0.12f, cy + r * 0.50f,
                    cx + r * 0.44f, cy + r * 0.52f,
                    cx + r * 0.50f, cy + r * 0.34f
                )
                lineTo(cx + r * 0.50f, cy + r * 0.18f)
                cubicTo(
                    cx + r * 0.36f, cy + r * 0.10f,
                    cx + r * 0.25f, cy + r * 0.12f,
                    cx + r * 0.16f, cy + r * 0.20f
                )
                cubicTo(
                    cx + r * 0.02f, cy + r * 0.14f,
                    cx - r * 0.12f, cy - r * 0.02f,
                    cx - r * 0.18f, cy - r * 0.15f
                )
                cubicTo(
                    cx - r * 0.10f, cy - r * 0.24f,
                    cx - r * 0.10f, cy - r * 0.34f,
                    cx - r * 0.22f, cy - r * 0.44f
                )
                close()
            }
            drawPath(path = handset, color = Color.White)
        }
    }
}

/**
 * Official-style Instagram glossy rounded-square icon rendered with crisp vector geometry:
 * signature multi-stop gradient tile + white camera squircle + inner lens circle + viewfinder dot.
 */
@Composable
fun InstagramBrandButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    val shape = RoundedCornerShape(19.dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color(0xFFDD2A7B).copy(alpha = 0.55f),
                spotColor = Color(0xFF8134AF).copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF515BD4),
                        Color(0xFF8134AF),
                        Color(0xFFDD2A7B),
                        Color(0xFFF58529)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(180f, 180f)
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.72f), Color(0xFFFDA4AF).copy(alpha = 0.35f))
                ),
                shape = shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Instagram" }
            .padding(size * 0.20f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val strokeW = w * 0.105f

            // Outer rounded camera frame
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(strokeW * 0.5f, strokeW * 0.5f),
                size = Size(w - strokeW, h - strokeW),
                cornerRadius = CornerRadius(w * 0.28f, w * 0.28f),
                style = Stroke(width = strokeW)
            )

            // Center camera lens circle
            drawCircle(
                color = Color.White,
                radius = w * 0.24f,
                center = Offset(w * 0.5f, h * 0.5f),
                style = Stroke(width = strokeW)
            )

            // Top-right viewfinder dot
            drawCircle(
                color = Color.White,
                radius = w * 0.068f,
                center = Offset(w * 0.76f, h * 0.24f)
            )
        }
    }
}
