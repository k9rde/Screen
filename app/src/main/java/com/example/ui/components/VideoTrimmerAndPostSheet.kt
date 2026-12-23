package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.RecordedVideo
import com.example.recorder.RecorderMath
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.TabularNumberStyle
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Smart Post-Record Summary Card sliding up smoothly after a recording finishes.
 */
@Composable
fun PostRecordSummarySheet(
    video: RecordedVideo?,
    bookmarkCount: Int,
    trimEnabled: Boolean,
    onLoadThumbnail: suspend (String) -> Bitmap?,
    onPlay: (RecordedVideo) -> Unit,
    onShare: (RecordedVideo) -> Unit,
    onTrim: (RecordedVideo) -> Unit,
    onDelete: (RecordedVideo) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current

    AnimatedVisibility(
        visible = video != null,
        enter = fadeIn() + slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioLowBouncy)
        ),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
    ) {
        val target = video ?: return@AnimatedVisibility
        val thumb by produceState<Bitmap?>(initialValue = null, key1 = target.uriString) {
            value = onLoadThumbnail(target.uriString)
        }
        val durLabel = formatMs(target.durationMs)
        val sizeLabel = String.format(Locale.US, "%.1f MB", target.sizeBytes / (1024.0 * 1024.0))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030710).copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("post_record_summary_sheet"),
                cornerRadius = 28.dp,
                accentTint = glass.accentPrimary,
                contentPadding = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = glass.accentSecondary, modifier = Modifier.size(22.dp))
                        Text(
                            text = strings.postRecordTitle,
                            color = glass.primaryText,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = glass.secondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .border(1.dp, glass.accentPrimary.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = thumb
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = target.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = glass.accentPrimary, modifier = Modifier.size(28.dp))
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = target.displayName,
                            color = glass.primaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            BidiLtrText(
                                text = durLabel,
                                color = glass.accentPrimary,
                                style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                            BidiLtrText(
                                text = sizeLabel,
                                color = glass.secondaryText,
                                style = TabularNumberStyle.copy(fontSize = 12.sp)
                            )
                            if (target.width > 0 && target.height > 0) {
                                BidiLtrText(
                                    text = "${target.width}×${target.height}",
                                    color = glass.accentSecondary,
                                    style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                        if (bookmarkCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = LiquidGlassPalette.ProGoldStart, modifier = Modifier.size(14.dp))
                                Text(
                                    text = strings.bookmarksCountLabel(bookmarkCount),
                                    color = LiquidGlassPalette.ProGoldStart,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CyanTealCtaButton(
                        onClick = { onPlay(target) },
                        cornerRadius = 16.dp,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = LiquidGlassPalette.DarkOnCta, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.playAction, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = { onShare(target) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = glass.accentPrimary, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.shareAction, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (trimEnabled) {
                        OutlinedButton(
                            onClick = { onTrim(target) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = glass.accentSecondary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.trimAction, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = { onDelete(target) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = LiquidGlassPalette.RecordRedGlow, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.deleteAction, color = LiquidGlassPalette.RecordRedGlow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

/**
 * In-App Dark Liquid Glass Video Trimmer & Frame Snapshot Tool.
 */
@Composable
fun GlassVideoTrimmerDialog(
    video: RecordedVideo,
    bookmarksMs: List<Long>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveTrim: (startMs: Long, endMs: Long) -> Unit,
    onSaveSnapshot: (positionMs: Long) -> Unit
) {
    val context = LocalContext.current
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val durationMs = video.durationMs.coerceAtLeast(1000L)
    var range by remember(video.uriString) { mutableStateOf(0f..durationMs.toFloat()) }
    var currentPosMs by remember(video.uriString) { mutableIntStateOf(0) }
    var mediaPlayer by remember(video.uriString) { mutableStateOf<MediaPlayer?>(null) }
    var videoSurface by remember(video.uriString) { mutableStateOf<Surface?>(null) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var isPrepared by remember(video.uriString) { mutableStateOf(false) }
    var isPlaying by remember(video.uriString) { mutableStateOf(false) }
    var videoW by remember(video.uriString) { mutableIntStateOf(video.width) }
    var videoH by remember(video.uriString) { mutableIntStateOf(video.height) }

    fun applyFitCenter(view: TextureView?, vw: Int, vh: Int) {
        if (view == null || vw <= 0 || vh <= 0) return
        val viewW = view.width.toFloat()
        val viewH = view.height.toFloat()
        if (viewW <= 0f || viewH <= 0f) return
        val scale = minOf(viewW / vw.toFloat(), viewH / vh.toFloat())
        val scaledW = vw * scale
        val scaledH = vh * scale
        val dx = (viewW - scaledW) / 2f
        val dy = (viewH - scaledH) / 2f
        view.setTransform(
            Matrix().apply {
                setScale(scaledW / viewW, scaledH / viewH)
                postTranslate(dx, dy)
            }
        )
    }

    DisposableEffect(video.uriString, videoSurface) {
        val surface = videoSurface ?: return@DisposableEffect onDispose {}
        isPrepared = false
        isPlaying = false
        val mp = MediaPlayer()
        mediaPlayer = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(context, Uri.parse(video.uriString))
            mp.setSurface(surface)
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoW = w
                    videoH = h
                    applyFitCenter(textureViewRef, w, h)
                }
            }
            mp.setOnPreparedListener { player ->
                isPrepared = true
                player.isLooping = true
                if (player.videoWidth > 0 && player.videoHeight > 0) {
                    videoW = player.videoWidth
                    videoH = player.videoHeight
                    applyFitCenter(textureViewRef, player.videoWidth, player.videoHeight)
                }
                player.start()
                isPlaying = true
            }
            mp.prepareAsync()
        }
        onDispose {
            runCatching { mp.setSurface(null) }
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
        }
    }

    LaunchedEffect(isPlaying, isPrepared) {
        while (isPlaying && isPrepared) {
            runCatching {
                mediaPlayer?.let { mp ->
                    val pos = mp.currentPosition
                    currentPosMs = pos
                    val endLimit = range.endInclusive.toInt()
                    if (endLimit > range.start.toInt() + 200 && pos >= endLimit) {
                        mp.seekTo(range.start.toInt())
                    }
                }
            }
            delay(160L)
        }
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030710).copy(alpha = 0.86f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .testTag("glass_video_trimmer_dialog"),
                cornerRadius = 26.dp,
                contentPadding = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = glass.accentPrimary)
                        Text(strings.trimTitle, color = glass.primaryText, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    }
                    IconButton(onClick = { if (!isBusy) onDismiss() }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = glass.secondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val isPortrait = videoH > videoW && videoW > 0
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isPortrait) 310.dp else 210.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.dp, glass.accentPrimary.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val mp = mediaPlayer ?: return@clickable
                            if (!isPrepared) return@clickable
                            runCatching {
                                if (mp.isPlaying) {
                                    mp.pause()
                                    isPlaying = false
                                } else {
                                    mp.start()
                                    isPlaying = true
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                isOpaque = true
                                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                                    applyFitCenter(this, videoW, videoH)
                                }
                                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                        textureViewRef = this@apply
                                        videoSurface = Surface(st)
                                        applyFitCenter(this@apply, videoW, videoH)
                                    }

                                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                                        applyFitCenter(this@apply, videoW, videoH)
                                    }

                                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                        runCatching { mediaPlayer?.setSurface(null) }
                                        val old = videoSurface
                                        videoSurface = null
                                        runCatching { old?.release() }
                                        return true
                                    }

                                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                                }
                                textureViewRef = this
                            }
                        },
                        update = { view -> applyFitCenter(view, videoW, videoH) },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!isPrepared) {
                        CircularProgressIndicator(
                            color = glass.accentSecondary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                    } else if (!isPlaying) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = strings.playAction,
                                tint = glass.accentPrimary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val startMs = range.start.toLong().coerceIn(0L, durationMs)
                val endMs = range.endInclusive.toLong().coerceIn(startMs + 500L, durationMs)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BidiLtrText(
                        text = formatMs(startMs),
                        color = glass.accentPrimary,
                        style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                    BidiLtrText(
                        text = "${formatMs(endMs - startMs)} (${strings.selectedSegmentLabel})",
                        color = glass.secondaryText,
                        style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    )
                    BidiLtrText(
                        text = formatMs(endMs),
                        color = glass.accentSecondary,
                        style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }

                // Bookmark indicator dots aligned along the timeline
                if (bookmarksMs.isNotEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
                            bookmarksMs.forEach { bm ->
                                val frac = (bm.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                drawCircle(
                                    color = LiquidGlassPalette.ProGoldStart,
                                    radius = 4.dp.toPx(),
                                    center = Offset(size.width * frac, size.height / 2f)
                                )
                            }
                        }
                    }
                }

                RangeSlider(
                    value = range,
                    onValueChange = { next ->
                        range = next
                        runCatching {
                            if (isPrepared) {
                                mediaPlayer?.seekTo(next.start.toInt())
                                currentPosMs = next.start.toInt()
                            }
                        }
                    },
                    valueRange = 0f..durationMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = glass.accentPrimary,
                        activeTrackColor = glass.accentSecondary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = { onSaveSnapshot(currentPosMs.toLong().coerceAtLeast(startMs)) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = glass.accentPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.snapshotAction, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    }

                    CyanTealCtaButton(
                        enabled = !isBusy,
                        onClick = { onSaveTrim(startMs, endMs) },
                        cornerRadius = 16.dp,
                        modifier = Modifier.weight(1.2f).height(48.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = LiquidGlassPalette.DarkOnCta,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = LiquidGlassPalette.DarkOnCta, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.saveTrimmedAction, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

fun formatMs(ms: Long): String = RecorderMath.formatDurationMs(ms)
