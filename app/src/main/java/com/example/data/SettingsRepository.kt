package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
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
import com.example.model.StoragePresetLocation
import com.example.model.VideoCodecFormat
import com.example.model.VideoOrientation
import com.example.model.VideoPreset
import com.example.model.VideoResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.recorderDataStore: DataStore<Preferences> by preferencesDataStore(name = "screen_recorder_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val GLASS_BLUR_BOOST = booleanPreferencesKey("glass_blur_boost")
        val HIGH_REFRESH_RATE_UI = booleanPreferencesKey("high_refresh_rate_ui")

        val QUICK_TILE = booleanPreferencesKey("quick_tile")
        val COUNTDOWN_ENABLED = booleanPreferencesKey("countdown_enabled")
        val COUNTDOWN = stringPreferencesKey("countdown")
        val KEEP_RECORDING_SCREEN_OFF = booleanPreferencesKey("keep_recording_screen_off")

        val SHOW_MOUSE_CURSOR = booleanPreferencesKey("show_mouse_cursor")
        val CURSOR_STYLE = stringPreferencesKey("cursor_style")
        val CURSOR_SIZE = stringPreferencesKey("cursor_size")

        val VIDEO_PRESET = stringPreferencesKey("video_preset")
        val RESOLUTION = stringPreferencesKey("resolution")
        val FRAME_RATE = stringPreferencesKey("frame_rate")
        val BITRATE = stringPreferencesKey("bitrate")
        val VIDEO_CODEC = stringPreferencesKey("video_codec")
        val ORIENTATION = stringPreferencesKey("orientation")

        val AUDIO_MODE = stringPreferencesKey("audio_mode")
        val AUDIO_CHANNELS = stringPreferencesKey("audio_channels")
        val AUDIO_BITRATE = stringPreferencesKey("audio_bitrate")

        val STORAGE_PRESET = stringPreferencesKey("storage_preset")
        val CUSTOM_SUBFOLDER = stringPreferencesKey("custom_subfolder")
        val SAF_TREE_URI = stringPreferencesKey("saf_tree_uri")
        val SAF_FOLDER_NAME = stringPreferencesKey("saf_folder_name")

        val SHOW_OLDER_RECORDINGS = booleanPreferencesKey("show_older_recordings")
        val WRITE_STRAIGHT_GALLERY = booleanPreferencesKey("write_straight_gallery")
        val FAST_FILE_SAVING = booleanPreferencesKey("fast_file_saving")
        val BYPASS_FILE_CACHE = booleanPreferencesKey("bypass_file_cache")

        val REPLAY_QUALITY = stringPreferencesKey("replay_quality")
        val REPLAY_LENGTH = stringPreferencesKey("replay_length")
        val REPLAY_INTERNAL_AUDIO = booleanPreferencesKey("replay_internal_audio")
        val REPLAY_ORIENTATION = stringPreferencesKey("replay_orientation")

        val SOUND_FX = booleanPreferencesKey("sound_fx")
        val HAPTICS = booleanPreferencesKey("haptics")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SINGLE_APP_CHOICE = booleanPreferencesKey("single_app_choice")
    }

    val settingsFlow: Flow<RecorderSettings> = context.recorderDataStore.data.map { prefs ->
        RecorderSettings(
            language = enumOrDefault(prefs[Keys.LANGUAGE], AppLanguage.ARABIC),
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.26f).coerceIn(0.04f, 0.90f),
            glassBlurBoost = prefs[Keys.GLASS_BLUR_BOOST] ?: true,
            highRefreshRateUi = prefs[Keys.HIGH_REFRESH_RATE_UI] ?: true,

            quickTileEnabled = prefs[Keys.QUICK_TILE] ?: true,
            countdownEnabled = prefs[Keys.COUNTDOWN_ENABLED] ?: true,
            countdown = enumOrDefault(prefs[Keys.COUNTDOWN], CountdownOption.THREE),
            keepRecordingScreenOff = prefs[Keys.KEEP_RECORDING_SCREEN_OFF] ?: true,

            showMouseCursor = prefs[Keys.SHOW_MOUSE_CURSOR] ?: false,
            cursorStyle = enumOrDefault(prefs[Keys.CURSOR_STYLE], CursorStyle.CLASSIC_ARROW),
            cursorSize = enumOrDefault(prefs[Keys.CURSOR_SIZE], CursorSizeOption.MEDIUM),

            videoPreset = enumOrDefault(prefs[Keys.VIDEO_PRESET], VideoPreset.OPTIMAL),
            resolution = enumOrDefault(prefs[Keys.RESOLUTION], VideoResolution.OPTIMAL),
            frameRate = enumOrDefault(prefs[Keys.FRAME_RATE], FrameRateOption.FPS_60),
            bitrate = enumOrDefault(prefs[Keys.BITRATE], BitrateOption.AUTO),
            videoCodec = enumOrDefault(prefs[Keys.VIDEO_CODEC], VideoCodecFormat.H264),
            orientation = enumOrDefault(prefs[Keys.ORIENTATION], VideoOrientation.AUTO),

            audioMode = enumOrDefault(prefs[Keys.AUDIO_MODE], AudioCaptureMode.INTERNAL),
            audioChannels = enumOrDefault(prefs[Keys.AUDIO_CHANNELS], AudioChannelsOption.STEREO),
            audioBitrate = enumOrDefault(prefs[Keys.AUDIO_BITRATE], AudioBitrateOption.KBPS_192),

            storagePreset = enumOrDefault(prefs[Keys.STORAGE_PRESET], StoragePresetLocation.MOVIES_SCREEN),
            customSubfolderName = prefs[Keys.CUSTOM_SUBFOLDER] ?: "Screen",
            safTreeUri = prefs[Keys.SAF_TREE_URI],
            safFolderDisplayName = prefs[Keys.SAF_FOLDER_NAME],

            showOlderRecordings = prefs[Keys.SHOW_OLDER_RECORDINGS] ?: true,
            writeStraightToGallery = prefs[Keys.WRITE_STRAIGHT_GALLERY] ?: true,
            fastFileSaving = prefs[Keys.FAST_FILE_SAVING] ?: true,
            bypassFileCache = prefs[Keys.BYPASS_FILE_CACHE] ?: false,

            replayQuality = enumOrDefault(prefs[Keys.REPLAY_QUALITY], ReplayQualityPreset.HIGH),
            replayLength = enumOrDefault(prefs[Keys.REPLAY_LENGTH], ReplayLengthOption.SEC_30),
            replayInternalAudio = prefs[Keys.REPLAY_INTERNAL_AUDIO] ?: true,
            replayOrientation = enumOrDefault(prefs[Keys.REPLAY_ORIENTATION], VideoOrientation.LANDSCAPE),

            soundFxEnabled = prefs[Keys.SOUND_FX] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            singleAppCaptureChoice = prefs[Keys.SINGLE_APP_CHOICE] ?: true
        )
    }

    suspend fun updateLanguage(language: AppLanguage) = editKey(Keys.LANGUAGE, language.name)
    suspend fun updateGlassOpacity(value: Float) = editKey(Keys.GLASS_OPACITY, value.coerceIn(0.04f, 0.90f))
    suspend fun updateGlassBlurBoost(enabled: Boolean) = editKey(Keys.GLASS_BLUR_BOOST, enabled)
    suspend fun updateHighRefreshRateUi(enabled: Boolean) = editKey(Keys.HIGH_REFRESH_RATE_UI, enabled)

    suspend fun updateQuickTileEnabled(enabled: Boolean) = editKey(Keys.QUICK_TILE, enabled)
    suspend fun updateCountdownEnabled(enabled: Boolean) = editKey(Keys.COUNTDOWN_ENABLED, enabled)
    suspend fun updateCountdown(countdown: CountdownOption) = editKey(Keys.COUNTDOWN, countdown.name)
    suspend fun updateKeepRecordingScreenOff(enabled: Boolean) = editKey(Keys.KEEP_RECORDING_SCREEN_OFF, enabled)

    suspend fun updateShowMouseCursor(enabled: Boolean) = editKey(Keys.SHOW_MOUSE_CURSOR, enabled)
    suspend fun updateCursorStyle(style: CursorStyle) = editKey(Keys.CURSOR_STYLE, style.name)
    suspend fun updateCursorSize(size: CursorSizeOption) = editKey(Keys.CURSOR_SIZE, size.name)

    suspend fun applyVideoPreset(preset: VideoPreset) {
        context.recorderDataStore.edit { prefs ->
            prefs[Keys.VIDEO_PRESET] = preset.name
            when (preset) {
                VideoPreset.SMALLER_FILES -> {
                    prefs[Keys.RESOLUTION] = VideoResolution.OPTIMAL.name
                    prefs[Keys.FRAME_RATE] = FrameRateOption.FPS_30.name
                    prefs[Keys.BITRATE] = BitrateOption.AUTO.name
                }
                VideoPreset.YOUTUBE -> {
                    prefs[Keys.RESOLUTION] = VideoResolution.NATIVE.name
                    prefs[Keys.FRAME_RATE] = FrameRateOption.FPS_60.name
                    prefs[Keys.BITRATE] = BitrateOption.MBPS_28.name
                }
                VideoPreset.OPTIMAL -> {
                    prefs[Keys.RESOLUTION] = VideoResolution.OPTIMAL.name
                    prefs[Keys.FRAME_RATE] = FrameRateOption.FPS_60.name
                    prefs[Keys.BITRATE] = BitrateOption.AUTO.name
                }
                VideoPreset.CUSTOM -> Unit
            }
        }
    }

    suspend fun updateResolution(resolution: VideoResolution) {
        context.recorderDataStore.edit {
            it[Keys.RESOLUTION] = resolution.name
            it[Keys.VIDEO_PRESET] = VideoPreset.CUSTOM.name
        }
    }

    suspend fun updateFrameRate(frameRate: FrameRateOption) {
        context.recorderDataStore.edit {
            it[Keys.FRAME_RATE] = frameRate.name
            it[Keys.VIDEO_PRESET] = VideoPreset.CUSTOM.name
        }
    }

    suspend fun updateBitrate(bitrate: BitrateOption) {
        context.recorderDataStore.edit {
            it[Keys.BITRATE] = bitrate.name
            it[Keys.VIDEO_PRESET] = VideoPreset.CUSTOM.name
        }
    }

    suspend fun updateVideoCodec(codec: VideoCodecFormat) = editKey(Keys.VIDEO_CODEC, codec.name)
    suspend fun updateOrientation(orientation: VideoOrientation) = editKey(Keys.ORIENTATION, orientation.name)

    suspend fun updateAudioMode(mode: AudioCaptureMode) = editKey(Keys.AUDIO_MODE, mode.name)
    suspend fun updateAudioChannels(channels: AudioChannelsOption) = editKey(Keys.AUDIO_CHANNELS, channels.name)
    suspend fun updateAudioBitrate(bitrate: AudioBitrateOption) = editKey(Keys.AUDIO_BITRATE, bitrate.name)

    suspend fun updateStoragePreset(preset: StoragePresetLocation, customSubfolder: String? = null) {
        context.recorderDataStore.edit { prefs ->
            prefs[Keys.STORAGE_PRESET] = preset.name
            if (customSubfolder != null) {
                prefs[Keys.CUSTOM_SUBFOLDER] = customSubfolder.trim().ifBlank { "Screen" }
            }
            if (preset != StoragePresetLocation.SAF_TREE) {
                prefs.remove(Keys.SAF_TREE_URI)
                prefs.remove(Keys.SAF_FOLDER_NAME)
            }
        }
    }

    suspend fun updateSafTreeStorage(treeUri: String, displayName: String) {
        context.recorderDataStore.edit { prefs ->
            prefs[Keys.STORAGE_PRESET] = StoragePresetLocation.SAF_TREE.name
            prefs[Keys.SAF_TREE_URI] = treeUri
            prefs[Keys.SAF_FOLDER_NAME] = displayName
        }
    }

    suspend fun updateShowOlderRecordings(enabled: Boolean) = editKey(Keys.SHOW_OLDER_RECORDINGS, enabled)
    suspend fun updateWriteStraightToGallery(enabled: Boolean) = editKey(Keys.WRITE_STRAIGHT_GALLERY, enabled)
    suspend fun updateFastFileSaving(enabled: Boolean) = editKey(Keys.FAST_FILE_SAVING, enabled)
    suspend fun updateBypassFileCache(enabled: Boolean) = editKey(Keys.BYPASS_FILE_CACHE, enabled)

    suspend fun updateReplayQuality(quality: ReplayQualityPreset) = editKey(Keys.REPLAY_QUALITY, quality.name)
    suspend fun updateReplayLength(length: ReplayLengthOption) = editKey(Keys.REPLAY_LENGTH, length.name)
    suspend fun updateReplayInternalAudio(enabled: Boolean) = editKey(Keys.REPLAY_INTERNAL_AUDIO, enabled)
    suspend fun updateReplayOrientation(orientation: VideoOrientation) = editKey(Keys.REPLAY_ORIENTATION, orientation.name)

    suspend fun updateSoundFx(enabled: Boolean) = editKey(Keys.SOUND_FX, enabled)
    suspend fun updateHaptics(enabled: Boolean) = editKey(Keys.HAPTICS, enabled)
    suspend fun updateAutoCheckUpdates(enabled: Boolean) = editKey(Keys.AUTO_CHECK_UPDATES, enabled)
    suspend fun updateKeepScreenOn(enabled: Boolean) = editKey(Keys.KEEP_SCREEN_ON, enabled)
    suspend fun updateSingleAppChoice(enabled: Boolean) = editKey(Keys.SINGLE_APP_CHOICE, enabled)

    suspend fun resetDefaults() {
        context.recorderDataStore.edit { it.clear() }
    }

    suspend fun exportSettingsJson(): String {
        val c = settingsFlow.first()
        return JSONObject().apply {
            put("language", c.language.name)
            put("glassOpacity", c.glassOpacity.toDouble())
            put("glassBlurBoost", c.glassBlurBoost)
            put("highRefreshRateUi", c.highRefreshRateUi)
            put("keepRecordingScreenOff", c.keepRecordingScreenOff)
            put("showMouseCursor", c.showMouseCursor)
            put("cursorStyle", c.cursorStyle.name)
            put("cursorSize", c.cursorSize.name)
            put("storagePreset", c.storagePreset.name)
            put("customSubfolderName", c.customSubfolderName)
            put("videoPreset", c.videoPreset.name)
            put("resolution", c.resolution.name)
            put("frameRate", c.frameRate.name)
            put("bitrate", c.bitrate.name)
            put("videoCodec", c.videoCodec.name)
            put("orientation", c.orientation.name)
            put("audioMode", c.audioMode.name)
            put("audioChannels", c.audioChannels.name)
            put("audioBitrate", c.audioBitrate.name)
            put("replayQuality", c.replayQuality.name)
            put("replayLength", c.replayLength.name)
            put("replayInternalAudio", c.replayInternalAudio)
            put("replayOrientation", c.replayOrientation.name)
            put("soundFxEnabled", c.soundFxEnabled)
            put("hapticsEnabled", c.hapticsEnabled)
            put("autoCheckUpdates", c.autoCheckUpdates)
        }.toString(2)
    }

    private suspend fun <T> editKey(key: Preferences.Key<T>, value: T) {
        context.recorderDataStore.edit { it[key] = value }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
