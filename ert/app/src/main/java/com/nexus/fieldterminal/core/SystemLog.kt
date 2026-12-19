package com.nexus.fieldterminal.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class LogLevel { INFO, WARNING, ERROR, DEBUG }

data class LogEntry(val timestamp: Long, val module: String, val level: LogLevel, val message: String)

/** Registro en memoria de eventos reales. Se persistira en Room en la Fase 8. */
object SystemLog {
    private const val MAX = 500
    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries

    @Synchronized
    fun log(level: LogLevel, module: String, message: String) {
        val next = _entries.value + LogEntry(System.currentTimeMillis(), module, level, message)
        _entries.value = if (next.size > MAX) next.takeLast(MAX) else next
    }

    fun i(module: String, message: String) = log(LogLevel.INFO, module, message)
    fun w(module: String, message: String) = log(LogLevel.WARNING, module, message)
    fun e(module: String, message: String) = log(LogLevel.ERROR, module, message)
    fun d(module: String, message: String) = log(LogLevel.DEBUG, module, message)

    fun clear() { _entries.value = emptyList() }
}
