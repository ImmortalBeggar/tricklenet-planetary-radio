package com.tera.radio.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Rolling application logger backed by a local file (`radio_log.txt`) and a reactive
 * [StateFlow] for the in-app Doctor diagnostics viewer.
 */
object RadioLog {
    enum class Level { INFO, WARN, ERROR }

    data class Entry(
        val timeMs: Long,
        val level: Level,
        val tag: String,
        val message: String,
    )

    private const val MAX_ENTRIES = 250
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
    private var logFile: File? = null
    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    @Synchronized
    fun init(context: Context) {
        if (logFile != null) return
        val f = File(context.applicationContext.filesDir, "radio_log.txt")
        logFile = f
        if (f.exists()) {
            val loaded = runCatching {
                f.readLines().takeLast(MAX_ENTRIES).mapNotNull { parseLine(it) }
            }.getOrDefault(emptyList())
            _entries.value = loaded
        }
    }

    fun i(tag: String, message: String) = append(Level.INFO, tag, message)
    fun w(tag: String, message: String) = append(Level.WARN, tag, message)
    fun e(tag: String, message: String) = append(Level.ERROR, tag, message)

    @Synchronized
    private fun append(level: Level, tag: String, message: String) {
        val entry = Entry(System.currentTimeMillis(), level, tag, message)
        val next = (_entries.value + entry).takeLast(MAX_ENTRIES)
        _entries.value = next
        runCatching {
            logFile?.let { f ->
                f.appendText("${entry.timeMs}|${level.name}|$tag|${message.replace('\n', ' ')}\n")
                if (f.length() > 128_000L) {
                    val trimmed = next.joinToString("\n") { "${it.timeMs}|${it.level.name}|${it.tag}|${it.message.replace('\n', ' ')}" } + "\n"
                    f.writeText(trimmed)
                }
            }
        }
    }

    @Synchronized
    fun clear() {
        _entries.value = emptyList()
        runCatching { logFile?.writeText("") }
    }

    fun formatLine(e: Entry): String = "${fmt.format(Date(e.timeMs))} [${e.level.name.first()}] ${e.tag}: ${e.message}"

    private fun parseLine(line: String): Entry? {
        val parts = line.split('|', limit = 4)
        if (parts.size < 4) return null
        val t = parts[0].toLongOrNull() ?: return null
        val lvl = runCatching { Level.valueOf(parts[1]) }.getOrDefault(Level.INFO)
        return Entry(t, lvl, parts[2], parts[3])
    }
}
