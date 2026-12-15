package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AudioBitrateOption
import com.example.model.AudioCaptureMode
import com.example.model.AudioChannelsOption
import com.example.model.BitrateOption
import com.example.model.FrameRateOption
import com.example.model.RecorderSettings
import com.example.model.ReplayQualityPreset
import com.example.model.StoragePresetLocation
import com.example.model.VideoPreset
import com.example.model.VideoResolution
import com.example.ui.components.BidiLtrText
import com.example.ui.components.CyanTealCtaButton
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.ProBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.TabularNumberStyle

@Composable
fun VideoSettingsModalSheet(
    settings: RecorderSettings,
    resolvedSummary: String,
    onApplyPreset: (VideoPreset) -> Unit,
    onSelectResolution: (VideoResolution) -> Unit,
    onSelectFrameRate: (FrameRateOption) -> Unit,
    onSelectBitrate: (BitrateOption) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    var activePicker by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF02060D).copy(alpha = 0.68f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val maxCardHeight = maxHeight * 0.90f
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("video_settings_modal"),
                cornerRadius = 28.dp,
                contentPadding = 20.dp
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(44.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.35f))
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.videoSettingsDialogTitle,
                    color = glass.primaryText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    // 3 Quick Presets: Optimal | YouTube | Smaller files
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(VideoPreset.OPTIMAL, VideoPreset.YOUTUBE, VideoPreset.SMALLER_FILES).forEach { preset ->
                            val selected = settings.videoPreset == preset
                            LiquidGlassPill(
                                selected = selected,
                                onClick = { onApplyPreset(preset) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("video_preset_${preset.name.lowercase()}")
                            ) {
                                Text(
                                    text = preset.label(lang),
                                    color = if (selected) Color.White else glass.primaryText,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = settings.videoPreset.description(lang),
                        color = glass.secondaryText,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    VideoSettingDrillRow(
                        icon = Icons.Rounded.Monitor,
                        title = strings.resolutionTitle,
                        value = settings.resolution.label(lang),
                        subtitle = strings.resolutionSubtitle,
                        isPro = settings.resolution.isPro,
                        onClick = { activePicker = "res" }
                    )
                    VideoSettingDrillRow(
                        icon = Icons.Rounded.Speed,
                        title = strings.frameRateTitle,
                        value = settings.frameRate.label(lang),
                        subtitle = strings.frameRateSubtitle,
                        isPro = settings.frameRate.isPro,
                        onClick = { activePicker = "fps" }
                    )
                    VideoSettingDrillRow(
                        icon = Icons.Rounded.HighQuality,
                        title = strings.videoBitrateTitle,
                        value = settings.bitrate.label(lang),
                        subtitle = strings.videoBitrateSubtitle,
                        isPro = settings.bitrate.isPro,
                        onClick = { activePicker = "bitrate" }
                    )

                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f), modifier = Modifier.padding(vertical = 10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = LiquidGlassPalette.AccentSky,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = strings.recordsAsLabel(settings.resolution.short(lang)),
                                color = glass.secondaryText,
                                fontSize = 11.sp
                            )
                            BidiLtrText(
                                text = resolvedSummary,
                                color = glass.primaryText,
                                style = TabularNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                CyanTealCtaButton(
                    onClick = onDismiss,
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(strings.done, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    when (activePicker) {
        "res" -> GlassOptionsDialog(
            title = strings.resolutionTitle,
            options = VideoResolution.entries.map {
                OptionItem(it, it.label(lang), null, it.isPro)
            },
            selected = settings.resolution,
            onSelect = {
                onSelectResolution(it)
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )
        "fps" -> GlassOptionsDialog(
            title = strings.frameRateTitle,
            options = FrameRateOption.entries.map {
                OptionItem(it, it.label(lang), null, it.isPro)
            },
            selected = settings.frameRate,
            onSelect = {
                onSelectFrameRate(it)
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )
        "bitrate" -> GlassOptionsDialog(
            title = strings.videoBitrateTitle,
            options = BitrateOption.entries.map {
                OptionItem(it, it.label(lang), null, it.isPro)
            },
            selected = settings.bitrate,
            onSelect = {
                onSelectBitrate(it)
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )
    }
}

@Composable
private fun VideoSettingDrillRow(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    isPro: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassIconBadge(icon = icon, tint = LiquidGlassPalette.AccentSky, size = 38.dp)
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (isPro) ProBadge()
            }
            Text(value, color = LiquidGlassPalette.AccentTeal, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = glass.secondaryText, fontSize = 11.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = glass.secondaryText)
    }
}

data class OptionItem<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
    val isPro: Boolean = false
)

@Composable
fun <T> GlassOptionsDialog(
    title: String,
    subtitle: String? = null,
    options: List<OptionItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF02060D).copy(alpha = 0.68f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxCardHeight = maxHeight * 0.86f
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("glass_options_dialog"),
                cornerRadius = 28.dp,
                contentPadding = 20.dp
            ) {
                Text(title, color = glass.primaryText, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(subtitle, color = glass.secondaryText, fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    options.forEach { opt ->
                        val isSelected = opt.value == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) LiquidGlassPalette.AccentSky.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) LiquidGlassPalette.AccentSky.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onSelect(opt.value) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = opt.title,
                                        color = glass.primaryText,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                    if (opt.isPro) {
                                        ProBadge()
                                        Icon(
                                            imageVector = Icons.Rounded.LockOpen,
                                            contentDescription = strings.freeUnlockedDesc,
                                            tint = LiquidGlassPalette.AccentMint,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                if (opt.subtitle != null) {
                                    Text(opt.subtitle, color = glass.secondaryText, fontSize = 11.sp)
                                }
                            }
                            RadioButton(selected = isSelected, onClick = { onSelect(opt.value) })
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel, color = LiquidGlassPalette.AccentSky, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SaveLocationGlassDialog(
    settings: RecorderSettings,
    onSelectPreset: (StoragePresetLocation, String?) -> Unit,
    onPickSafFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    var customFolderText by remember(settings.customSubfolderName) {
        mutableStateOf(settings.customSubfolderName)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF02060D).copy(alpha = 0.68f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val maxCardHeight = maxHeight * 0.88f
            LiquidGlassCard(
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("save_location_dialog"),
                cornerRadius = 28.dp,
                contentPadding = 20.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassIconBadge(icon = Icons.Rounded.FolderOpen, tint = LiquidGlassPalette.AccentTeal, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.saveLocationDialogTitle, color = glass.primaryText, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text(strings.saveLocationDialogSubtitle, color = glass.secondaryText, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        StoragePresetLocation.MOVIES_SCREEN,
                        StoragePresetLocation.DCIM_SCREEN,
                        StoragePresetLocation.MOVIES_CAPTURES,
                        StoragePresetLocation.CUSTOM_SUBFOLDER
                    ).forEach { preset ->
                        val isSelected = settings.storagePreset == preset
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) LiquidGlassPalette.AccentSky.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) LiquidGlassPalette.AccentSky.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    if (preset == StoragePresetLocation.CUSTOM_SUBFOLDER) {
                                        onSelectPreset(preset, customFolderText)
                                    } else {
                                        onSelectPreset(preset, null)
                                        onDismiss()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.label(lang),
                                    color = glass.primaryText,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                                if (preset == StoragePresetLocation.CUSTOM_SUBFOLDER) {
                                    BidiLtrText(
                                        text = "Movies/${customFolderText.trim().ifBlank { "Screen" }}",
                                        color = LiquidGlassPalette.AccentTeal,
                                        style = TabularNumberStyle.copy(fontSize = 11.sp)
                                    )
                                }
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    if (preset == StoragePresetLocation.CUSTOM_SUBFOLDER) {
                                        onSelectPreset(preset, customFolderText)
                                    } else {
                                        onSelectPreset(preset, null)
                                        onDismiss()
                                    }
                                }
                            )
                        }
                    }

                    // Custom subfolder editor
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customFolderText,
                            onValueChange = { customFolderText = it },
                            singleLine = true,
                            label = { Text(strings.customSubfolderLabel, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                        CyanTealCtaButton(
                            onClick = {
                                onSelectPreset(StoragePresetLocation.CUSTOM_SUBFOLDER, customFolderText)
                                onDismiss()
                            },
                            cornerRadius = 14.dp,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(strings.applyCustomSubfolder, color = LiquidGlassPalette.DarkOnCta, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    if (!settings.safTreeUri.isNullOrBlank()) {
                        val isSafSelected = settings.storagePreset == StoragePresetLocation.SAF_TREE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSafSelected) LiquidGlassPalette.AccentTeal.copy(alpha = 0.18f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .clickable {
                                    onSelectPreset(StoragePresetLocation.SAF_TREE, null)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = StoragePresetLocation.SAF_TREE.label(lang),
                                    color = glass.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = settings.safFolderDisplayName ?: "",
                                    color = LiquidGlassPalette.AccentTeal,
                                    fontSize = 12.sp
                                )
                            }
                            RadioButton(
                                selected = isSafSelected,
                                onClick = {
                                    onSelectPreset(StoragePresetLocation.SAF_TREE, null)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    CyanTealCtaButton(
                        onClick = {
                            onDismiss()
                            onPickSafFolder()
                        },
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pick_saf_folder_button")
                    ) {
                        Icon(
                            Icons.Rounded.CreateNewFolder,
                            contentDescription = null,
                            tint = LiquidGlassPalette.DarkOnCta,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.chooseCustomDeviceFolder,
                            color = LiquidGlassPalette.DarkOnCta,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(14.dp)) {
                        Text(strings.close, color = glass.primaryText, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun AudioSourceGlassDialog(
    selected: AudioCaptureMode,
    onSelect: (AudioCaptureMode) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    GlassOptionsDialog(
        title = strings.audioSourceTitle,
        subtitle = strings.audioSourceSubtitle,
        options = AudioCaptureMode.entries.map { OptionItem(it, it.label(lang), it.description(lang)) },
        selected = selected,
        onSelect = onSelect,
        onDismiss = onDismiss
    )
}

@Composable
fun AudioChannelsGlassDialog(
    selected: AudioChannelsOption,
    onSelect: (AudioChannelsOption) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    GlassOptionsDialog(
        title = strings.audioChannelsTitle,
        subtitle = strings.audioChannelsSubtitle,
        options = AudioChannelsOption.entries.map { OptionItem(it, it.label(lang), it.subtitle(lang)) },
        selected = selected,
        onSelect = onSelect,
        onDismiss = onDismiss
    )
}

@Composable
fun AudioQualityGlassDialog(
    selected: AudioBitrateOption,
    onSelect: (AudioBitrateOption) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    GlassOptionsDialog(
        title = strings.audioQualityTitle,
        subtitle = strings.audioQualitySubtitle,
        options = AudioBitrateOption.entries.map { OptionItem(it, it.label, null, it.isPro) },
        selected = selected,
        onSelect = onSelect,
        onDismiss = onDismiss
    )
}

@Composable
fun ClipQualityGlassDialog(
    selected: ReplayQualityPreset,
    onSelect: (ReplayQualityPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = strings.language
    GlassOptionsDialog(
        title = strings.clipQualityTitle,
        options = ReplayQualityPreset.entries.map {
            OptionItem(it, "${it.label(lang)} · ${it.shortSpec}", null, false)
        },
        selected = selected,
        onSelect = onSelect,
        onDismiss = onDismiss
    )
}
