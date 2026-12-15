package com.example

import com.example.model.AppLanguage
import com.example.model.AudioBitrateOption
import com.example.model.CursorStyle
import com.example.model.FrameRateOption
import com.example.model.RecorderSettings
import com.example.model.StoragePresetLocation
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
}
