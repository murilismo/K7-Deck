package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.CassetteTrack
import com.example.model.PlaybackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalAudioPlayer(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var prepared = false
    private var onCompletionCallback: (() -> Unit)? = null

    val audioSessionId: Int
        get() = mediaPlayer?.audioSessionId ?: 0

    val isPlaying: Boolean
        get() = try {
            prepared && (mediaPlayer?.isPlaying == true)
        } catch (_: IllegalStateException) {
            false
        }

    val currentPositionMs: Long
        get() = try {
            if (prepared) (mediaPlayer?.currentPosition ?: 0).toLong() else 0L
        } catch (_: IllegalStateException) {
            0L
        }

    val durationMs: Long
        get() = try {
            if (prepared) (mediaPlayer?.duration ?: 0).toLong() else 0L
        } catch (_: IllegalStateException) {
            0L
        }

    fun setOnCompletionListener(listener: () -> Unit) {
        onCompletionCallback = listener
    }

    suspend fun extractTracksFromUris(uris: List<Uri>): List<CassetteTrack> = withContext(Dispatchers.IO) {
        uris.mapIndexed { index, uri ->
            extractTrackMetadata(uri, index)
        }
    }

    private fun extractTrackMetadata(uri: Uri, index: Int): CassetteTrack {
        val retriever = MediaMetadataRetriever()
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var duration = 0L
        var art: ByteArray? = null

        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            art = retriever.embeddedPicture
        } catch (_: Throwable) {
        } finally {
            try {
                retriever.release()
            } catch (_: Throwable) {
            }
        }

        val fallbackName = resolveFileName(uri) ?: "Faixa Local ${index + 1}"
        return CassetteTrack(
            id = uri.toString(),
            uri = uri.toString(),
            title = title?.takeIf { it.isNotBlank() } ?: fallbackName.substringBeforeLast('.'),
            artist = artist?.takeIf { it.isNotBlank() } ?: "Fita Local",
            album = album?.takeIf { it.isNotBlank() } ?: "Gravação Analógica",
            durationMs = duration.coerceAtLeast(1_000L),
            localArtwork = art,
            source = PlaybackSource.LOCAL,
        )
    }

    private fun resolveFileName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Throwable) {
            uri.lastPathSegment
        }
    }

    fun playUri(
        uriString: String,
        onPreparedSession: (audioSessionId: Int, durationMs: Long) -> Unit,
        onError: (String) -> Unit,
    ) {
        release()
        val uri = Uri.parse(uriString)
        val player = MediaPlayer()
        mediaPlayer = player
        prepared = false

        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            player.setDataSource(context, uri)
            player.setOnPreparedListener { mp ->
                prepared = true
                mp.start()
                onPreparedSession(mp.audioSessionId, mp.duration.toLong().coerceAtLeast(1_000L))
            }
            player.setOnCompletionListener {
                onCompletionCallback?.invoke()
            }
            player.setOnErrorListener { _, _, _ ->
                prepared = false
                onError("Não foi possível reproduzir este arquivo de áudio.")
                true
            }
            player.prepareAsync()
        } catch (e: Throwable) {
            prepared = false
            onError("Erro ao abrir áudio: ${e.localizedMessage ?: "arquivo inválido"}")
        }
    }

    fun pause() {
        try {
            if (prepared && mediaPlayer?.isPlaying == true) {
                mediaPlayer?.pause()
            }
        } catch (_: IllegalStateException) {
        }
    }

    fun resume(): Int? {
        return try {
            if (prepared && mediaPlayer?.isPlaying == false) {
                mediaPlayer?.start()
                mediaPlayer?.audioSessionId
            } else {
                null
            }
        } catch (_: IllegalStateException) {
            null
        }
    }

    fun seekTo(positionMs: Long) {
        try {
            if (prepared) {
                mediaPlayer?.seekTo(positionMs.toInt().coerceAtLeast(0))
            }
        } catch (_: IllegalStateException) {
        }
    }

    fun release() {
        prepared = false
        try {
            mediaPlayer?.stop()
        } catch (_: Throwable) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Throwable) {
        } finally {
            mediaPlayer = null
        }
    }
}
