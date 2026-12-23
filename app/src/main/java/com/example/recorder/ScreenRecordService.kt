package com.example.recorder

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.service.quicksettings.TileService
import android.util.DisplayMetrics
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.SettingsRepository
import com.example.model.AppLanguage
import com.example.model.AudioCaptureMode
import com.example.model.BitrateOption
import com.example.model.RecorderSettings
import com.example.model.RecordingStatus
import com.example.model.StoragePresetLocation
import com.example.model.VideoCodecFormat
import com.example.model.VideoOrientation
import com.example.model.VideoResolution
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScreenRecordService : Service() {

    companion object {
        const val ACTION_START_RECORD = "com.example.recorder.ACTION_START_RECORD"
        const val ACTION_PAUSE_RECORD = "com.example.recorder.ACTION_PAUSE_RECORD"
        const val ACTION_RESUME_RECORD = "com.example.recorder.ACTION_RESUME_RECORD"
        const val ACTION_STOP_RECORD = "com.example.recorder.ACTION_STOP_RECORD"

        const val ACTION_START_REPLAY = "com.example.recorder.ACTION_START_REPLAY"
        const val ACTION_SAVE_CLIP = "com.example.recorder.ACTION_SAVE_CLIP"
        const val ACTION_STOP_REPLAY = "com.example.recorder.ACTION_STOP_REPLAY"
        const val ACTION_REFRESH_CURSOR = "com.example.recorder.ACTION_REFRESH_CURSOR"
        const val ACTION_REFRESH_OVERLAYS = "com.example.recorder.ACTION_REFRESH_OVERLAYS"
        const val ACTION_ADD_BOOKMARK = "com.example.recorder.ACTION_ADD_BOOKMARK"
        const val ACTION_TOGGLE_INK = "com.example.recorder.ACTION_TOGGLE_INK"

        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"

        private const val CHANNEL_ID = "screen_recording_channel"
        private const val NOTIFICATION_ID = 4041
        private const val REPLAY_SEGMENT_MS = 5000L
        private const val WAKE_LOCK_TIMEOUT_MS = 4 * 60 * 60 * 1000L
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var replayLoopJob: Job? = null

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var internalCodecRecorder: InternalAudioMediaCodecRecorder? = null
    private val replayRecorderLock = Any()

    private var wakeLock: PowerManager.WakeLock? = null
    private var cursorOverlayController: CursorOverlayController? = null
    private var floatingControlsOverlay: FloatingControlsOverlay? = null
    private var screenReceiverRegistered = false
    @Volatile private var isScreenCurrentlyOff = false

    private var activeMediaStoreUri: Uri? = null
    private var activeSafDocumentUri: Uri? = null
    private var activePfd: ParcelFileDescriptor? = null
    private var activeFallbackFile: File? = null
    private var activeFileName: String = ""

    private var isRecordingSession = false
    private var isReplaySession = false
    private var isPaused = false

    private var elapsedMs = 0L
    private var lastTickMs = 0L
    private var currentBitrateBps = 12_000_000
    private var currentWidth = 1080
    private var currentHeight = 1920
    private var currentDensityDpi = 320

    private val replaySegments = mutableListOf<File>()
    private var currentReplaySegmentFile: File? = null
    private var activeSettings: RecorderSettings = RecorderSettings()

    private val screenPowerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenCurrentlyOff = true
                    if (isRecordingSession && activeSettings.keepRecordingScreenOff) {
                        acquireRecordingWakeLock()
                        updateNotification(paused = isPaused, replayMode = false)
                    }
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenCurrentlyOff = false
                    if (isRecordingSession) {
                        updateNotification(paused = isPaused, replayMode = false)
                    }
                }
            }
        }
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            serviceScope.launch {
                if (isReplaySession) {
                    stopReplayInternal()
                } else if (isRecordingSession) {
                    stopRecordingInternal()
                }
            }
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width > 0 && height > 0 && virtualDisplay != null && currentWidth > 0 && currentHeight > 0) {
                val (fitW, fitH) = RecorderMath.computeAspectFitDimensions(
                    srcWidth = width,
                    srcHeight = height,
                    maxWidth = currentWidth,
                    maxHeight = currentHeight
                )
                if (fitW > 0 && fitH > 0) {
                    runCatching { virtualDisplay?.resize(fitW, fitH, currentDensityDpi) }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        cursorOverlayController = CursorOverlayController(this)
        floatingControlsOverlay = FloatingControlsOverlay(
            context = this,
            onPauseResume = { if (isPaused) resumeRecording() else pauseRecording() },
            onStop = {
                serviceScope.launch {
                    if (isReplaySession) stopReplayInternal() else stopRecordingInternal()
                }
            },
            onSaveClip = { serviceScope.launch { saveInstantReplayClip() } },
            onBookmark = { addLiveBookmark() },
            onToggleInk = { toggleFadeInkOverlay() }
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_RECORD -> handleStartRecord(intent)
            ACTION_PAUSE_RECORD -> pauseRecording()
            ACTION_RESUME_RECORD -> resumeRecording()
            ACTION_STOP_RECORD -> serviceScope.launch { stopRecordingInternal() }
            ACTION_START_REPLAY -> handleStartReplay(intent)
            ACTION_SAVE_CLIP -> serviceScope.launch { saveInstantReplayClip() }
            ACTION_STOP_REPLAY -> serviceScope.launch { stopReplayInternal() }
            ACTION_REFRESH_CURSOR, ACTION_REFRESH_OVERLAYS -> refreshCursorOverlayFromSettings()
            ACTION_ADD_BOOKMARK -> addLiveBookmark()
            ACTION_TOGGLE_INK -> toggleFadeInkOverlay()
        }
        return START_NOT_STICKY
    }

    private fun handleStartRecord(intent: Intent) {
        if (isRecordingSession || isReplaySession) return
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            ScreenRecordStateHolder.updateStatus(RecordingStatus.Error("تم إلغاء إذن التقاط الشاشة"))
            stopSelf()
            return
        }

        serviceScope.launch {
            activeSettings = SettingsRepository(applicationContext).settingsFlow.first()
            val needsMic = (activeSettings.audioMode == AudioCaptureMode.MIC ||
                activeSettings.audioMode == AudioCaptureMode.BOTH) &&
                ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

            startForegroundCompat(buildNotification(paused = false, replayMode = false), includeMic = needsMic)

            if (activeSettings.countdownEnabled && activeSettings.countdown.seconds > 0) {
                for (sec in activeSettings.countdown.seconds downTo 1) {
                    ScreenRecordStateHolder.updateStatus(RecordingStatus.Countdown(sec))
                    delay(1000L)
                }
            }

            startActualRecording(resultCode, resultData, activeSettings, needsMic)
        }
    }

    private fun startActualRecording(
        resultCode: Int,
        resultData: Intent,
        settings: RecorderSettings,
        hasMicPermission: Boolean
    ) {
        runCatching {
            val mpManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mpManager.getMediaProjection(resultCode, resultData)
                ?: error("تعذر الحصول على جلسة MediaProjection")
            projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
            mediaProjection = projection

            val (w, h, dpi) = computeTargetDimensions(settings.resolution, settings.orientation)
            currentWidth = w
            currentHeight = h
            currentDensityDpi = dpi

            val fps = settings.frameRate.fps
            val bitrate = resolveVideoBitrate(w, h, fps, settings.bitrate)
            currentBitrateBps = bitrate

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            activeFileName = "Screen_$timestamp.mp4"

            val outputPrepared = prepareOutputDestination(activeFileName, isClip = false, settings.writeStraightToGallery)

            val wantsInternal = (settings.audioMode == AudioCaptureMode.INTERNAL || settings.audioMode == AudioCaptureMode.BOTH) &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            val useMic = (settings.audioMode == AudioCaptureMode.MIC ||
                settings.audioMode == AudioCaptureMode.BOTH) &&
                hasMicPermission

            val codecRec = InternalAudioMediaCodecRecorder(
                mediaProjection = projection,
                width = w,
                height = h,
                fps = fps,
                videoBitrateBps = bitrate,
                useHevc = settings.videoCodec == VideoCodecFormat.HEVC,
                captureInternalAudio = wantsInternal,
                captureMicAudio = useMic,
                audioChannels = settings.audioChannels.channelCount,
                audioBitrateBps = settings.audioBitrate.kbps * 1000,
                outputFd = outputPrepared.first?.fileDescriptor,
                outputPath = outputPrepared.second?.absolutePath
            )
            val surface: Surface = codecRec.prepareAndStart()
            internalCodecRecorder = codecRec
            val encW = codecRec.configuredWidth
            val encH = codecRec.configuredHeight
            currentWidth = encW
            currentHeight = encH

            virtualDisplay = projection.createVirtualDisplay(
                "ScreenCaptureDisplay",
                encW,
                encH,
                dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                surface,
                null,
                null
            )

            isRecordingSession = true
            isPaused = false
            elapsedMs = 0L
            lastTickMs = System.currentTimeMillis()
            ScreenRecordStateHolder.clearActiveBookmarks()
            if (settings.keepRecordingScreenOff) {
                acquireRecordingWakeLock()
            }
            registerScreenPowerReceiver()
            updateCursorOverlay(settings)
            updateFloatingControlsOverlay(settings, replayMode = false)
            requestTileRefresh()
            startTimerLoop()
        }.onFailure { err ->
            cleanupResources()
            val msgPrefix = if (settings.language == AppLanguage.ARABIC) "تعذر بدء التسجيل: " else "Failed to start recording: "
            ScreenRecordStateHolder.updateStatus(
                RecordingStatus.Error("$msgPrefix${err.localizedMessage ?: "Error"}")
            )
            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun pauseRecording() {
        if (!isRecordingSession || isPaused) return
        runCatching {
            internalCodecRecorder?.pause()
            isPaused = true
            updateNotification(paused = true, replayMode = false)
            ScreenRecordStateHolder.updateStatus(
                RecordingStatus.Recording(elapsedMs, isPaused = true, estimatedBytes = estimateCurrentBytes())
            )
        }
    }

    private fun resumeRecording() {
        if (!isRecordingSession || !isPaused) return
        runCatching {
            internalCodecRecorder?.resume()
            isPaused = false
            lastTickMs = System.currentTimeMillis()
            updateNotification(paused = false, replayMode = false)
            ScreenRecordStateHolder.updateStatus(
                RecordingStatus.Recording(elapsedMs, isPaused = false, estimatedBytes = estimateCurrentBytes())
            )
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isRecordingSession) {
                val now = System.currentTimeMillis()
                if (!isPaused) {
                    elapsedMs += (now - lastTickMs).coerceAtLeast(0L)
                }
                lastTickMs = now
                ScreenRecordStateHolder.updateStatus(
                    RecordingStatus.Recording(elapsedMs, isPaused, estimateCurrentBytes())
                )
                floatingControlsOverlay?.updatePillState(
                    elapsedMs = elapsedMs,
                    isPaused = isPaused,
                    bookmarkCount = ScreenRecordStateHolder.activeBookmarks.value.size
                )
                delay(250L)
            }
        }
    }

    private fun estimateCurrentBytes(): Long {
        return (elapsedMs / 1000L) * (currentBitrateBps / 8L)
    }

    private suspend fun stopRecordingInternal() {
        if (!isRecordingSession) {
            stopForegroundCompat()
            stopSelf()
            return
        }
        isRecordingSession = false
        timerJob?.cancel()
        val finalDuration = elapsedMs
        val savedName = activeFileName
        ScreenRecordStateHolder.updateStatus(RecordingStatus.Saving)

        val savedOk = kotlinx.coroutines.withContext(Dispatchers.IO) {
            var validOutput = false

            runCatching { virtualDisplay?.surface = null }
            runCatching { virtualDisplay?.release() }
            virtualDisplay = null

            internalCodecRecorder?.let { codecRec ->
                validOutput = codecRec.stopAndRelease()
                internalCodecRecorder = null
            }

            runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
            runCatching { mediaProjection?.stop() }
            mediaProjection = null

            if (validOutput) {
                finalizeOutputDestination()
                true
            } else {
                discardOutputDestination()
                false
            }
        }

        val capturedBookmarks = ScreenRecordStateHolder.activeBookmarks.value
        ScreenRecordStateHolder.updateStatus(RecordingStatus.Idle)
        if (savedOk) {
            ScreenRecordStateHolder.emitSaved(
                RecordingSavedEvent(
                    isClip = false,
                    fileName = savedName,
                    durationMs = finalDuration,
                    bookmarksMs = capturedBookmarks
                )
            )
        }
        ScreenRecordStateHolder.clearActiveBookmarks()
        releaseRecordingWakeLock()
        unregisterScreenPowerReceiver()
        cursorOverlayController?.hide()
        floatingControlsOverlay?.hidePill()
        requestTileRefresh()
        stopForegroundCompat()
        stopSelf()
    }

    // =========================================================================
    // INSTANT REPLAY ENGINE (Rolling MP4 Segments + MediaMuxer Clip Stitcher)
    // =========================================================================
    private fun handleStartReplay(intent: Intent) {
        if (isRecordingSession || isReplaySession) return
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_RESULT_DATA)
        }
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            ScreenRecordStateHolder.updateStatus(RecordingStatus.Error("تم إلغاء إذن الإعادة الفورية"))
            stopSelf()
            return
        }

        serviceScope.launch {
            activeSettings = SettingsRepository(applicationContext).settingsFlow.first()
            startForegroundCompat(buildNotification(paused = false, replayMode = true), includeMic = false)

            runCatching {
                val mpManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                val projection = mpManager.getMediaProjection(resultCode, resultData)
                    ?: error("تعذر تهيئة MediaProjection")
                projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
                mediaProjection = projection

                clearReplayBuffer()
                isReplaySession = true
                if (activeSettings.keepRecordingScreenOff) {
                    acquireRecordingWakeLock()
                }
                registerScreenPowerReceiver()
                updateCursorOverlay(activeSettings)
                updateFloatingControlsOverlay(activeSettings, replayMode = true)
                requestTileRefresh()

                val replayDir = File(cacheDir, "replay_buffer").apply { mkdirs() }
                val preset = activeSettings.replayQuality
                val res = if (preset.maxLongEdge <= 1280) VideoResolution.P720 else VideoResolution.OPTIMAL
                val (w, h, dpi) = computeTargetDimensions(res, activeSettings.replayOrientation)
                currentWidth = w
                currentHeight = h
                currentDensityDpi = dpi
                currentBitrateBps = preset.bitrateBps

                val maxSegments = (activeSettings.replayLength.seconds / 5).coerceAtLeast(3) + 1
                var segmentCounter = 0

                replayLoopJob = serviceScope.launch(Dispatchers.IO) {
                    while (isReplaySession) {
                        val segFile = File(replayDir, "seg_${segmentCounter++}.mp4")
                        val started = startSingleReplaySegment(projection, segFile, w, h, dpi, preset.fps, preset.bitrateBps)
                        if (!started) break

                        val segStart = System.currentTimeMillis()
                        while (isReplaySession && System.currentTimeMillis() - segStart < REPLAY_SEGMENT_MS) {
                            val totalBufferedSec = (replaySegments.size * 5).coerceAtMost(activeSettings.replayLength.seconds)
                            val totalBytes = replaySegments.sumOf { it.length() }
                            ScreenRecordStateHolder.updateStatus(
                                RecordingStatus.ReplayActive(
                                    bufferedSeconds = totalBufferedSec,
                                    maxSeconds = activeSettings.replayLength.seconds,
                                    estimatedBufferBytes = totalBytes
                                )
                            )
                            delay(350L)
                        }

                        val savedSeg = finishSingleReplaySegment(segFile, releaseDisplay = false)
                        if (savedSeg) {
                            synchronized(replaySegments) {
                                replaySegments.add(segFile)
                                while (replaySegments.size > maxSegments) {
                                    val old = replaySegments.removeAt(0)
                                    old.delete()
                                }
                            }
                        }
                    }
                }
            }.onFailure { err ->
                clearReplayBuffer()
                ScreenRecordStateHolder.updateStatus(
                    RecordingStatus.Error("تعذر تشغيل الإعادة الفورية: ${err.localizedMessage ?: "خطأ"}")
                )
                stopForegroundCompat()
                stopSelf()
            }
        }
    }

    private fun startSingleReplaySegment(
        projection: MediaProjection,
        segFile: File,
        w: Int,
        h: Int,
        dpi: Int,
        fps: Int,
        bitrate: Int
    ): Boolean = synchronized(replayRecorderLock) {
        return runCatching {
            currentReplaySegmentFile = segFile
            val useInternalAudio = activeSettings.replayInternalAudio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            val codecRec = InternalAudioMediaCodecRecorder(
                mediaProjection = projection,
                width = w,
                height = h,
                fps = fps,
                videoBitrateBps = bitrate,
                useHevc = false,
                captureInternalAudio = useInternalAudio,
                captureMicAudio = false,
                audioChannels = 2,
                audioBitrateBps = 192_000,
                outputFd = null,
                outputPath = segFile.absolutePath
            )
            val surface = codecRec.prepareAndStart()
            internalCodecRecorder = codecRec
            val encW = codecRec.configuredWidth
            val encH = codecRec.configuredHeight

            if (virtualDisplay == null) {
                virtualDisplay = projection.createVirtualDisplay(
                    "ScreenReplayDisplay",
                    encW,
                    encH,
                    dpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    surface,
                    null,
                    null
                )
            } else {
                runCatching { virtualDisplay?.resize(encW, encH, dpi) }
                virtualDisplay?.surface = surface
            }
            true
        }.getOrDefault(false)
    }

    private fun finishSingleReplaySegment(segFile: File, releaseDisplay: Boolean): Boolean = synchronized(replayRecorderLock) {
        runCatching { virtualDisplay?.surface = null }
        if (releaseDisplay) {
            runCatching { virtualDisplay?.release() }
            virtualDisplay = null
        }

        var validSeg = false
        internalCodecRecorder?.let { codecRec ->
            validSeg = codecRec.stopAndRelease()
            internalCodecRecorder = null
        }
        if (currentReplaySegmentFile == segFile) {
            currentReplaySegmentFile = null
        }
        if (!validSeg || !segFile.exists() || segFile.length() < 4096L) {
            runCatching { segFile.delete() }
            return false
        }
        return true
    }

    private suspend fun saveInstantReplayClip() {
        if (!isReplaySession) return
        val snapshot: List<File> = synchronized(replaySegments) { replaySegments.toList() }
        if (snapshot.isEmpty()) return

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val clipName = "Clip_$timestamp.mp4"

        val savedOk = kotlinx.coroutines.withContext(Dispatchers.IO) {
            val dest = prepareOutputDestination(clipName, isClip = true, writeStraightToGallery = true)
            val stitched = Mp4SegmentStitcher.stitchSegments(
                segments = snapshot,
                outputFd = dest.first?.fileDescriptor,
                outputPath = dest.second?.absolutePath
            )
            if (stitched) {
                finalizeOutputDestination()
                true
            } else {
                discardOutputDestination()
                false
            }
        }

        if (savedOk) {
            ScreenRecordStateHolder.emitSaved(
                RecordingSavedEvent(
                    isClip = true,
                    fileName = clipName,
                    durationMs = (snapshot.size * 5000L)
                )
            )
        }
    }

    private suspend fun stopReplayInternal() {
        isReplaySession = false
        replayLoopJob?.cancelAndJoin()
        replayLoopJob = null

        kotlinx.coroutines.withContext(Dispatchers.IO) {
            val activeSeg = currentReplaySegmentFile
            if (activeSeg != null) {
                finishSingleReplaySegment(activeSeg, releaseDisplay = true)
            } else {
                synchronized(replayRecorderLock) {
                    runCatching { virtualDisplay?.surface = null }
                    runCatching { virtualDisplay?.release() }
                    virtualDisplay = null
                    internalCodecRecorder?.stopAndRelease()
                    internalCodecRecorder = null
                }
            }
            runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
            runCatching { mediaProjection?.stop() }
            mediaProjection = null
            clearReplayBuffer()
        }

        ScreenRecordStateHolder.updateStatus(RecordingStatus.Idle)
        releaseRecordingWakeLock()
        unregisterScreenPowerReceiver()
        cursorOverlayController?.hide()
        floatingControlsOverlay?.hidePill()
        requestTileRefresh()
        stopForegroundCompat()
        stopSelf()
    }

    private fun clearReplayBuffer() {
        synchronized(replaySegments) {
            replaySegments.forEach { it.delete() }
            replaySegments.clear()
        }
        File(cacheDir, "replay_buffer").deleteRecursively()
    }

    // =========================================================================
    // OUTPUT DESTINATION & DIMENSIONS HELPERS
    // =========================================================================
    private fun prepareOutputDestination(
        fileName: String,
        isClip: Boolean,
        writeStraightToGallery: Boolean
    ): Pair<ParcelFileDescriptor?, File?> {
        val safTreeRaw = activeSettings.safTreeUri
        if (activeSettings.storagePreset == StoragePresetLocation.SAF_TREE && !safTreeRaw.isNullOrBlank()) {
            runCatching {
                val treeUri = Uri.parse(safTreeRaw)
                val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(
                    treeUri,
                    DocumentsContract.getTreeDocumentId(treeUri)
                )
                val docUri = DocumentsContract.createDocument(contentResolver, parentDocUri, "video/mp4", fileName)
                if (docUri != null) {
                    val pfd = contentResolver.openFileDescriptor(docUri, "rw")
                    if (pfd != null) {
                        activeSafDocumentUri = docUri
                        activePfd = pfd
                        return pfd to null
                    }
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && writeStraightToGallery) {
            val baseRel = activeSettings.resolvedRelativePath()
            val relPath = if (isClip) "$baseRel/Clips" else baseRel
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, relPath)
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            val uri = contentResolver.insert(collection, values)
            if (uri != null) {
                val pfd = contentResolver.openFileDescriptor(uri, "rw")
                if (pfd != null) {
                    activeMediaStoreUri = uri
                    activePfd = pfd
                    return pfd to null
                }
            }
        }

        val baseDir = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), if (isClip) "Screen/Clips" else "Screen")
        baseDir.mkdirs()
        val file = File(baseDir, fileName)
        activeFallbackFile = file
        return null to file
    }

    private fun finalizeOutputDestination() {
        runCatching { activePfd?.close() }
        activePfd = null
        activeSafDocumentUri = null

        val uri = activeMediaStoreUri
        if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val meta = extractRealMp4Metadata(uri = uri, file = null)
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
                if (meta.first > 0L) {
                    put(MediaStore.Video.Media.DURATION, meta.first)
                }
                if (meta.second > 0 && meta.third > 0) {
                    put(MediaStore.Video.Media.WIDTH, meta.second)
                    put(MediaStore.Video.Media.HEIGHT, meta.third)
                }
            }
            runCatching { contentResolver.update(uri, values, null, null) }
            activeMediaStoreUri = null
        }

        activeFallbackFile?.let { file ->
            if (file.exists() && file.length() > 0L) {
                MediaScannerConnection.scanFile(this, arrayOf(file.absolutePath), arrayOf("video/mp4"), null)
            }
            activeFallbackFile = null
        }
    }

    private fun extractRealMp4Metadata(uri: Uri?, file: File?): Triple<Long, Int, Int> {
        val retriever = MediaMetadataRetriever()
        return try {
            when {
                uri != null -> retriever.setDataSource(this, uri)
                file != null -> retriever.setDataSource(file.absolutePath)
                else -> return Triple(0L, 0, 0)
            }
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            Triple(durationMs, width, height)
        } catch (_: Exception) {
            Triple(0L, 0, 0)
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun discardOutputDestination() {
        runCatching { activePfd?.close() }
        activePfd = null
        activeSafDocumentUri?.let { docUri ->
            runCatching { DocumentsContract.deleteDocument(contentResolver, docUri) }
        }
        activeSafDocumentUri = null
        activeMediaStoreUri?.let { uri ->
            runCatching { contentResolver.delete(uri, null, null) }
        }
        activeMediaStoreUri = null
        activeFallbackFile?.let { file ->
            runCatching { file.delete() }
        }
        activeFallbackFile = null
    }

    private fun computeTargetDimensions(
        resolution: VideoResolution,
        orientation: VideoOrientation
    ): Triple<Int, Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dm = getSystemService(DisplayManager::class.java)
        val displayRotation = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val rawWidth: Int
        val rawHeight: Int
        val densityDpi: Int

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            rawWidth = bounds.width()
            rawHeight = bounds.height()
            densityDpi = resources.displayMetrics.densityDpi
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            rawWidth = metrics.widthPixels
            rawHeight = metrics.heightPixels
            densityDpi = metrics.densityDpi
        }

        val isCurrentlyLandscape = RecorderMath.isDeviceCurrentlyLandscape(rawWidth, rawHeight, displayRotation)
        val geometry = RecorderMath.computeRecordingGeometry(
            rawWidth = rawWidth,
            rawHeight = rawHeight,
            baseDensityDpi = densityDpi,
            resolution = resolution,
            orientation = orientation,
            isCurrentlyLandscape = isCurrentlyLandscape
        )
        return Triple(geometry.width, geometry.height, geometry.densityDpi)
    }

    private fun resolveVideoBitrate(w: Int, h: Int, fps: Int, option: BitrateOption): Int {
        if (option != BitrateOption.AUTO && option.bitsPerSecond > 0) {
            return option.bitsPerSecond
        }
        val pixels = w.toLong() * h.toLong()
        val computed = (pixels * fps * 0.13).toLong().coerceIn(6_000_000L, 28_000_000L)
        return computed.toInt()
    }

    private fun acquireRecordingWakeLock() {
        runCatching {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Screen:RecordingWakeLock").apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(WAKE_LOCK_TIMEOUT_MS)
            }
        }
    }

    private fun releaseRecordingWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun registerScreenPowerReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        runCatching {
            ContextCompat.registerReceiver(this, screenPowerReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            screenReceiverRegistered = true
        }
    }

    private fun unregisterScreenPowerReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { unregisterReceiver(screenPowerReceiver) }
        screenReceiverRegistered = false
        isScreenCurrentlyOff = false
    }

    private fun refreshCursorOverlayFromSettings() {
        serviceScope.launch {
            activeSettings = SettingsRepository(applicationContext).settingsFlow.first()
            if (isRecordingSession || isReplaySession) {
                updateCursorOverlay(activeSettings)
                updateFloatingControlsOverlay(activeSettings, replayMode = isReplaySession)
            }
        }
    }

    private fun updateCursorOverlay(settings: RecorderSettings) {
        if (settings.showMouseCursor && android.provider.Settings.canDrawOverlays(this)) {
            cursorOverlayController?.show(settings.cursorStyle, settings.cursorSize)
        } else {
            cursorOverlayController?.hide()
        }
    }

    private fun updateFloatingControlsOverlay(settings: RecorderSettings, replayMode: Boolean) {
        val canDraw = android.provider.Settings.canDrawOverlays(this)
        if (settings.floatingPillEnabled && canDraw) {
            floatingControlsOverlay?.showPill(
                replayMode = replayMode,
                accentColorInt = settings.accentTheme.primaryHex.toInt(),
                showBookmarks = settings.liveBookmarksEnabled,
                showInk = settings.fadeInkEnabled
            )
        } else {
            floatingControlsOverlay?.hidePill()
        }
        if (!settings.fadeInkEnabled) {
            ScreenRecordStateHolder.setInkModeActive(false)
            floatingControlsOverlay?.setInkLayerVisible(false, settings.accentTheme.primaryHex.toInt())
        }
    }

    private fun addLiveBookmark() {
        if (!isRecordingSession || !activeSettings.liveBookmarksEnabled) return
        val updated = ScreenRecordStateHolder.addActiveBookmark(elapsedMs)
        floatingControlsOverlay?.updatePillState(elapsedMs, isPaused, updated.size)
    }

    private fun toggleFadeInkOverlay() {
        if (!activeSettings.fadeInkEnabled) return
        if (!android.provider.Settings.canDrawOverlays(this)) return
        val next = !ScreenRecordStateHolder.inkModeActive.value
        ScreenRecordStateHolder.setInkModeActive(next)
        floatingControlsOverlay?.setInkLayerVisible(next, activeSettings.accentTheme.primaryHex.toInt())
    }

    private fun cleanupResources() {
        isRecordingSession = false
        isReplaySession = false
        timerJob?.cancel()
        replayLoopJob?.cancel()
        releaseRecordingWakeLock()
        unregisterScreenPowerReceiver()
        cursorOverlayController?.hide()
        floatingControlsOverlay?.hidePill()
        runCatching { virtualDisplay?.surface = null }
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { internalCodecRecorder?.stopAndRelease() }
        internalCodecRecorder = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
        runCatching { activePfd?.close() }
        activePfd = null
        activeSafDocumentUri = null
    }

    private fun requestTileRefresh() {
        runCatching {
            TileService.requestListeningState(
                applicationContext,
                ComponentName(applicationContext, ScreenQuickTileService::class.java)
            )
        }
    }

    // =========================================================================
    // FOREGROUND NOTIFICATION
    // =========================================================================
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.recording_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.recording_channel_desc)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun startForegroundCompat(notification: Notification, includeMic: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val type = if (includeMic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            }
            startForeground(NOTIFICATION_ID, notification, type)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun updateNotification(paused: Boolean, replayMode: Boolean) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIFICATION_ID, buildNotification(paused, replayMode))
    }

    private fun buildNotification(paused: Boolean, replayMode: Boolean): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setOngoing(true)
            .setContentIntent(openAppIntent)

        val isAr = activeSettings.language == AppLanguage.ARABIC
        if (replayMode) {
            val saveClipIntent = PendingIntent.getService(
                this,
                11,
                Intent(this, ScreenRecordService::class.java).apply { action = ACTION_SAVE_CLIP },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stopReplayIntent = PendingIntent.getService(
                this,
                12,
                Intent(this, ScreenRecordService::class.java).apply { action = ACTION_STOP_REPLAY },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder
                .setContentTitle(if (isAr) "الإعادة الفورية نشطة" else "Instant Replay Active")
                .setContentText(
                    if (isAr) "اضغط لحفظ آخر ${activeSettings.replayLength.seconds} ثانية"
                    else "Tap to save the last ${activeSettings.replayLength.seconds}s"
                )
                .addAction(0, if (isAr) "حفظ المقطع" else "Save Clip", saveClipIntent)
                .addAction(0, if (isAr) "إيقاف" else "Stop", stopReplayIntent)
        } else {
            val stopIntent = PendingIntent.getService(
                this,
                13,
                Intent(this, ScreenRecordService::class.java).apply { action = ACTION_STOP_RECORD },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val toggleActionIntent = PendingIntent.getService(
                this,
                14,
                Intent(this, ScreenRecordService::class.java).apply {
                    action = if (paused) ACTION_RESUME_RECORD else ACTION_PAUSE_RECORD
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = when {
                paused && isAr -> getString(R.string.recording_notification_paused)
                paused -> "Recording Paused"
                isScreenCurrentlyOff && isAr -> "التسجيل مستمر والشاشة مطفأة"
                isScreenCurrentlyOff -> "Recording Continuing (Screen Off)"
                isAr -> getString(R.string.recording_notification_title)
                else -> "Screen Recording Active"
            }
            val text = if (isAr) getString(R.string.recording_notification_text) else "Tap Stop to finalize and save your video."
            val toggleLabel = if (paused) (if (isAr) "استئناف" else "Resume") else (if (isAr) "إيقاف مؤقت" else "Pause")
            builder
                .setContentTitle(title)
                .setContentText(text)
                .addAction(0, toggleLabel, toggleActionIntent)
                .addAction(0, if (isAr) "إيقاف" else "Stop", stopIntent)
        }

        return builder.build()
    }

    override fun onDestroy() {
        cleanupResources()
        serviceScope.cancel()
        super.onDestroy()
    }
}
