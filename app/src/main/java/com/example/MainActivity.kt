package com.example

import android.Manifest
import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.hardware.display.DisplayManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.AudioCaptureMode
import com.example.model.MainTab
import com.example.model.RecordedVideo
import com.example.model.RecordingStatus
import com.example.model.UpdateUiState
import com.example.recorder.ScreenQuickTileService
import com.example.recorder.ScreenRecordService
import com.example.ui.components.AmbientAuroraBackground
import com.example.ui.components.CelebrationParticlesOverlay
import com.example.ui.components.DeleteConfirmationDialog
import com.example.ui.components.GlassBottomNavigationBar
import com.example.ui.components.GlassVideoTrimmerDialog
import com.example.ui.components.GyroShimmerHost
import com.example.ui.components.InAppCursorHost
import com.example.ui.components.InAppUpdateModalOverlay
import com.example.ui.components.InAppVideoPlayerSheet
import com.example.ui.components.OrbitalLiquidCountdownOverlay
import com.example.ui.components.PermissionsOnboardingSheet
import com.example.ui.components.PostRecordSummarySheet
import com.example.ui.components.PrivacyPolicySheet
import com.example.ui.components.ProUnlockedComparisonSheet
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideosScreen
import com.example.ui.theme.ScreenTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TRIGGER_RECORD = "extra_trigger_record"
    }

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val status by viewModel.recordingStatus.collectAsStateWithLifecycle()
            val selectedMainTab by viewModel.selectedMainTab.collectAsStateWithLifecycle()
            val videosSubTab by viewModel.videosSubTab.collectAsStateWithLifecycle()
            val settingsSubTab by viewModel.settingsSubTab.collectAsStateWithLifecycle()
            val recordings by viewModel.recordings.collectAsStateWithLifecycle()
            val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
            val isLoadingVideos by viewModel.isLoadingVideos.collectAsStateWithLifecycle()
            val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
            val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
            val isBatteryIgnored by viewModel.isBatteryOptimizedIgnored.collectAsStateWithLifecycle()
            val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
            val detectedMaxRefreshRateHz by viewModel.detectedMaxRefreshRateHz.collectAsStateWithLifecycle()
            val celebrationMsg by viewModel.celebrationMessage.collectAsStateWithLifecycle()
            val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val activeBookmarks by viewModel.activeBookmarks.collectAsStateWithLifecycle()
            val videoBookmarks by viewModel.videoBookmarks.collectAsStateWithLifecycle()
            val postRecordVideo by viewModel.postRecordVideo.collectAsStateWithLifecycle()
            val isTrimBusy by viewModel.isTrimBusy.collectAsStateWithLifecycle()

            val strings = remember(settings.language) { stringsFor(settings.language) }

            var showProSheet by remember { mutableStateOf(false) }
            var showPrivacySheet by remember { mutableStateOf(false) }
            var activePlayerVideo by remember { mutableStateOf<RecordedVideo?>(null) }
            var activeTrimVideo by remember { mutableStateOf<RecordedVideo?>(null) }
            var pendingPlayerDeleteVideo by remember { mutableStateOf<RecordedVideo?>(null) }
            var showMicRationaleDialog by remember { mutableStateOf(false) }
            var showOverlayRationaleDialog by remember { mutableStateOf(false) }
            var pendingOverlayFeature by remember { mutableStateOf<String?>(null) }
            var pendingIsReplayMode by remember { mutableStateOf(false) }

            val settingsLoaded by viewModel.settingsLoaded.collectAsStateWithLifecycle()
            var hasMicPermission by remember {
                mutableStateOf(
                    ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                )
            }
            var hasNotifPermission by remember {
                mutableStateOf(
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                )
            }
            var showPermissionsOnboarding by remember { mutableStateOf(false) }
            var grantAllInProgress by remember { mutableStateOf(false) }
            var checkedOnboardingAutoShow by remember { mutableStateOf(false) }

            val refreshRuntimePermissions = {
                hasMicPermission = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                hasNotifPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
            }

            // Auto-show All-Permissions Onboarding once on first launch after DataStore finishes loading
            LaunchedEffect(settingsLoaded) {
                if (settingsLoaded && !checkedOnboardingAutoShow) {
                    checkedOnboardingAutoShow = true
                    refreshRuntimePermissions()
                    viewModel.refreshPermissionsAndHardwareState()
                    if (!settings.permissionsOnboardingShown &&
                        !(hasMicPermission && hasNotifPermission && Settings.canDrawOverlays(this@MainActivity) && viewModel.isBatteryOptimizedIgnored.value)
                    ) {
                        showPermissionsOnboarding = true
                    }
                }
            }

            val snackbarHostState = remember { SnackbarHostState() }
            val coroutineScope = rememberCoroutineScope()

            // Lock UI Window to the device's highest display refresh rate (90Hz / 120Hz / 144Hz)
            LaunchedEffect(settings.highRefreshRateUi) {
                applyHighRefreshRateMode(settings.highRefreshRateUi)
            }

            // Keep screen on if enabled & session active
            LaunchedEffect(settings.keepScreenOn, status) {
                if (settings.keepScreenOn && status !is RecordingStatus.Idle) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Refresh battery, overlay permission & install permission when returning from system Settings
            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        refreshRuntimePermissions()
                        viewModel.refreshPermissionsAndHardwareState()
                        viewModel.recheckInstallPermissionIfNeeded()
                        viewModel.refreshVideos(showShimmer = false)
                        if (pendingOverlayFeature != null && Settings.canDrawOverlays(this@MainActivity)) {
                            when (pendingOverlayFeature) {
                                "cursor" -> viewModel.setShowMouseCursor(true)
                                "pill" -> viewModel.setFloatingPillEnabled(true)
                                "ink" -> viewModel.setFadeInkEnabled(true)
                            }
                            pendingOverlayFeature = null
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(toastMessage) {
                val msg = toastMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                viewModel.clearToast()
            }

            // SAF Folder Picker Launcher for custom recording save location
            val safFolderPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree()
            ) { treeUri ->
                if (treeUri != null) {
                    runCatching {
                        val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        contentResolver.takePersistableUriPermission(treeUri, takeFlags)
                    }
                    val folderName = resolveTreeDisplayName(treeUri)
                    viewModel.setSafTreeStorage(treeUri.toString(), folderName)
                    val msg = if (settings.language == AppLanguage.ARABIC) {
                        "تم تعيين مجلد الحفظ: $folderName"
                    } else {
                        "Save location set to: $folderName"
                    }
                    viewModel.showToast(msg)
                }
            }

            // Overlay Permission Launcher for Floating Mouse Cursor, Liquid Pill & Fade-Out Ink
            val overlayPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.refreshPermissionsAndHardwareState()
                if (Settings.canDrawOverlays(this)) {
                    when (pendingOverlayFeature) {
                        "cursor" -> viewModel.setShowMouseCursor(true)
                        "pill" -> viewModel.setFloatingPillEnabled(true)
                        "ink" -> viewModel.setFadeInkEnabled(true)
                    }
                    pendingOverlayFeature = null
                    if (grantAllInProgress && showPermissionsOnboarding && !viewModel.isBatteryOptimizedIgnored.value) {
                        grantAllInProgress = false
                        runCatching { startActivity(viewModel.buildBatteryOptimizationIntent()) }
                    } else {
                        grantAllInProgress = false
                    }
                } else {
                    grantAllInProgress = false
                }
            }

            fun requestOverlayForFeature(feature: String, enabled: Boolean) {
                if (!enabled) {
                    if (pendingOverlayFeature == feature) pendingOverlayFeature = null
                    when (feature) {
                        "cursor" -> viewModel.setShowMouseCursor(false)
                        "pill" -> viewModel.setFloatingPillEnabled(false)
                        "ink" -> viewModel.setFadeInkEnabled(false)
                    }
                    return
                }
                if (Settings.canDrawOverlays(this)) {
                    when (feature) {
                        "cursor" -> viewModel.setShowMouseCursor(true)
                        "pill" -> viewModel.setFloatingPillEnabled(true)
                        "ink" -> viewModel.setFadeInkEnabled(true)
                    }
                } else {
                    pendingOverlayFeature = feature
                    showOverlayRationaleDialog = true
                }
            }

            // MediaProjection Launcher
            val projectionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                    val action = if (pendingIsReplayMode) {
                        ScreenRecordService.ACTION_START_REPLAY
                    } else {
                        ScreenRecordService.ACTION_START_RECORD
                    }
                    val serviceIntent = Intent(this, ScreenRecordService::class.java).apply {
                        this.action = action
                        putExtra(ScreenRecordService.EXTRA_RESULT_CODE, result.resultCode)
                        putExtra(ScreenRecordService.EXTRA_RESULT_DATA, result.data)
                    }
                    ContextCompat.startForegroundService(this, serviceIntent)
                } else {
                    val cancelMsg = if (settings.language == AppLanguage.ARABIC) {
                        "تم إلغاء إذن التقاط الشاشة"
                    } else {
                        "Screen capture permission cancelled"
                    }
                    viewModel.showToast(cancelMsg)
                }
            }

            fun launchMediaProjectionPrompt(replayMode: Boolean) {
                pendingIsReplayMode = replayMode
                val mpManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                val captureIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val config = if (settings.singleAppCaptureChoice) {
                        MediaProjectionConfig.createConfigForUserChoice()
                    } else {
                        MediaProjectionConfig.createConfigForDefaultDisplay()
                    }
                    mpManager.createScreenCaptureIntent(config)
                } else {
                    mpManager.createScreenCaptureIntent()
                }
                projectionLauncher.launch(captureIntent)
            }

            // Multi-Permission Launcher for First-Launch Onboarding
            val onboardingMultiPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                refreshRuntimePermissions()
                viewModel.refreshPermissionsAndHardwareState()
                if (grantAllInProgress) {
                    when {
                        !Settings.canDrawOverlays(this) -> {
                            runCatching {
                                val overlayIntent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                                overlayPermissionLauncher.launch(overlayIntent)
                            }.onFailure { grantAllInProgress = false }
                        }
                        !viewModel.isBatteryOptimizedIgnored.value -> {
                            grantAllInProgress = false
                            runCatching { startActivity(viewModel.buildBatteryOptimizationIntent()) }
                        }
                        else -> grantAllInProgress = false
                    }
                }
            }

            fun requestMissingRuntimePermissions() {
                val needed = buildList {
                    if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        add(Manifest.permission.RECORD_AUDIO)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                if (needed.isNotEmpty()) {
                    onboardingMultiPermissionLauncher.launch(needed.toTypedArray())
                } else if (grantAllInProgress) {
                    when {
                        !Settings.canDrawOverlays(this@MainActivity) -> {
                            runCatching {
                                val overlayIntent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                                overlayPermissionLauncher.launch(overlayIntent)
                            }.onFailure { grantAllInProgress = false }
                        }
                        !viewModel.isBatteryOptimizedIgnored.value -> {
                            grantAllInProgress = false
                            runCatching { startActivity(viewModel.buildBatteryOptimizationIntent()) }
                        }
                        else -> grantAllInProgress = false
                    }
                }
            }

            // Just-In-Time Runtime Permissions Launcher
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                refreshRuntimePermissions()
                launchMediaProjectionPrompt(pendingIsReplayMode)
            }

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (!granted) {
                    showMicRationaleDialog = true
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        launchMediaProjectionPrompt(pendingIsReplayMode)
                    }
                }
            }

            fun initiateCaptureFlow(replayMode: Boolean) {
                pendingIsReplayMode = replayMode
                viewModel.feedback.playPop()

                val needsMic = !replayMode &&
                    (settings.audioMode == AudioCaptureMode.MIC || settings.audioMode == AudioCaptureMode.BOTH)

                if (needsMic && ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    return
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return
                }

                launchMediaProjectionPrompt(replayMode)
            }

            // Auto-trigger if launched from Quick Settings Tile
            LaunchedEffect(Unit) {
                if (intent?.getBooleanExtra(EXTRA_TRIGGER_RECORD, false) == true) {
                    intent.removeExtra(EXTRA_TRIGGER_RECORD)
                    initiateCaptureFlow(replayMode = false)
                }
            }

            // Handle System Back cleanly across tabs
            BackHandler(enabled = selectedMainTab != MainTab.VIDEOS) {
                viewModel.selectMainTab(MainTab.VIDEOS)
            }

            ScreenTheme(
                language = settings.language,
                glassOpacity = settings.glassOpacity,
                glassBlurBoost = settings.glassBlurBoost,
                accentTheme = settings.accentTheme
            ) {
                GyroShimmerHost(enabled = settings.gyroShimmerEnabled) {
                    AmbientAuroraBackground {
                        InAppCursorHost(
                            enabled = settings.showMouseCursor,
                            style = settings.cursorStyle,
                            sizeOption = settings.cursorSize
                        ) {
                        Crossfade(
                            targetState = selectedMainTab,
                            animationSpec = tween(durationMillis = 140),
                            label = "main_tab_crossfade"
                        ) { currentTab ->
                        when (currentTab) {
                            MainTab.VIDEOS -> VideosScreen(
                                settings = settings,
                                status = status,
                                subTab = videosSubTab,
                                videos = recordings,
                                storageStats = storageStats,
                                isLoading = isLoadingVideos,
                                isRefreshing = isRefreshing,
                                isOnline = isOnline,
                                detectedMaxRefreshRateHz = detectedMaxRefreshRateHz,
                                onSelectSubTab = viewModel::selectVideosSubTab,
                                onRefresh = { viewModel.refreshVideos(showShimmer = false) },
                                onStartRecord = { initiateCaptureFlow(replayMode = false) },
                                onPauseResumeRecord = viewModel::pauseOrResumeRecording,
                                onStopRecord = viewModel::stopRecording,
                                onStartInstantReplay = { initiateCaptureFlow(replayMode = true) },
                                onSaveInstantClip = viewModel::saveInstantReplayClip,
                                onStopInstantReplay = viewModel::stopInstantReplay,
                                onOpenProSheet = {
                                    viewModel.feedback.playClick()
                                    showProSheet = true
                                },
                                onLoadThumbnail = { uri -> viewModel.loadThumbnail(uri) },
                                onPlayVideo = { video ->
                                    viewModel.feedback.playClick()
                                    activePlayerVideo = video
                                },
                                onShareVideo = { video ->
                                    viewModel.feedback.playClick()
                                    startActivity(viewModel.createShareIntent(video))
                                },
                                onRenameVideo = viewModel::renameVideo,
                                onDeleteVideo = viewModel::deleteVideo,
                                onClearError = viewModel::clearRecordingError,
                                activeBookmarkCount = activeBookmarks.size,
                                onAddBookmark = viewModel::addLiveBookmark
                            )

                            MainTab.SETTINGS -> SettingsScreen(
                                settings = settings,
                                subTab = settingsSubTab,
                                currentVersion = viewModel.getCurrentVersionDisplay(),
                                resolvedSummary = remember(settings) { viewModel.computeResolvedOutputSummary(settings) },
                                isBatteryOptimizedIgnored = isBatteryIgnored,
                                hasOverlayPermission = hasOverlayPermission,
                                detectedMaxRefreshRateHz = detectedMaxRefreshRateHz,
                                onSelectSubTab = viewModel::selectSettingsSubTab,
                                onCheckUpdates = { viewModel.checkForUpdates(silentIfUpToDate = false) },
                                onOpenProSheet = {
                                    viewModel.feedback.playClick()
                                    showProSheet = true
                                },
                                onOpenPrivacyPolicy = {
                                    viewModel.feedback.playClick()
                                    showPrivacySheet = true
                                },
                                onRequestAddQuickTile = { requestAddQuickSettingsTile(settings.language) },
                                onOpenBatteryOptimization = {
                                    runCatching { startActivity(viewModel.buildBatteryOptimizationIntent()) }
                                },
                                onPickSafFolder = { safFolderPickerLauncher.launch(null) },
                                onResetDefaults = viewModel::resetSettingsToDefaults,
                                onSetLanguage = viewModel::setLanguage,
                                onSetGlassOpacity = viewModel::setGlassOpacity,
                                onSetGlassBlurBoost = viewModel::setGlassBlurBoost,
                                onSetHighRefreshRateUi = viewModel::setHighRefreshRateUi,
                                onSetQuickTileEnabled = viewModel::setQuickTileEnabled,
                                onSetCountdownEnabled = viewModel::setCountdownEnabled,
                                onSetCountdown = viewModel::setCountdown,
                                onSetKeepRecordingScreenOff = viewModel::setKeepRecordingScreenOff,
                                onToggleShowMouseCursor = { enabled -> requestOverlayForFeature("cursor", enabled) },
                                onSetCursorStyle = viewModel::setCursorStyle,
                                onSetCursorSize = viewModel::setCursorSize,
                                onSetStoragePreset = viewModel::setStoragePreset,
                                onApplyVideoPreset = viewModel::applyVideoPreset,
                                onSetResolution = viewModel::setResolution,
                                onSetFrameRate = viewModel::setFrameRate,
                                onSetBitrate = viewModel::setBitrate,
                                onSetVideoCodec = viewModel::setVideoCodec,
                                onSetOrientation = viewModel::setOrientation,
                                onSetAudioMode = viewModel::setAudioMode,
                                onSetAudioChannels = viewModel::setAudioChannels,
                                onSetAudioBitrate = viewModel::setAudioBitrate,
                                onSetShowOlderRecordings = viewModel::setShowOlderRecordings,
                                onSetWriteStraightToGallery = viewModel::setWriteStraightToGallery,
                                onSetFastFileSaving = viewModel::setFastFileSaving,
                                onSetBypassFileCache = viewModel::setBypassFileCache,
                                onSetReplayQuality = viewModel::setReplayQuality,
                                onSetReplayLength = viewModel::setReplayLength,
                                onSetReplayInternalAudio = viewModel::setReplayInternalAudio,
                                onSetReplayOrientation = viewModel::setReplayOrientation,
                                onSetSoundFx = viewModel::setSoundFxEnabled,
                                onSetHaptics = viewModel::setHapticsEnabled,
                                onSetAutoCheckUpdates = viewModel::setAutoCheckUpdates,
                                onSetSingleAppChoice = viewModel::setSingleAppCaptureChoice,
                                onToggleFloatingPill = { enabled -> requestOverlayForFeature("pill", enabled) },
                                onToggleFadeInk = { enabled -> requestOverlayForFeature("ink", enabled) },
                                onSetLiveBookmarks = viewModel::setLiveBookmarksEnabled,
                                onSetInAppTrimmer = viewModel::setInAppTrimmerEnabled,
                                onSetPostRecordSheet = viewModel::setPostRecordSheetEnabled,
                                onSetAccentTheme = viewModel::setAccentTheme,
                                onSetOrbitalCountdown = viewModel::setOrbitalCountdownEnabled,
                                onSetLiveAudioRing = viewModel::setLiveAudioRingEnabled,
                                onSetGyroShimmer = viewModel::setGyroShimmerEnabled
                            )
                        }
                        }

                        // Floating Dark Liquid Glass Bottom Navigation Bar (audioLevel isolated so MainActivity never recomposes 18x/s)
                        LiveAudioBottomBarWrapper(
                            selectedTab = selectedMainTab,
                            recordingStatus = status,
                            onSelectTab = viewModel::selectMainTab,
                            onCenterRecordClick = {
                                when (status) {
                                    is RecordingStatus.Recording -> viewModel.stopRecording()
                                    is RecordingStatus.ReplayActive -> viewModel.stopInstantReplay()
                                    is RecordingStatus.Idle, is RecordingStatus.Error -> initiateCaptureFlow(replayMode = false)
                                    else -> Unit
                                }
                            },
                            audioLevelFlow = viewModel.liveAudioLevel,
                            audioRingEnabled = settings.liveAudioRingEnabled,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )

                        // Full-screen Orbital Liquid Countdown Overlay (3 → 2 → 1)
                        OrbitalLiquidCountdownOverlay(
                            remainingSeconds = (status as? RecordingStatus.Countdown)?.remainingSeconds,
                            enabled = settings.orbitalCountdownEnabled
                        )

                        // Snackbar Toast Host
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
                        ) { data ->
                            Snackbar(
                                shape = RoundedCornerShape(16.dp),
                                containerColor = Color(0xFF0A1B2E).copy(alpha = 0.94f),
                                contentColor = Color(0xFFF8FAFC)
                            ) {
                                Text(data.visuals.message, fontWeight = FontWeight.Medium)
                            }
                        }

                        // 120Hz Celebration Particles Overlay
                        CelebrationParticlesOverlay(
                            message = celebrationMsg,
                            onDismiss = viewModel::dismissCelebration
                        )

                        // Smart Post-Record Summary Sheet
                        PostRecordSummarySheet(
                            video = postRecordVideo,
                            bookmarkCount = postRecordVideo?.let { videoBookmarks[it.displayName].orEmpty().size } ?: 0,
                            trimEnabled = settings.inAppTrimmerEnabled,
                            onLoadThumbnail = { uri -> viewModel.loadThumbnail(uri) },
                            onPlay = { video ->
                                viewModel.dismissPostRecordSheet()
                                activePlayerVideo = video
                            },
                            onShare = { video ->
                                viewModel.dismissPostRecordSheet()
                                startActivity(viewModel.createShareIntent(video))
                            },
                            onTrim = { video ->
                                viewModel.dismissPostRecordSheet()
                                activeTrimVideo = video
                            },
                            onDelete = { video ->
                                pendingPlayerDeleteVideo = video
                                viewModel.dismissPostRecordSheet()
                            },
                            onDismiss = viewModel::dismissPostRecordSheet
                        )

                        // Video Player Modal (TextureView + MediaPlayer + Open in Gallery)
                        activePlayerVideo?.let { video ->
                            InAppVideoPlayerSheet(
                                video = video,
                                bookmarksMs = videoBookmarks[video.displayName].orEmpty(),
                                trimEnabled = settings.inAppTrimmerEnabled,
                                onDismiss = { activePlayerVideo = null },
                                onOpenInGallery = {
                                    runCatching {
                                        startActivity(viewModel.createOpenInGalleryIntent(video))
                                    }.onFailure {
                                        val msg = if (settings.language == AppLanguage.ARABIC) {
                                            "لا يوجد تطبيق فيديو مثبت لفتح الملف"
                                        } else {
                                            "No video player app found on this device"
                                        }
                                        viewModel.showToast(msg)
                                    }
                                },
                                onShare = { startActivity(viewModel.createShareIntent(video)) },
                                onTrim = {
                                    activeTrimVideo = video
                                    activePlayerVideo = null
                                },
                                onSnapshot = { pos -> viewModel.saveVideoSnapshot(video, pos) },
                                onRequestDelete = { pendingPlayerDeleteVideo = video }
                            )
                        }

                        // Native Glass Video Trimmer & Frame Snapshot Dialog
                        activeTrimVideo?.let { trimTarget ->
                            GlassVideoTrimmerDialog(
                                video = trimTarget,
                                bookmarksMs = videoBookmarks[trimTarget.displayName].orEmpty(),
                                isBusy = isTrimBusy,
                                onDismiss = { activeTrimVideo = null },
                                onSaveTrim = { startMs, endMs ->
                                    viewModel.trimVideo(trimTarget, startMs, endMs) {
                                        activeTrimVideo = null
                                    }
                                },
                                onSaveSnapshot = { pos -> viewModel.saveVideoSnapshot(trimTarget, pos) }
                            )
                        }

                        // Delete Confirmation Dialog for In-App Video Player
                        DeleteConfirmationDialog(
                            video = pendingPlayerDeleteVideo,
                            onConfirm = { target ->
                                viewModel.deleteVideo(target)
                                pendingPlayerDeleteVideo = null
                                activePlayerVideo = null
                            },
                            onDismiss = { pendingPlayerDeleteVideo = null }
                        )

                        // Pro Unlocked Sheet
                        if (showProSheet) {
                            ProUnlockedComparisonSheet(onDismiss = { showProSheet = false })
                        }

                        // Privacy Policy Sheet
                        if (showPrivacySheet) {
                            PrivacyPolicySheet(onDismiss = { showPrivacySheet = false })
                        }

                        // In-App Live Update Modal
                        InAppUpdateModalOverlay(
                            state = updateState,
                            onStartDownload = viewModel::startUpdateDownload,
                            onCancelDownload = viewModel::cancelUpdateDownload,
                            onDismiss = viewModel::dismissUpdateModal,
                            onRetry = { viewModel.checkForUpdates(silentIfUpToDate = false) },
                            onRequestInstallPermission = {
                                startActivity(viewModel.updateChecker.buildInstallPermissionIntent())
                            },
                            onInstallApk = { apkFile ->
                                runCatching {
                                    startActivity(viewModel.updateChecker.buildInstallApkIntent(apkFile))
                                }.onFailure {
                                    val msg = if (settings.language == AppLanguage.ARABIC) "تعذر فتح مثبت الحزم" else "Unable to launch package installer"
                                    viewModel.showToast(msg)
                                }
                            }
                        )

                        // First-Launch All-Permissions Setup Dialog
                        if (showPermissionsOnboarding) {
                            PermissionsOnboardingSheet(
                                hasMicPermission = hasMicPermission,
                                hasNotifPermission = hasNotifPermission,
                                hasOverlayPermission = hasOverlayPermission,
                                isBatteryIgnored = isBatteryIgnored,
                                onRequestMicAndNotif = {
                                    grantAllInProgress = false
                                    requestMissingRuntimePermissions()
                                },
                                onRequestOverlay = {
                                    grantAllInProgress = false
                                    runCatching {
                                        val overlayIntent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:$packageName")
                                        )
                                        overlayPermissionLauncher.launch(overlayIntent)
                                    }
                                },
                                onRequestBattery = {
                                    grantAllInProgress = false
                                    runCatching { startActivity(viewModel.buildBatteryOptimizationIntent()) }
                                },
                                onGrantAll = {
                                    grantAllInProgress = true
                                    requestMissingRuntimePermissions()
                                },
                                onDismiss = {
                                    grantAllInProgress = false
                                    showPermissionsOnboarding = false
                                    viewModel.setPermissionsOnboardingShown(true)
                                }
                            )
                        }

                        // Overlay Permission Rationale for Floating Cursor / Liquid Pill / Fade-Out Ink
                        if (showOverlayRationaleDialog) {
                            val isCursorRequest = pendingOverlayFeature == "cursor"
                            AlertDialog(
                                onDismissRequest = {
                                    showOverlayRationaleDialog = false
                                    pendingOverlayFeature = null
                                },
                                title = {
                                    Text(
                                        if (isCursorRequest) strings.cursorOverlayDialogTitle else strings.overlayFeatureDialogTitle,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                text = {
                                    Text(
                                        if (isCursorRequest) strings.cursorOverlayDialogBody else strings.overlayFeatureDialogBody
                                    )
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            showOverlayRationaleDialog = false
                                            val overlayIntent = Intent(
                                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                Uri.parse("package:$packageName")
                                            )
                                            overlayPermissionLauncher.launch(overlayIntent)
                                        }
                                    ) { Text(strings.grantOverlayAction, fontWeight = FontWeight.Bold) }
                                },
                                dismissButton = {
                                    TextButton(
                                        onClick = {
                                            showOverlayRationaleDialog = false
                                            pendingOverlayFeature = null
                                        }
                                    ) { Text(strings.later) }
                                }
                            )
                        }

                        // Microphone Denied Rationale Dialog (Just-In-Time)
                        if (showMicRationaleDialog) {
                            AlertDialog(
                                onDismissRequest = { showMicRationaleDialog = false },
                                title = { Text(strings.micPermTitle, fontWeight = FontWeight.Bold) },
                                text = { Text(strings.micPermBody) },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            showMicRationaleDialog = false
                                            val intent = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.parse("package:$packageName")
                                            )
                                            startActivity(intent)
                                        }
                                    ) { Text(strings.openSettings, fontWeight = FontWeight.Bold) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showMicRationaleDialog = false }) { Text(strings.later) }
                                }
                            )
                        }
                    }
                }
                }
            }
        }
    }

    private fun applyHighRefreshRateMode(enabled: Boolean) {
        runCatching {
            val dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val display = dm.getDisplay(Display.DEFAULT_DISPLAY) ?: return
            val currentMode = display.mode
            val sameResModes = display.supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }.ifEmpty { display.supportedModes.toList() }

            val targetMode = if (enabled) {
                sameResModes.maxByOrNull { it.refreshRate }
            } else {
                sameResModes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }
            }

            if (targetMode != null) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = targetMode.modeId
                attrs.preferredRefreshRate = if (enabled) targetMode.refreshRate else 0f
                window.attributes = attrs
            }
        }
    }

    private fun resolveTreeDisplayName(treeUri: Uri): String {
        val raw = treeUri.lastPathSegment ?: return "Screen"
        val afterColon = raw.substringAfterLast(':')
        val folder = afterColon.substringAfterLast('/')
        return folder.ifBlank { afterColon.ifBlank { "Screen" } }
    }

    private fun requestAddQuickSettingsTile(language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val sbm = getSystemService(StatusBarManager::class.java)
                sbm.requestAddTileService(
                    ComponentName(this, ScreenQuickTileService::class.java),
                    getString(R.string.app_name),
                    Icon.createWithResource(this, R.drawable.ic_launcher_monochrome),
                    mainExecutor
                ) { result ->
                    if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED) {
                        val msg = if (language == AppLanguage.ARABIC) {
                            "تمت إضافة مربع تسجيل الشاشة إلى الإعدادات السريعة"
                        } else {
                            "GlintRec Quick Tile added to Quick Settings"
                        }
                        viewModel.showToast(msg)
                    }
                }
            }
        } else {
            val msg = if (language == AppLanguage.ARABIC) {
                "يمكنك سحب أيقونة GlintRec من تحرير الإعدادات السريعة في شريط الإشعارات"
            } else {
                "Drag the GlintRec tile from Quick Settings edit panel"
            }
            viewModel.showToast(msg)
        }
    }
}

@Composable
private fun LiveAudioBottomBarWrapper(
    selectedTab: MainTab,
    recordingStatus: RecordingStatus,
    onSelectTab: (MainTab) -> Unit,
    onCenterRecordClick: () -> Unit,
    audioLevelFlow: StateFlow<Float>,
    audioRingEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val audioLevel by audioLevelFlow.collectAsStateWithLifecycle()
    GlassBottomNavigationBar(
        selectedTab = selectedTab,
        recordingStatus = recordingStatus,
        onSelectTab = onSelectTab,
        onCenterRecordClick = onCenterRecordClick,
        audioLevel = audioLevel,
        audioRingEnabled = audioRingEnabled,
        modifier = modifier
    )
}
