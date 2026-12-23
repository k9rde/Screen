package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.AppLanguage
import com.example.model.RecordedVideo
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.TabularNumberStyle
import kotlinx.coroutines.delay

/**
 * Hardware-accelerated Dark Liquid Glass video player using TextureView + MediaPlayer.
 * Unlike SurfaceView/VideoView, TextureView renders properly inside Compose Dialog windows
 * with rounded clipping, custom glass controls, and a direct Open-in-Gallery fallback.
 */
@Composable
fun InAppVideoPlayerSheet(
    video: RecordedVideo,
    bookmarksMs: List<Long> = emptyList(),
    trimEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onOpenInGallery: () -> Unit = {},
    onShare: () -> Unit,
    onTrim: () -> Unit = {},
    onSnapshot: (Long) -> Unit = {},
    onRequestDelete: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.ARABIC

    var mediaPlayer by remember(video.uriString) { mutableStateOf<MediaPlayer?>(null) }
    var videoSurface by remember(video.uriString) { mutableStateOf<Surface?>(null) }
    var isPrepared by remember(video.uriString) { mutableStateOf(false) }
    var isPlaying by remember(video.uriString) { mutableStateOf(false) }
    var isMuted by remember(video.uriString) { mutableStateOf(false) }
    var hasError by remember(video.uriString) { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var isSeeking by remember { mutableStateOf(false) }
    var currentPositionMs by remember(video.uriString) { mutableLongStateOf(0L) }
    var totalDurationMs by remember(video.uriString) { mutableLongStateOf(video.durationMs.coerceAtLeast(0L)) }
    var videoWidth by remember(video.uriString) { mutableIntStateOf(video.width) }
    var videoHeight by remember(video.uriString) { mutableIntStateOf(video.height) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var retryKey by remember { mutableIntStateOf(0) }
    var isExpanded by remember { mutableStateOf(false) }

    fun applyFitCenterTransform(view: TextureView?, vw: Int, vh: Int) {
        if (view == null || vw <= 0 || vh <= 0) return
        val viewW = view.width.toFloat()
        val viewH = view.height.toFloat()
        if (viewW <= 0f || viewH <= 0f) return
        val scale = minOf(viewW / vw.toFloat(), viewH / vh.toFloat())
        val scaledW = vw * scale
        val scaledH = vh * scale
        val dx = (viewW - scaledW) / 2f
        val dy = (viewH - scaledH) / 2f
        val matrix = Matrix().apply {
            setScale(scaledW / viewW, scaledH / viewH)
            postTranslate(dx, dy)
        }
        view.setTransform(matrix)
    }

    // Create & manage MediaPlayer tied to this video URI and retry trigger
    DisposableEffect(video.uriString, videoSurface, retryKey) {
        val surface = videoSurface ?: return@DisposableEffect onDispose {}
        hasError = false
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
                    videoWidth = w
                    videoHeight = h
                    applyFitCenterTransform(textureViewRef, w, h)
                }
            }
            mp.setOnPreparedListener { player ->
                isPrepared = true
                totalDurationMs = player.duration.toLong().coerceAtLeast(totalDurationMs)
                val vol = if (isMuted) 0f else 1f
                player.setVolume(vol, vol)
                if (player.videoWidth > 0 && player.videoHeight > 0) {
                    videoWidth = player.videoWidth
                    videoHeight = player.videoHeight
                    applyFitCenterTransform(textureViewRef, player.videoWidth, player.videoHeight)
                }
                player.start()
                isPlaying = true
            }
            mp.setOnCompletionListener {
                isPlaying = false
                controlsVisible = true
                currentPositionMs = totalDurationMs
            }
            mp.setOnErrorListener { _, _, _ ->
                hasError = true
                isPrepared = false
                isPlaying = false
                controlsVisible = true
                true
            }
            mp.prepareAsync()
        }.onFailure {
            hasError = true
            isPrepared = false
            isPlaying = false
        }

        onDispose {
            runCatching { mp.setSurface(null) }
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
            if (mediaPlayer === mp) mediaPlayer = null
        }
    }

    // Pause automatically when app goes to background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                runCatching {
                    mediaPlayer?.let { mp ->
                        if (mp.isPlaying) {
                            mp.pause()
                            isPlaying = false
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live position tracker while playing
    LaunchedEffect(isPlaying, isPrepared, isSeeking) {
        while (isPlaying && isPrepared && !isSeeking) {
            runCatching {
                currentPositionMs = (mediaPlayer?.currentPosition ?: 0).toLong().coerceAtLeast(0L)
            }
            delay(150L)
        }
    }

    // Auto-hide controls after 3s of uninterrupted playback
    LaunchedEffect(controlsVisible, isPlaying, hasError) {
        if (controlsVisible && isPlaying && !hasError) {
            delay(3000L)
            controlsVisible = false
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
                controlsVisible = true
            } else {
                if (totalDurationMs > 0L && currentPositionMs >= totalDurationMs - 250L) {
                    mp.seekTo(0)
                    currentPositionMs = 0L
                }
                mp.start()
                isPlaying = true
            }
        }
    }

    fun seekBy(deltaMs: Long) {
        val mp = mediaPlayer ?: return
        if (!isPrepared || totalDurationMs <= 0L) return
        val target = (currentPositionMs + deltaMs).coerceIn(0L, totalDurationMs)
        runCatching {
            mp.seekTo(target.toInt())
            currentPositionMs = target
        }
        controlsVisible = true
    }

    fun seekToMs(targetMs: Long) {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return
        val clamped = targetMs.coerceIn(0L, totalDurationMs.coerceAtLeast(targetMs))
        runCatching {
            mp.seekTo(clamped.toInt())
            currentPositionMs = clamped
        }
        controlsVisible = true
    }

    fun toggleMute() {
        isMuted = !isMuted
        val vol = if (isMuted) 0f else 1f
        runCatching { mediaPlayer?.setVolume(vol, vol) }
        controlsVisible = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030710).copy(alpha = 0.88f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            var playerDragOffset by remember { mutableFloatStateOf(0f) }
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { playerDragOffset = 0f },
                            onDragCancel = { playerDragOffset = 0f }
                        ) { _, dragAmount ->
                            playerDragOffset += dragAmount
                            if (playerDragOffset > 140f) {
                                playerDragOffset = 0f
                                onDismiss()
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                cornerRadius = 26.dp,
                contentPadding = 14.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = video.displayName,
                            color = glass.primaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("player_close_button")
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = strings.close,
                                tint = glass.secondaryText
                            )
                        }
                    }

                    // Player Surface (TextureView works cleanly inside Compose Dialogs)
                    val isPortrait = videoHeight > videoWidth && videoWidth > 0
                    val playerHeight = when {
                        isExpanded && isPortrait -> 540.dp
                        isExpanded -> 360.dp
                        isPortrait -> 390.dp
                        else -> 240.dp
                    }
                    val playerShape = remember { RoundedCornerShape(18.dp) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(playerHeight)
                            .clip(playerShape)
                            .background(Color.Black)
                            .border(1.dp, glass.accentPrimary.copy(alpha = 0.40f), playerShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!hasError) controlsVisible = !controlsVisible
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    isOpaque = true
                                    addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                                        applyFitCenterTransform(this, videoWidth, videoHeight)
                                    }
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                            textureViewRef = this@apply
                                            videoSurface = Surface(st)
                                            applyFitCenterTransform(this@apply, videoWidth, videoHeight)
                                        }

                                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                                            applyFitCenterTransform(this@apply, videoWidth, videoHeight)
                                        }

                                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                            runCatching { mediaPlayer?.setSurface(null) }
                                            val oldSurface = videoSurface
                                            videoSurface = null
                                            runCatching { oldSurface?.release() }
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                                    }
                                    textureViewRef = this
                                }
                            },
                            update = { view ->
                                applyFitCenterTransform(view, videoWidth, videoHeight)
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Loading indicator before MediaPlayer finishes preparing
                        if (!isPrepared && !hasError) {
                            CircularProgressIndicator(
                                color = glass.accentSecondary,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(38.dp)
                            )
                        }

                        // Error Fallback with Retry + Direct Open-in-Gallery Button
                        if (hasError) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF050B16).copy(alpha = 0.92f))
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = LiquidGlassPalette.RecordRedGlow,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isAr) "تعذر تشغيل هذا الفيديو داخل التطبيق" else "Unable to play this video in-app",
                                    color = glass.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { retryKey++ },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("player_retry_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = glass.accentPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isAr) "إعادة المحاولة" else "Retry",
                                            color = glass.primaryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                    CyanTealCtaButton(
                                        onClick = onOpenInGallery,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("player_error_open_gallery_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = LiquidGlassPalette.DarkOnCta,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isAr) "فتح بالاستوديو" else "Open Gallery",
                                            color = LiquidGlassPalette.DarkOnCta,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Custom Liquid Glass Play / Pause / Skip Overlay Controls
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isPrepared && !hasError && controlsVisible,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.25f),
                                                Color.Black.copy(alpha = 0.35f),
                                                Color.Black.copy(alpha = 0.72f)
                                            )
                                        )
                                    )
                            ) {
                                // Top Controls: Mute + Expand/Collapse size
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    IconButton(
                                        onClick = { isExpanded = !isExpanded },
                                        modifier = Modifier
                                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                            .testTag("player_expand_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                            contentDescription = if (isExpanded) "Shrink" else "Expand",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = ::toggleMute,
                                        modifier = Modifier
                                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                            .testTag("player_mute_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = if (isMuted) "Unmute" else "Mute",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                // Center Transport Controls (LTR so rewind is always left & forward right)
                                androidx.compose.runtime.CompositionLocalProvider(
                                    LocalLayoutDirection provides LayoutDirection.Ltr
                                ) {
                                    Row(
                                        modifier = Modifier.align(Alignment.Center),
                                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { seekBy(-10_000L) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(Color.Black.copy(alpha = 0.48f), CircleShape)
                                                .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                                                .testTag("player_rewind_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Replay10,
                                                contentDescription = "-10s",
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(glass.accentPrimary, glass.accentSecondary)
                                                    )
                                                )
                                                .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                                                .clickable(onClick = ::togglePlayPause)
                                                .testTag("player_play_pause_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isPlaying) strings.pauseAction else strings.playAction,
                                                tint = LiquidGlassPalette.DarkOnCta,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = { seekBy(10_000L) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .background(Color.Black.copy(alpha = 0.48f), CircleShape)
                                                .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                                                .testTag("player_forward_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Forward10,
                                                contentDescription = "+10s",
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }

                                // Bottom Time & Seekbar inside video frame
                                val safeTotal = totalDurationMs.coerceAtLeast(1L)
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    LiquidGlassSlider(
                                        value = (currentPositionMs.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f),
                                        onValueChange = { fraction ->
                                            isSeeking = true
                                            val target = (fraction * safeTotal).toLong().coerceIn(0L, safeTotal)
                                            currentPositionMs = target
                                            runCatching { mediaPlayer?.seekTo(target.toInt()) }
                                            isSeeking = false
                                            controlsVisible = true
                                        },
                                        valueRange = 0f..1f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        BidiLtrText(
                                            text = formatMs(currentPositionMs),
                                            color = Color.White,
                                            style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        )
                                        BidiLtrText(
                                            text = formatMs(totalDurationMs),
                                            color = Color.White.copy(alpha = 0.80f),
                                            style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Prominent "Open in Gallery / Device Player" Button
                    CyanTealCtaButton(
                        onClick = {
                            runCatching {
                                mediaPlayer?.let { if (it.isPlaying) { it.pause(); isPlaying = false } }
                            }
                            onOpenInGallery()
                        },
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("player_open_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = LiquidGlassPalette.DarkOnCta,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isAr) "فتح الفيديو في استوديو الجهاز" else "Open in Device Gallery",
                            color = LiquidGlassPalette.DarkOnCta,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                    }

                    // Bookmarks quick-jump pills
                    if (bookmarksMs.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = LiquidGlassPalette.ProGoldStart,
                                modifier = Modifier.size(16.dp)
                            )
                            bookmarksMs.forEach { bm ->
                                LiquidGlassPill(
                                    selected = true,
                                    accentColor = LiquidGlassPalette.ProGoldStart,
                                    onClick = { seekToMs(bm) },
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    BidiLtrText(
                                        text = formatMs(bm),
                                        color = LiquidGlassPalette.ProGoldStart,
                                        style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Trim & Snapshot actions
                    if (trimEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTrim,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ContentCut,
                                    contentDescription = null,
                                    tint = glass.accentSecondary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    strings.trimAction,
                                    color = glass.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            OutlinedButton(
                                onClick = { onSnapshot(currentPositionMs) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CameraAlt,
                                    contentDescription = null,
                                    tint = glass.accentPrimary,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    strings.snapshotAction,
                                    color = glass.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    // Share & Delete actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onShare,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("player_share_button")
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = null,
                                tint = glass.accentPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                strings.shareAction,
                                color = glass.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onRequestDelete,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("player_delete_button")
                        ) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = LiquidGlassPalette.RecordRedGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                strings.deleteAction,
                                color = LiquidGlassPalette.RecordRedGlow,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
