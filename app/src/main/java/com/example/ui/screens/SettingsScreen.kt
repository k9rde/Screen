package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.example.model.AppLanguage
import com.example.model.AuraAccentTheme
import com.example.model.AudioBitrateOption
import com.example.model.AudioCaptureMode
import com.example.model.AudioChannelsOption
import com.example.model.BitrateOption
import com.example.model.CountdownOption
import com.example.model.CursorSizeOption
import com.example.model.CursorStyle
import com.example.model.FrameRateOption
import com.example.model.RecorderSettings
import com.example.model.ReplayLengthOption
import com.example.model.ReplayQualityPreset
import com.example.model.SettingsSubTab
import com.example.model.StoragePresetLocation
import com.example.model.VideoCodecFormat
import com.example.model.VideoOrientation
import com.example.model.VideoPreset
import com.example.model.VideoResolution
import com.example.ui.components.BidiLtrText
import com.example.ui.components.ContactDeveloperCard
import com.example.ui.components.GlassIconBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSegmentedBar
import com.example.ui.components.LiquidGlassSlider
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.ProBadge
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LiquidGlassPalette
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.roundToInt

private enum class ActiveSettingsDialog {
    NONE,
    LANGUAGE,
    COUNTDOWN_TIME,
    CURSOR_STYLE,
    CURSOR_SIZE,
    SAVE_LOCATION,
    VIDEO_SETTINGS,
    VIDEO_FORMAT,
    ORIENTATION,
    AUDIO_SOURCE,
    AUDIO_CHANNELS,
    AUDIO_QUALITY,
    CLIP_QUALITY,
    REPLAY_LENGTH,
    REPLAY_ORIENTATION
}

@Composable
fun SettingsScreen(
    settings: RecorderSettings,
    subTab: SettingsSubTab,
    currentVersion: String,
    resolvedSummary: String,
    isBatteryOptimizedIgnored: Boolean,
    hasOverlayPermission: Boolean,
    detectedMaxRefreshRateHz: Int,
    onSelectSubTab: (SettingsSubTab) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenProSheet: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onRequestAddQuickTile: () -> Unit,
    onOpenBatteryOptimization: () -> Unit,
    onPickSafFolder: () -> Unit,
    onResetDefaults: () -> Unit,
    // Mutations
    onSetLanguage: (AppLanguage) -> Unit,
    onSetGlassOpacity: (Float) -> Unit,
    onSetGlassBlurBoost: (Boolean) -> Unit,
    onSetHighRefreshRateUi: (Boolean) -> Unit,
    onSetQuickTileEnabled: (Boolean) -> Unit,
    onSetCountdownEnabled: (Boolean) -> Unit,
    onSetCountdown: (CountdownOption) -> Unit,
    onSetKeepRecordingScreenOff: (Boolean) -> Unit,
    onToggleShowMouseCursor: (Boolean) -> Unit,
    onSetCursorStyle: (CursorStyle) -> Unit,
    onSetCursorSize: (CursorSizeOption) -> Unit,
    onSetStoragePreset: (StoragePresetLocation, String?) -> Unit,
    onApplyVideoPreset: (VideoPreset) -> Unit,
    onSetResolution: (VideoResolution) -> Unit,
    onSetFrameRate: (FrameRateOption) -> Unit,
    onSetBitrate: (BitrateOption) -> Unit,
    onSetVideoCodec: (VideoCodecFormat) -> Unit,
    onSetOrientation: (VideoOrientation) -> Unit,
    onSetAudioMode: (AudioCaptureMode) -> Unit,
    onSetAudioChannels: (AudioChannelsOption) -> Unit,
    onSetAudioBitrate: (AudioBitrateOption) -> Unit,
    onSetShowOlderRecordings: (Boolean) -> Unit,
    onSetWriteStraightToGallery: (Boolean) -> Unit,
    onSetFastFileSaving: (Boolean) -> Unit,
    onSetBypassFileCache: (Boolean) -> Unit,
    onSetReplayQuality: (ReplayQualityPreset) -> Unit,
    onSetReplayLength: (ReplayLengthOption) -> Unit,
    onSetReplayInternalAudio: (Boolean) -> Unit,
    onSetReplayOrientation: (VideoOrientation) -> Unit,
    onSetSoundFx: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onSetSingleAppChoice: (Boolean) -> Unit,
    onToggleFloatingPill: (Boolean) -> Unit,
    onToggleFadeInk: (Boolean) -> Unit,
    onSetLiveBookmarks: (Boolean) -> Unit,
    onSetInAppTrimmer: (Boolean) -> Unit,
    onSetPostRecordSheet: (Boolean) -> Unit,
    onSetAccentTheme: (AuraAccentTheme) -> Unit,
    onSetOrbitalCountdown: (Boolean) -> Unit,
    onSetLiveAudioRing: (Boolean) -> Unit,
    onSetGyroShimmer: (Boolean) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val strings = LocalAppStrings.current
    val lang = strings.language
    var activeDialog by remember { mutableStateOf(ActiveSettingsDialog.NONE) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.settingsTitle,
                    color = glass.primaryText,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassPill(
                        selected = settings.highRefreshRateUi,
                        accentColor = LiquidGlassPalette.AccentTeal,
                        modifier = Modifier.height(30.dp)
                    ) {
                        BidiLtrText(
                            text = "${detectedMaxRefreshRateHz}Hz",
                            color = LiquidGlassPalette.AccentTeal,
                            style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 9.dp)
                        )
                    }
                    LiquidGlassPill(selected = true, modifier = Modifier.height(30.dp)) {
                        BidiLtrText(
                            text = currentVersion,
                            color = LiquidGlassPalette.AccentSky,
                            style = TabularNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // iOS 26 Translucent Segmented Control: Recordings | Instant Replay
            LiquidGlassSegmentedBar(
                items = SettingsSubTab.entries,
                selectedItem = subTab,
                onSelect = onSelectSubTab,
                labelProvider = { it.label(lang) },
                testTagPrefix = "settings_subtab"
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 132.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (subTab == SettingsSubTab.RECORDINGS) {
                    // 1. Pro Unlocked Showcase Banner
                    item(key = "pro_banner") {
                        LiquidGlassCard(
                            cornerRadius = 24.dp,
                            accentTint = LiquidGlassPalette.AccentSky,
                            onClick = onOpenProSheet,
                            contentPadding = 16.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GlassIconBadge(
                                    icon = Icons.Rounded.Diamond,
                                    tint = LiquidGlassPalette.AccentTeal,
                                    size = 44.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = strings.proBannerTitle,
                                            color = glass.primaryText,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp
                                        )
                                        ProBadge()
                                    }
                                    Text(
                                        text = strings.proBannerSubtitle,
                                        color = glass.secondaryText,
                                        fontSize = 12.sp
                                    )
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = glass.secondaryText)
                            }
                        }
                    }

                    // 2. Updates & Version Control
                    item(key = "updates") {
                        SettingsSectionTitle(strings.sectionUpdates)
                        SettingsGroupCard {
                            SettingsClickableRow(
                                icon = Icons.Rounded.SystemUpdate,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.checkUpdatesTitle,
                                subtitle = strings.checkUpdatesSubtitle(currentVersion),
                                onClick = onCheckUpdates,
                                testTag = "check_updates_button"
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Cached,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.autoCheckUpdatesTitle,
                                subtitle = strings.autoCheckUpdatesSubtitle,
                                checked = settings.autoCheckUpdates,
                                onCheckedChange = onSetAutoCheckUpdates
                            )
                        }
                    }

                    // 3. Appearance, Language, High Refresh Rate & Live Glass Opacity Slider
                    item(key = "appearance") {
                        SettingsSectionTitle(strings.sectionAppearance)
                        SettingsGroupCard {
                            SettingsClickableRow(
                                icon = Icons.Rounded.Language,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.languageTitle,
                                subtitle = settings.language.labelNative,
                                onClick = { activeDialog = ActiveSettingsDialog.LANGUAGE },
                                testTag = "language_selector_row"
                            )
                            SettingsDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val pct = (settings.glassOpacity * 100).roundToInt()
                                val modeLabel = when {
                                    settings.glassOpacity < 0.20f -> strings.glassModeClear
                                    settings.glassOpacity <= 0.55f -> strings.glassModeLiquid
                                    else -> strings.glassModeFrosted
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        GlassIconBadge(icon = Icons.Rounded.Opacity, tint = LiquidGlassPalette.AccentSky)
                                        Text(
                                            text = strings.glassOpacityTitle,
                                            color = glass.primaryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    LiquidGlassPill(
                                        selected = true,
                                        accentColor = LiquidGlassPalette.AccentTeal,
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        BidiLtrText(
                                            text = "$pct% · $modeLabel",
                                            color = LiquidGlassPalette.AccentTeal,
                                            style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 9.dp)
                                        )
                                    }
                                }
                                LiquidGlassSlider(
                                    value = settings.glassOpacity.coerceIn(0.04f, 0.90f),
                                    onValueChange = onSetGlassOpacity,
                                    valueRange = 0.04f..0.90f,
                                    modifier = Modifier.testTag("glass_opacity_slider")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val presets = listOf(
                                        Triple(strings.glassModeClear, 0.04f, settings.glassOpacity < 0.20f),
                                        Triple(strings.glassModeLiquid, 0.28f, settings.glassOpacity in 0.20f..0.55f),
                                        Triple(strings.glassModeFrosted, 0.82f, settings.glassOpacity > 0.55f)
                                    )
                                    presets.forEach { (label, targetValue, isSelected) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { onSetGlassOpacity(targetValue) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            LiquidGlassPill(
                                                selected = isSelected,
                                                accentColor = LiquidGlassPalette.AccentSky,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(34.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (isSelected) Color.White else glass.secondaryText,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.BlurOn,
                                iconTint = LiquidGlassPalette.OrbIndigo,
                                title = strings.ambientGlowTitle,
                                subtitle = strings.ambientGlowSubtitle,
                                checked = settings.glassBlurBoost,
                                onCheckedChange = onSetGlassBlurBoost
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Speed,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.highRefreshRateTitle,
                                subtitle = strings.highRefreshRateSubtitle(detectedMaxRefreshRateHz),
                                checked = settings.highRefreshRateUi,
                                onCheckedChange = onSetHighRefreshRateUi,
                                testTag = "high_refresh_rate_switch"
                            )
                            SettingsDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    GlassIconBadge(icon = Icons.Rounded.Palette, tint = glass.accentPrimary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.accentThemeTitle,
                                            color = glass.primaryText,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = settings.accentTheme.label(lang),
                                            color = glass.accentPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AuraAccentTheme.entries.forEach { themeOption ->
                                        val isSelected = settings.accentTheme == themeOption
                                        val primary = Color(themeOption.primaryHex)
                                        val secondary = Color(themeOption.secondaryHex)
                                        val swatchBrush = remember(themeOption) {
                                            androidx.compose.ui.graphics.Brush.linearGradient(
                                                listOf(primary, secondary)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { onSetAccentTheme(themeOption) }
                                                .testTag("aura_theme_${themeOption.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isSelected) 38.dp else 32.dp)
                                                    .clip(CircleShape)
                                                    .background(swatchBrush)
                                                    .border(
                                                        width = if (isSelected) 2.5.dp else 1.dp,
                                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.35f),
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.AutoAwesome,
                                iconTint = glass.accentPrimary,
                                title = strings.orbitalCountdownTitle,
                                subtitle = strings.orbitalCountdownSubtitle,
                                checked = settings.orbitalCountdownEnabled,
                                onCheckedChange = onSetOrbitalCountdown,
                                testTag = "orbital_countdown_switch"
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.GraphicEq,
                                iconTint = glass.accentSecondary,
                                title = strings.liveAudioRingTitle,
                                subtitle = strings.liveAudioRingSubtitle,
                                checked = settings.liveAudioRingEnabled,
                                onCheckedChange = onSetLiveAudioRing,
                                testTag = "live_audio_ring_switch"
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.BlurOn,
                                iconTint = glass.accentTertiary,
                                title = strings.gyroShimmerTitle,
                                subtitle = strings.gyroShimmerSubtitle,
                                checked = settings.gyroShimmerEnabled,
                                onCheckedChange = onSetGyroShimmer,
                                testTag = "gyro_shimmer_switch"
                            )
                        }
                    }

                    // 3b. Exclusive Smart Features (All individually toggleable ON/OFF)
                    item(key = "exclusive") {
                        SettingsSectionTitle(strings.sectionExclusive)
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.PictureInPictureAlt,
                                iconTint = glass.accentPrimary,
                                title = strings.floatingPillTitle,
                                subtitle = if (!hasOverlayPermission) {
                                    "${strings.floatingPillSubtitle} (${strings.cursorPermissionNeeded})"
                                } else {
                                    strings.floatingPillSubtitle
                                },
                                checked = settings.floatingPillEnabled,
                                onCheckedChange = onToggleFloatingPill,
                                testTag = "floating_pill_switch"
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Draw,
                                iconTint = LiquidGlassPalette.ProGoldStart,
                                title = strings.fadeInkTitle,
                                subtitle = if (!hasOverlayPermission) {
                                    "${strings.fadeInkSubtitle} (${strings.cursorPermissionNeeded})"
                                } else {
                                    strings.fadeInkSubtitle
                                },
                                checked = settings.fadeInkEnabled,
                                onCheckedChange = onToggleFadeInk,
                                testTag = "fade_ink_switch"
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Bookmark,
                                iconTint = LiquidGlassPalette.ProGoldStart,
                                title = strings.liveBookmarksTitle,
                                subtitle = strings.liveBookmarksSubtitle,
                                checked = settings.liveBookmarksEnabled,
                                onCheckedChange = onSetLiveBookmarks,
                                testTag = "live_bookmarks_switch"
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.ContentCut,
                                iconTint = glass.accentSecondary,
                                title = strings.inAppTrimmerTitle,
                                subtitle = strings.inAppTrimmerSubtitle,
                                checked = settings.inAppTrimmerEnabled,
                                onCheckedChange = onSetInAppTrimmer,
                                testTag = "in_app_trimmer_switch"
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.SmartDisplay,
                                iconTint = glass.accentPrimary,
                                title = strings.postRecordToggleTitle,
                                subtitle = strings.postRecordToggleSubtitle,
                                checked = settings.postRecordSheetEnabled,
                                onCheckedChange = onSetPostRecordSheet,
                                testTag = "post_record_sheet_switch"
                            )
                        }
                    }

                    // 4. Controls & Power / Uninterrupted Screen-Off Recording
                    item(key = "controls") {
                        SettingsSectionTitle(strings.sectionControls)
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.DashboardCustomize,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.quickTileTitle,
                                subtitle = strings.quickTileSubtitle,
                                checked = settings.quickTileEnabled,
                                onCheckedChange = {
                                    onSetQuickTileEnabled(it)
                                    if (it) onRequestAddQuickTile()
                                }
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.HourglassTop,
                                iconTint = LiquidGlassPalette.ProGoldStart,
                                title = strings.countdownTitle,
                                subtitle = if (settings.countdownEnabled) {
                                    strings.countdownOnSubtitle(settings.countdown.label(lang))
                                } else strings.countdownOffSubtitle,
                                checked = settings.countdownEnabled,
                                onCheckedChange = onSetCountdownEnabled
                            )
                            if (settings.countdownEnabled) {
                                SettingsDivider()
                                SettingsClickableRow(
                                    icon = Icons.Rounded.Timer,
                                    iconTint = LiquidGlassPalette.AccentTeal,
                                    title = strings.countdownDurationTitle,
                                    subtitle = settings.countdown.label(lang),
                                    onClick = { activeDialog = ActiveSettingsDialog.COUNTDOWN_TIME }
                                )
                            }
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.PowerSettingsNew,
                                iconTint = LiquidGlassPalette.AccentMint,
                                title = strings.screenOffKeepTitle,
                                subtitle = strings.screenOffKeepSubtitle,
                                checked = settings.keepRecordingScreenOff,
                                onCheckedChange = onSetKeepRecordingScreenOff,
                                testTag = "keep_recording_screen_off_switch"
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.BatteryChargingFull,
                                iconTint = LiquidGlassPalette.AccentMint,
                                title = strings.avoidAbnormalStopTitle,
                                subtitle = if (isBatteryOptimizedIgnored) {
                                    strings.batteryAllowedSubtitle
                                } else {
                                    strings.batteryRequestSubtitle
                                },
                                onClick = onOpenBatteryOptimization
                            )
                        }
                    }

                    // 5. Mouse Cursor Overlay
                    item(key = "cursor") {
                        SettingsSectionTitle(strings.sectionCursor)
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Mouse,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.showCursorTitle,
                                subtitle = if (!hasOverlayPermission) {
                                    "${strings.showCursorSubtitle} (${strings.cursorPermissionNeeded})"
                                } else {
                                    strings.showCursorSubtitle
                                },
                                checked = settings.showMouseCursor,
                                onCheckedChange = onToggleShowMouseCursor,
                                testTag = "show_mouse_cursor_switch"
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.Style,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.cursorStyleTitle,
                                subtitle = settings.cursorStyle.label(lang),
                                onClick = { activeDialog = ActiveSettingsDialog.CURSOR_STYLE }
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.AspectRatio,
                                iconTint = LiquidGlassPalette.OrbIndigo,
                                title = strings.cursorSizeTitle,
                                subtitle = settings.cursorSize.label(lang),
                                onClick = { activeDialog = ActiveSettingsDialog.CURSOR_SIZE }
                            )
                        }
                    }

                    // 6. Video
                    item(key = "video") {
                        SettingsSectionTitle(strings.sectionVideo)
                        SettingsGroupCard {
                            SettingsClickableRow(
                                icon = Icons.Rounded.Tune,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.videoSettingsTitle,
                                subtitle = resolvedSummary,
                                isPro = settings.frameRate.isPro || settings.bitrate.isPro || settings.resolution.isPro,
                                onClick = { activeDialog = ActiveSettingsDialog.VIDEO_SETTINGS },
                                testTag = "video_settings_row"
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.Memory,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.videoCodecTitle,
                                subtitle = "${settings.videoCodec.label(lang)} — ${settings.videoCodec.subtitle(lang)}",
                                isPro = settings.videoCodec.isPro,
                                onClick = { activeDialog = ActiveSettingsDialog.VIDEO_FORMAT }
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.ScreenRotation,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.orientationTitle,
                                subtitle = settings.orientation.label(lang),
                                onClick = { activeDialog = ActiveSettingsDialog.ORIENTATION }
                            )
                        }
                    }

                    // 7. Audio
                    item(key = "audio") {
                        SettingsSectionTitle(strings.sectionAudio)
                        SettingsGroupCard {
                            SettingsClickableRow(
                                icon = Icons.Rounded.Mic,
                                iconTint = LiquidGlassPalette.RecordRedGlow,
                                title = strings.audioSourceTitle,
                                subtitle = settings.audioMode.label(lang),
                                onClick = { activeDialog = ActiveSettingsDialog.AUDIO_SOURCE },
                                testTag = "audio_source_row"
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.GraphicEq,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.audioChannelsTitle,
                                subtitle = settings.audioChannels.label(lang),
                                onClick = { activeDialog = ActiveSettingsDialog.AUDIO_CHANNELS }
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.HighQuality,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.audioQualityTitle,
                                subtitle = settings.audioBitrate.label,
                                isPro = settings.audioBitrate.isPro,
                                onClick = { activeDialog = ActiveSettingsDialog.AUDIO_QUALITY }
                            )
                        }
                    }

                    // 8. Storage Location, Sound FX, Haptics & General
                    item(key = "general") {
                        SettingsSectionTitle(strings.sectionGeneral)
                        SettingsGroupCard {
                            SettingsClickableRow(
                                icon = Icons.Rounded.FolderOpen,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.saveLocationTitle,
                                subtitle = settings.resolvedStorageLabel(lang),
                                onClick = { activeDialog = ActiveSettingsDialog.SAVE_LOCATION },
                                testTag = "save_location_row"
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.VolumeUp,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.soundFxTitle,
                                subtitle = strings.soundFxSubtitle,
                                checked = settings.soundFxEnabled,
                                onCheckedChange = onSetSoundFx
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Vibration,
                                iconTint = LiquidGlassPalette.OrbIndigo,
                                title = strings.hapticsTitle,
                                subtitle = strings.hapticsSubtitle,
                                checked = settings.hapticsEnabled,
                                onCheckedChange = onSetHaptics
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Layers,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.singleAppChoiceTitle,
                                subtitle = strings.singleAppChoiceSubtitle,
                                checked = settings.singleAppCaptureChoice,
                                onCheckedChange = onSetSingleAppChoice
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.PhotoLibrary,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.olderRecordingsTitle,
                                subtitle = if (settings.showOlderRecordings) strings.olderRecordingsOn else strings.olderRecordingsOff,
                                checked = settings.showOlderRecordings,
                                onCheckedChange = onSetShowOlderRecordings
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.PrivacyTip,
                                iconTint = LiquidGlassPalette.AccentMint,
                                title = strings.privacyPolicyTitle,
                                subtitle = strings.privacyPolicySubtitle,
                                onClick = onOpenPrivacyPolicy,
                                testTag = "privacy_policy_button"
                            )
                        }
                    }

                    // 9. Advanced
                    item(key = "advanced") {
                        SettingsSectionTitle(strings.sectionAdvanced)
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Download,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.writeStraightTitle,
                                subtitle = strings.writeStraightSubtitle,
                                checked = settings.writeStraightToGallery,
                                onCheckedChange = onSetWriteStraightToGallery
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Bolt,
                                iconTint = LiquidGlassPalette.ProGoldStart,
                                title = strings.fastSavingTitle,
                                subtitle = strings.fastSavingSubtitle,
                                checked = settings.fastFileSaving,
                                onCheckedChange = onSetFastFileSaving
                            )
                            SettingsDivider()
                            SettingsSwitchRow(
                                icon = Icons.Rounded.Science,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.bypassCacheTitle,
                                subtitle = if (settings.bypassFileCache) strings.bypassCacheOn else strings.bypassCacheOff,
                                checked = settings.bypassFileCache,
                                onCheckedChange = onSetBypassFileCache
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.Restore,
                                iconTint = LiquidGlassPalette.RecordRedGlow,
                                title = strings.resetDefaultsTitle,
                                subtitle = strings.resetDefaultsSubtitle,
                                onClick = onResetDefaults
                            )
                        }
                    }

                    // 10. Bottom Contact Developer Card (Official WhatsApp & Instagram Icons)
                    item(key = "contact_recordings") {
                        ContactDeveloperCard()
                    }
                } else {
                    // INSTANT REPLAY SETTINGS TAB
                    item(key = "replay_beta") {
                        LiquidGlassCard(
                            cornerRadius = 24.dp,
                            accentTint = LiquidGlassPalette.AccentTeal,
                            contentPadding = 16.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassIconBadge(
                                    icon = Icons.Rounded.Science,
                                    tint = LiquidGlassPalette.AccentTeal,
                                    size = 42.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.betaTitle, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(
                                        text = strings.betaBody,
                                        color = glass.secondaryText,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    item(key = "replay_clip") {
                        SettingsSectionTitle(strings.sectionClip)
                        SettingsGroupCard {
                            SettingsClickableRow(
                                icon = Icons.Rounded.HighQuality,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.clipQualityTitle,
                                subtitle = "${settings.replayQuality.label(lang)} · ${settings.replayQuality.shortSpec}",
                                onClick = { activeDialog = ActiveSettingsDialog.CLIP_QUALITY }
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.History,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.replayLengthTitle,
                                subtitle = strings.replayLengthSubtitle(settings.replayLength.label(lang)),
                                isPro = settings.replayLength.isPro,
                                onClick = { activeDialog = ActiveSettingsDialog.REPLAY_LENGTH }
                            )
                        }
                    }

                    item(key = "replay_capture") {
                        SettingsSectionTitle(strings.sectionCapture)
                        SettingsGroupCard {
                            SettingsSwitchRow(
                                icon = Icons.Rounded.VolumeUp,
                                iconTint = LiquidGlassPalette.AccentSky,
                                title = strings.replayInternalAudioTitle,
                                subtitle = strings.replayInternalAudioSubtitle,
                                checked = settings.replayInternalAudio,
                                onCheckedChange = onSetReplayInternalAudio
                            )
                            SettingsDivider()
                            SettingsClickableRow(
                                icon = Icons.Rounded.ScreenRotation,
                                iconTint = LiquidGlassPalette.AccentTeal,
                                title = strings.orientationTitle,
                                subtitle = settings.replayOrientation.label(lang),
                                onClick = { activeDialog = ActiveSettingsDialog.REPLAY_ORIENTATION }
                            )
                        }
                    }

                    item(key = "replay_space") {
                        val bytesPerSec = settings.replayQuality.bitrateBps / 8L
                        val rollingMb = ((bytesPerSec * settings.replayLength.seconds) / (1024.0 * 1024.0)).roundToInt()
                        val minRequiredMb = (rollingMb * 1.65).roundToInt().coerceAtLeast(64)
                        val maxClipMb = (rollingMb * 2).coerceAtLeast(96)

                        SettingsSectionTitle(strings.sectionSpaceNeeded)
                        SettingsGroupCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassIconBadge(icon = Icons.Rounded.Speed, tint = LiquidGlassPalette.AccentSky)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.sectionSpaceNeeded, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(
                                        text = strings.spaceNeededBody(minRequiredMb, rollingMb, maxClipMb),
                                        color = glass.secondaryText,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = strings.replayFooterNote,
                            color = glass.secondaryText,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }

                    item(key = "contact_replay") {
                        ContactDeveloperCard()
                    }
                }
            }
        }

        // Top-level Window Dialogs (always rendered cleanly above bottom navigation bar)
        when (activeDialog) {
            ActiveSettingsDialog.NONE -> Unit
            ActiveSettingsDialog.LANGUAGE -> GlassOptionsDialog(
                title = strings.languageTitle,
                options = AppLanguage.entries.map { OptionItem(it, it.labelNative) },
                selected = settings.language,
                onSelect = { onSetLanguage(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.COUNTDOWN_TIME -> GlassOptionsDialog(
                title = strings.countdownDurationTitle,
                options = CountdownOption.entries.filter { it != CountdownOption.NONE }.map { OptionItem(it, it.label(lang)) },
                selected = settings.countdown,
                onSelect = { onSetCountdown(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.CURSOR_STYLE -> GlassOptionsDialog(
                title = strings.cursorStyleTitle,
                options = CursorStyle.entries.map { OptionItem(it, it.label(lang)) },
                selected = settings.cursorStyle,
                onSelect = { onSetCursorStyle(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.CURSOR_SIZE -> GlassOptionsDialog(
                title = strings.cursorSizeTitle,
                options = CursorSizeOption.entries.map { OptionItem(it, it.label(lang)) },
                selected = settings.cursorSize,
                onSelect = { onSetCursorSize(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.SAVE_LOCATION -> SaveLocationGlassDialog(
                settings = settings,
                onSelectPreset = onSetStoragePreset,
                onPickSafFolder = onPickSafFolder,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.VIDEO_SETTINGS -> VideoSettingsModalSheet(
                settings = settings,
                resolvedSummary = resolvedSummary,
                onApplyPreset = onApplyVideoPreset,
                onSelectResolution = onSetResolution,
                onSelectFrameRate = onSetFrameRate,
                onSelectBitrate = onSetBitrate,
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.VIDEO_FORMAT -> GlassOptionsDialog(
                title = strings.videoCodecTitle,
                options = VideoCodecFormat.entries.map { OptionItem(it, it.label(lang), it.subtitle(lang), it.isPro) },
                selected = settings.videoCodec,
                onSelect = { onSetVideoCodec(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.ORIENTATION -> GlassOptionsDialog(
                title = strings.orientationTitle,
                options = VideoOrientation.entries.map { OptionItem(it, it.label(lang)) },
                selected = settings.orientation,
                onSelect = { onSetOrientation(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.AUDIO_SOURCE -> AudioSourceGlassDialog(
                selected = settings.audioMode,
                onSelect = { onSetAudioMode(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.AUDIO_CHANNELS -> AudioChannelsGlassDialog(
                selected = settings.audioChannels,
                onSelect = { onSetAudioChannels(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.AUDIO_QUALITY -> AudioQualityGlassDialog(
                selected = settings.audioBitrate,
                onSelect = { onSetAudioBitrate(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.CLIP_QUALITY -> ClipQualityGlassDialog(
                selected = settings.replayQuality,
                onSelect = { onSetReplayQuality(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.REPLAY_LENGTH -> GlassOptionsDialog(
                title = strings.replayLengthTitle,
                subtitle = strings.freeUnlockedDesc,
                options = ReplayLengthOption.entries.map { OptionItem(it, it.label(lang), null, it.isPro) },
                selected = settings.replayLength,
                onSelect = { onSetReplayLength(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
            ActiveSettingsDialog.REPLAY_ORIENTATION -> GlassOptionsDialog(
                title = strings.orientationTitle,
                options = VideoOrientation.entries.map { OptionItem(it, it.label(lang)) },
                selected = settings.replayOrientation,
                onSelect = { onSetReplayOrientation(it); activeDialog = ActiveSettingsDialog.NONE },
                onDismiss = { activeDialog = ActiveSettingsDialog.NONE }
            )
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        color = LiquidGlassPalette.AccentSky,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    LiquidGlassCard(
        cornerRadius = 24.dp,
        contentPadding = 14.dp,
        content = content
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.10f),
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector,
    iconTint: Color = LiquidGlassPalette.AccentSky,
    title: String,
    subtitle: String,
    isPro: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    val rowShape = remember { RoundedCornerShape(16.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .then(tagMod),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassIconBadge(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    color = glass.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isPro) ProBadge()
            }
            Text(
                text = subtitle,
                color = glass.secondaryText,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = glass.secondaryText)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    iconTint: Color = LiquidGlassPalette.AccentSky,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    val rowShape = remember { RoundedCornerShape(16.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .then(tagMod),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassIconBadge(icon = icon, tint = iconTint)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = glass.primaryText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, color = glass.secondaryText, fontSize = 12.sp)
        }
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
