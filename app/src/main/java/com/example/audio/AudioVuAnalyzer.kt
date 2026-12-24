package com.example.audio

import android.media.audiofx.Visualizer
import com.example.model.VuMeterState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class AudioVuAnalyzer {

    private val _vuState = MutableStateFlow(VuMeterState())
    val vuState: StateFlow<VuMeterState> = _vuState.asStateFlow()

    private var visualizer: Visualizer? = null
    private var attachedSessionId: Int = -1
    private var lastUpdateMs: Long = 0L
    private var peakLeft = 0f
    private var peakRight = 0f
    private var lastPeakDecayMs = 0L

    fun attach(audioSessionId: Int) {
        if (attachedSessionId == audioSessionId && visualizer != null) {
            return
        }
        release()
        try {
            val captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(1024)
            val viz = Visualizer(audioSessionId).apply {
                this.captureSize = captureSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (waveform != null && waveform.isNotEmpty()) {
                                processWaveform(waveform)
                            }
                        }

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (fft != null && fft.size >= 16) {
                                processFft(fft)
                            }
                        }
                    },
                    (Visualizer.getMaxCaptureRate() * 3) / 4,
                    true,
                    true,
                )
                enabled = true
            }
            visualizer = viz
            attachedSessionId = audioSessionId
            _vuState.value = _vuState.value.copy(sensorLive = true)
        } catch (_: Throwable) {
            visualizer = null
            attachedSessionId = -1
            _vuState.value = _vuState.value.copy(sensorLive = false)
        }
    }

    fun triggerRewindSpike() {
        emitLevels(0.72f, 0.66f, sensorLive = _vuState.value.sensorLive)
    }

    fun updateSyntheticBeatPulse(elapsedSec: Float, isPlaying: Boolean) {
        if (_vuState.value.sensorLive) return
        if (!isPlaying) {
            resetLevels()
            return
        }
        // Gentle analog needle breathing when playing external Amazon Music without Visualizer permission
        val waveA = (kotlin.math.sin(elapsedSec * 5.2f) * 0.5f + 0.5f)
        val waveB = (kotlin.math.sin(elapsedSec * 8.7f + 0.8f) * 0.5f + 0.5f)
        val waveC = (kotlin.math.sin(elapsedSec * 2.1f) * 0.5f + 0.5f)
        val l = (0.20f + waveA * 0.34f + waveB * 0.20f) * (0.78f + waveC * 0.24f)
        val r = (0.18f + waveB * 0.34f + waveA * 0.22f) * (0.78f + waveC * 0.24f)
        emitLevels(l.coerceIn(0f, 0.86f), r.coerceIn(0f, 0.86f), sensorLive = false)
    }

    fun resetLevels() {
        peakLeft = 0f
        peakRight = 0f
        _vuState.value = _vuState.value.copy(
            leftLevel = 0f,
            rightLevel = 0f,
            peakLeft = 0f,
            peakRight = 0f,
            isOverload = false,
        )
    }

    private fun processWaveform(waveform: ByteArray) {
        var sumSqEven = 0.0
        var sumSqOdd = 0.0
        var countEven = 0
        var countOdd = 0
        for (i in waveform.indices) {
            val sample = ((waveform[i].toInt() and 0xFF) - 128) / 128.0
            if (i % 2 == 0) {
                sumSqEven += sample * sample
                countEven++
            } else {
                sumSqOdd += sample * sample
                countOdd++
            }
        }
        val rmsL = if (countEven > 0) sqrt(sumSqEven / countEven) else 0.0
        val rmsR = if (countOdd > 0) sqrt(sumSqOdd / countOdd) else 0.0
        val leftNorm = rmsToVuNormalized(rmsL)
        val rightNorm = rmsToVuNormalized(rmsR)
        emitLevels(leftNorm, rightNorm, sensorLive = true)
    }

    private fun processFft(fft: ByteArray) {
        // Combine low/mid bass energy with RMS for punchier analog needle response on beats
        var bassEnergy = 0.0
        val bassBins = min(12, fft.size / 2)
        for (k in 1 until bassBins) {
            val r = fft[2 * k].toDouble()
            val im = fft[2 * k + 1].toDouble()
            bassEnergy += hypot(r, im)
        }
        val avgBass = if (bassBins > 1) bassEnergy / (bassBins - 1) else 0.0
        val bassNorm = ((avgBass / 55.0)).toFloat().coerceIn(0f, 1f)
        val current = _vuState.value
        if (bassNorm > current.leftLevel * 0.85f) {
            val blendedL = max(current.leftLevel, bassNorm * 0.92f)
            val blendedR = max(current.rightLevel, bassNorm * 0.88f)
            emitLevels(blendedL, blendedR, sensorLive = true)
        }
    }

    private fun rmsToVuNormalized(rms: Double): Float {
        if (rms <= 0.0005) return 0f
        val db = 20.0 * log10(rms)
        // Map -36 dB..0 dB into 0.0..1.0 VU scale (0 VU marker sits around 0.78)
        return ((db + 36.0) / 34.0).toFloat().coerceIn(0f, 1f)
    }

    private fun emitLevels(left: Float, right: Float, sensorLive: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastPeakDecayMs > 700L) {
            peakLeft = max(left, peakLeft * 0.86f)
            peakRight = max(right, peakRight * 0.86f)
            lastPeakDecayMs = now
        } else {
            peakLeft = max(peakLeft, left)
            peakRight = max(peakRight, right)
        }
        if (now - lastUpdateMs < 25L) return
        lastUpdateMs = now
        val overload = left >= 0.80f || right >= 0.80f
        _vuState.value = VuMeterState(
            leftLevel = abs(left).coerceIn(0f, 1f),
            rightLevel = abs(right).coerceIn(0f, 1f),
            peakLeft = peakLeft.coerceIn(0f, 1f),
            peakRight = peakRight.coerceIn(0f, 1f),
            isOverload = overload,
            sensorLive = sensorLive,
        )
    }

    fun release() {
        try {
            visualizer?.enabled = false
            visualizer?.release()
        } catch (_: Throwable) {
        } finally {
            visualizer = null
            attachedSessionId = -1
        }
    }
}
