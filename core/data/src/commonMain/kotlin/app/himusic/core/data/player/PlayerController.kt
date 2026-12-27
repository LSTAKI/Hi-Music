package app.himusic.core.data.player

import kotlinx.coroutines.flow.StateFlow

/**
 * Platform-independent track metadata for playback across Android and Desktop.
 */
data class PlaybackTrack(
    val id: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val durationText: String? = null,
    val thumbnailUrl: String? = null,
    val streamUrl: String? = null
)

/**
 * Observable playback state exposed by [PlayerController].
 */
data class PlaybackState(
    val currentTrack: PlaybackTrack? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<PlaybackTrack> = emptyList(),
    val currentIndex: Int = -1,
    val error: String? = null
)

/**
 * Cross-platform audio player controller abstraction.
 * Android delegates to Media3/ExoPlayer ([app.himusic.android.service.PlayerService]);
 * Desktop delegates to a JVM media backend (e.g. VLCJ / libmpv).
 */
interface PlayerController {
    val state: StateFlow<PlaybackState>

    fun play(track: PlaybackTrack)
    fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int = 0)
    fun togglePlayPause()
    fun seekTo(positionMs: Long)
    fun next()
    fun previous()
    fun stop()
    fun release()
}
