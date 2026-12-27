package app.himusic.compose.preferences

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

@Serializable
private data class DesktopPreferenceData(
    val booleans: MutableMap<String, Boolean> = mutableMapOf(),
    val strings: MutableMap<String, String> = mutableMapOf(),
    val ints: MutableMap<String, Int> = mutableMapOf(),
    val floats: MutableMap<String, Float> = mutableMapOf(),
    val longs: MutableMap<String, Long> = mutableMapOf(),
    val stringSets: MutableMap<String, Set<String>> = mutableMapOf()
)

/**
 * JSON file-backed [PreferenceStore] for Desktop (Windows, macOS, Linux).
 */
class DesktopPreferenceStore(
    name: String,
    directory: File = defaultConfigDirectory()
) : PreferenceStore {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val file = File(directory.apply { mkdirs() }, "$name.json")
    private val lock = Any()
    private val listeners = CopyOnWriteArrayList<(String) -> Unit>()
    private var data: DesktopPreferenceData = load()

    private fun load(): DesktopPreferenceData = synchronized(lock) {
        if (!file.exists()) return DesktopPreferenceData()
        return runCatching {
            json.decodeFromString<DesktopPreferenceData>(file.readText())
        }.getOrElse { DesktopPreferenceData() }
    }

    private fun save(changedKey: String) {
        synchronized(lock) {
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(data))
        }
        listeners.forEach { it(changedKey) }
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        synchronized(lock) { data.booleans[key] ?: defaultValue }

    override fun putBoolean(key: String, value: Boolean) {
        synchronized(lock) { data.booleans[key] = value }
        save(key)
    }

    override fun getString(key: String, defaultValue: String): String =
        synchronized(lock) { data.strings[key] ?: defaultValue }

    override fun putString(key: String, value: String) {
        synchronized(lock) { data.strings[key] = value }
        save(key)
    }

    override fun getInt(key: String, defaultValue: Int): Int =
        synchronized(lock) { data.ints[key] ?: defaultValue }

    override fun putInt(key: String, value: Int) {
        synchronized(lock) { data.ints[key] = value }
        save(key)
    }

    override fun getFloat(key: String, defaultValue: Float): Float =
        synchronized(lock) { data.floats[key] ?: defaultValue }

    override fun putFloat(key: String, value: Float) {
        synchronized(lock) { data.floats[key] = value }
        save(key)
    }

    override fun getLong(key: String, defaultValue: Long): Long =
        synchronized(lock) { data.longs[key] ?: defaultValue }

    override fun putLong(key: String, value: Long) {
        synchronized(lock) { data.longs[key] = value }
        save(key)
    }

    override fun getStringSet(key: String, defaultValue: Set<String>): Set<String> =
        synchronized(lock) { data.stringSets[key] ?: defaultValue }

    override fun putStringSet(key: String, value: Set<String>) {
        synchronized(lock) { data.stringSets[key] = value }
        save(key)
    }

    override fun addChangeListener(listener: (key: String) -> Unit) {
        listeners.add(listener)
    }

    companion object {
        fun defaultConfigDirectory(): File {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val userHome = System.getProperty("user.home")
            return when {
                os.contains("win") -> {
                    val appData = System.getenv("APPDATA") ?: userHome
                    File(appData, "HiMusic")
                }
                os.contains("mac") -> File(userHome, "Library/Application Support/HiMusic")
                else -> {
                    val xdg = System.getenv("XDG_CONFIG_HOME") ?: "$userHome/.config"
                    File(xdg, "himusic")
                }
            }
        }
    }
}
