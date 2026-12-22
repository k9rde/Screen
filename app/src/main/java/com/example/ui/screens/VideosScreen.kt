package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.RecordedVideo
import com.example.model.RecorderSettings
import com.example.model.RecordingStatus
import com.example.model.StorageStats
import com.example.model.VideosSubTab
import com.example.ui.components.BidiLtrText
import com.example.ui.components.CyanTealCtaButton
import com.example.ui.components.DeleteConfirmationDialog
import com.example.ui.components.GlassEmptyStateCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.GlassShimmerBox
import com.example.ui.components.GlowingCircleIconButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedBar
import com.example.ui.components.ProBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.TabularNumberStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideosScreen(
    settings: RecorderSettings,
    status: RecordingStatus,
    subTab: VideosSubTab,
    videos: List<RecordedVideo>,
    storageStats: StorageStats,
    isLoading: Boolean,
    isRefreshing: Boolean,
    isOnline: Boolean,
    detectedMaxRefreshRateHz: Int,
    onSelectSubTab: (VideosSubTab) -> Unit,
    onRefresh: () -> Unit,
    onStartRecord: () -> Unit,
    onPauseResumeRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onStartInstantReplay: () -> Unit,
    onSaveInstantClip: () -> Unit,
    onStopInstantReplay: () -> Unit,
    onOpenProSheet: () -> Unit,
    onLoadThumbnail: suspend (String) -> Bitmap?,
    onPlayVideo: (RecordedVideo) -> Unit,
    onShareVideo: (RecordedVideo) -> Unit,
    onRenameVideo: (RecordedVideo, String) -> Unit,
    onDeleteVideo: (RecordedVideo) -> Unit,
    onClearError: () -> Unit,
    activeBookmarkCount: Int = 0,
    onAddBookmark: () -> Unit = {}
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    var renamingVideo by remember { mutableStateOf<RecordedVideo?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pendingDeleteVideo by remember { mutableStateOf<RecordedVideo?>(null) }

    val filteredVideos = remember(videos, subTab) {
        when (subTab) {
            VideosSubTab.RECORDINGS -> videos.filter { !it.isClip }
            VideosSubTab.CLIPS -> videos.filter { it.isClip }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 640.dp) 2 else 1

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(top = 8.dp, bottom = 140.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Top Header Row
                item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.appName,
                                color = glass.primaryText,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            LiquidGlassPill(
                                selected = true,
                                accentColor = glass.accentPrimary,
                                onClick = onOpenProSheet,
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("open_pro_sheet_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Diamond,
                                        contentDescription = strings.proFreePill,
                                        tint = glass.accentSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = strings.proFreePill,
                                        color = glass.primaryText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (settings.highRefreshRateUi) {
                                LiquidGlassPill(
                                    selected = true,
                                    accentColor = glass.accentSecondary,
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Speed,
                                            contentDescription = null,
                                            tint = glass.accentSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        BidiLtrText(
                                            text = "${detectedMaxRefreshRateHz}Hz",
                                            color = glass.accentSecondary,
                                            style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }

                            if (!isOnline) {
                                LiquidGlassPill(modifier = Modifier.height(30.dp)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WifiOff,
                                            contentDescription = strings.offlineBadge,
                                            tint = glass.secondaryText,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = strings.offlineBadge,
                                            color = glass.secondaryText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Storage Overview Dashboard Card
                item(key = "storage_overview", span = { GridItemSpan(maxLineSpan) }) {
                    StorageOverviewCard(
                        settings = settings,
                        storageStats = storageStats
                    )
                }

                // Live Recording / Countdown / Replay / Error HUD
                if (status !is RecordingStatus.Idle) {
                    item(key = "active_hud", span = { GridItemSpan(maxLineSpan) }) {
                        ActiveSessionHud(
                            status = status,
                            liveBookmarksEnabled = settings.liveBookmarksEnabled,
                            bookmarkCount = activeBookmarkCount,
                            onAddBookmark = onAddBookmark,
                            onPauseResume = onPauseResumeRecord,
                            onStopRecord = onStopRecord,
                            onSaveClip = onSaveInstantClip,
                            onStopReplay = onStopInstantReplay,
                            onClearError = onClearError
                        )
                    }
                }

                // Quick Instant Replay CTA Row (scrollable so it never overlaps empty state or HUD)
                item(key = "quick_replay_bar", span = { GridItemSpan(maxLineSpan) }) {
                    val isReplayActive = status is RecordingStatus.ReplayActive
                    val isIdle = status is RecordingStatus.Idle
                    CyanTealCtaButton(
                        onClick = {
                            if (isReplayActive) onSaveInstantClip() else onStartInstantReplay()
                        },
                        enabled = isIdle || isReplayActive,
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("fab_instant_replay_button")
                    ) {
                        Icon(
                            imageVector = if (isReplayActive) Icons.Rounded.SaveAlt else Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            tint = LiquidGlassPalette.DarkOnCta,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isReplayActive) strings.saveInstantClip else strings.instantReplay,
                            color = LiquidGlassPalette.DarkOnCta,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }

                // Segmented Control: Recordings | Clips
                item(key = "segmented_bar", span = { GridItemSpan(maxLineSpan) }) {
                    LiquidGlassSegmentedBar(
                        items = VideosSubTab.entries,
                        selectedItem = subTab,
                        onSelect = onSelectSubTab,
                        labelProvider = { it.label(lang) },
                        badgeCountProvider = { tab ->
                            if (tab == VideosSubTab.RECORDINGS) videos.count { !it.isClip } else videos.count { it.isClip }
                        },
                        testTagPrefix = "videos_subtab"
                    )
                }

                when {
                    isLoading -> {
                        items(count = 3, key = { "shimmer_$it" }, span = { GridItemSpan(maxLineSpan) }) {
                            GlassShimmerBox(modifier = Modifier.fillMaxWidth().height(112.dp))
                        }
                    }

                    filteredVideos.isEmpty() -> {
                        item(key = "empty_state", span = { GridItemSpan(maxLineSpan) }) {
                            val isClipsTab = subTab == VideosSubTab.CLIPS
                            GlassEmptyStateCard(
                                icon = if (isClipsTab) Icons.Rounded.MovieCreation else Icons.Rounded.VideoLibrary,
                                title = if (isClipsTab) strings.emptyClipsTitle else strings.emptyRecordingsTitle,
                                subtitle = if (isClipsTab) {
                                    strings.emptyClipsSubtitle(settings.replayLength.seconds)
                                } else {
                                    strings.emptyRecordingsSubtitle(settings.resolution.short(lang), settings.frameRate.fps)
                                },
                                ctaLabel = if (isClipsTab) strings.startReplayCta else strings.startRecordCta,
                                onCtaClick = if (isClipsTab) onStartInstantReplay else onStartRecord,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }

                    else -> {
                        items(
                            items = filteredVideos,
                            key = { "${it.id}_${it.uriString}" }
                        ) { video ->
                            VideoItemGlassCard(
                                video = video,
                                onLoadThumbnail = onLoadThumbnail,
                                onPlay = { onPlayVideo(video) },
                                onShare = { onShareVideo(video) },
                                onRename = {
                                    renameText = video.displayName.removeSuffix(".mp4")
                                    renamingVideo = video
                                },
                                onDelete = { pendingDeleteVideo = video }
                            )
                        }
                    }
                }
            }
        }
    }

    DeleteConfirmationDialog(
        video = pendingDeleteVideo,
        onConfirm = { target ->
            onDeleteVideo(target)
            pendingDeleteVideo = null
        },
        onDismiss = { pendingDeleteVideo = null }
    )

    val targetRename = renamingVideo
    if (targetRename != null) {
        AlertDialog(
            onDismissRequest = { renamingVideo = null },
            title = { Text(strings.renameVideoTitle, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text(strings.renameFieldLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameVideo(targetRename, renameText)
                        renamingVideo = null
                    }
                ) { Text(strings.save, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renamingVideo = null }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageOverviewCard(
    settings: RecorderSettings,
    storageStats: StorageStats
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    val availGb = storageStats.availableBytes / (1024.0 * 1024.0 * 1024.0)
    val totalGb = storageStats.totalBytes.coerceAtLeast(1L) / (1024.0 * 1024.0 * 1024.0)
    val usedRatio = ((totalGb - availGb) / totalGb).toFloat().coerceIn(0.05f, 0.98f)
    val hours = storageStats.estimatedRemainingMinutes / 60
    val mins = storageStats.estimatedRemainingMinutes % 60

    LiquidGlassCard(
        cornerRadius = 24.dp,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassIconBadge(
                    icon = Icons.Rounded.FolderOpen,
                    tint = LiquidGlassPalette.AccentSky,
                    size = 34.dp
                )
                Text(
                    text = strings.availableStorage,
                    color = glass.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            LiquidGlassPill(selected = true, modifier = Modifier.height(28.dp)) {
                BidiLtrText(
                    text = String.format(Locale.US, "%.1f GB / %.1f GB", availGb, totalGb),
                    color = LiquidGlassPalette.AccentSky,
                    style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { usedRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = LiquidGlassPalette.AccentTeal,
            trackColor = Color.White.copy(alpha = 0.14f),
            strokeCap = StrokeCap.Round
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = LiquidGlassPalette.AccentSky,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = strings.remainingTimeFormat(hours, mins),
                color = glass.secondaryText,
                fontSize = 12.sp
            )
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.10f), modifier = Modifier.padding(vertical = 10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SpecMiniChip(text = settings.resolution.short(lang), tint = LiquidGlassPalette.AccentSky)
            SpecMiniChip(text = "${settings.frameRate.fps} FPS", tint = LiquidGlassPalette.AccentTeal)
            SpecMiniChip(text = settings.audioMode.label(lang), tint = LiquidGlassPalette.OrbIndigo)
            if (settings.showMouseCursor) {
                SpecMiniChip(
                    text = strings.cursorActiveBadge,
                    icon = Icons.Rounded.Mouse,
                    tint = LiquidGlassPalette.AccentSky
                )
            }
            if (settings.keepRecordingScreenOff) {
                SpecMiniChip(
                    text = strings.screenOffProtectedBadge,
                    icon = Icons.Rounded.PowerSettingsNew,
                    tint = LiquidGlassPalette.AccentMint
                )
            }
        }
    }
}

@Composable
private fun SpecMiniChip(
    text: String,
    tint: Color,
    icon: ImageVector? = null
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .border(0.8.dp, tint.copy(alpha = 0.42f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
        }
        Text(
            text = text,
            color = glass.primaryText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActiveSessionHud(
    status: RecordingStatus,
    liveBookmarksEnabled: Boolean,
    bookmarkCount: Int,
    onAddBookmark: () -> Unit,
    onPauseResume: () -> Unit,
    onStopRecord: () -> Unit,
    onSaveClip: () -> Unit,
    onStopReplay: () -> Unit,
    onClearError: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val pulseAlpha = if (status is RecordingStatus.Recording && !status.isPaused) {
        val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "pulse"
        ).value
    } else 1f

    val accent = when (status) {
        is RecordingStatus.Recording -> LiquidGlassPalette.RecordRed
        is RecordingStatus.ReplayActive -> LiquidGlassPalette.AccentTeal
        is RecordingStatus.Countdown -> LiquidGlassPalette.ProGoldStart
        is RecordingStatus.Error -> LiquidGlassPalette.RecordRed
        else -> LiquidGlassPalette.AccentSky
    }

    LiquidGlassCard(
        cornerRadius = 24.dp,
        accentTint = accent,
        contentPadding = 14.dp
    ) {
        when (status) {
            is RecordingStatus.Countdown -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.countdownStarting,
                        color = glass.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    BidiLtrText(
                        text = "${status.remainingSeconds}s",
                        color = LiquidGlassPalette.ProGoldStart,
                        style = TabularNumberStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    )
                }
            }

            is RecordingStatus.Recording -> {
                val totalSec = status.elapsedMs / 1000L
                val hrs = totalSec / 3600L
                val mins = (totalSec % 3600L) / 60L
                val secs = totalSec % 60L
                val timeStr = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
                val mbStr = String.format(Locale.US, "%.1f MB", status.estimatedBytes / (1024.0 * 1024.0))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (status.isPaused) LiquidGlassPalette.ProGoldStart
                                    else LiquidGlassPalette.RecordRed.copy(alpha = pulseAlpha)
                                )
                        )
                        Column {
                            BidiLtrText(
                                text = timeStr,
                                color = glass.primaryText,
                                style = TabularNumberStyle.copy(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = if (status.isPaused) strings.recordingPaused(mbStr) else strings.recordingLive(mbStr),
                                color = glass.secondaryText,
                                fontSize = 12.sp
                            )
                            if (liveBookmarksEnabled && bookmarkCount > 0) {
                                Text(
                                    text = strings.bookmarksCountLabel(bookmarkCount),
                                    color = LiquidGlassPalette.ProGoldStart,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (liveBookmarksEnabled) {
                            GlowingCircleIconButton(
                                icon = Icons.Rounded.Bookmark,
                                contentDescription = strings.addBookmarkAction,
                                glowColor = LiquidGlassPalette.ProGoldStart,
                                onClick = onAddBookmark,
                                size = 40.dp
                            )
                        }
                        GlowingCircleIconButton(
                            icon = if (status.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (status.isPaused) strings.resumeAction else strings.pauseAction,
                            glowColor = LiquidGlassPalette.AccentSky,
                            onClick = onPauseResume,
                            size = 40.dp
                        )
                        GlowingCircleIconButton(
                            icon = Icons.Rounded.Stop,
                            contentDescription = strings.stopAndSaveAction,
                            glowColor = LiquidGlassPalette.RecordRedGlow,
                            onClick = onStopRecord,
                            size = 40.dp
                        )
                    }
                }
            }

            is RecordingStatus.ReplayActive -> {
                val mbStr = String.format(Locale.US, "%.1f MB", status.estimatedBufferBytes / (1024.0 * 1024.0))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = LiquidGlassPalette.AccentTeal
                        )
                        Column {
                            Text(
                                text = strings.replayActiveTitle(status.bufferedSeconds, status.maxSeconds),
                                color = glass.primaryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = strings.replayBufferSize(mbStr),
                                color = glass.secondaryText,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlowingCircleIconButton(
                            icon = Icons.Rounded.SaveAlt,
                            contentDescription = strings.saveClipAction,
                            glowColor = LiquidGlassPalette.AccentTeal,
                            onClick = onSaveClip,
                            size = 40.dp
                        )
                        GlowingCircleIconButton(
                            icon = Icons.Rounded.Stop,
                            contentDescription = strings.stopReplayAction,
                            glowColor = LiquidGlassPalette.RecordRedGlow,
                            onClick = onStopReplay,
                            size = 40.dp
                        )
                    }
                }
            }

            RecordingStatus.Saving -> {
                Text(
                    text = strings.processingSaving,
                    color = glass.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            is RecordingStatus.Error -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = status.message,
                        color = LiquidGlassPalette.RecordRedGlow,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onClearError) {
                        Text(strings.ok, color = LiquidGlassPalette.AccentSky)
                    }
                }
            }

            RecordingStatus.Idle -> Unit
        }
    }
}

@Composable
private fun VideoItemGlassCard(
    video: RecordedVideo,
    onLoadThumbnail: suspend (String) -> Bitmap?,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = video.uriString) {
        value = onLoadThumbnail(video.uriString)
    }

    val totalSec = (video.durationMs / 1000L).coerceAtLeast(0L)
    val durationLabel = String.format(Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L)
    val sizeLabel = String.format(Locale.US, "%.1f MB", video.sizeBytes / (1024.0 * 1024.0))

    LiquidGlassCard(
        cornerRadius = 24.dp,
        onClick = onPlay,
        contentPadding = 12.dp,
        modifier = Modifier.testTag("video_item_${video.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, LiquidGlassPalette.AccentSky.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = video.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = LiquidGlassPalette.AccentSky,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF050B16).copy(alpha = 0.78f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    BidiLtrText(
                        text = durationLabel,
                        color = Color.White,
                        style = TabularNumberStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = video.displayName,
                        color = glass.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (video.isClip) {
                        ProBadge()
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BidiLtrText(
                        text = sizeLabel,
                        color = glass.secondaryText,
                        style = TabularNumberStyle.copy(fontSize = 11.sp)
                    )
                    if (video.width > 0 && video.height > 0) {
                        BidiLtrText(
                            text = "${video.width}×${video.height}",
                            color = LiquidGlassPalette.AccentTeal,
                            style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlowingCircleIconButton(
                        icon = Icons.Rounded.Share,
                        contentDescription = strings.shareAction,
                        glowColor = LiquidGlassPalette.AccentSky,
                        onClick = onShare,
                        size = 36.dp
                    )
                    GlowingCircleIconButton(
                        icon = Icons.Rounded.Edit,
                        contentDescription = strings.renameAction,
                        glowColor = LiquidGlassPalette.AccentTeal,
                        onClick = onRename,
                        size = 36.dp
                    )
                    GlowingCircleIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.deleteAction,
                        glowColor = LiquidGlassPalette.RecordRedGlow,
                        onClick = onDelete,
                        size = 36.dp
                    )
                }
            }
        }
    }
}
