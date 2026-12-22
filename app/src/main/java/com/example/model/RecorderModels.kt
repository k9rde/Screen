package com.example.model

import androidx.annotation.Keep

@Keep
enum class AppLanguage(val code: String, val labelNative: String) {
    ARABIC("ar", "العربية"),
    ENGLISH("en", "English")
}

@Keep
enum class AuraAccentTheme(
    val labelAr: String,
    val labelEn: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val tertiaryHex: Long,
    val canvasTopHex: Long,
    val canvasMidHex: Long,
    val canvasBottomHex: Long
) {
    SKY_TEAL(
        "سماوي وفيروزي", "Sky & Teal",
        0xFF38BDF8, 0xFF2DD4BF, 0xFF818CF8,
        0xFF061124, 0xFF081C33, 0xFF072434
    ),
    NEON_VIOLET(
        "بنفسجي نيون", "Neon Violet",
        0xFFA78BFA, 0xFFF472B6, 0xFF60A5FA,
        0xFF0E0922, 0xFF1A1038, 0xFF121836
    ),
    EMERALD(
        "زمردي مضيء", "Emerald Glow",
        0xFF34D399, 0xFF2DD4BF, 0xFF38BDF8,
        0xFF051A16, 0xFF072622, 0xFF061F2D
    ),
    WARM_AMBER(
        "عنبر دافئ", "Warm Amber",
        0xFFFBBF24, 0xFFFB923C, 0xFFF43F5E,
        0xFF190F08, 0xFF26160B, 0xFF1F1221
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
enum class CursorStyle(val labelAr: String, val labelEn: String) {
    CLASSIC_ARROW("سهم كلاسيكي مضيء", "Glowing Classic Arrow"),
    NEON_RING("حلقة نيون زجاجية", "Neon Glass Ring"),
    LASER_DOT("نقطة ليزر دقيقة", "Precision Laser Dot");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
enum class CursorSizeOption(val scaleFactor: Float, val labelAr: String, val labelEn: String) {
    SMALL(0.82f, "صغير", "Small"),
    MEDIUM(1.0f, "متوسط", "Medium"),
    LARGE(1.28f, "كبير", "Large");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
enum class StoragePresetLocation(
    val relativePath: String,
    val labelAr: String,
    val labelEn: String
) {
    MOVIES_SCREEN("Movies/Screen", "Movies/Screen (الافتراضي)", "Movies/Screen (Default)"),
    DCIM_SCREEN("DCIM/Screen", "DCIM/Screen (معرض الكاميرا)", "DCIM/Screen (Camera Roll)"),
    MOVIES_CAPTURES("Movies/ScreenCaptures", "Movies/ScreenCaptures", "Movies/ScreenCaptures"),
    CUSTOM_SUBFOLDER("Movies/Screen", "مجلد مخصص داخل Movies", "Custom folder in Movies"),
    SAF_TREE("Movies/Screen", "مجلد خارجي مخصص (SAF)", "Custom device folder (SAF)");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
enum class VideoPreset(
    val labelAr: String,
    val labelEn: String,
    val descriptionAr: String,
    val descriptionEn: String
) {
    SMALLER_FILES(
        "ملفات أصغر",
        "Smaller files",
        "دقة أقل بمعدل 30 إطاراً لجلسات أطول ورفع أسرع",
        "Fewer pixels at 30 fps for longer sessions and quicker uploads"
    ),
    YOUTUBE(
        "يوتيوب",
        "YouTube",
        "دقة الشاشة الكاملة ومعدل بت أعلى للرفع والمونتاج",
        "Full screen resolution and higher bitrate for crisp uploads"
    ),
    OPTIMAL(
        "مثالي",
        "Optimal",
        "تسجيلات يومية واضحة بحجم متوازن يناسب شاشتك",
        "Clear everyday recordings sized cleanly for your display"
    ),
    CUSTOM(
        "مخصص",
        "Custom",
        "إعدادات يدوية كاملة للدقة والإطارات ومعدل البت",
        "Full manual control over resolution, frame rate, and bitrate"
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
    fun description(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) descriptionAr else descriptionEn
}

@Keep
enum class VideoResolution(
    val labelAr: String,
    val labelEn: String,
    val shortLabel: String,
    val shortLabelEn: String,
    val width: Int,
    val height: Int,
    val isPro: Boolean = false
) {
    P720("720p HD", "720p HD", "720p", "720p", 720, 1280, false),
    OPTIMAL("مثالي (1920 للضلع الأطول)", "Optimal (1920 long edge)", "مثالي", "Optimal", 1080, 1920, false),
    P1080("1080p Full HD", "1080p Full HD", "1080p", "1080p", 1080, 1920, false),
    P1440("1440p QHD", "1440p QHD", "2K", "2K", 1440, 2560, true),
    NATIVE("دقة الشاشة الكاملة", "Native Screen", "الأصلية", "Native", 0, 0, false);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
    fun short(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) shortLabel else shortLabelEn
}

@Keep
enum class FrameRateOption(
    val fps: Int,
    val label: String,
    val labelEn: String,
    val isPro: Boolean = false
) {
    FPS_30(30, "30 FPS", "30 FPS", false),
    FPS_60(60, "60 FPS (موصى به)", "60 FPS (Recommended)", false),
    FPS_90(90, "90 FPS", "90 FPS", true),
    FPS_120(120, "120 FPS", "120 FPS", true),
    AUTO_120(120, "تلقائي + 120 FPS", "Auto + 120 FPS", true);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) label else labelEn
}

@Keep
enum class BitrateOption(
    val labelAr: String,
    val labelEn: String,
    val bitsPerSecond: Int,
    val isPro: Boolean = false
) {
    AUTO("تلقائي (موصى به)", "Auto (Recommended)", 0, false),
    MBPS_8("8 Mbps", "8 Mbps", 8_000_000, false),
    MBPS_12("12 Mbps", "12 Mbps", 12_000_000, false),
    MBPS_16("16 Mbps", "16 Mbps", 16_000_000, false),
    MBPS_24("24 Mbps", "24 Mbps", 24_000_000, false),
    MBPS_28("28 Mbps", "28 Mbps", 28_000_000, true),
    MBPS_36("36 Mbps", "36 Mbps", 36_000_000, true),
    MBPS_48("48 Mbps", "48 Mbps", 48_000_000, true);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
enum class VideoCodecFormat(
    val labelAr: String,
    val labelEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val isPro: Boolean = false
) {
    H264("AVC (H.264)", "AVC (H.264)", "يعمل في كل الأجهزة والمنصات", "Universal compatibility across all devices", false),
    HEVC("HEVC (H.265)", "HEVC (H.265)", "حجم ملف أصغر وجودة أعلى", "Smaller files with higher visual fidelity", true);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) subtitleAr else subtitleEn
}

@Keep
enum class VideoOrientation(val labelAr: String, val labelEn: String) {
    AUTO("تلقائي", "Auto"),
    PORTRAIT("عمودي", "Portrait"),
    LANDSCAPE("أفقي", "Landscape");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
enum class AudioCaptureMode(
    val labelAr: String,
    val labelEn: String,
    val descriptionAr: String,
    val descriptionEn: String
) {
    INTERNAL(
        "صوت النظام الداخلي",
        "Internal System Audio",
        "يسجل صوت الجهاز والتطبيقات (بعض التطبيقات تمنعه)",
        "Captures app & game audio (Android 10+ where permitted)"
    ),
    MIC(
        "الميكروفون",
        "Microphone",
        "يسجل صوتك عبر ميكروفون الجهاز",
        "Records your voice using the device microphone"
    ),
    BOTH(
        "صوت النظام + الميكروفون",
        "Internal + Microphone",
        "دمج الصوت الداخلي مع صوت الميكروفون",
        "Mixes system audio together with your microphone"
    ),
    NONE(
        "بدون صوت",
        "Mute (Video Only)",
        "تسجيل الفيديو فقط بدون أي صوت",
        "Records screen video silently without audio"
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
    fun description(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) descriptionAr else descriptionEn
}

@Keep
enum class AudioChannelsOption(
    val labelAr: String,
    val labelEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val channelCount: Int
) {
    STEREO("ستيريو (Stereo)", "Stereo", "يفصل القناة اليسرى واليمنى لصوت أغنى", "Separates left and right channels for richer audio", 2),
    MONO("أحادي (Mono)", "Mono", "حجم ملف أصغر", "Produces smaller audio tracks", 1);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) subtitleAr else subtitleEn
}

@Keep
enum class AudioBitrateOption(
    val kbps: Int,
    val label: String,
    val isPro: Boolean = false
) {
    KBPS_64(64, "64 kbps", false),
    KBPS_96(96, "96 kbps", false),
    KBPS_128(128, "128 kbps", false),
    KBPS_192(192, "192 kbps", false),
    KBPS_256(256, "256 kbps", true),
    KBPS_320(320, "320 kbps", true)
}

@Keep
enum class CountdownOption(val seconds: Int, val labelAr: String, val labelEn: String) {
    NONE(0, "بدون عدّاد", "No countdown"),
    THREE(3, "3 ثوانٍ", "3 seconds"),
    FIVE(5, "5 ثوانٍ", "5 seconds"),
    TEN(10, "10 ثوانٍ", "10 seconds");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
enum class ReplayQualityPreset(
    val labelAr: String,
    val labelEn: String,
    val shortSpec: String,
    val maxLongEdge: Int,
    val fps: Int,
    val bitrateBps: Int
) {
    PERFORMANCE("أداء", "Performance", "720p60 · 8 Mbps", 1280, 60, 8_000_000),
    BALANCED("متوازن", "Balanced", "1080p60 · 12 Mbps", 1920, 60, 12_000_000),
    HIGH("عالي", "High", "1080p60 · 16 Mbps", 1920, 60, 16_000_000),
    OPTIMAL("مثالي", "Optimal", "1920 · 60 · 16 Mbps", 1920, 60, 16_000_000);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
enum class ReplayLengthOption(
    val seconds: Int,
    val labelAr: String,
    val labelEn: String,
    val isPro: Boolean = false
) {
    SEC_15(15, "15 ثانية", "15 seconds", false),
    SEC_30(30, "30 ثانية", "30 seconds", false),
    SEC_60(60, "دقيقة واحدة (60 ثانية)", "1 minute (60s)", true),
    SEC_90(90, "90 ثانية", "90 seconds", true),
    SEC_120(120, "حتى دقيقتين (120 ثانية)", "Up to 2 minutes (120s)", true);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
data class RecorderSettings(
    // Language & Appearance
    val language: AppLanguage = AppLanguage.ARABIC,
    val glassOpacity: Float = 0.20f,
    val glassBlurBoost: Boolean = true,
    val highRefreshRateUi: Boolean = true,

    // Controls & Power / Screen-Off Resilience
    val quickTileEnabled: Boolean = true,
    val countdownEnabled: Boolean = true,
    val countdown: CountdownOption = CountdownOption.THREE,
    val keepRecordingScreenOff: Boolean = true,

    // Mouse Cursor Overlay
    val showMouseCursor: Boolean = false,
    val cursorStyle: CursorStyle = CursorStyle.CLASSIC_ARROW,
    val cursorSize: CursorSizeOption = CursorSizeOption.MEDIUM,

    // Video
    val videoPreset: VideoPreset = VideoPreset.OPTIMAL,
    val resolution: VideoResolution = VideoResolution.OPTIMAL,
    val frameRate: FrameRateOption = FrameRateOption.FPS_60,
    val bitrate: BitrateOption = BitrateOption.AUTO,
    val videoCodec: VideoCodecFormat = VideoCodecFormat.H264,
    val orientation: VideoOrientation = VideoOrientation.AUTO,

    // Audio
    val audioMode: AudioCaptureMode = AudioCaptureMode.INTERNAL,
    val audioChannels: AudioChannelsOption = AudioChannelsOption.STEREO,
    val audioBitrate: AudioBitrateOption = AudioBitrateOption.KBPS_192,

    // Storage Location
    val storagePreset: StoragePresetLocation = StoragePresetLocation.MOVIES_SCREEN,
    val customSubfolderName: String = "Screen",
    val safTreeUri: String? = null,
    val safFolderDisplayName: String? = null,

    // General & Advanced
    val showOlderRecordings: Boolean = true,
    val writeStraightToGallery: Boolean = true,
    val fastFileSaving: Boolean = true,
    val bypassFileCache: Boolean = false,

    // Instant Replay Settings
    val replayQuality: ReplayQualityPreset = ReplayQualityPreset.HIGH,
    val replayLength: ReplayLengthOption = ReplayLengthOption.SEC_30,
    val replayInternalAudio: Boolean = true,
    val replayOrientation: VideoOrientation = VideoOrientation.LANDSCAPE,

    // Sound, Haptics, Updates & Screen
    val soundFxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val keepScreenOn: Boolean = true,
    val singleAppCaptureChoice: Boolean = true,

    // Exclusive Features (All individually toggleable in Settings)
    val floatingPillEnabled: Boolean = true,
    val fadeInkEnabled: Boolean = false,
    val liveBookmarksEnabled: Boolean = true,
    val inAppTrimmerEnabled: Boolean = true,
    val postRecordSheetEnabled: Boolean = true,

    // Aura Theme & 120Hz Signature Animations
    val accentTheme: AuraAccentTheme = AuraAccentTheme.SKY_TEAL,
    val orbitalCountdownEnabled: Boolean = true,
    val liveAudioRingEnabled: Boolean = true,
    val gyroShimmerEnabled: Boolean = false,
    val permissionsOnboardingShown: Boolean = false
) {
    fun resolvedRelativePath(): String {
        return when (storagePreset) {
            StoragePresetLocation.MOVIES_SCREEN -> "Movies/Screen"
            StoragePresetLocation.DCIM_SCREEN -> "DCIM/Screen"
            StoragePresetLocation.MOVIES_CAPTURES -> "Movies/ScreenCaptures"
            StoragePresetLocation.CUSTOM_SUBFOLDER -> {
                val safe = customSubfolderName.trim()
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    .ifBlank { "Screen" }
                "Movies/$safe"
            }
            StoragePresetLocation.SAF_TREE -> "Movies/Screen"
        }
    }

    fun resolvedStorageLabel(lang: AppLanguage): String {
        return if (storagePreset == StoragePresetLocation.SAF_TREE && !safTreeUri.isNullOrBlank()) {
            val name = safFolderDisplayName?.takeIf { it.isNotBlank() } ?: if (lang == AppLanguage.ARABIC) "مجلد مخصص" else "Custom Folder"
            if (lang == AppLanguage.ARABIC) "مجلد الجهاز: $name" else "Device Folder: $name"
        } else {
            resolvedRelativePath()
        }
    }
}

sealed interface RecordingStatus {
    data object Idle : RecordingStatus
    data class Countdown(val remainingSeconds: Int) : RecordingStatus
    data class Recording(
        val elapsedMs: Long,
        val isPaused: Boolean,
        val estimatedBytes: Long = 0L
    ) : RecordingStatus
    data class ReplayActive(
        val bufferedSeconds: Int,
        val maxSeconds: Int,
        val estimatedBufferBytes: Long
    ) : RecordingStatus
    data object Saving : RecordingStatus
    data class Error(val message: String) : RecordingStatus
}

@Keep
data class RecordedVideo(
    val id: Long,
    val uriString: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSeconds: Long,
    val width: Int,
    val height: Int,
    val isClip: Boolean = false
)

enum class VideosSubTab(val labelAr: String, val labelEn: String) {
    RECORDINGS("التسجيلات", "Recordings"),
    CLIPS("المقاطع", "Clips");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

enum class SettingsSubTab(val labelAr: String, val labelEn: String) {
    RECORDINGS("التسجيلات", "Recordings"),
    INSTANT_REPLAY("الإعادة الفورية", "Instant Replay");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

enum class MainTab(val labelAr: String, val labelEn: String) {
    VIDEOS("الفيديوهات", "Videos"),
    SETTINGS("الإعدادات", "Settings");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ARABIC) labelAr else labelEn
}

@Keep
data class StorageStats(
    val availableBytes: Long,
    val totalBytes: Long,
    val estimatedRemainingMinutes: Int
)

@Keep
data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val releaseDate: String,
    val apkSizeMb: String,
    val apkUrl: String,
    val releasePageUrl: String,
    val changelog: List<String>
)

sealed interface UpdateUiState {
    data object Hidden : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class Available(val info: AppUpdateInfo) : UpdateUiState
    data class Downloading(
        val info: AppUpdateInfo,
        val progress: Float,
        val downloadedMb: String,
        val totalMb: String
    ) : UpdateUiState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFilePath: String) : UpdateUiState
    data class PermissionRequired(val info: AppUpdateInfo, val apkFilePath: String) : UpdateUiState
    data class Error(val message: String, val info: AppUpdateInfo? = null) : UpdateUiState
}
