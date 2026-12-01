package com.vexis.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.vexis.game.engine.GameEvent
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SynthAudioEngine {

    @Volatile
    var enabled: Boolean = true

    private val executor = Executors.newFixedThreadPool(2)
    private val sampleRate = 22050

    // Lush C-major pentatonic frequencies (C5 -> E6)
    private val pentatonic = floatArrayOf(
        523.25f, 587.33f, 659.25f, 783.99f, 880.00f, 1046.50f, 1174.66f, 1318.51f
    )

    fun play(event: GameEvent, intensity: Int = 1) {
        if (!enabled) return
        executor.execute {
            when (event) {
                GameEvent.RING_SWITCH -> playTone(
                    startFreq = 260f,
                    endFreq = 420f,
                    durationMs = 55,
                    volume = 0.22f,
                    harmonic = 0.2f
                )
                GameEvent.REVERSE_ORBIT -> playTone(
                    startFreq = 380f,
                    endFreq = 240f,
                    durationMs = 65,
                    volume = 0.22f,
                    harmonic = 0.25f
                )
                GameEvent.NODE_COLLECT -> {
                    val idx = (intensity - 1).coerceIn(0, pentatonic.lastIndex)
                    val freq = pentatonic[idx]
                    playTone(
                        startFreq = freq,
                        endFreq = freq * 1.015f,
                        durationMs = 150,
                        volume = 0.30f,
                        harmonic = 0.35f
                    )
                }
                GameEvent.GRAZE -> playTone(
                    startFreq = 1180f,
                    endFreq = 1760f,
                    durationMs = 110,
                    volume = 0.28f,
                    harmonic = 0.45f
                )
                GameEvent.NOVA_SHATTER -> playChord(
                    freqs = floatArrayOf(261.63f, 392.00f, 523.25f, 659.25f),
                    durationMs = 340,
                    volume = 0.32f
                )
                GameEvent.PHASE_UP -> playChord(
                    freqs = floatArrayOf(440f, 659.25f, 880f),
                    durationMs = 260,
                    volume = 0.28f
                )
                GameEvent.CRASH -> playTone(
                    startFreq = 155f,
                    endFreq = 42f,
                    durationMs = 290,
                    volume = 0.38f,
                    harmonic = 0.6f
                )
            }
        }
    }

    private fun playTone(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        harmonic: Float
    ) {
        val numSamples = (sampleRate * durationMs) / 1000
        if (numSamples <= 0) return
        val buffer = ShortArray(numSamples)
        var phase = 0.0

        for (i in 0 until numSamples) {
            val t = i.toFloat() / numSamples
            val freq = startFreq + (endFreq - startFreq) * t
            val env = exp(-t * 5.2f) * (if (t < 0.04f) t / 0.04f else 1f)
            phase += 2.0 * PI * freq / sampleRate
            val wave = sin(phase) + harmonic * sin(phase * 2.0)
            val sample = (wave * env * volume * Short.MAX_VALUE * 0.7).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = sample.toShort()
        }
        writePcm(buffer)
    }

    private fun playChord(freqs: FloatArray, durationMs: Int, volume: Float) {
        val numSamples = (sampleRate * durationMs) / 1000
        if (numSamples <= 0) return
        val buffer = ShortArray(numSamples)
        val scale = 1.0 / freqs.size

        for (i in 0 until numSamples) {
            val t = i.toFloat() / numSamples
            val env = exp(-t * 3.8f) * (if (t < 0.03f) t / 0.03f else 1f)
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * i / sampleRate)
            }
            val sample = (sum * scale * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            buffer[i] = sample.toShort()
        }
        writePcm(buffer)
    }

    private fun writePcm(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufBytes = maxOf(minBuf, pcm.size * 2)
            track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(bufBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 30L)
        } catch (_: Exception) {
            // Safely ignore if audio hardware is unavailable (e.g. muted/background)
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }
}
