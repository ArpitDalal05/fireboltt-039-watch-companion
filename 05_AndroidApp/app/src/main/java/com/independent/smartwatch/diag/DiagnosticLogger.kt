package com.independent.smartwatch.diag

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class LogLevel { INFO, BLE, WARN, ERROR }

data class LogEntry(
    val id: Long,
    val timestamp: String,
    val level: LogLevel,
    val tag: String,
    val message: String
)

class DiagnosticLogger {
    private val nextId = AtomicLong(1L)
    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    private val _rawPacketLoggingEnabled = MutableStateFlow(false)
    val rawPacketLoggingEnabled: StateFlow<Boolean> = _rawPacketLoggingEnabled.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    @Volatile
    private var logFile: File? = null

    fun attachLogFile(file: File) {
        logFile = file
        runCatching {
            file.parentFile?.mkdirs()
            if (file.exists() && file.length() > 256_000L) {
                file.writeText("")
            }
        }
    }

    fun setRawPacketLogging(enabled: Boolean) {
        _rawPacketLoggingEnabled.value = enabled
        info("Diag", "Raw packet logging ${if (enabled) "ENABLED" else "DISABLED"}")
    }

    fun rawPacket(tag: String, msg: String) {
        if (_rawPacketLoggingEnabled.value) {
            log(LogLevel.BLE, tag, msg)
        }
    }

    fun log(level: LogLevel, tag: String, message: String) {
        runCatching {
            when (level) {
                LogLevel.INFO -> Log.i("WC_$tag", message)
                LogLevel.BLE -> Log.i("WC_$tag", message)
                LogLevel.WARN -> Log.w("WC_$tag", message)
                LogLevel.ERROR -> Log.e("WC_$tag", message)
            }
        }
        val entry = LogEntry(
            id = nextId.getAndIncrement(),
            timestamp = timeFormat.format(Date()),
            level = level,
            tag = tag,
            message = message
        )
        logFile?.let { file ->
            runCatching {
                synchronized(this) {
                    file.appendText("${entry.timestamp} ${level.name.first()} [$tag] $message\n")
                }
            }
        }
        _logs.update { current -> (current + entry).takeLast(250) }
    }

    fun info(tag: String, msg: String) = log(LogLevel.INFO, tag, msg)
    fun ble(tag: String, msg: String) = log(LogLevel.BLE, tag, msg)
    fun warn(tag: String, msg: String) = log(LogLevel.WARN, tag, msg)
    fun error(tag: String, msg: String) = log(LogLevel.ERROR, tag, msg)

    fun clear() {
        _logs.value = emptyList()
    }

    fun exportAsText(): String {
        return _logs.value.joinToString("\n") { entry ->
            "[${entry.timestamp}] ${entry.level}/${entry.tag}: ${entry.message}"
        }
    }
}
