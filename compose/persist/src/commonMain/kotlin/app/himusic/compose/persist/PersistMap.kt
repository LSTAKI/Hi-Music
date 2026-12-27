package app.himusic.compose.persist

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf

@JvmInline
value class PersistMap(val map: MutableMap<String, MutableState<*>> = hashMapOf()) {
    fun clean(prefix: String) = map.keys.removeAll { it.startsWith(prefix) }
}

val LocalPersistMap = compositionLocalOf<PersistMap?> {
    System.err.println("PersistMap: Tried to reference uninitialized PersistMap, stacktrace:")
    runCatching { error("Stack:") }.exceptionOrNull()?.printStackTrace()
    null
}
