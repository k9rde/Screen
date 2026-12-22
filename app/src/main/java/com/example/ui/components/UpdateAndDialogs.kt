package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppUpdateInfo
import com.example.model.RecordedVideo
import com.example.model.UpdateUiState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.TabularNumberStyle
import java.io.File

@Composable
fun InAppUpdateModalOverlay(
    state: UpdateUiState,
    onStartDownload: (AppUpdateInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onInstallApk: (File) -> Unit
) {
    if (state is UpdateUiState.Hidden) return

    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    var dragOffset by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = { if (state !is UpdateUiState.Downloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030710).copy(alpha = 0.74f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (state !is UpdateUiState.Downloading) onDismiss() }
                )
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxCardHeight = maxHeight * 0.88f
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .pointerInput(state) {
                        detectVerticalDragGestures { _, dragAmount ->
                            if (state !is UpdateUiState.Downloading) {
                                dragOffset += dragAmount
                                if (dragOffset > 110f) {
                                    dragOffset = 0f
                                    onDismiss()
                                }
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("in_app_update_modal"),
                cornerRadius = 28.dp,
                contentPadding = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    when (state) {
                        UpdateUiState.Hidden -> Unit
                        UpdateUiState.Checking -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(color = LiquidGlassPalette.AccentSky)
                                Text(
                                    text = strings.checkingUpdates,
                                    color = glass.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                BidiLtrText(
                                    text = "v${BuildConfig.VERSION_NAME}",
                                    color = glass.secondaryText
                                )
                            }
                        }

                        is UpdateUiState.UpToDate -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = LiquidGlassPalette.AccentTeal,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = strings.upToDateTitle,
                                    color = glass.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                                BidiLtrText(
                                    text = strings.currentVersionLabel(state.currentVersion),
                                    color = glass.secondaryText
                                )
                                CyanTealCtaButton(
                                    onClick = onDismiss,
                                    cornerRadius = 18.dp,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(strings.close, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        is UpdateUiState.Available -> {
                            UpdateDetailsContent(
                                info = state.info,
                                statusLabel = strings.updateAvailableStatus,
                                progress = null,
                                downloadedMb = null,
                                totalMb = null,
                                primaryLabel = strings.updateNowAction,
                                onPrimaryClick = { onStartDownload(state.info) },
                                secondaryLabel = strings.later,
                                onSecondaryClick = onDismiss
                            )
                        }

                        is UpdateUiState.Downloading -> {
                            UpdateDetailsContent(
                                info = state.info,
                                statusLabel = strings.downloadingUpdateStatus,
                                progress = state.progress,
                                downloadedMb = state.downloadedMb,
                                totalMb = state.totalMb,
                                primaryLabel = null,
                                onPrimaryClick = {},
                                secondaryLabel = strings.cancelDownloadAction,
                                onSecondaryClick = onCancelDownload
                            )
                        }

                        is UpdateUiState.ReadyToInstall -> {
                            UpdateDetailsContent(
                                info = state.info,
                                statusLabel = strings.readyToInstallStatus,
                                progress = 1f,
                                downloadedMb = state.info.apkSizeMb,
                                totalMb = state.info.apkSizeMb,
                                primaryLabel = strings.installUpdateAction,
                                onPrimaryClick = { onInstallApk(File(state.apkFilePath)) },
                                secondaryLabel = strings.close,
                                onSecondaryClick = onDismiss
                            )
                        }

                        is UpdateUiState.PermissionRequired -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.InstallMobile,
                                    contentDescription = null,
                                    tint = LiquidGlassPalette.AccentSky,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = strings.installPermTitle,
                                    color = glass.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = strings.installPermBody,
                                    color = glass.secondaryText,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                CyanTealCtaButton(
                                    onClick = onRequestInstallPermission,
                                    cornerRadius = 18.dp,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(strings.openSettings, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold)
                                }
                                OutlinedButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(strings.cancel, color = glass.primaryText)
                                }
                            }
                        }

                        is UpdateUiState.Error -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = LiquidGlassPalette.RecordRedGlow,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = strings.updateErrorTitle,
                                    color = glass.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = state.message,
                                    color = glass.secondaryText,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                CyanTealCtaButton(
                                    onClick = {
                                        if (state.info != null) onStartDownload(state.info) else onRetry()
                                    },
                                    cornerRadius = 18.dp,
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = LiquidGlassPalette.DarkOnCta, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.retry, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold)
                                }
                                OutlinedButton(
                                    onClick = onDismiss,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text(strings.cancel, color = glass.primaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateDetailsContent(
    info: AppUpdateInfo,
    statusLabel: String,
    progress: Float?,
    downloadedMb: String?,
    totalMb: String?,
    primaryLabel: String?,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String,
    onSecondaryClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, LiquidGlassPalette.AccentSky.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.screen_recorder_icon_1797370811216),
                contentDescription = strings.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = statusLabel,
                    color = glass.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                BidiLtrText(
                    text = strings.currentVersionLabel(BuildConfig.VERSION_NAME),
                    color = LiquidGlassPalette.AccentSky,
                    style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = LiquidGlassPalette.AccentTeal,
                modifier = Modifier.size(24.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassPill(modifier = Modifier.weight(1f).height(34.dp)) {
                BidiLtrText(
                    text = info.releaseDate,
                    color = glass.primaryText,
                    style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
            LiquidGlassPill(modifier = Modifier.weight(0.9f).height(34.dp)) {
                BidiLtrText(
                    text = "${info.apkSizeMb} MB",
                    color = glass.primaryText,
                    style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
            LiquidGlassPill(selected = true, modifier = Modifier.weight(1.3f).height(34.dp)) {
                val arrow = if (strings.language == AppLanguage.ARABIC) "←" else "→"
                BidiLtrText(
                    text = "v${BuildConfig.VERSION_NAME} $arrow v${info.versionName}",
                    color = LiquidGlassPalette.AccentSky,
                    style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }

        if (progress != null) {
            val pct = (progress * 100).toInt().coerceIn(0, 100)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.downloadProgressLabel,
                        color = glass.secondaryText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    BidiLtrText(
                        text = "$pct%",
                        color = LiquidGlassPalette.AccentTeal,
                        style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = LiquidGlassPalette.AccentSky,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round
                )
                if (downloadedMb != null && totalMb != null) {
                    Text(
                        text = strings.downloadedSizeFormat(downloadedMb, totalMb),
                        color = glass.secondaryText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 170.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .padding(12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = strings.changelogTitle,
                color = LiquidGlassPalette.AccentSky,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            info.changelog.forEach { item ->
                Text(
                    text = "• $item",
                    color = glass.secondaryText,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        if (primaryLabel != null) {
            CyanTealCtaButton(
                onClick = onPrimaryClick,
                cornerRadius = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("update_primary_action_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, tint = LiquidGlassPalette.DarkOnCta, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(primaryLabel, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }

        OutlinedButton(
            onClick = onSecondaryClick,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("update_secondary_action_button")
        ) {
            Text(secondaryLabel, color = glass.primaryText, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ProUnlockedComparisonSheet(onDismiss: () -> Unit) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.ARABIC
    val rows = if (isAr) {
        listOf(
            Triple("تسجيل الشاشة", "✓", "✓"),
            Triple("معدل الإطارات (FPS)", "60 FPS", "تلقائي + 120 FPS"),
            Triple("معدل بت الفيديو", "24 Mbps", "حتى 48 Mbps"),
            Triple("جودة الصوت (AAC)", "192 kbps", "حتى 320 kbps"),
            Triple("مدة الإعادة الفورية", "30 ثانية", "حتى دقيقتين"),
            Triple("ترميز الفيديو", "H.264", "HEVC + H.264")
        )
    } else {
        listOf(
            Triple("Screen Recording", "✓", "✓"),
            Triple("Frame Rate (FPS)", "60 FPS", "Auto + 120 FPS"),
            Triple("Video Bitrate", "24 Mbps", "Up to 48 Mbps"),
            Triple("Audio Bitrate (AAC)", "192 kbps", "Up to 320 kbps"),
            Triple("Instant Replay", "30s", "Up to 2 mins"),
            Triple("Video Codec", "H.264", "HEVC + H.264")
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030710).copy(alpha = 0.74f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxCardHeight = maxHeight * 0.88f
            var sheetDragOffset by remember { mutableFloatStateOf(0f) }
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { sheetDragOffset = 0f },
                            onDragCancel = { sheetDragOffset = 0f }
                        ) { _, dragAmount ->
                            sheetDragOffset += dragAmount
                            if (sheetDragOffset > 110f) {
                                sheetDragOffset = 0f
                                onDismiss()
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                cornerRadius = 28.dp,
                contentPadding = 20.dp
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
                        Icon(
                            imageVector = Icons.Rounded.Diamond,
                            contentDescription = null,
                            tint = LiquidGlassPalette.AccentSky,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = strings.proSheetTitle,
                            color = glass.primaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        )
                        ProBadge()
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = glass.secondaryText)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(LiquidGlassPalette.AccentTeal.copy(alpha = 0.16f))
                            .border(1.dp, LiquidGlassPalette.AccentTeal.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = LiquidGlassPalette.AccentTeal,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.proSheetBanner,
                            color = glass.primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.proColFeature, color = glass.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
                        Text(strings.proColBasic, color = glass.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
                        Text(strings.proColPro, color = LiquidGlassPalette.AccentSky, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    rows.forEachIndexed { idx, (feat, freeVal, proVal) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(feat, color = glass.primaryText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.3f))
                            Text(freeVal, color = glass.secondaryText, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
                            Text(proVal, color = LiquidGlassPalette.AccentTeal, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                CyanTealCtaButton(
                    onClick = onDismiss,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.proContinueCta, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicySheet(onDismiss: () -> Unit) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030710).copy(alpha = 0.74f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxCardHeight = maxHeight * 0.86f
            var privacyDragOffset by remember { mutableFloatStateOf(0f) }
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { privacyDragOffset = 0f },
                            onDragCancel = { privacyDragOffset = 0f }
                        ) { _, dragAmount ->
                            privacyDragOffset += dragAmount
                            if (privacyDragOffset > 110f) {
                                privacyDragOffset = 0f
                                onDismiss()
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                cornerRadius = 28.dp,
                contentPadding = 20.dp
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
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = LiquidGlassPalette.AccentTeal
                        )
                        Text(
                            text = strings.privacyPolicyTitle,
                            color = glass.primaryText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = glass.secondaryText)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = LiquidGlassPalette.AccentSky, modifier = Modifier.size(18.dp))
                        Text(strings.privacyHeroLine, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Text(text = strings.privacyItem1, color = glass.secondaryText, fontSize = 13.sp, lineHeight = 20.sp)
                    Text(text = strings.privacyItem2, color = glass.secondaryText, fontSize = 13.sp, lineHeight = 20.sp)
                    Text(text = strings.privacyItem3, color = glass.secondaryText, fontSize = 13.sp, lineHeight = 20.sp)
                }

                Spacer(modifier = Modifier.height(14.dp))
                CyanTealCtaButton(
                    onClick = onDismiss,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.understood, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
fun InAppVideoPlayerSheet(
    video: RecordedVideo,
    bookmarksMs: List<Long> = emptyList(),
    trimEnabled: Boolean = true,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onTrim: () -> Unit = {},
    onSnapshot: (Long) -> Unit = {},
    onRequestDelete: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF030710).copy(alpha = 0.82f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            var playerDragOffset by remember { mutableFloatStateOf(0f) }
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { playerDragOffset = 0f },
                            onDragCancel = { playerDragOffset = 0f }
                        ) { _, dragAmount ->
                            playerDragOffset += dragAmount
                            if (playerDragOffset > 110f) {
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
                contentPadding = 16.dp
            ) {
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
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = glass.secondaryText)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .border(1.dp, glass.accentPrimary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(Uri.parse(video.uriString))
                                setOnPreparedListener { mp: MediaPlayer ->
                                    mp.isLooping = false
                                    start()
                                }
                                videoViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (bookmarksMs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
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
                                onClick = { videoViewRef?.seekTo(bm.toInt()) },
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

                if (trimEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTrim,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = glass.accentSecondary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.trimAction, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        OutlinedButton(
                            onClick = { onSnapshot(videoViewRef?.currentPosition?.toLong() ?: 0L) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = glass.accentPrimary, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.snapshotAction, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CyanTealCtaButton(
                        onClick = onShare,
                        cornerRadius = 16.dp,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = LiquidGlassPalette.DarkOnCta, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.shareAction, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = onRequestDelete,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = LiquidGlassPalette.RecordRedGlow, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.deleteAction, color = LiquidGlassPalette.RecordRedGlow, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
