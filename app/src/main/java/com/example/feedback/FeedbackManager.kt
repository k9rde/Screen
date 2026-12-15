package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class FeedbackManager(private val context: Context) {

    enum class SoundType { CLICK, POP, SUCCESS }
    enum class HapticType { LIGHT, MEDIUM, SUCCESS }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private val clickSamples by lazy { generateTonePcm(freqHz = 880.0, durationMs = 24, amplitude = 0.22) }
    private val popSamples by lazy { generateTonePcm(freqHz = 1120.0, durationMs = 36, amplitude = 0.25) }
    private val successSamples by lazy { generateChimePcm() }

    fun playClick() {
        triggerHaptic(HapticType.LIGHT)
        playSound(SoundType.CLICK)
    }

    fun playPop() {
        triggerHaptic(HapticType.MEDIUM)
        playSound(SoundType.POP)
    }

    fun playSuccess() {
        triggerHaptic(HapticType.SUCCESS)
        playSound(SoundType.SUCCESS)
    }

    fun triggerHaptic(type: HapticType) {
        if (!hapticsEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = when (type) {
                    HapticType.LIGHT -> VibrationEffect.EFFECT_TICK
                    HapticType.MEDIUM -> VibrationEffect.EFFECT_CLICK
                    HapticType.SUCCESS -> VibrationEffect.EFFECT_HEAVY_CLICK
                }
                vibrator.vibrate(VibrationEffect.createPredefined(effectId))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ms = when (type) {
                    HapticType.LIGHT -> 12L
                    HapticType.MEDIUM -> 22L
                    HapticType.SUCCESS -> 42L
                }
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18L)
            }
        }
    }

    fun playSound(type: SoundType) {
        if (!soundEnabled) return
        scope.launch {
            val samples = when (type) {
                SoundType.CLICK -> clickSamples
                SoundType.POP -> popSamples
                SoundType.SUCCESS -> successSamples
            }
            playPcm(samples)
        }
    }

    private fun playPcm(samples: ShortArray) {
        val sampleRate = 22050
        val byteCount = samples.size * 2
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteCount)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 30L)
            track.stop()
            track.release()
        }
    }

    private fun generateTonePcm(freqHz: Double, durationMs: Int, amplitude: Double): ShortArray {
        val sampleRate = 22050
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-8.0 * i / count) * (1.0 - exp(-24.0 * i / count))
            val value = sin(2.0 * PI * freqHz * t) * env * amplitude
            (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun generateChimePcm(): ShortArray {
        val sampleRate = 22050
        val count = (sampleRate * 190) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-5.0 * i / count)
            val note1 = sin(2.0 * PI * 784.0 * t)
            val note2 = if (i > count / 3) sin(2.0 * PI * 1046.5 * t) else 0.0
            val value = (note1 * 0.45 + note2 * 0.55) * env * 0.25
            (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
