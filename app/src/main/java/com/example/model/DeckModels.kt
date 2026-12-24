package com.example.model

import android.graphics.Bitmap

enum class PlaybackSource {
    NONE,
    AMAZON_MUSIC,
    LOCAL,
}

enum class CassetteSide {
    SIDE_A,
    SIDE_B,
}

data class CassetteTrack(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkBitmap: Bitmap? = null,
    val localArtwork: ByteArray? = null,
    val source: PlaybackSource = PlaybackSource.NONE,
    val sourceAppName: String? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CassetteTrack) return false
        return id == other.id &&
            uri == other.uri &&
            title == other.title &&
            artist == other.artist &&
            album == other.album &&
            durationMs == other.durationMs &&
            artworkBitmap == other.artworkBitmap &&
            source == other.source &&
            sourceAppName == other.sourceAppName &&
            (localArtwork contentEquals other.localArtwork)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + uri.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + artist.hashCode()
        result = 31 * result + album.hashCode()
        result = 31 * result + durationMs.hashCode()
        result = 31 * result + (artworkBitmap?.hashCode() ?: 0)
        result = 31 * result + (localArtwork?.contentHashCode() ?: 0)
        result = 31 * result + source.hashCode()
        result = 31 * result + (sourceAppName?.hashCode() ?: 0)
        return result
    }
}

data class VuMeterState(
    val leftLevel: Float = 0f,
    val rightLevel: Float = 0f,
    val peakLeft: Float = 0f,
    val peakRight: Float = 0f,
    val isOverload: Boolean = false,
    val sensorLive: Boolean = false,
)

data class DeckUiState(
    val currentTrack: CassetteTrack? = null,
    val queue: List<CassetteTrack> = emptyList(),
    val currentIndex: Int = 0,
    val activeTapeLabel: String? = null,
    val isPlaying: Boolean = false,
    val isRewinding: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val source: PlaybackSource = PlaybackSource.NONE,
    val cassetteSide: CassetteSide = CassetteSide.SIDE_A,
    val vuState: VuMeterState = VuMeterState(),
    val isNotificationAccessGranted: Boolean = false,
    val connectedMediaPackage: String? = null,
    val isAmazonMusicActive: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val tapeHissEnabled: Boolean = true,
    val tapeHissLevel: Float = 0.28f,
    val isLoadingTracks: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)
