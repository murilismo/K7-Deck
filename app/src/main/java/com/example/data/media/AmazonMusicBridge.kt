package com.example.data.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import com.example.model.CassetteTrack
import com.example.model.PlaybackSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ExternalMediaSnapshot(
    val hasPermission: Boolean = false,
    val activePackage: String? = null,
    val isAmazonMusic: Boolean = false,
    val track: CassetteTrack? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastUpdateElapsedMs: Long = 0L,
)

object AmazonMusicBridgeHolder {
    private var bridge: AmazonMusicBridge? = null

    fun attach(instance: AmazonMusicBridge) {
        bridge = instance
    }

    fun onServiceConnected(context: Context) {
        bridge?.startObserving(context)
    }

    fun onServiceDisconnected() {
        bridge?.stopObserving()
    }

    fun refreshNow() {
        bridge?.refreshActiveController()
    }
}

class AmazonMusicBridge(private val context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionManager =
        appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    private val listenerComponent =
        ComponentName(appContext, K7MediaListenerService::class.java)

    private val _snapshot = MutableStateFlow(
        ExternalMediaSnapshot(hasPermission = isNotificationAccessGranted())
    )
    val snapshot: StateFlow<ExternalMediaSnapshot> = _snapshot.asStateFlow()

    private var activeController: MediaController? = null
    private var sessionListenerRegistered = false

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectBestController(controllers.orEmpty())
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            emitFromController(activeController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            emitFromController(activeController)
        }

        override fun onSessionDestroyed() {
            refreshActiveController()
        }
    }

    init {
        AmazonMusicBridgeHolder.attach(this)
    }

    fun isNotificationAccessGranted(): Boolean {
        val enabledListeners = Settings.Secure.getString(
            appContext.contentResolver,
            "enabled_notification_listeners",
        ) ?: return false
        return enabledListeners.contains(listenerComponent.flattenToString()) ||
            enabledListeners.contains(appContext.packageName)
    }

    fun startObserving(ctx: Context = appContext) {
        val granted = isNotificationAccessGranted()
        if (!granted) {
            _snapshot.value = ExternalMediaSnapshot(hasPermission = false)
            return
        }

        val manager = sessionManager ?: return
        try {
            if (!sessionListenerRegistered) {
                manager.addOnActiveSessionsChangedListener(
                    sessionsChangedListener,
                    listenerComponent,
                    mainHandler,
                )
                sessionListenerRegistered = true
            }
            val controllers = manager.getActiveSessions(listenerComponent)
            selectBestController(controllers)
        } catch (_: SecurityException) {
            _snapshot.value = ExternalMediaSnapshot(hasPermission = false)
        } catch (_: Throwable) {
        }
    }

    fun refreshActiveController() {
        if (!isNotificationAccessGranted()) {
            _snapshot.value = ExternalMediaSnapshot(hasPermission = false)
            return
        }
        try {
            val controllers = sessionManager?.getActiveSessions(listenerComponent).orEmpty()
            selectBestController(controllers)
        } catch (_: Throwable) {
        }
    }

    private fun selectBestController(controllers: List<MediaController>) {
        val chosen = controllers.firstOrNull {
            it.packageName == K7MediaListenerService.AMAZON_MUSIC_PACKAGE
        } ?: controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()

        if (chosen?.sessionToken != activeController?.sessionToken) {
            try {
                activeController?.unregisterCallback(controllerCallback)
            } catch (_: Throwable) {
            }
            activeController = chosen
            try {
                activeController?.registerCallback(controllerCallback, mainHandler)
            } catch (_: Throwable) {
            }
        }
        emitFromController(chosen)
    }

    private fun emitFromController(controller: MediaController?) {
        val granted = isNotificationAccessGranted()
        if (controller == null) {
            _snapshot.value = ExternalMediaSnapshot(hasPermission = granted)
            return
        }

        val pkg = controller.packageName
        val isAmazon = pkg == K7MediaListenerService.AMAZON_MUSIC_PACKAGE
        val meta = controller.metadata
        val pb = controller.playbackState

        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING ||
            pb?.state == PlaybackState.STATE_BUFFERING

        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(1_000L) ?: 0L
        val rawPos = pb?.position?.coerceAtLeast(0L) ?: 0L
        val lastElapsed = pb?.lastPositionUpdateTime?.takeIf { it > 0L }
            ?: SystemClock.elapsedRealtime()

        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val appLabel = if (isAmazon) "Amazon Music" else resolveAppName(pkg)

        val track = if (!title.isNullOrBlank()) {
            CassetteTrack(
                id = "${pkg}_${title}_${artist.orEmpty()}",
                uri = "media://$pkg",
                title = title,
                artist = artist.orEmpty().ifBlank { appLabel },
                album = album,
                durationMs = duration.coerceAtLeast(1_000L),
                artworkBitmap = art,
                source = PlaybackSource.AMAZON_MUSIC,
                sourceAppName = appLabel,
            )
        } else {
            null
        }

        _snapshot.value = ExternalMediaSnapshot(
            hasPermission = granted,
            activePackage = pkg,
            isAmazonMusic = isAmazon,
            track = track,
            isPlaying = isPlaying,
            positionMs = rawPos,
            durationMs = duration,
            lastUpdateElapsedMs = lastElapsed,
        )
    }

    private fun resolveAppName(pkg: String): String {
        return try {
            val info = appContext.packageManager.getApplicationInfo(pkg, 0)
            appContext.packageManager.getApplicationLabel(info).toString()
        } catch (_: Throwable) {
            "Mídia Externa"
        }
    }

    fun play() {
        try {
            activeController?.transportControls?.play()
        } catch (_: Throwable) {
        }
    }

    fun pause() {
        try {
            activeController?.transportControls?.pause()
        } catch (_: Throwable) {
        }
    }

    fun skipNext() {
        try {
            activeController?.transportControls?.skipToNext()
        } catch (_: Throwable) {
        }
    }

    fun skipPrevious() {
        try {
            activeController?.transportControls?.skipToPrevious()
        } catch (_: Throwable) {
        }
    }

    fun seekTo(positionMs: Long) {
        try {
            activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
        } catch (_: Throwable) {
        }
    }

    fun stopObserving() {
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Throwable) {
        }
        activeController = null
        if (sessionListenerRegistered) {
            try {
                sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
            } catch (_: Throwable) {
            }
            sessionListenerRegistered = false
        }
    }
}
