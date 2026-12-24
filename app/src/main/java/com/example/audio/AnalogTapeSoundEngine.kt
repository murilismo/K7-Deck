package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes authentic analog cassette sound effects in real time without external audio files:
 * - Subtle warm analog tape hiss (band-limited noise + ultra-gentle 60Hz/120Hz deck warmth)
 * - Fast rewind motor sweep + start/stop mechanical clicks
 * - Tactile mechanical key click for Side A/B rocker & transport keys
 */
class AnalogTapeSoundEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22_050

    private var hissJob: Job? = null
    private var hissTrack: AudioTrack? = null

    @Volatile
    private var hissVolume: Float = 0.28f

    @Volatile
    private var shouldPlayHiss: Boolean = false

    fun updateHissState(enabled: Boolean, level: Float, isDeckPlaying: Boolean) {
        hissVolume = level.coerceIn(0f, 1f)
        val wantHiss = enabled && isDeckPlaying && hissVolume > 0.01f
        if (wantHiss == shouldPlayHiss) {
            return
        }
        shouldPlayHiss = wantHiss
        if (wantHiss) {
            startHissLoop()
        } else {
            stopHissLoop()
        }
    }

    private fun startHissLoop() {
        hissJob?.cancel()
        hissJob = scope.launch {
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(2_048)

                val track = createPcmTrack(minBuf * 2, AudioTrack.MODE_STREAM)
                hissTrack = track
                track.play()

                val chunk = ShortArray(1_024)
                val rng = Random(System.nanoTime())
                var lpState = 0f
                var hpState = 0f
                var phase60 = 0.0
                var phase120 = 0.0
                var flutterPhase = 0.0
                val d60 = 2.0 * PI * 60.0 / sampleRate
                val d120 = 2.0 * PI * 120.0 / sampleRate
                val dFlutter = 2.0 * PI * 0.65 / sampleRate
                var fade = 0f

                while (isActive && shouldPlayHiss) {
                    // Map slider 0..1 to a tasteful, nostalgic max amplitude (~0.045 RMS peak)
                    val targetGain = hissVolume * 0.055f
                    for (i in chunk.indices) {
                        fade += (targetGain - fade) * 0.002f
                        val white = rng.nextFloat() * 2f - 1f
                        // Warm cassette oxide coloration: gentle low-pass around ~4.5 kHz + subtle high-pass
                        lpState += (white - lpState) * 0.42f
                        val band = lpState - hpState
                        hpState += band * 0.03f

                        val flutter = 0.90f + 0.10f * sin(flutterPhase).toFloat()
                        val hum = (sin(phase60) * 0.06 + sin(phase120) * 0.025).toFloat()
                        val sample = ((band * 0.92f * flutter) + hum) * fade

                        phase60 += d60
                        phase120 += d120
                        flutterPhase += dFlutter
                        if (phase60 > 2.0 * PI) phase60 -= 2.0 * PI
                        if (phase120 > 2.0 * PI) phase120 -= 2.0 * PI
                        if (flutterPhase > 2.0 * PI) flutterPhase -= 2.0 * PI

                        chunk[i] = (sample * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                    track.write(chunk, 0, chunk.size)
                }
            } catch (_: Throwable) {
            } finally {
                stopHissTrackInternal()
            }
        }
    }

    private fun stopHissLoop() {
        shouldPlayHiss = false
        hissJob?.cancel()
        hissJob = null
        stopHissTrackInternal()
    }

    private fun stopHissTrackInternal() {
        try {
            hissTrack?.pause()
            hissTrack?.flush()
            hissTrack?.release()
        } catch (_: Throwable) {
        } finally {
            hissTrack = null
        }
    }

    fun playMechanicalClick(heavy: Boolean = false) {
        scope.launch {
            try {
                val durationMs = if (heavy) 52 else 34
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                val rng = Random(System.nanoTime())
                val baseFreq = if (heavy) 190.0 else 310.0

                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val transient = exp(-t * (if (heavy) 110.0 else 170.0))
                    val body = sin(2.0 * PI * baseFreq * t) * exp(-t * 95.0)
                    val snap = (rng.nextDouble() * 2.0 - 1.0) * transient * 0.55
                    val valOut = (body * 0.55 + snap) * (if (heavy) 0.48 else 0.32)
                    pcm[i] = (valOut * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playOneShot(pcm)
            } catch (_: Throwable) {
            }
        }
    }

    fun playRewindEffect(durationMs: Int = 560) {
        scope.launch {
            try {
                val numSamples = (sampleRate * durationMs) / 1000
                val pcm = ShortArray(numSamples)
                val rng = Random(System.nanoTime())
                var motorPhase = 0.0
                var tapeZipPhase = 0.0
                var noiseLp = 0f

                for (i in 0 until numSamples) {
                    val u = i.toFloat() / numSamples.toFloat()
                    val t = i.toDouble() / sampleRate

                    // Acceleration curve: spin up fast -> cruise -> brake sharply with click
                    val speedCurve = when {
                        u < 0.22f -> u / 0.22f
                        u < 0.78f -> 1f
                        else -> (1f - (u - 0.78f) / 0.22f).coerceAtLeast(0f)
                    }

                    val motorFreq = 260.0 + speedCurve * 780.0
                    val zipFreq = 1_150.0 + speedCurve * 2_250.0
                    motorPhase += 2.0 * PI * motorFreq / sampleRate
                    tapeZipPhase += 2.0 * PI * zipFreq / sampleRate

                    val rawNoise = rng.nextFloat() * 2f - 1f
                    noiseLp += (rawNoise - noiseLp) * (0.20f + 0.38f * speedCurve)

                    val motor = sin(motorPhase) * 0.28 + sin(motorPhase * 2.0) * 0.10
                    val highZip = sin(tapeZipPhase) * 0.14
                    val swoosh = noiseLp * (0.18f + 0.26f * speedCurve)

                    // Start and stop mechanical clunks
                    val startClunk = if (t < 0.045) {
                        sin(2.0 * PI * 180.0 * t) * exp(-t * 110.0) * 0.55
                    } else {
                        0.0
                    }
                    val endT = (durationMs / 1000.0) - t
                    val stopClunk = if (endT in 0.0..0.05) {
                        sin(2.0 * PI * 155.0 * (0.05 - endT)) * exp(-(0.05 - endT) * 95.0) * 0.62
                    } else {
                        0.0
                    }

                    val env = (0.25f + 0.75f * speedCurve).toDouble()
                    val sample = ((motor + highZip + swoosh) * env * 0.36) + startClunk * 0.45 + stopClunk * 0.52
                    pcm[i] = (sample * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                playOneShot(pcm)
            } catch (_: Throwable) {
            }
        }
    }

    private fun playOneShot(pcm: ShortArray) {
        val byteLen = pcm.size * 2
        val track = createPcmTrack(byteLen, AudioTrack.MODE_STATIC)
        track.write(pcm, 0, pcm.size)
        track.play()
        val sleepMs = ((pcm.size.toLong() * 1000L) / sampleRate) + 40L
        Thread.sleep(sleepMs)
        try {
            track.stop()
            track.release()
        } catch (_: Throwable) {
        }
    }

    private fun createPcmTrack(bufferBytes: Int, mode: Int): AudioTrack {
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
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
            .setTransferMode(mode)
            .build()
    }

    fun release() {
        stopHissLoop()
        scope.cancel()
    }
}
