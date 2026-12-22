package com.example.audio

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
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.Semaphore
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight, zero-lag procedural arcade sound + haptics engine.
 * Caches synthesized PCM buffers and caps concurrent AudioTracks so rapid combos never choke the CPU.
 */
class SoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trackSlots = Semaphore(3)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var vibrationEnabled: Boolean = true

    private val sampleRate = 22050
    private var lastPopTimeMs = 0L

    // Pre-synthesized PCM clips (zero trig math during gameplay!)
    private val popClips: Array<ShortArray> by lazy {
        Array(7) { idx ->
            val tier = idx + 1
            val startFreq = (340.0 + (tier - 1) * -32.0).coerceAtLeast(150.0)
            val endFreq = startFreq + 230.0 + tier * 25.0
            synthTone(0.08, startFreq, endFreq, (0.28 + tier * 0.035).coerceAtMost(0.44))
        }
    }
    private val clickClip: ShortArray by lazy { synthTone(0.042, 640.0, 790.0, 0.22) }
    private val tickClip: ShortArray by lazy { synthTone(0.042, 980.0, 860.0, 0.22) }
    private val swallowedClip: ShortArray by lazy { synthTone(0.28, 420.0, 90.0, 0.40) }
    private val levelUpClip: ShortArray by lazy {
        synthNotes(listOf(523.25 to 0.07, 659.25 to 0.07, 783.99 to 0.13), 0.38)
    }
    private val ateRivalClip: ShortArray by lazy {
        synthNotes(listOf(280.0 to 0.055, 440.0 to 0.065, 660.0 to 0.10, 880.0 to 0.13), 0.42)
    }
    private val victoryClip: ShortArray by lazy {
        synthNotes(listOf(523.25 to 0.085, 659.25 to 0.085, 783.99 to 0.085, 1046.5 to 0.22), 0.42)
    }
    private val finishClip: ShortArray by lazy {
        synthNotes(listOf(440.0 to 0.10, 392.0 to 0.10, 349.23 to 0.16), 0.34)
    }

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun playPop(tier: Int) {
        val now = System.currentTimeMillis()
        if (now - lastPopTimeMs < 72L) return
        lastPopTimeMs = now

        if (vibrationEnabled) {
            vibrate(durationMs = (9 + tier * 3).toLong().coerceAtMost(24L), amplitude = (45 + tier * 24).coerceAtMost(175))
        }
        if (!soundEnabled) return
        val idx = (tier - 1).coerceIn(0, popClips.lastIndex)
        playClipAsync(popClips[idx])
    }

    fun playLevelUp() {
        if (vibrationEnabled) vibrate(durationMs = 42L, amplitude = 195)
        if (!soundEnabled) return
        playClipAsync(levelUpClip)
    }

    fun playAteRival() {
        if (vibrationEnabled) vibrate(durationMs = 65L, amplitude = 225)
        if (!soundEnabled) return
        playClipAsync(ateRivalClip)
    }

    fun playPlayerSwallowed() {
        if (vibrationEnabled) vibrate(durationMs = 100L, amplitude = 235)
        if (!soundEnabled) return
        playClipAsync(swallowedClip)
    }

    fun playClick() {
        if (vibrationEnabled) vibrate(durationMs = 8L, amplitude = 55)
        if (!soundEnabled) return
        playClipAsync(clickClip)
    }

    fun playVictory() {
        if (vibrationEnabled) vibrate(durationMs = 75L, amplitude = 215)
        if (!soundEnabled) return
        playClipAsync(victoryClip)
    }

    fun playFinish() {
        if (!soundEnabled) return
        playClipAsync(finishClip)
    }

    fun playTickUrgent() {
        if (!soundEnabled) return
        playClipAsync(tickClip)
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Safe fallback on devices without haptic support
        }
    }

    private fun synthTone(durationSec: Double, startFreq: Double, endFreq: Double, volume: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - exp(-t * 25.0)) * exp(-t * 4.5)
            samples[i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun synthNotes(notes: List<Pair<Double, Double>>, volume: Double): ShortArray {
        val totalSamples = notes.sumOf { (sampleRate * it.second).toInt() }.coerceAtLeast(1)
        val samples = ShortArray(totalSamples)
        var offset = 0
        for ((freq, dur) in notes) {
            val count = (sampleRate * dur).toInt()
            var phase = 0.0
            for (i in 0 until count) {
                if (offset + i >= totalSamples) break
                val t = i.toDouble() / count.coerceAtLeast(1)
                phase += 2.0 * PI * freq / sampleRate
                val env = (1.0 - exp(-t * 32.0)) * (1.0 - t * 0.85)
                samples[offset + i] = (sin(phase) * env * volume * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            offset += count
        }
        return samples
    }

    private val cachedTracks = HashMap<ShortArray, AudioTrack>()
    private val trackLock = Any()

    private fun playClipAsync(samples: ShortArray) {
        if (samples.isEmpty() || !trackSlots.tryAcquire()) return
        scope.launch {
            try {
                val track = getOrCreateTrack(samples)
                if (track != null) {
                    synchronized(track) {
                        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            track.stop()
                        }
                        track.reloadStaticData()
                        track.play()
                    }
                }
            } catch (_: Exception) {
                // Safe fallback if audio sink is unavailable
            } finally {
                trackSlots.release()
            }
        }
    }

    private fun getOrCreateTrack(samples: ShortArray): AudioTrack? = synchronized(trackLock) {
        cachedTracks[samples]?.let { existing ->
            if (existing.state == AudioTrack.STATE_INITIALIZED) return existing
            runCatching { existing.release() }
            cachedTracks.remove(samples)
        }
        return try {
            val bufferBytes = (samples.size * 2).coerceAtLeast(2048)
            val created = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            created.write(samples, 0, samples.size)
            cachedTracks[samples] = created
            created
        } catch (_: Exception) {
            null
        }
    }

    fun release() {
        scope.cancel()
        synchronized(trackLock) {
            cachedTracks.values.forEach { t ->
                runCatching {
                    t.stop()
                    t.release()
                }
            }
            cachedTracks.clear()
        }
    }
}
