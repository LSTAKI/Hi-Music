package app.himusic.core.data.db

import app.himusic.core.data.player.PlaybackTrack
import kotlinx.coroutines.flow.Flow

/**
 * Cross-platform library persistence abstraction (Android Room / Desktop storage).
 */
interface LibraryRepository {
    fun observeFavorites(): Flow<List<PlaybackTrack>>
    fun observeRecentTracks(limit: Int = 50): Flow<List<PlaybackTrack>>
    fun observeSearchHistory(limit: Int = 20): Flow<List<String>>

    suspend fun toggleFavorite(track: PlaybackTrack)
    suspend fun isFavorite(trackId: String): Boolean
    suspend fun recordPlay(track: PlaybackTrack)
    suspend fun recordSearchQuery(query: String)
    suspend fun deleteSearchQuery(query: String)
}
