package io.github.world303.ios27calculator.data

import io.github.world303.ios27calculator.calc.CalcPersistence

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class HistoryEntry(
    val id: String,
    val expr: String,
    val result: String,
    val time: Long,
    val mode: Int = 0,
)

@Serializable
data class GraphSpec(
    val id: String,
    val dim: Int = 2, // 2 or 3
    val showGrid: Boolean = true,
)

@Serializable
data class NoteLine(
    val id: String,
    val text: String = "",
    val kind: Int = 0, // 0 text, 1 image
    val imagePath: String? = null,
    val graph: GraphSpec? = null,
    val committed: Boolean = false,
)

/** One freehand stroke on the handwriting canvas (points flattened as x0,y0,x1,y1...). */
@Serializable
data class InkStroke(
    val pts: List<Float> = listOf(),
    val color: Long = 0xFFFFFFFFL,
    val width: Float = 3.2f,
)

@Serializable
data class NoteData(
    val id: String,
    val title: String = "",
    val created: Long = 0L,
    val updated: Long = 0L,
    val lines: List<NoteLine> = listOf(),
    /** Paper style: 0 plain, 1 lines, 2 grid (Math Notes "Show Lines/Grid"). */
    val paper: Int = 0,
    /** Handwriting strokes (Math Notes handwriting canvas). */
    val strokes: List<InkStroke> = listOf(),
)

/** A hidden "easter egg": typing the formula in Basic mode and "=" shows the custom content. */
@Serializable
data class EasterEggEntry(
    val id: String = "",
    val formula: String = "",
    val content: String = "",
)

@Serializable
data class SettingsData(
    val radians: Boolean = false,
    val resultMode: Int = 0, // 0 automatic, 1 suggestions, 2 never
    val lastMode: Int = 0,
    val convertFromId: String = "",
    val convertToId: String = "",
    val notesLightBackground: Boolean = false, // Math Notes: dark paper by default, like the iPhone app
)

/** Last calculator session (input/result), restored when the app is reopened like on iPhone. */
@Serializable
data class CalcSession(
    val expr: String = "",
    val justEvaluated: Boolean = false,
    val evaluatedExpr: String = "",
    val result: Double? = null,
    val lastOp: String = "",
    val lastOpOperand: Double = 0.0,
    val lastOpPercent: Boolean = false,
)

class AppStore(context: Context) : CalcPersistence {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("calculator_prefs", Context.MODE_PRIVATE)
    private val filesDir = appContext.filesDir
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val history = mutableStateListOf<HistoryEntry>()
    var notes by mutableStateOf<List<NoteData>>(emptyList())
        private set
    override var settings by mutableStateOf(SettingsData())
        private set
    /** Persisted calculator input/result so reopening the app shows the last content. */
    var session by mutableStateOf(CalcSession())
        private set
    override var easterEggs by mutableStateOf<List<EasterEggEntry>>(emptyList())
        private set

    init {
        loadHistory()
        loadNotes()
        loadSettings()
        loadSession()
        loadEasterEggs()
    }

    // ---------------- Hidden easter eggs ----------------

    private fun easterEggsFile() = File(filesDir, "easter_eggs.json")

    private fun loadEasterEggs() {
        runCatching {
            val f = easterEggsFile()
            if (f.exists()) easterEggs = json.decodeFromString<List<EasterEggEntry>>(f.readText())
        }
    }

    private fun saveEasterEggs() {
        runCatching { easterEggsFile().writeText(json.encodeToString(easterEggs)) }
    }

    fun addEasterEgg(formula: String, content: String) {
        val entry = EasterEggEntry(UUID.randomUUID().toString(), formula, content)
        easterEggs = easterEggs + entry
        saveEasterEggs()
    }

    fun deleteEasterEgg(id: String) {
        easterEggs = easterEggs.filterNot { it.id == id }
        saveEasterEggs()
    }

    private fun loadSession() {
        runCatching {
            val s = prefs.getString("calc_session", null)
            if (!s.isNullOrEmpty()) session = json.decodeFromString<CalcSession>(s)
        }
    }

    fun saveSession(s: CalcSession) {
        if (s == session) return
        session = s
        prefs.edit().putString("calc_session", json.encodeToString(s)).apply()
    }

    // ---------------- History ----------------

    private fun historyFile() = File(filesDir, "history.json")
    private fun notesFile() = File(filesDir, "notes.json")

    private fun loadHistory() {
        runCatching {
            val f = historyFile()
            if (f.exists()) {
                val list = json.decodeFromString<List<HistoryEntry>>(f.readText())
                history.clear()
                history.addAll(list.take(500))
            }
        }
    }

    private fun saveHistory() {
        runCatching { historyFile().writeText(json.encodeToString(history.toList())) }
    }

    override fun addHistory(expr: String, result: String, mode: Int) {
        val entry = HistoryEntry(UUID.randomUUID().toString(), expr, result, System.currentTimeMillis(), mode)
        history.add(0, entry)
        while (history.size > 500) history.removeAt(history.size - 1)
        saveHistory()
    }

    fun deleteHistory(id: String) {
        history.removeAll { it.id == id }
        saveHistory()
    }

    fun clearHistory() {
        history.clear()
        saveHistory()
    }

    // ---------------- Notes ----------------

    private fun loadNotes() {
        runCatching {
            val f = notesFile()
            if (f.exists()) {
                notes = json.decodeFromString<List<NoteData>>(f.readText())
            }
        }
    }

    private fun saveNotes(list: List<NoteData>) {
        runCatching { notesFile().writeText(json.encodeToString(list)) }
    }

    fun upsertNote(note: NoteData) {
        val list = notes.toMutableList()
        val idx = list.indexOfFirst { it.id == note.id }
        if (idx >= 0) list[idx] = note else list.add(0, note)
        notes = list
        saveNotes(list)
    }

    fun deleteNote(id: String) {
        val note = notes.firstOrNull { it.id == id }
        val list = notes.filterNot { it.id == id }
        notes = list
        saveNotes(list)
        note?.lines?.forEach { line ->
            line.imagePath?.let { path -> runCatching { File(filesDir, path).delete() } }
        }
    }

    fun noteById(id: String): NoteData? = notes.firstOrNull { it.id == id }

    /** Copies a picked image into app storage and returns the relative path. */
    fun importImage(uri: Uri): String? {
        return runCatching {
            val dir = File(filesDir, "images").apply { mkdirs() }
            val name = "img_${System.currentTimeMillis()}.jpg"
            val dest = File(dir, name)
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            "images/$name"
        }.getOrNull()
    }

    fun imageFile(relativePath: String): File = File(filesDir, relativePath)

    // ---------------- Settings ----------------

    private fun loadSettings() {
        settings = SettingsData(
            radians = prefs.getBoolean("radians", false),
            resultMode = prefs.getInt("result_mode", 0),
            lastMode = prefs.getInt("last_calc_mode", 0),
            convertFromId = prefs.getString("convert_from", "") ?: "",
            convertToId = prefs.getString("convert_to", "") ?: "",
            notesLightBackground = prefs.getBoolean("notes_light_bg", false),
        )
    }

    override fun updateSettings(transform: (SettingsData) -> SettingsData) {
        val s = transform(settings)
        settings = s
        prefs.edit()
            .putBoolean("radians", s.radians)
            .putInt("result_mode", s.resultMode)
            .putInt("last_calc_mode", s.lastMode)
            .putString("convert_from", s.convertFromId)
            .putString("convert_to", s.convertToId)
            .putBoolean("notes_light_bg", s.notesLightBackground)
            .apply()
    }

    // ---------------- Currency cache ----------------

    fun loadCurrencyCache() {
        val raw = prefs.getString("currency_rates", null) ?: return
        val time = prefs.getLong("currency_time", 0L)
        runCatching {
            val obj = org.json.JSONObject(raw)
            val map = HashMap<String, Double>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.getDouble(k)
            }
            CurrencyCache.apply(map, time)
        }
    }

    fun saveCurrencyCache(map: Map<String, Double>, time: Long) {
        val obj = org.json.JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("currency_rates", obj.toString()).putLong("currency_time", time).apply()
    }
}

/** Small bridge so the store can feed the units module without a circular import. */
object CurrencyCache {
    fun apply(map: Map<String, Double>, time: Long) {
        io.github.world303.ios27calculator.calc.Currency.loadCached(map, time)
    }
}
