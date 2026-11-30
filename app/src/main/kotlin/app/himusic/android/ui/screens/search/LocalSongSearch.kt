package app.himusic.android.ui.screens.search

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import app.himusic.android.Database
import app.himusic.android.LocalPlayerAwareWindowInsets
import app.himusic.android.LocalPlayerServiceBinder
import app.himusic.android.R
import app.himusic.android.models.Song
import app.himusic.android.ui.components.LocalMenuState
import app.himusic.android.ui.components.themed.FloatingActionsContainerWithScrollToTop
import app.himusic.android.ui.components.themed.Header
import app.himusic.android.ui.components.themed.InHistoryMediaItemMenu
import app.himusic.android.ui.components.themed.SecondaryTextButton
import app.himusic.android.ui.items.SongItem
import app.himusic.android.utils.align
import app.himusic.android.utils.asMediaItem
import app.himusic.android.utils.forcePlay
import app.himusic.android.utils.medium
import app.himusic.android.utils.playingSong
import app.himusic.compose.persist.persistList
import app.himusic.core.ui.Dimensions
import app.himusic.core.ui.LocalAppearance
import app.himusic.providers.innertube.models.NavigationEndpoint
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Duration.Companion.milliseconds

@OptIn(FlowPreview::class)
@Composable
fun LocalSongSearch(
    modifier: Modifier = Modifier,
    state: TextFieldState = rememberTextFieldState(),
    decorator: TextFieldDecorator? = null,
) {
    val (colorPalette, typography) = LocalAppearance.current
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current

    var items by persistList<Song>("search/local/songs")

    LaunchedEffect(state) {
        snapshotFlow { state.text }
            .distinctUntilChanged()
            .debounce(100.milliseconds)
            .collect { query ->
                if (query.isEmpty()) return@collect

                Database
                    .search("%${query}%")
                    .collect { items = it.toImmutableList() }
            }
    }

    val lazyListState = rememberLazyListState()

    val [currentMediaId, playing] = playingSong(binder)

    Box(modifier = modifier) {
        LazyColumn(
            state = lazyListState,
            contentPadding = LocalPlayerAwareWindowInsets.current
                .only(WindowInsetsSides.Vertical + WindowInsetsSides.End).asPaddingValues(),
            modifier = Modifier.fillMaxSize()
        ) {
            item(
                key = "header",
                contentType = 0
            ) {
                Header(
                    titleContent = {
                        BasicTextField(
                            state = state,
                            textStyle = typography.xxl.medium.align(TextAlign.End),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            cursorBrush = SolidColor(colorPalette.text),
                            decorator = decorator
                        )
                    },
                    actionsContent = {
                        if (state.text.isNotEmpty()) SecondaryTextButton(
                            text = stringResource(R.string.clear),
                            onClick = { state.clearText() }
                        )
                    }
                )
            }

            items(
                items = items,
                key = Song::id
            ) { song ->
                SongItem(
                    modifier = Modifier
                        .combinedClickable(
                            onLongClick = {
                                menuState.display {
                                    InHistoryMediaItemMenu(
                                        song = song,
                                        onDismiss = menuState::hide
                                    )
                                }
                            },
                            onClick = {
                                val mediaItem = song.asMediaItem
                                binder?.stopRadio()
                                binder?.player?.forcePlay(mediaItem)
                                binder?.setupRadio(
                                    NavigationEndpoint.Endpoint.Watch(videoId = mediaItem.mediaId)
                                )
                            }
                        )
                        .animateItem(),
                    song = song,
                    thumbnailSize = Dimensions.thumbnails.song,
                    // TODO: refactor out a simple 'song list' in order to fix this kind of repetition
                    isPlaying = playing && currentMediaId == song.id
                )
            }
        }

        FloatingActionsContainerWithScrollToTop(lazyListState = lazyListState)
    }
}
