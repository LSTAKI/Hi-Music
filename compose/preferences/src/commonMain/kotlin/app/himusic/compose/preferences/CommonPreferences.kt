package app.himusic.compose.preferences

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

private val commonPrefsScope = CoroutineScope(Dispatchers.IO + CoroutineName("CommonPreferences"))

private val canWriteCommonState get() = !Snapshot.current.readOnly && !Snapshot.current.root.readOnly

/**
 * Platform-agnostic key-value preference store for Compose Multiplatform.
 */
interface PreferenceStore {
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)

    fun getString(key: String, defaultValue: String): String
    fun putString(key: String, value: String)

    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)

    fun getFloat(key: String, defaultValue: Float): Float
    fun putFloat(key: String, value: Float)

    fun getLong(key: String, defaultValue: Long): Long
    fun putLong(key: String, value: Long)

    fun getStringSet(key: String, defaultValue: Set<String>): Set<String>
    fun putStringSet(key: String, value: Set<String>)

    fun addChangeListener(listener: (key: String) -> Unit)
}

@Stable
class PreferenceProperty<T : Any>(
    private val name: String? = null,
    private val get: PreferenceStore.(key: String) -> T,
    private val set: PreferenceStore.(key: String, value: T) -> Unit,
    private val default: T
) : ReadWriteProperty<CommonPreferencesHolder, T> {
    private val state = mutableStateOf(default)
    val stateFlow = MutableStateFlow(default)
    private var registered = false

    private fun setState(newValue: T) {
        state.value = newValue
        stateFlow.update { newValue }
    }

    private inline val KProperty<*>.key get() = this@PreferenceProperty.name ?: name

    override fun getValue(thisRef: CommonPreferencesHolder, property: KProperty<*>): T {
        if (!registered && canWriteCommonState) {
            setState(thisRef.store.get(property.key))
            thisRef.store.addChangeListener { key ->
                if (key != property.key || !canWriteCommonState) return@addChangeListener
                val updated = thisRef.store.get(property.key)
                if (updated != state.value) setState(updated)
            }
            registered = true
        }
        return state.value
    }

    override fun setValue(thisRef: CommonPreferencesHolder, property: KProperty<*>, value: T) {
        setState(value)
        commonPrefsScope.launch {
            thisRef.store.set(property.key, value)
        }
    }
}

/**
 * Multiplatform preference holder backed by a [PreferenceStore].
 */
open class CommonPreferencesHolder(val store: PreferenceStore) {
    fun boolean(defaultValue: Boolean, name: String? = null) = PreferenceProperty(
        name = name,
        get = { getBoolean(it, defaultValue) },
        set = { k, v -> putBoolean(k, v) },
        default = defaultValue
    )

    fun string(defaultValue: String, name: String? = null) = PreferenceProperty(
        name = name,
        get = { getString(it, defaultValue) },
        set = { k, v -> putString(k, v) },
        default = defaultValue
    )

    fun int(defaultValue: Int, name: String? = null) = PreferenceProperty(
        name = name,
        get = { getInt(it, defaultValue) },
        set = { k, v -> putInt(k, v) },
        default = defaultValue
    )

    fun float(defaultValue: Float, name: String? = null) = PreferenceProperty(
        name = name,
        get = { getFloat(it, defaultValue) },
        set = { k, v -> putFloat(k, v) },
        default = defaultValue
    )

    fun long(defaultValue: Long, name: String? = null) = PreferenceProperty(
        name = name,
        get = { getLong(it, defaultValue) },
        set = { k, v -> putLong(k, v) },
        default = defaultValue
    )

    inline fun <reified T : Enum<T>> enum(defaultValue: T, name: String? = null) = PreferenceProperty(
        name = name,
        get = { key ->
            getString(key, defaultValue.name)
                .let { runCatching { enumValueOf<T>(it) }.getOrNull() }
                ?: defaultValue
        },
        set = { k, v -> putString(k, v.name) },
        default = defaultValue
    )

    fun stringSet(defaultValue: Set<String>, name: String? = null) = PreferenceProperty(
        name = name,
        get = { getStringSet(it, defaultValue) },
        set = { k, v -> putStringSet(k, v) },
        default = defaultValue
    )

    @PublishedApi
    internal val defaultJson = Json {
        isLenient = true
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    inline fun <reified Serializable : Any> json(
        defaultValue: Serializable,
        name: String? = null,
        json: Json = defaultJson
    ): PreferenceProperty<Serializable> = PreferenceProperty(
        name = name,
        get = { key ->
            runCatching {
                val raw = getString(key, "")
                if (raw.isEmpty()) defaultValue else json.decodeFromString<Serializable>(raw)
            }.getOrDefault(defaultValue)
        },
        set = { k, v -> putString(k, json.encodeToString(v)) },
        default = defaultValue
    )
}
