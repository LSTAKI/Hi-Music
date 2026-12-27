package app.himusic.core.data.db

import app.himusic.core.data.player.PlaybackTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
private data class DesktopTrackEntity(
    val id: String,
    val title: String,
    val artist: String? = null,
    val album: String? = null,
    val durationText: String? = null,
    val thumbnailUrl: String? = null
) {
    fun toPlaybackTrack() = PlaybackTrack(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationText = durationText,
        thumbnailUrl = thumbnailUrl
    )

    companion object {
        fun from(track: PlaybackTrack) = DesktopTrackEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationText = track.durationText,
            thumbnailUrl = track.thumbnailUrl
        )
    }
}

@Serializable
private data class DesktopLibraryState(
    val favorites: List<DesktopTrackEntity> = emptyList(),
    val recent: List<DesktopTrackEntity> = emptyList(),
    val searchHistory: List<String> = emptyList()
)

/**
 * File-backed [LibraryRepository] for Desktop (Windows, macOS, Linux).
 */
class DesktopLibraryRepository(
    directory: File = defaultDataDirectory()
) : LibraryRepository {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val file = File(directory.apply { mkdirs() }, "library.json")
    private val lock = Any()
    private val stateFlow = MutableStateFlow(load())

    private fun load(): DesktopLibraryState = synchronized(lock) {
        if (!file.exists()) return DesktopLibraryState()
        return runCatching {
            json.decodeFromString<DesktopLibraryState>(file.readText())
        }.getOrElse { DesktopLibraryState() }
    }

    private fun updateState(transform: (DesktopLibraryState) -> DesktopLibraryState) {
        val next = synchronized(lock) {
            val updated = transform(stateFlow.value)
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(updated))
            updated
        }
        stateFlow.value = next
    }

    override fun observeFavorites(): Flow<List<PlaybackTrack>> =
        stateFlow.map { state -> state.favorites.map { it.toPlaybackTrack() } }

    override fun observeRecentTracks(limit: Int): Flow<List<PlaybackTrack>> =
        stateFlow.map { state -> state.recent.take(limit).map { it.toPlaybackTrack() } }

    override fun observeSearchHistory(limit: Int): Flow<List<String>> =
        stateFlow.map { state -> state.searchHistory.take(limit) }

    override suspend fun toggleFavorite(track: PlaybackTrack) {
        updateState { state ->
            val exists = state.favorites.any { it.id == track.id }
            val updated = if (exists) {
                state.favorites.filterNot { it.id == track.id }
            } else {
                listOf(DesktopTrackEntity.from(track)) + state.favorites
            }
            state.copy(favorites = updated)
        }
    }

    override suspend fun isFavorite(trackId: String): Boolean =
        stateFlow.value.favorites.any { it.id == trackId }

    override suspend fun recordPlay(track: PlaybackTrack) {
        updateState { state ->
            val updated = (listOf(DesktopTrackEntity.from(track)) +
                state.recent.filterNot { it.id == track.id }).take(100)
            state.copy(recent = updated)
        }
    }

    override suspend fun recordSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        updateState { state ->
            val updated = (listOf(trimmed) + state.searchHistory.filterNot { it == trimmed }).take(50)
            state.copy(searchHistory = updated)
        }
    }

    override suspend fun deleteSearchQuery(query: String) {
        updateState { state ->
            state.copy(searchHistory = state.searchHistory.filterNot { it == query })
        }
    }

    companion object {
        fun defaultDataDirectory(): File {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val userHome = System.getProperty("user.home")
            return when {
                os.contains("win") -> File(System.getenv("APPDATA") ?: userHome, "HiMusic")
                os.contains("mac") -> File(userHome, "Library/Application Support/HiMusic")
                else -> File(System.getenv("XDG_DATA_HOME") ?: "$userHome/.local/share", "himusic")
            }
        }
    }
}
