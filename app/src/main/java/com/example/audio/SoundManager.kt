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
import com.example.data.PropKind
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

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
    private val personClip: ShortArray by lazy {
        synthNotes(listOf(587.33 to 0.032, 880.0 to 0.045), 0.26)
    }
    private val carClip: ShortArray by lazy {
        synthLayered(0.11, 190.0, 120.0, 415.0, 0.28, noiseAmt = 0.24)
    }
    private val busClip: ShortArray by lazy {
        synthLayered(0.16, 130.0, 82.0, 260.0, 0.34, noiseAmt = 0.28)
    }
    private val policeClip: ShortArray by lazy {
        synthNotes(listOf(660.0 to 0.04, 880.0 to 0.045, 587.0 to 0.04), 0.26)
    }
    private val leafClip: ShortArray by lazy {
        synthNoiseSweep(0.095, 220.0, 460.0, 0.26)
    }
    private val splashClip: ShortArray by lazy {
        synthLayered(0.11, 320.0, 680.0, 520.0, 0.26, noiseAmt = 0.18)
    }
    private val metalClip: ShortArray by lazy {
        synthLayered(0.085, 520.0, 310.0, 1080.0, 0.25, noiseAmt = 0.16)
    }
    private val woodClip: ShortArray by lazy {
        synthLayered(0.095, 260.0, 135.0, 390.0, 0.30, noiseAmt = 0.14)
    }
    private val chimeClip: ShortArray by lazy {
        synthLayered(0.085, 880.0, 1320.0, 1760.0, 0.22, noiseAmt = 0.05)
    }
    private val buildingClip: ShortArray by lazy {
        synthLayered(0.20, 120.0, 54.0, 165.0, 0.38, noiseAmt = 0.35)
    }
    private val skyscraperClip: ShortArray by lazy {
        synthLayered(0.28, 92.0, 38.0, 140.0, 0.44, noiseAmt = 0.42)
    }
    private val plasticPopClip: ShortArray by lazy {
        synthTone(0.065, 360.0, 620.0, 0.24)
    }
    // New unique animal, business, vehicle, tree & landmark swallow clips
    private val dogBarkClip: ShortArray by lazy {
        synthLayered(0.11, 460.0, 220.0, 740.0, 0.30, noiseAmt = 0.22)
    }
    private val catMeowClip: ShortArray by lazy {
        synthTone(0.16, 720.0, 1080.0, 0.24)
    }
    private val birdChirpClip: ShortArray by lazy {
        synthNotes(listOf(1880.0 to 0.032, 2420.0 to 0.036, 1960.0 to 0.028), 0.18)
    }
    private val cowMooClip: ShortArray by lazy {
        synthLayered(0.24, 155.0, 128.0, 290.0, 0.32, noiseAmt = 0.12)
    }
    private val cafeBellClip: ShortArray by lazy {
        synthNotes(listOf(1046.5 to 0.045, 1318.5 to 0.065), 0.22)
    }
    private val cashRegisterClip: ShortArray by lazy {
        synthNotes(listOf(1568.0 to 0.035, 2093.0 to 0.08), 0.22)
    }
    private val motorbikeClip: ShortArray by lazy {
        synthLayered(0.12, 290.0, 480.0, 610.0, 0.24, noiseAmt = 0.28)
    }
    private val truckHornClip: ShortArray by lazy {
        synthLayered(0.20, 108.0, 96.0, 185.0, 0.36, noiseAmt = 0.26)
    }
    private val landmarkClip: ShortArray by lazy {
        synthNotes(listOf(196.0 to 0.08, 293.66 to 0.09, 392.0 to 0.14), 0.38)
    }
    private val spaceClip: ShortArray by lazy {
        synthLayered(0.14, 980.0, 240.0, 1480.0, 0.25, noiseAmt = 0.14)
    }
    // Soft live physical ambient clips (footsteps, engine pass-by, distant critters, breeze)
    private val ambientStepClip: ShortArray by lazy {
        synthNoiseSweep(0.055, 150.0, 95.0, 0.11)
    }
    private val ambientEngineClip: ShortArray by lazy {
        synthLayered(0.16, 98.0, 82.0, 165.0, 0.09, noiseAmt = 0.14)
    }
    private val ambientBarkClip: ShortArray by lazy {
        synthLayered(0.085, 420.0, 250.0, 680.0, 0.10, noiseAmt = 0.12)
    }
    private val ambientMeowClip: ShortArray by lazy {
        synthTone(0.12, 690.0, 980.0, 0.09)
    }
    private val ambientChirpClip: ShortArray by lazy {
        synthNotes(listOf(2100.0 to 0.024, 2600.0 to 0.028), 0.08)
    }
    private val ambientMooClip: ShortArray by lazy {
        synthLayered(0.18, 148.0, 125.0, 260.0, 0.10, noiseAmt = 0.06)
    }
    private val ambientBreezeClip: ShortArray by lazy {
        synthNoiseSweep(0.18, 320.0, 480.0, 0.07)
    }
    private val ambientWaterClip: ShortArray by lazy {
        synthLayered(0.14, 420.0, 760.0, 610.0, 0.08, noiseAmt = 0.10)
    }
    private var lastAmbientTimeMs = 0L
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

    fun playSwallowForKind(kind: PropKind) {
        val now = System.currentTimeMillis()
        if (now - lastPopTimeMs < 68L) return
        lastPopTimeMs = now

        val tier = kind.tier
        if (vibrationEnabled) {
            vibrate(
                durationMs = (9 + tier * 3).toLong().coerceAtMost(28L),
                amplitude = (48 + tier * 24).toInt().coerceAtMost(190)
            )
        }
        if (!soundEnabled) return
        val clip = when (kind) {
            PropKind.PERSON -> personClip
            PropKind.DOG -> dogBarkClip
            PropKind.CAT -> catMeowClip
            PropKind.BIRD -> birdChirpClip
            PropKind.COW -> cowMooClip
            PropKind.CAR, PropKind.TAXI -> carClip
            PropKind.MOTORBIKE -> motorbikeClip
            PropKind.POLICE -> policeClip
            PropKind.BUS -> busClip
            PropKind.TRUCK -> truckHornClip
            PropKind.SPACE_ROVER, PropKind.PLANET_ROCK -> spaceClip
            PropKind.TREE, PropKind.PALM_TREE, PropKind.PINE_TREE, PropKind.BUSH, PropKind.CACTUS, PropKind.FLOWER_BED -> leafClip
            PropKind.HYDRANT, PropKind.FOUNTAIN -> splashClip
            PropKind.TRASH_BIN, PropKind.MAILBOX, PropKind.VENDING, PropKind.GAS_STATION -> metalClip
            PropKind.LAMP, PropKind.TRAFFIC_LIGHT -> chimeClip
            PropKind.CAFE, PropKind.BAKERY -> cafeBellClip
            PropKind.MARKET -> cashRegisterClip
            PropKind.BENCH, PropKind.HOUSE, PropKind.KIOSK, PropKind.TORII -> woodClip
            PropKind.CONE, PropKind.SNOWMAN -> plasticPopClip
            PropKind.OFFICE, PropKind.BUILDING_MID, PropKind.BUILDING_TALL, PropKind.PYRAMID -> buildingClip
            PropKind.SKYSCRAPER, PropKind.MEGA_TOWER -> skyscraperClip
            PropKind.EIFFEL_TOWER, PropKind.COLOSSEUM, PropKind.STATUE_LIBERTY -> landmarkClip
        }
        playClipAsync(clip)
    }

    /** Plays subtle, heavily throttled real-world proximity audio (footsteps, traffic, pets, birds, wind). */
    fun playAmbientCue(kind: PropKind) {
        if (!soundEnabled) return
        val now = System.currentTimeMillis()
        val cooldownMs = when (kind) {
            PropKind.PERSON -> 520L
            PropKind.BIRD, PropKind.DOG, PropKind.CAT, PropKind.COW -> 1150L
            else -> 780L
        }
        if (now - lastAmbientTimeMs < cooldownMs) return
        lastAmbientTimeMs = now

        val clip = when (kind) {
            PropKind.PERSON -> ambientStepClip
            PropKind.DOG -> ambientBarkClip
            PropKind.CAT -> ambientMeowClip
            PropKind.BIRD -> ambientChirpClip
            PropKind.COW -> ambientMooClip
            PropKind.CAR, PropKind.TAXI, PropKind.BUS, PropKind.TRUCK, PropKind.MOTORBIKE -> ambientEngineClip
            PropKind.POLICE -> policeClip
            PropKind.SPACE_ROVER -> spaceClip
            PropKind.FOUNTAIN -> ambientWaterClip
            PropKind.TREE, PropKind.PALM_TREE, PropKind.PINE_TREE -> ambientBreezeClip
            else -> return
        }
        playClipAsync(clip)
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

    private fun synthLayered(
        durationSec: Double,
        startFreq: Double,
        endFreq: Double,
        overtoneFreq: Double,
        volume: Double,
        noiseAmt: Double
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        val rng = Random(startFreq.toInt() * 31 + overtoneFreq.toInt())
        var phase = 0.0
        var phase2 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            phase2 += 2.0 * PI * overtoneFreq / sampleRate
            val env = (1.0 - exp(-t * 42.0)) * exp(-t * 5.2)
            val noise = (rng.nextDouble() * 2.0 - 1.0) * noiseAmt
            val wave = sin(phase) * 0.65 + sin(phase2) * 0.25 + noise
            samples[i] = (wave * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    private fun synthNoiseSweep(
        durationSec: Double,
        startFreq: Double,
        endFreq: Double,
        volume: Double
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val samples = ShortArray(count)
        val rng = Random(4201)
        var phase = 0.0
        var last = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - exp(-t * 28.0)) * exp(-t * 6.0)
            val rawNoise = rng.nextDouble() * 2.0 - 1.0
            last = last * 0.65 + rawNoise * 0.35
            val wave = sin(phase) * 0.35 + last * 0.85
            samples[i] = (wave * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
