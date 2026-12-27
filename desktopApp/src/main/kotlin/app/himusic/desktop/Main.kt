package app.himusic.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Tray
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.himusic.compose.preferences.CommonPreferencesHolder
import app.himusic.compose.preferences.DesktopPreferenceStore
import app.himusic.core.data.db.DesktopLibraryRepository
import app.himusic.core.data.player.PlaybackState
import app.himusic.core.data.player.PlaybackTrack
import app.himusic.core.ui.LocalCommonPalette
import app.himusic.core.ui.commonDarkPalette
import app.himusic.core.ui.commonLightPalette
import app.himusic.providers.innertube.Innertube
import app.himusic.providers.innertube.models.bodies.SearchBody
import app.himusic.providers.innertube.requests.searchPage
import app.himusic.providers.innertube.utils.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object DesktopPreferences : CommonPreferencesHolder(DesktopPreferenceStore("preferences")) {
    var darkTheme by boolean(defaultValue = true)
}

private enum class DesktopTab(val label: String) {
    Search("Search"),
    Favorites("Favorites"),
    Recent("Recent")
}

fun main() = application {
    val libraryRepository = remember { DesktopLibraryRepository() }
    val playerController = remember { DesktopPlayerController(libraryRepository) }
    val playbackState by playerController.state.collectAsState()
    var isWindowVisible by remember { mutableStateOf(true) }
    val windowState = rememberWindowState(width = 1100.dp, height = 740.dp)

    Tray(
        icon = ColorPainter(Color(0xff3e44ce)),
        tooltip = playbackState.currentTrack?.let { "HiMusic - ${it.title}" } ?: "HiMusic",
        menu = {
            Item(if (isWindowVisible) "Hide HiMusic" else "Show HiMusic") {
                isWindowVisible = !isWindowVisible
            }
            Separator()
            Item(if (playbackState.isPlaying) "Pause" else "Play") {
                playerController.togglePlayPause()
            }
            Item("Next Track") { playerController.next() }
            Item("Previous Track") { playerController.previous() }
            Separator()
            Item("Quit") {
                playerController.release()
                exitApplication()
            }
        }
    )

    Window(
        onCloseRequest = {
            playerController.release()
            exitApplication()
        },
        visible = isWindowVisible,
        state = windowState,
        title = playbackState.currentTrack?.let { "HiMusic — ${it.title}" } ?: "HiMusic",
        onPreviewKeyEvent = { event ->
            if (event.type != KeyEventType.KeyDown) return@Window false
            when {
                event.isCtrlPressed && event.key == Key.DirectionRight -> {
                    playerController.next()
                    true
                }
                event.isCtrlPressed && event.key == Key.DirectionLeft -> {
                    playerController.previous()
                    true
                }
                event.isCtrlPressed && event.key == Key.Spacebar -> {
                    playerController.togglePlayPause()
                    true
                }
                else -> false
            }
        }
    ) {
        val isDark = DesktopPreferences.darkTheme
        val palette = if (isDark) commonDarkPalette else commonLightPalette

        CompositionLocalProvider(LocalCommonPalette provides palette) {
            MaterialTheme(
                colorScheme = if (isDark) darkColorScheme() else lightColorScheme()
            ) {
                HiMusicDesktopApp(
                    playbackState = playbackState,
                    playerController = playerController,
                    libraryRepository = libraryRepository,
                    isDark = isDark,
                    onToggleTheme = { DesktopPreferences.darkTheme = !isDark }
                )
            }
        }
    }
}

@Composable
private fun HiMusicDesktopApp(
    playbackState: PlaybackState,
    playerController: DesktopPlayerController,
    libraryRepository: DesktopLibraryRepository,
    isDark: Boolean,
    onToggleTheme: () -> Unit
) {
    val palette = LocalCommonPalette.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(DesktopTab.Search) }
    var query by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaybackTrack>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    val favorites by libraryRepository.observeFavorites().collectAsState(initial = emptyList())
    val recent by libraryRepository.observeRecentTracks().collectAsState(initial = emptyList())

    fun performSearch() {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        searching = true
        searchError = null
        scope.launch {
            libraryRepository.recordSearchQuery(trimmed)
            val result = withContext(Dispatchers.IO) {
                Innertube.searchPage(
                    body = SearchBody(
                        query = trimmed,
                        params = Innertube.SearchFilter.Song.value
                    ),
                    fromMusicShelfRendererContent = Innertube.SongItem.Companion::from
                )
            }
            val items = result?.getOrNull()?.items.orEmpty()
            searchResults = items.map { song ->
                PlaybackTrack(
                    id = song.key,
                    title = song.info?.name.orEmpty().ifBlank { song.key },
                    artist = song.authors?.joinToString(", ") { it.name.orEmpty() },
                    album = song.album?.name,
                    durationText = song.durationText,
                    thumbnailUrl = song.thumbnail?.url
                )
            }
            if (result == null || result.isFailure) {
                searchError = result?.exceptionOrNull()?.message ?: "Search failed"
            }
            searching = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background0)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Sidebar
            Column(
                modifier = Modifier
                    .width(220.dp)
                    .fillMaxHeight()
                    .background(palette.background1)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "HiMusic",
                    color = palette.text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))

                DesktopTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Surface(
                        color = if (selected) palette.accent.copy(alpha = 0.2f) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { activeTab = tab }
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) palette.accent else palette.text,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                TextButton(onClick = onToggleTheme) {
                    Text(
                        text = if (isDark) "Switch to Light" else "Switch to Dark",
                        color = palette.textSecondary
                    )
                }
            }

            // Main content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(20.dp)
            ) {
                if (activeTab == DesktopTab.Search) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search songs on YouTube Music...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = ::performSearch, enabled = !searching) {
                            Text("Search")
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                if (searching) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    searchError?.let { err ->
                        Text(text = err, color = palette.red, modifier = Modifier.padding(bottom = 8.dp))
                    }

                    val tracks = when (activeTab) {
                        DesktopTab.Search -> searchResults
                        DesktopTab.Favorites -> favorites
                        DesktopTab.Recent -> recent
                    }

                    if (tracks.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = when (activeTab) {
                                    DesktopTab.Search -> "Search for a song to start listening"
                                    DesktopTab.Favorites -> "No favorite tracks yet"
                                    DesktopTab.Recent -> "No recently played tracks yet"
                                },
                                color = palette.textSecondary
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(tracks) { index, track ->
                                val isCurrent = playbackState.currentTrack?.id == track.id
                                val isFav = favorites.any { it.id == track.id }
                                TrackRow(
                                    track = track,
                                    isCurrent = isCurrent,
                                    isFavorite = isFav,
                                    onPlay = { playerController.playQueue(tracks, index) },
                                    onToggleFavorite = {
                                        scope.launch { libraryRepository.toggleFavorite(track) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = palette.background2)

        // Bottom Player Bar
        PlayerBar(
            state = playbackState,
            onTogglePlayPause = { playerController.togglePlayPause() },
            onPrevious = { playerController.previous() },
            onNext = { playerController.next() },
            onSeek = { playerController.seekTo(it) }
        )
    }
}

@Composable
private fun TrackRow(
    track: PlaybackTrack,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val palette = LocalCommonPalette.current
    Surface(
        color = if (isCurrent) palette.background2 else palette.background1,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onPlay)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = if (isCurrent) palette.accent else palette.text,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                track.artist?.takeIf { it.isNotBlank() }?.let { artist ->
                    Text(
                        text = artist,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            track.durationText?.let { dur ->
                Text(
                    text = dur,
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            TextButton(onClick = onToggleFavorite) {
                Text(
                    text = if (isFavorite) "★" else "☆",
                    color = if (isFavorite) palette.yellow else palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun PlayerBar(
    state: PlaybackState,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val palette = LocalCommonPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.background1)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        state.error?.let { err ->
            Text(text = err, color = palette.red, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.currentTrack?.title ?: "Nothing playing",
                    color = palette.text,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                state.currentTrack?.artist?.let {
                    Text(
                        text = it,
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onPrevious, enabled = state.currentTrack != null) {
                    Text("Prev", color = palette.text)
                }
                Button(onClick = onTogglePlayPause, enabled = state.currentTrack != null) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(if (state.isPlaying) "Pause" else "Play")
                    }
                }
                TextButton(onClick = onNext, enabled = state.currentTrack != null) {
                    Text("Next", color = palette.text)
                }
            }
        }

        if (state.durationMs > 0L) {
            Slider(
                value = state.positionMs.toFloat().coerceIn(0f, state.durationMs.toFloat()),
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..state.durationMs.toFloat(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
