package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.RecordingsRepository
import com.example.data.SettingsRepository
import com.example.feedback.FeedbackManager
import com.example.media.VideoEditingHelper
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
import com.example.model.MainTab
import com.example.model.RecordedVideo
import com.example.model.RecorderSettings
import com.example.model.RecordingStatus
import com.example.model.ReplayLengthOption
import com.example.model.ReplayQualityPreset
import com.example.model.SettingsSubTab
import com.example.model.StoragePresetLocation
import com.example.model.StorageStats
import com.example.model.UpdateUiState
import com.example.model.VideoCodecFormat
import com.example.model.VideoOrientation
import com.example.model.VideoPreset
import com.example.model.VideoResolution
import com.example.model.VideosSubTab
import com.example.recorder.RecorderMath
import com.example.recorder.ScreenRecordService
import com.example.recorder.ScreenRecordStateHolder
import com.example.update.AppUpdateChecker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = SettingsRepository(application)
    private val recordingsRepo = RecordingsRepository(application)
    val feedback = FeedbackManager(application)
    val updateChecker = AppUpdateChecker(application)

    private val _liveGlassOpacity = MutableStateFlow<Float?>(null)
    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    val settings: StateFlow<RecorderSettings> = combine(
        settingsRepo.settingsFlow,
        _liveGlassOpacity
    ) { persisted, liveOpacity ->
        _settingsLoaded.value = true
        if (liveOpacity != null) persisted.copy(glassOpacity = liveOpacity) else persisted
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RecorderSettings())

    val recordingStatus: StateFlow<RecordingStatus> = ScreenRecordStateHolder.status
    val liveAudioLevel: StateFlow<Float> = ScreenRecordStateHolder.liveAudioLevel
    val activeBookmarks: StateFlow<List<Long>> = ScreenRecordStateHolder.activeBookmarks
    val inkModeActive: StateFlow<Boolean> = ScreenRecordStateHolder.inkModeActive

    val videoBookmarks: StateFlow<Map<String, List<Long>>> = settingsRepo.bookmarksFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _postRecordVideo = MutableStateFlow<RecordedVideo?>(null)
    val postRecordVideo = _postRecordVideo.asStateFlow()

    private val _isTrimBusy = MutableStateFlow(false)
    val isTrimBusy = _isTrimBusy.asStateFlow()

    private val _selectedMainTab = MutableStateFlow(MainTab.VIDEOS)
    val selectedMainTab = _selectedMainTab.asStateFlow()

    private val _videosSubTab = MutableStateFlow(VideosSubTab.RECORDINGS)
    val videosSubTab = _videosSubTab.asStateFlow()

    private val _settingsSubTab = MutableStateFlow(SettingsSubTab.RECORDINGS)
    val settingsSubTab = _settingsSubTab.asStateFlow()

    private val _recordings = MutableStateFlow<List<RecordedVideo>>(emptyList())
    val recordings = _recordings.asStateFlow()

    private val _isLoadingVideos = MutableStateFlow(true)
    val isLoadingVideos = _isLoadingVideos.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats(0L, 1L, 0))
    val storageStats = _storageStats.asStateFlow()

    private val _isOnline = MutableStateFlow(checkNetworkOnline())
    val isOnline = _isOnline.asStateFlow()

    private val _isBatteryOptimizedIgnored = MutableStateFlow(checkBatteryOptimizationIgnored())
    val isBatteryOptimizedIgnored = _isBatteryOptimizedIgnored.asStateFlow()

    private val _hasOverlayPermission = MutableStateFlow(checkOverlayPermission())
    val hasOverlayPermission = _hasOverlayPermission.asStateFlow()

    private val _detectedMaxRefreshRateHz = MutableStateFlow(detectMaxDisplayRefreshRateHz())
    val detectedMaxRefreshRateHz = _detectedMaxRefreshRateHz.asStateFlow()

    private val _celebrationMessage = MutableStateFlow<String?>(null)
    val celebrationMessage = _celebrationMessage.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage = _toastMessage.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Hidden)
    val updateState = _updateState.asStateFlow()

    private var downloadJob: Job? = null
    private var celebrationJob: Job? = null
    private var autoCheckedOnLaunch = false

    init {
        observeSettingsSync()
        observeSavedEvents()
        observeNetworkChanges()
        refreshVideos(showShimmer = true)
    }

    private var lastStorageKey: String? = null

    private fun observeSettingsSync() {
        viewModelScope.launch {
            settings.collectLatest { current ->
                feedback.soundEnabled = current.soundFxEnabled
                feedback.hapticsEnabled = current.hapticsEnabled
                val storageKey = "${current.storagePreset.name}|${current.safTreeUri}|${current.resolution.name}|${current.frameRate.name}|${current.bitrate.name}|${current.replayQuality.name}|${current.replayLength.name}"
                if (storageKey != lastStorageKey) {
                    lastStorageKey = storageKey
                    refreshStorageStats(current)
                }
                if (!autoCheckedOnLaunch) {
                    autoCheckedOnLaunch = true
                    if (current.autoCheckUpdates && _isOnline.value) {
                        checkForUpdates(silentIfUpToDate = true)
                    }
                }
            }
        }
    }

    private fun observeSavedEvents() {
        viewModelScope.launch {
            ScreenRecordStateHolder.savedEvents.collectLatest { event ->
                feedback.playSuccess()
                val currentSettings = settings.value
                val isAr = currentSettings.language == AppLanguage.ARABIC
                if (event.bookmarksMs.isNotEmpty()) {
                    settingsRepo.saveBookmarksForVideo(event.fileName, event.bookmarksMs)
                }
                val label = when {
                    event.isClip && isAr -> "تم حفظ المقطع الفوري بنجاح!"
                    event.isClip -> "Instant Replay clip saved!"
                    isAr -> "تم حفظ تسجيل الشاشة بنجاح!"
                    else -> "Screen recording saved!"
                }
                triggerCelebration(label)
                val list = recordingsRepo.loadRecordings(currentSettings.showOlderRecordings, currentSettings)
                _recordings.value = list
                refreshStorageStats(currentSettings)
                if (currentSettings.postRecordSheetEnabled) {
                    val found = list.firstOrNull { it.displayName == event.fileName } ?: list.firstOrNull()
                    if (found != null) {
                        _postRecordVideo.value = found
                    }
                }
            }
        }
    }

    private fun observeNetworkChanges() {
        runCatching {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isOnline.value = true
                }
                override fun onLost(network: Network) {
                    _isOnline.value = checkNetworkOnline()
                }
            })
        }
    }

    private fun checkNetworkOnline(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun refreshPermissionsAndHardwareState() {
        _isBatteryOptimizedIgnored.value = checkBatteryOptimizationIgnored()
        _hasOverlayPermission.value = checkOverlayPermission()
        _detectedMaxRefreshRateHz.value = detectMaxDisplayRefreshRateHz()
    }

    fun refreshBatteryOptimizationState() = refreshPermissionsAndHardwareState()

    private fun checkBatteryOptimizationIgnored(): Boolean {
        val app = getApplication<Application>()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val pm = app.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(app.packageName)
        } else true
    }

    private fun checkOverlayPermission(): Boolean {
        return Settings.canDrawOverlays(getApplication())
    }

    private fun detectMaxDisplayRefreshRateHz(): Int {
        return runCatching {
            val dm = getApplication<Application>().getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
            val display = dm.getDisplay(Display.DEFAULT_DISPLAY)
            val maxRate = display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: display?.refreshRate ?: 60f
            maxRate.roundToInt().coerceAtLeast(60)
        }.getOrDefault(60)
    }

    fun selectMainTab(tab: MainTab) {
        feedback.playClick()
        _selectedMainTab.value = tab
    }

    fun selectVideosSubTab(tab: VideosSubTab) {
        feedback.playClick()
        _videosSubTab.value = tab
    }

    fun selectSettingsSubTab(tab: SettingsSubTab) {
        feedback.playClick()
        _settingsSubTab.value = tab
    }

    fun refreshVideos(showShimmer: Boolean = false) {
        viewModelScope.launch {
            if (showShimmer) _isLoadingVideos.value = true else _isRefreshing.value = true
            val current = settings.value
            val list = recordingsRepo.loadRecordings(current.showOlderRecordings, current)
            _recordings.value = list
            refreshStorageStats(current)
            _isLoadingVideos.value = false
            _isRefreshing.value = false
        }
    }

    private fun refreshStorageStats(current: RecorderSettings) {
        val estBps = if (current.bitrate != BitrateOption.AUTO && current.bitrate.bitsPerSecond > 0) {
            current.bitrate.bitsPerSecond
        } else {
            when (current.videoPreset) {
                VideoPreset.SMALLER_FILES -> 7_700_000
                VideoPreset.YOUTUBE -> 24_000_000
                else -> 15_000_000
            }
        }
        _storageStats.value = recordingsRepo.computeStorageStats(estBps)
    }

    suspend fun loadThumbnail(uriString: String): Bitmap? = recordingsRepo.loadThumbnail(uriString)

    fun deleteVideo(video: RecordedVideo) {
        feedback.playPop()
        val isAr = settings.value.language == AppLanguage.ARABIC
        viewModelScope.launch {
            if (recordingsRepo.deleteVideo(video)) {
                _recordings.value = _recordings.value.filterNot { it.id == video.id && it.uriString == video.uriString }
                refreshStorageStats(settings.value)
                showToast(if (isAr) "تم حذف الفيديو" else "Video deleted")
            } else {
                showToast(if (isAr) "تعذر حذف الفيديو" else "Failed to delete video")
            }
        }
    }

    fun renameVideo(video: RecordedVideo, newName: String) {
        feedback.playClick()
        val isAr = settings.value.language == AppLanguage.ARABIC
        viewModelScope.launch {
            if (recordingsRepo.renameVideo(video, newName)) {
                refreshVideos(showShimmer = false)
                showToast(if (isAr) "تم تعديل الاسم" else "Video renamed")
            } else {
                showToast(if (isAr) "تعذر تعديل الاسم" else "Failed to rename video")
            }
        }
    }

    fun createShareIntent(video: RecordedVideo): Intent = recordingsRepo.createShareIntent(video)
    fun createOpenInGalleryIntent(video: RecordedVideo): Intent = recordingsRepo.createOpenInGalleryIntent(video)

    // Recording service commands
    fun pauseOrResumeRecording() {
        feedback.playClick()
        val current = recordingStatus.value
        if (current is RecordingStatus.Recording) {
            val action = if (current.isPaused) ScreenRecordService.ACTION_RESUME_RECORD else ScreenRecordService.ACTION_PAUSE_RECORD
            sendServiceAction(action)
        }
    }

    fun stopRecording() {
        feedback.playPop()
        sendServiceAction(ScreenRecordService.ACTION_STOP_RECORD)
    }

    fun saveInstantReplayClip() {
        feedback.playPop()
        sendServiceAction(ScreenRecordService.ACTION_SAVE_CLIP)
    }

    fun stopInstantReplay() {
        feedback.playPop()
        sendServiceAction(ScreenRecordService.ACTION_STOP_REPLAY)
    }

    fun addLiveBookmark() {
        feedback.playPop()
        val isAr = settings.value.language == AppLanguage.ARABIC
        sendServiceAction(ScreenRecordService.ACTION_ADD_BOOKMARK)
        showToast(if (isAr) "تمت إضافة علامة للحظة الحالية" else "Bookmark added")
    }

    fun toggleFadeInkOverlay() {
        feedback.playClick()
        sendServiceAction(ScreenRecordService.ACTION_TOGGLE_INK)
    }

    fun dismissPostRecordSheet() {
        _postRecordVideo.value = null
    }

    fun trimVideo(video: RecordedVideo, startMs: Long, endMs: Long, onDone: () -> Unit) {
        if (_isTrimBusy.value) return
        val isAr = settings.value.language == AppLanguage.ARABIC
        _isTrimBusy.value = true
        viewModelScope.launch {
            val result = VideoEditingHelper.trimVideo(getApplication(), video, startMs, endMs, settings.value)
            _isTrimBusy.value = false
            result.onSuccess {
                feedback.playSuccess()
                refreshVideos(showShimmer = false)
                showToast(if (isAr) "تم حفظ المقطع المقصوص بنجاح!" else "Trimmed clip saved!")
                onDone()
            }.onFailure { err ->
                showToast(err.localizedMessage ?: if (isAr) "تعذر قص الفيديو" else "Failed to trim video")
            }
        }
    }

    fun saveVideoSnapshot(video: RecordedVideo, positionMs: Long) {
        val isAr = settings.value.language == AppLanguage.ARABIC
        viewModelScope.launch {
            val result = VideoEditingHelper.captureFrameSnapshot(getApplication(), video, positionMs)
            result.onSuccess {
                feedback.playSuccess()
                showToast(if (isAr) "تم حفظ الصورة في المعرض (Pictures/GlintRec)" else "Snapshot saved to Pictures/GlintRec")
            }.onFailure {
                showToast(if (isAr) "تعذر حفظ لقطة الصورة" else "Failed to save snapshot")
            }
        }
    }

    private fun refreshActiveCursorIfRunning() {
        val status = recordingStatus.value
        if (status is RecordingStatus.Recording || status is RecordingStatus.ReplayActive) {
            sendServiceAction(ScreenRecordService.ACTION_REFRESH_OVERLAYS)
        }
    }

    private fun sendServiceAction(action: String) {
        val app = getApplication<Application>()
        val intent = Intent(app, ScreenRecordService::class.java).apply { this.action = action }
        app.startService(intent)
    }

    fun clearRecordingError() {
        if (recordingStatus.value is RecordingStatus.Error) {
            ScreenRecordStateHolder.updateStatus(RecordingStatus.Idle)
        }
    }

    // Settings mutations
    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateLanguage(language)
    }
    fun setGlassOpacity(value: Float) {
        val clamped = value.coerceIn(0.04f, 0.90f)
        _liveGlassOpacity.value = clamped
        viewModelScope.launch {
            settingsRepo.updateGlassOpacity(clamped)
        }
    }
    fun setGlassBlurBoost(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateGlassBlurBoost(enabled)
    }
    fun setHighRefreshRateUi(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateHighRefreshRateUi(enabled)
    }
    fun setQuickTileEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateQuickTileEnabled(enabled)
    }
    fun setCountdownEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateCountdownEnabled(enabled)
    }
    fun setCountdown(option: CountdownOption) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateCountdown(option)
    }
    fun setKeepRecordingScreenOff(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateKeepRecordingScreenOff(enabled)
    }
    fun setShowMouseCursor(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateShowMouseCursor(enabled)
        refreshActiveCursorIfRunning()
    }
    fun setCursorStyle(style: CursorStyle) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateCursorStyle(style)
        refreshActiveCursorIfRunning()
    }
    fun setCursorSize(size: CursorSizeOption) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateCursorSize(size)
        refreshActiveCursorIfRunning()
    }
    fun setStoragePreset(preset: StoragePresetLocation, customSubfolder: String? = null) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateStoragePreset(preset, customSubfolder)
        delay(80L)
        refreshVideos(showShimmer = false)
    }
    fun setSafTreeStorage(treeUri: String, displayName: String) = viewModelScope.launch {
        feedback.playSuccess()
        settingsRepo.updateSafTreeStorage(treeUri, displayName)
        delay(80L)
        refreshVideos(showShimmer = false)
    }
    fun applyVideoPreset(preset: VideoPreset) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.applyVideoPreset(preset)
    }
    fun setResolution(res: VideoResolution) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateResolution(res)
    }
    fun setFrameRate(fps: FrameRateOption) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateFrameRate(fps)
    }
    fun setBitrate(bitrate: BitrateOption) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateBitrate(bitrate)
    }
    fun setVideoCodec(codec: VideoCodecFormat) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateVideoCodec(codec)
    }
    fun setOrientation(orientation: VideoOrientation) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateOrientation(orientation)
    }
    fun setAudioMode(mode: AudioCaptureMode) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateAudioMode(mode)
    }
    fun setAudioChannels(channels: AudioChannelsOption) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateAudioChannels(channels)
    }
    fun setAudioBitrate(bitrate: AudioBitrateOption) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateAudioBitrate(bitrate)
    }
    fun setShowOlderRecordings(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateShowOlderRecordings(enabled)
        refreshVideos(showShimmer = false)
    }
    fun setWriteStraightToGallery(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateWriteStraightToGallery(enabled)
    }
    fun setFastFileSaving(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateFastFileSaving(enabled)
    }
    fun setBypassFileCache(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateBypassFileCache(enabled)
    }
    fun setReplayQuality(quality: ReplayQualityPreset) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateReplayQuality(quality)
    }
    fun setReplayLength(length: ReplayLengthOption) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateReplayLength(length)
    }
    fun setReplayInternalAudio(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateReplayInternalAudio(enabled)
    }
    fun setReplayOrientation(orientation: VideoOrientation) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateReplayOrientation(orientation)
    }
    fun setSoundFxEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.updateSoundFx(enabled)
        feedback.soundEnabled = enabled
        if (enabled) feedback.playPop()
    }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.updateHaptics(enabled)
        feedback.hapticsEnabled = enabled
        if (enabled) feedback.triggerHaptic(FeedbackManager.HapticType.MEDIUM)
    }
    fun setAutoCheckUpdates(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateAutoCheckUpdates(enabled)
    }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateKeepScreenOn(enabled)
    }
    fun setSingleAppCaptureChoice(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateSingleAppChoice(enabled)
    }
    fun setFloatingPillEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateFloatingPillEnabled(enabled)
        refreshActiveCursorIfRunning()
    }
    fun setFadeInkEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateFadeInkEnabled(enabled)
        refreshActiveCursorIfRunning()
    }
    fun setLiveBookmarksEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick()
        settingsRepo.updateLiveBookmarksEnabled(enabled)
        refreshActiveCursorIfRunning()
    }
    fun setInAppTrimmerEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateInAppTrimmerEnabled(enabled)
    }
    fun setPostRecordSheetEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updatePostRecordSheetEnabled(enabled)
    }
    fun setAccentTheme(theme: AuraAccentTheme) = viewModelScope.launch {
        feedback.playPop()
        settingsRepo.updateAccentTheme(theme)
        refreshActiveCursorIfRunning()
    }
    fun setOrbitalCountdownEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateOrbitalCountdownEnabled(enabled)
    }
    fun setLiveAudioRingEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateLiveAudioRingEnabled(enabled)
    }
    fun setGyroShimmerEnabled(enabled: Boolean) = viewModelScope.launch {
        feedback.playClick(); settingsRepo.updateGyroShimmerEnabled(enabled)
    }
    fun setPermissionsOnboardingShown(shown: Boolean) = viewModelScope.launch {
        settingsRepo.updatePermissionsOnboardingShown(shown)
    }

    fun resetSettingsToDefaults() {
        feedback.playPop()
        val isAr = settings.value.language == AppLanguage.ARABIC
        viewModelScope.launch {
            _liveGlassOpacity.value = null
            settingsRepo.resetDefaults()
            showToast(if (isAr) "تمت استعادة الإعدادات الافتراضية" else "Default settings restored")
        }
    }

    fun computeResolvedOutputSummary(current: RecorderSettings): String {
        val app = getApplication<Application>()
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dm = app.getSystemService(DisplayManager::class.java)
        val rotation = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val rawW: Int
        val rawH: Int
        val baseDpi: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = wm.maximumWindowMetrics.bounds
            rawW = b.width()
            rawH = b.height()
            baseDpi = app.resources.displayMetrics.densityDpi
        } else {
            val m = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(m)
            rawW = m.widthPixels
            rawH = m.heightPixels
            baseDpi = m.densityDpi
        }
        val isLandscapeNow = RecorderMath.isDeviceCurrentlyLandscape(rawW, rawH, rotation)
        val geo = RecorderMath.computeRecordingGeometry(
            rawWidth = rawW,
            rawHeight = rawH,
            baseDensityDpi = baseDpi,
            resolution = current.resolution,
            orientation = current.orientation,
            isCurrentlyLandscape = isLandscapeNow
        )
        val autoLabel = if (current.language == AppLanguage.ARABIC) "تلقائي" else "Auto"
        val mbps = if (current.bitrate != BitrateOption.AUTO) {
            "${current.bitrate.bitsPerSecond / 1_000_000} Mbps"
        } else {
            val autoMbps = ((geo.width.toLong() * geo.height.toLong() * current.frameRate.fps * 0.13) / 1_000_000.0)
                .coerceIn(6.0, 28.0)
            String.format(Locale.US, "$autoLabel %.1f Mbps", autoMbps)
        }
        return "${geo.width} × ${geo.height} · ${current.frameRate.fps} fps · $mbps"
    }

    // In-app Live Update Flow
    fun checkForUpdates(silentIfUpToDate: Boolean = false) {
        if (!silentIfUpToDate) {
            feedback.playClick()
            _updateState.value = UpdateUiState.Checking
        }
        viewModelScope.launch {
            when (val res = updateChecker.checkForUpdate()) {
                is AppUpdateChecker.CheckResult.UpdateAvailable -> {
                    _updateState.value = UpdateUiState.Available(res.info)
                }
                is AppUpdateChecker.CheckResult.UpToDate -> {
                    if (!silentIfUpToDate) {
                        _updateState.value = UpdateUiState.UpToDate(res.currentVersion)
                    }
                }
                is AppUpdateChecker.CheckResult.Failure -> {
                    if (!silentIfUpToDate) {
                        _updateState.value = UpdateUiState.Error(res.message)
                    }
                }
            }
        }
    }

    fun startUpdateDownload(info: com.example.model.AppUpdateInfo) {
        feedback.playPop()
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(info, 0f, "0.0", info.apkSizeMb)
            val result = updateChecker.downloadApk(info) { progress, dlMb, totalMb ->
                _updateState.value = UpdateUiState.Downloading(info, progress, dlMb, totalMb)
            }
            result.onSuccess { file ->
                if (updateChecker.canRequestPackageInstalls()) {
                    _updateState.value = UpdateUiState.ReadyToInstall(info, file.absolutePath)
                } else {
                    _updateState.value = UpdateUiState.PermissionRequired(info, file.absolutePath)
                }
            }.onFailure { err ->
                val fallbackMsg = if (settings.value.language == AppLanguage.ARABIC) "تعذر تنزيل التحديث" else "Failed to download update"
                _updateState.value = UpdateUiState.Error(
                    err.localizedMessage ?: fallbackMsg,
                    info
                )
            }
        }
    }

    fun cancelUpdateDownload() {
        feedback.playClick()
        downloadJob?.cancel()
        downloadJob = null
        _updateState.value = UpdateUiState.Hidden
    }

    fun dismissUpdateModal() {
        feedback.playClick()
        if (_updateState.value !is UpdateUiState.Downloading) {
            _updateState.value = UpdateUiState.Hidden
        }
    }

    fun recheckInstallPermissionIfNeeded() {
        val current = _updateState.value
        if (current is UpdateUiState.PermissionRequired && updateChecker.canRequestPackageInstalls()) {
            _updateState.value = UpdateUiState.ReadyToInstall(current.info, current.apkFilePath)
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun triggerCelebration(message: String) {
        celebrationJob?.cancel()
        celebrationJob = viewModelScope.launch {
            _celebrationMessage.value = message
            delay(3200L)
            _celebrationMessage.value = null
        }
    }

    fun dismissCelebration() {
        celebrationJob?.cancel()
        _celebrationMessage.value = null
    }

    fun buildBatteryOptimizationIntent(): Intent {
        val pkg = getApplication<Application>().packageName
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$pkg"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getCurrentVersionDisplay(): String = "v${BuildConfig.VERSION_NAME}"
}
