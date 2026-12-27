package app.himusic.compose.persist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@Composable
actual fun PersistMapCleanup(prefix: String) {
    val persistMap = LocalPersistMap.current

    DisposableEffect(persistMap) {
        onDispose {
            persistMap?.clean(prefix)
        }
    }
}
