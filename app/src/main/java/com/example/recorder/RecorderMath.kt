package com.example.recorder

import com.example.model.VideoOrientation
import com.example.model.VideoResolution
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure Kotlin helpers for:
 * 1. Normalizing MediaCodec / Surface timestamps (which are often device uptime in nanoseconds,
 *    e.g. 15-26 hours since boot!) strictly down to a 0-based monotonic MP4 timeline.
 * 2. Computing aligned portrait/landscape recording dimensions & scaled VirtualDisplay DPI
 *    so portrait recordings NEVER get pillarboxed/letterboxed into a tiny box.
 */
class TrackPtsNormalizer {
    private var firstRawPtsUs: Long = -1L
    private var lastOutputPtsUs: Long = -1L
    private var pausedDurationAtAnchorUs: Long = 0L

    fun reset() {
        firstRawPtsUs = -1L
        lastOutputPtsUs = -1L
        pausedDurationAtAnchorUs = 0L
    }

    /**
     * Converts a raw encoder presentation timestamp (microseconds) to a strictly monotonic
     * 0-based presentation timestamp (microseconds), accounting for any paused duration accumulated
     * after the first frame of this track was anchored.
     */
    fun normalize(rawPtsUs: Long, totalPausedUs: Long): Long {
        if (firstRawPtsUs < 0L) {
            firstRawPtsUs = rawPtsUs
            pausedDurationAtAnchorUs = totalPausedUs
        }
        val pausedSinceStartUs = (totalPausedUs - pausedDurationAtAnchorUs).coerceAtLeast(0L)
        val candidate = (rawPtsUs - firstRawPtsUs - pausedSinceStartUs).coerceAtLeast(0L)
        val output = if (lastOutputPtsUs < 0L) {
            candidate
        } else {
            maxOf(candidate, lastOutputPtsUs + 1L)
        }
        lastOutputPtsUs = output
        return output
    }
}

data class RecordingGeometry(
    val width: Int,
    val height: Int,
    val densityDpi: Int,
    val isLandscape: Boolean
)

object RecorderMath {

    fun align16(value: Int): Int = ((value / 16) * 16).coerceAtLeast(320)

    /**
     * Determines whether the current display is physically rotated into landscape.
     * Combines current window bounds with DisplayManager rotation to handle Huawei/EMUI/Android 11+
     * quirks where maximumWindowMetrics may report natural portrait bounds during rotation.
     */
    fun isDeviceCurrentlyLandscape(
        rawWidth: Int,
        rawHeight: Int,
        displayRotation: Int
    ): Boolean {
        val naturalIsLandscape = rawWidth > rawHeight
        return when (displayRotation) {
            // Surface.ROTATION_90 (1) or Surface.ROTATION_270 (3) swaps orientation relative to natural
            1, 3 -> if (rawWidth != rawHeight) rawWidth > rawHeight else !naturalIsLandscape
            else -> rawWidth > rawHeight
        }
    }

    /**
     * Computes 16-aligned encoder width, height, and proportionally scaled VirtualDisplay DPI
     * that strictly preserves the screen's aspect ratio and active orientation.
     */
    fun computeRecordingGeometry(
        rawWidth: Int,
        rawHeight: Int,
        baseDensityDpi: Int,
        resolution: VideoResolution,
        orientation: VideoOrientation,
        isCurrentlyLandscape: Boolean
    ): RecordingGeometry {
        val safeW = rawWidth.coerceAtLeast(320)
        val safeH = rawHeight.coerceAtLeast(320)
        val shortRaw = minOf(safeW, safeH).coerceAtLeast(480)
        val longRaw = maxOf(safeW, safeH).coerceAtLeast(720)
        val aspect = shortRaw.toFloat() / longRaw.toFloat()

        val targetShort: Int
        val targetLong: Int
        when (resolution) {
            VideoResolution.P720 -> {
                targetShort = minOf(720, shortRaw)
                targetLong = (targetShort / aspect).roundToInt()
            }
            VideoResolution.OPTIMAL -> {
                targetLong = minOf(1920, longRaw)
                targetShort = (targetLong * aspect).roundToInt()
            }
            VideoResolution.P1080 -> {
                targetShort = minOf(1080, shortRaw)
                targetLong = (targetShort / aspect).roundToInt()
            }
            VideoResolution.P1440 -> {
                targetShort = minOf(1440, shortRaw)
                targetLong = (targetShort / aspect).roundToInt()
            }
            VideoResolution.NATIVE -> {
                targetShort = shortRaw
                targetLong = longRaw
            }
        }

        val isLandscape = when (orientation) {
            VideoOrientation.LANDSCAPE -> true
            VideoOrientation.PORTRAIT -> false
            VideoOrientation.AUTO -> isCurrentlyLandscape
        }

        val rawTargetW = if (isLandscape) targetLong else targetShort
        val rawTargetH = if (isLandscape) targetShort else targetLong

        val alignedW = align16(rawTargetW)
        val alignedH = align16(rawTargetH)

        // Scale VirtualDisplay DPI proportionally to the video scale factor so mirrored UI elements
        // fill the entire output frame at exact 1:1 proportions with zero shrinking or black borders.
        val scaleFactor = minOf(alignedW, alignedH).toFloat() / shortRaw.toFloat()
        val scaledDpi = (baseDensityDpi * scaleFactor).roundToInt().coerceIn(120, 640)

        return RecordingGeometry(
            width = alignedW,
            height = alignedH,
            densityDpi = scaledDpi,
            isLandscape = isLandscape
        )
    }

    /**
     * Computes a fit-center VirtualDisplay size inside the fixed encoder surface dimensions.
     * Used if Android fires onCapturedContentResize during recording so we never shrink or clip
     * outside the MediaCodec input surface.
     */
    fun computeAspectFitDimensions(
        srcWidth: Int,
        srcHeight: Int,
        maxWidth: Int,
        maxHeight: Int
    ): Pair<Int, Int> {
        if (srcWidth <= 0 || srcHeight <= 0 || maxWidth <= 0 || maxHeight <= 0) {
            return maxWidth to maxHeight
        }
        val scale = minOf(maxWidth.toFloat() / srcWidth.toFloat(), maxHeight.toFloat() / srcHeight.toFloat())
        val fitW = ((srcWidth * scale).roundToInt() / 2 * 2).coerceIn(2, maxWidth)
        val fitH = ((srcHeight * scale).roundToInt() / 2 * 2).coerceIn(2, maxHeight)
        return fitW to fitH
    }

    fun formatDurationMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%02d:%02d", mins, secs)
        }
    }
}
