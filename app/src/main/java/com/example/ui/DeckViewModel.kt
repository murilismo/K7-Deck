package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AnalogTapeSoundEngine
import com.example.audio.AudioVuAnalyzer
import com.example.audio.LocalAudioPlayer
import com.example.data.media.AmazonMusicBridge
import com.example.model.CassetteSide
import com.example.model.DeckUiState
import com.example.model.PlaybackSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class DeckViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val amazonBridge = AmazonMusicBridge(appContext)
    private val localPlayer = LocalAudioPlayer(appContext)
    private val vuAnalyzer = AudioVuAnalyzer()
    private val tapeSoundEngine = AnalogTapeSoundEngine()

    private val _uiState = MutableStateFlow(
        DeckUiState(
            isNotificationAccessGranted = amazonBridge.isNotificationAccessGranted(),
            hasAudioPermission = checkAudioPermission(),
        )
    )
    val uiState: StateFlow<DeckUiState> = _uiState.asStateFlow()

    private val _reelImpulseTrigger = MutableStateFlow(0)
    val reelImpulseTrigger: StateFlow<Int> = _reelImpulseTrigger.asStateFlow()

    private var tickerJob: Job? = null
    private var rewindJob: Job? = null
    private var isAppForeground = true
    private var syntheticElapsedSec = 0f

    init {
        localPlayer.setOnCompletionListener {
            viewModelScope.launch {
                playNextLocalTrack()
            }
        }

        observeAmazonMedia()
        observeVuMeter()
        startPlaybackTicker()
        amazonBridge.startObserving()
    }

    private fun checkAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun onForegroundChanged(foreground: Boolean) {
        isAppForeground = foreground
        if (foreground) {
            refreshExternalAccess()
            syncTapeHiss()
        } else {
            tapeSoundEngine.updateHissState(enabled = false, level = 0f, isDeckPlaying = false)
        }
    }

    fun refreshExternalAccess() {
        val granted = amazonBridge.isNotificationAccessGranted()
        _uiState.update { it.copy(isNotificationAccessGranted = granted) }
        if (granted) {
            amazonBridge.startObserving()
            amazonBridge.refreshActiveController()
        }
    }

    fun onAudioPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = granted) }
        if (granted) {
            attachVisualizerForCurrentSource()
        }
    }

    private fun attachVisualizerForCurrentSource() {
        if (!checkAudioPermission()) return
        when (_uiState.value.source) {
            PlaybackSource.LOCAL -> {
                val sid = localPlayer.audioSessionId
                if (sid != 0) vuAnalyzer.attach(sid)
            }
            PlaybackSource.AMAZON_MUSIC -> {
                // Output mix session (0) captures Amazon Music audio while active on device
                vuAnalyzer.attach(0)
            }
            PlaybackSource.NONE -> Unit
        }
    }

    private fun observeAmazonMedia() {
        viewModelScope.launch {
            amazonBridge.snapshot.collect { snap ->
                val current = _uiState.value
                // Do not interrupt actively playing local cassette tape
                val shouldAdoptExternal = current.source != PlaybackSource.LOCAL || !current.isPlaying
                val externalHasTrack = snap.track != null

                _uiState.update { state ->
                    if (!shouldAdoptExternal || (!externalHasTrack && state.source == PlaybackSource.LOCAL)) {
                        state.copy(
                            isNotificationAccessGranted = snap.hasPermission,
                            connectedMediaPackage = snap.activePackage,
                            isAmazonMusicActive = snap.isAmazonMusic,
                        )
                    } else if (externalHasTrack) {
                        val livePos = if (snap.isPlaying) {
                            val elapsed = (SystemClock.elapsedRealtime() - snap.lastUpdateElapsedMs)
                                .coerceAtLeast(0L)
                            (snap.positionMs + elapsed).coerceIn(0L, snap.durationMs.coerceAtLeast(1_000L))
                        } else {
                            snap.positionMs
                        }
                        state.copy(
                            isNotificationAccessGranted = snap.hasPermission,
                            connectedMediaPackage = snap.activePackage,
                            isAmazonMusicActive = snap.isAmazonMusic,
                            currentTrack = snap.track,
                            isPlaying = snap.isPlaying,
                            positionMs = if (state.isRewinding) state.positionMs else livePos,
                            durationMs = snap.durationMs.coerceAtLeast(1_000L),
                            source = PlaybackSource.AMAZON_MUSIC,
                        )
                    } else {
                        state.copy(
                            isNotificationAccessGranted = snap.hasPermission,
                            connectedMediaPackage = snap.activePackage,
                            isAmazonMusicActive = snap.isAmazonMusic,
                        )
                    }
                }

                if (_uiState.value.source == PlaybackSource.AMAZON_MUSIC && snap.isPlaying) {
                    attachVisualizerForCurrentSource()
                }
                syncTapeHiss()
            }
        }
    }

    private fun observeVuMeter() {
        viewModelScope.launch {
            vuAnalyzer.vuState.collect { vu ->
                _uiState.update { it.copy(vuState = vu) }
            }
        }
    }

    private fun startPlaybackTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                val state = _uiState.value
                if (!state.isRewinding) {
                    when (state.source) {
                        PlaybackSource.LOCAL -> {
                            val playing = localPlayer.isPlaying
                            val pos = localPlayer.currentPositionMs
                            val dur = localPlayer.durationMs.takeIf { it > 0L }
                                ?: state.currentTrack?.durationMs
                                ?: 1_000L
                            _uiState.update {
                                it.copy(
                                    isPlaying = playing,
                                    positionMs = pos.coerceIn(0L, dur),
                                    durationMs = dur,
                                )
                            }
                            if (!playing) vuAnalyzer.resetLevels()
                            syncTapeHiss()
                        }
                        PlaybackSource.AMAZON_MUSIC -> {
                            val snap = amazonBridge.snapshot.value
                            if (state.isPlaying && snap.isPlaying) {
                                val elapsed = (SystemClock.elapsedRealtime() - snap.lastUpdateElapsedMs)
                                    .coerceAtLeast(0L)
                                val dur = state.durationMs.coerceAtLeast(1_000L)
                                val estimated = (snap.positionMs + elapsed).coerceIn(0L, dur)
                                _uiState.update { it.copy(positionMs = estimated) }
                                syntheticElapsedSec += 0.12f
                                vuAnalyzer.updateSyntheticBeatPulse(syntheticElapsedSec, isPlaying = true)
                            } else {
                                vuAnalyzer.resetLevels()
                            }
                            syncTapeHiss()
                        }
                        PlaybackSource.NONE -> Unit
                    }
                }
                delay(120L)
            }
        }
    }

    private fun syncTapeHiss() {
        val state = _uiState.value
        val activePlayback = isAppForeground && state.isPlaying && !state.isRewinding
        tapeSoundEngine.updateHissState(
            enabled = state.tapeHissEnabled,
            level = state.tapeHissLevel,
            isDeckPlaying = activePlayback,
        )
    }

    fun selectSide(side: CassetteSide) {
        if (_uiState.value.cassetteSide == side) return
        tapeSoundEngine.playMechanicalClick(heavy = true)
        // Strictly visual — does NOT interrupt playback!
        _uiState.update { it.copy(cassetteSide = side) }
    }

    fun setTapeHissEnabled(enabled: Boolean) {
        tapeSoundEngine.playMechanicalClick(heavy = false)
        _uiState.update { it.copy(tapeHissEnabled = enabled) }
        syncTapeHiss()
    }

    fun setTapeHissLevel(level: Float) {
        _uiState.update { it.copy(tapeHissLevel = level.coerceIn(0f, 1f)) }
        syncTapeHiss()
    }

    fun loadLocalAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingTracks = true, errorMessage = null) }
            val tracks = localPlayer.extractTracksFromUris(uris)
            _uiState.update {
                it.copy(
                    isLoadingTracks = false,
                    queue = tracks,
                    currentIndex = 0,
                    activeTapeLabel = "FITA LOCAL (${tracks.size})",
                    source = PlaybackSource.LOCAL,
                )
            }
            playLocalTrackAt(0)
        }
    }

    fun playTrackAtIndex(index: Int) {
        val state = _uiState.value
        val track = state.queue.getOrNull(index) ?: return
        if (track.source == PlaybackSource.LOCAL) {
            playLocalTrackAt(index)
        }
    }

    private fun playLocalTrackAt(index: Int) {
        val state = _uiState.value
        val track = state.queue.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                currentIndex = index,
                currentTrack = track,
                positionMs = 0L,
                durationMs = track.durationMs,
                source = PlaybackSource.LOCAL,
                errorMessage = null,
                statusMessage = null,
            )
        }
        triggerReelImpulse(if (index >= state.currentIndex) 1 else -1)

        localPlayer.playUri(
            uriString = track.uri,
            onPreparedSession = { sessionId, durationMs ->
                _uiState.update { it.copy(isPlaying = true, durationMs = durationMs) }
                if (checkAudioPermission()) vuAnalyzer.attach(sessionId)
                syncTapeHiss()
            },
            onError = { message ->
                _uiState.update { it.copy(isPlaying = false, errorMessage = message) }
                syncTapeHiss()
            },
        )
    }

    private fun playNextLocalTrack() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        playLocalTrackAt((state.currentIndex + 1) % state.queue.size)
    }

    fun togglePlayPause() {
        tapeSoundEngine.playMechanicalClick(heavy = true)
        val state = _uiState.value
        when (state.source) {
            PlaybackSource.LOCAL -> {
                if (state.isPlaying) {
                    localPlayer.pause()
                    _uiState.update { it.copy(isPlaying = false) }
                    vuAnalyzer.resetLevels()
                } else {
                    val sessionId = localPlayer.resume()
                    if (sessionId != null) {
                        _uiState.update { it.copy(isPlaying = true) }
                        if (checkAudioPermission()) vuAnalyzer.attach(sessionId)
                    } else if (state.queue.isNotEmpty()) {
                        playLocalTrackAt(state.currentIndex)
                    }
                }
                syncTapeHiss()
            }
            PlaybackSource.AMAZON_MUSIC -> {
                if (state.isPlaying) {
                    amazonBridge.pause()
                    _uiState.update { it.copy(isPlaying = false) }
                    vuAnalyzer.resetLevels()
                } else {
                    amazonBridge.play()
                    _uiState.update { it.copy(isPlaying = true) }
                    attachVisualizerForCurrentSource()
                }
                syncTapeHiss()
            }
            PlaybackSource.NONE -> Unit
        }
    }

    fun skipNext() {
        tapeSoundEngine.playMechanicalClick(heavy = false)
        triggerReelImpulse(1)
        when (_uiState.value.source) {
            PlaybackSource.LOCAL -> {
                val q = _uiState.value.queue
                if (q.isNotEmpty()) {
                    playLocalTrackAt((_uiState.value.currentIndex + 1) % q.size)
                }
            }
            PlaybackSource.AMAZON_MUSIC -> {
                amazonBridge.skipNext()
            }
            PlaybackSource.NONE -> Unit
        }
    }

    /**
     * Triggers an authentic analog cassette rewind sequence:
     * 1. Synthesized rewind motor sweep SFX + mechanical stop click
     * 2. Fast reverse sprocket spin & visual tape pullback toward left spool
     * 3. VU needle spike reacting to motor burst
     * 4. Dispatches seek-to-0 / skipPrevious to Amazon Music or local queue
     */
    fun skipPreviousWithRewind() {
        val state = _uiState.value
        if (state.source == PlaybackSource.NONE || state.isRewinding) return

        rewindJob?.cancel()
        rewindJob = viewModelScope.launch {
            val startPos = state.positionMs
            val dur = state.durationMs.coerceAtLeast(1_000L)
            val targetPos = if (startPos > 4_000L) 0L else 0L
            val rewindToPrevTrack = startPos <= 4_000L

            _uiState.update { it.copy(isRewinding = true) }
            syncTapeHiss()
            triggerReelImpulse(-1)
            tapeSoundEngine.playRewindEffect(durationMs = 560)
            vuAnalyzer.triggerRewindSpike()

            val steps = 14
            val stepDelay = 540L / steps
            for (s in 1..steps) {
                val frac = s.toFloat() / steps.toFloat()
                // Smoothly pull magnetic tape back toward left spool
                val eased = frac * frac
                val visualPos = (startPos * (1f - eased)).toLong().coerceIn(0L, dur)
                _uiState.update { it.copy(positionMs = visualPos) }
                if (s % 4 == 0) vuAnalyzer.triggerRewindSpike()
                delay(stepDelay)
            }

            _uiState.update { it.copy(isRewinding = false, positionMs = targetPos) }

            when (state.source) {
                PlaybackSource.LOCAL -> {
                    if (state.queue.isNotEmpty()) {
                        if (rewindToPrevTrack) {
                            val prevIdx = if (state.currentIndex - 1 < 0) state.queue.lastIndex else state.currentIndex - 1
                            playLocalTrackAt(prevIdx)
                        } else {
                            seekTo(0L)
                        }
                    }
                }
                PlaybackSource.AMAZON_MUSIC -> {
                    if (rewindToPrevTrack) {
                        amazonBridge.skipPrevious()
                    } else {
                        amazonBridge.seekTo(0L)
                    }
                }
                PlaybackSource.NONE -> Unit
            }
            syncTapeHiss()
        }
    }

    fun seekTo(positionMs: Long) {
        val state = _uiState.value
        val clamped = positionMs.coerceIn(0L, state.durationMs.coerceAtLeast(1_000L))
        _uiState.update { it.copy(positionMs = clamped) }
        when (state.source) {
            PlaybackSource.LOCAL -> localPlayer.seekTo(clamped)
            PlaybackSource.AMAZON_MUSIC -> amazonBridge.seekTo(clamped)
            PlaybackSource.NONE -> Unit
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    private fun triggerReelImpulse(direction: Int) {
        val nextMag = kotlin.math.abs(_reelImpulseTrigger.value) + 1
        _reelImpulseTrigger.value = if (direction >= 0) nextMag else -nextMag
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        rewindJob?.cancel()
        amazonBridge.stopObserving()
        vuAnalyzer.release()
        tapeSoundEngine.release()
        localPlayer.release()
    }
}
