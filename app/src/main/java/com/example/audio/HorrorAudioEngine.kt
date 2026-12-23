package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.GameSimulation
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Self-contained offline procedural PCM horror soundtrack & SFX synthesizer.
 * Zero external audio assets needed; runs smoothly on a dedicated low-latency thread.
 */
class HorrorAudioEngine {
    private val sampleRate = 22050
    @Volatile private var running = false
    @Volatile private var thread: Thread? = null

    @Volatile var musicVolume = 0.72f
    @Volatile var sfxVolume = 0.85f
    @Volatile var horrorIntensity = 0.1f
    @Volatile var inMenu = true

    // Active SFX envelope timers (simple lock-free voice slots)
    @Volatile private var bellEnv = 0f
    @Volatile private var stepEnv = 0f
    @Volatile private var clickEnv = 0f
    @Volatile private var shadowEnv = 0f
    @Volatile private var banishEnv = 0f
    @Volatile private var coinEnv = 0f
    @Volatile private var powerEnv = 0f
    @Volatile private var lullabyEnv = 0f
    @Volatile private var doorEnv = 0f

    fun start() {
        if (running) return
        running = true
        thread = Thread({ runAudioLoop() }, "HorrorAudioPCM").apply {
            priority = Thread.MIN_PRIORITY + 2
            start()
        }
    }

    fun stop() {
        running = false
        thread?.join(400)
        thread = null
    }

    fun trigger(event: GameSimulation.SoundEvent) {
        when (event) {
            GameSimulation.SoundEvent.MidnightChime -> bellEnv = 1.0f
            GameSimulation.SoundEvent.Footstep -> stepEnv = 0.85f
            GameSimulation.SoundEvent.FlashlightClick -> clickEnv = 1.0f
            GameSimulation.SoundEvent.ShadowSpawn -> shadowEnv = 1.0f
            GameSimulation.SoundEvent.ShadowBanished -> banishEnv = 1.0f
            GameSimulation.SoundEvent.Donation -> coinEnv = 1.0f
            GameSimulation.SoundEvent.PowerOut,
            GameSimulation.SoundEvent.PowerRestore -> powerEnv = 1.0f
            GameSimulation.SoundEvent.HijaCalm -> lullabyEnv = 1.0f
            GameSimulation.SoundEvent.DoorToggle -> doorEnv = 1.0f
            GameSimulation.SoundEvent.HijaCry -> shadowEnv = 0.7f
            GameSimulation.SoundEvent.GameOver -> { bellEnv = 1.0f; shadowEnv = 1.0f }
            GameSimulation.SoundEvent.DawnWin -> lullabyEnv = 1.0f
        }
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormatBuilderCompat.build(sampleRate)
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            running = false
            return
        }

        val chunk = ShortArray(512)
        val rng = Random(42)
        var t = 0.0
        val dt = 1.0 / sampleRate
        var heartTimer = 0.0
        var heartEnv = 0.0f
        var noiseLP = 0.0f

        try {
            track.play()
            while (running) {
                val mv = musicVolume
                val sv = sfxVolume
                val horror = horrorIntensity
                val menuScale = if (inMenu) 0.55f else 1.0f

                for (i in chunk.indices) {
                    t += dt
                    // Layered detuned horror drone (deep atmospheric tension!)
                    val lfo = sin(t * 0.22 * 2 * PI).toFloat()
                    val sub = sin(t * (39.5 + lfo * 1.4) * 2 * PI).toFloat() * 0.34f
                    val low = sin(t * (58.2 - lfo * 0.9) * 2 * PI).toFloat() * (0.18f + horror * 0.14f)
                    val eerie = sin(t * (233.0 + sin(t * 0.6) * 8.0) * 2 * PI).toFloat() * (0.025f + horror * 0.055f)

                    // Filtered dark wind noise
                    val white = rng.nextFloat() * 2f - 1f
                    noiseLP += (white - noiseLP) * (0.015f + horror * 0.025f)
                    val wind = noiseLP * (0.10f + horror * 0.18f)

                    // Dynamic heartbeat speeding up with horror
                    var heart = 0f
                    if (!inMenu && horror > 0.28f) {
                        val beatPeriod = (1.15 - horror * 0.62).coerceIn(0.45, 1.15)
                        heartTimer += dt
                        if (heartTimer >= beatPeriod) {
                            heartTimer = 0.0
                            heartEnv = 0.55f + horror * 0.35f
                        }
                        if (heartEnv > 0.002f) {
                            heart = sin(t * 54.0 * 2 * PI).toFloat() * heartEnv * 0.55f
                            heartEnv *= 0.9991f
                        }
                    }

                    val droneSample = (sub + low + eerie + wind + heart) * mv * menuScale * 0.55f

                    // Mix procedural SFX voices
                    var sfx = 0f
                    if (bellEnv > 0.001f) {
                        val b1 = sin(t * 146.8 * 2 * PI).toFloat()
                        val b2 = sin(t * 293.6 * 2 * PI).toFloat() * 0.45f
                        val b3 = sin(t * 432.0 * 2 * PI).toFloat() * 0.22f
                        sfx += (b1 + b2 + b3) * bellEnv * 0.42f
                        bellEnv *= 0.99991f
                    }
                    if (stepEnv > 0.001f) {
                        sfx += (white * 0.45f + sin(t * 95.0 * 2 * PI).toFloat() * 0.55f) * stepEnv * 0.25f
                        stepEnv *= 0.9972f
                    }
                    if (clickEnv > 0.001f) {
                        sfx += sin(t * 1450.0 * 2 * PI).toFloat() * clickEnv * 0.28f
                        clickEnv *= 0.992f
                    }
                    if (shadowEnv > 0.001f) {
                        sfx += (noiseLP * 1.4f + sin(t * 112.0 * 2 * PI).toFloat() * 0.4f) * shadowEnv * 0.38f
                        shadowEnv *= 0.99975f
                    }
                    if (banishEnv > 0.001f) {
                        sfx += (white * 0.3f + sin(t * (380.0 + banishEnv * 420.0) * 2 * PI).toFloat() * 0.5f) * banishEnv * 0.30f
                        banishEnv *= 0.9995f
                    }
                    if (coinEnv > 0.001f) {
                        val freq = if (coinEnv > 0.55f) 587.3 else 880.0
                        sfx += sin(t * freq * 2 * PI).toFloat() * coinEnv * 0.28f
                        coinEnv *= 0.99935f
                    }
                    if (powerEnv > 0.001f) {
                        sfx += (sin(t * 72.0 * 2 * PI).toFloat() * 0.6f + white * 0.4f) * powerEnv * 0.48f
                        powerEnv *= 0.99955f
                    }
                    if (lullabyEnv > 0.001f) {
                        val note = when {
                            lullabyEnv > 0.68f -> 523.25
                            lullabyEnv > 0.38f -> 659.25
                            else -> 783.99
                        }
                        sfx += sin(t * note * 2 * PI).toFloat() * lullabyEnv * 0.24f
                        lullabyEnv *= 0.99982f
                    }
                    if (doorEnv > 0.001f) {
                        val creak = sin(t * (180.0 + doorEnv * 140.0) * 2 * PI).toFloat()
                        sfx += creak * doorEnv * 0.22f
                        doorEnv *= 0.9996f
                    }

                    val mixed = (droneSample + sfx * sv).coerceIn(-0.98f, 0.98f)
                    chunk[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
                }
                track.write(chunk, 0, chunk.size)
            }
        } catch (_: Exception) {
            // Safe audio teardown
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}

private object AudioFormatBuilderCompat {
    fun build(sampleRate: Int): AudioFormat =
        AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
}
