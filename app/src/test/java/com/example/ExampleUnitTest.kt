package com.example

import com.example.model.AppLanguage
import com.example.model.AudioBitrateOption
import com.example.model.CursorStyle
import com.example.model.FrameRateOption
import com.example.model.RecorderSettings
import com.example.model.StoragePresetLocation
import com.example.model.VideoOrientation
import com.example.model.VideoResolution
import com.example.recorder.RecorderMath
import com.example.recorder.TrackPtsNormalizer
import com.example.ui.i18n.stringsFor
import com.example.update.AppUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun semanticVersionComparison_handlesMajorMinorPatchAndVersionCode() {
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.1", 2, "1.0.0", 1))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.1.0", 2, "1.0.9", 1))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("2.0.0", 2, "1.9.9", 1))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0.0", 2, "1.0.0", 1))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.0.0", 1, "1.0.0", 1))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("0.9.9", 99, "1.0.0", 1))
    }

    @Test
    fun proFeatures_arePresentAndUnlockedInDefaults() {
        val settings = RecorderSettings()
        assertEquals(60, settings.frameRate.fps)
        assertTrue(FrameRateOption.FPS_120.isPro)
        assertTrue(AudioBitrateOption.KBPS_320.isPro)
        assertTrue(settings.highRefreshRateUi)
        assertTrue(settings.keepRecordingScreenOff)
        assertEquals(VideoOrientation.AUTO, settings.replayOrientation)
    }

    @Test
    fun storagePathResolution_sanitizesCustomSubfoldersAndPresets() {
        val defaultSettings = RecorderSettings()
        assertEquals("Movies/Screen", defaultSettings.resolvedRelativePath())

        val dcimSettings = RecorderSettings(storagePreset = StoragePresetLocation.DCIM_SCREEN)
        assertEquals("DCIM/Screen", dcimSettings.resolvedRelativePath())

        val customSettings = RecorderSettings(
            storagePreset = StoragePresetLocation.CUSTOM_SUBFOLDER,
            customSubfolderName = "My:Clips/1"
        )
        assertEquals("Movies/My_Clips_1", customSettings.resolvedRelativePath())
    }

    @Test
    fun bilingualStrings_andCursorStyles_returnExpectedLabels() {
        val ar = stringsFor(AppLanguage.ARABIC)
        val en = stringsFor(AppLanguage.ENGLISH)
        assertEquals("الإعدادات", ar.settingsTitle)
        assertEquals("Settings", en.settingsTitle)
        assertEquals("Neon Glass Ring", CursorStyle.NEON_RING.label(AppLanguage.ENGLISH))
    }

    @Test
    fun trackPtsNormalizer_eliminates26HourUptimeOffset_andHandlesPause() {
        val normalizer = TrackPtsNormalizer()
        val uptime26hUs = (26L * 3600L + 32L * 60L + 18L) * 1_000_000L

        val first = normalizer.normalize(rawPtsUs = uptime26hUs, totalPausedUs = 0L)
        assertEquals(0L, first)

        val second = normalizer.normalize(rawPtsUs = uptime26hUs + 16_666L, totalPausedUs = 0L)
        assertEquals(16_666L, second)

        // Simulate 10s pause then resume 10s later (total active video duration = 20s)
        val afterResume = normalizer.normalize(
            rawPtsUs = uptime26hUs + 30_000_000L,
            totalPausedUs = 10_000_000L
        )
        assertEquals(20_000_000L, afterResume)

        // Out-of-order timestamp must remain strictly monotonic
        val monotonic = normalizer.normalize(
            rawPtsUs = uptime26hUs + 29_000_000L,
            totalPausedUs = 10_000_000L
        )
        assertEquals(20_000_001L, monotonic)
    }

    @Test
    fun trackPtsNormalizer_handlesZeroFirstFrameWithoutMixingClocks() {
        val normalizer = TrackPtsNormalizer()
        assertEquals(0L, normalizer.normalize(0L, 0L))
        assertEquals(33_333L, normalizer.normalize(33_333L, 0L))
    }

    @Test
    fun recorderMath_keepsPortraitScreenFullFrameAndScaledDpi() {
        val geo = RecorderMath.computeRecordingGeometry(
            rawWidth = 1080,
            rawHeight = 2340,
            baseDensityDpi = 480,
            resolution = VideoResolution.OPTIMAL,
            orientation = VideoOrientation.AUTO,
            isCurrentlyLandscape = false
        )
        assertTrue("Portrait screen must encode with height > width", geo.height > geo.width)
        assertFalse(geo.isLandscape)
        assertEquals(0, geo.width % 16)
        assertEquals(0, geo.height % 16)
        assertTrue("DPI must scale down proportionally", geo.densityDpi in 120..480)
    }

    @Test
    fun recorderMath_aspectFitAndDurationFormat() {
        val (fitW, fitH) = RecorderMath.computeAspectFitDimensions(
            srcWidth = 1080,
            srcHeight = 2340,
            maxWidth = 880,
            maxHeight = 1920
        )
        assertTrue(fitW <= 880 && fitH <= 1920)
        assertEquals(0, fitW % 2)
        assertEquals(0, fitH % 2)

        assertEquals("00:45", RecorderMath.formatDurationMs(45_000L))
        assertEquals("01:02:03", RecorderMath.formatDurationMs((3600L + 120L + 3L) * 1000L))
    }
}
