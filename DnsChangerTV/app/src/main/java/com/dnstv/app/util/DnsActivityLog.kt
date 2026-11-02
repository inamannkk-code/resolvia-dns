package com.dnstv.app.util

import java.util.Collections
import java.util.LinkedList

data class DnsLogEntry(
    val timestamp: Long,
    val domain: String,
    val latencyMs: Long,
    val isBlocked: Boolean,
    val status: String,
    val server: String
)

object DnsActivityLog {

    var isPaused: Boolean = false
    var isPrivateMode: Boolean = false

    private val MAX_ENTRIES = 120
    private val entries = Collections.synchronizedList(LinkedList<DnsLogEntry>())
    private val listeners = Collections.synchronizedList(mutableListOf<() -> Unit>())

    fun add(domain: String, latencyMs: Long, isBlocked: Boolean, status: String, server: String) {
        if (isPaused || isPrivateMode || domain.isBlank()) return

        val entry = DnsLogEntry(
            timestamp = System.currentTimeMillis(),
            domain = domain,
            latencyMs = latencyMs,
            isBlocked = isBlocked,
            status = status,
            server = server
        )

        synchronized(entries) {
            entries.add(0, entry)
            if (entries.size > MAX_ENTRIES) {
                entries.removeAt(entries.size - 1)
            }
        }
        notifyListeners()
    }

    fun getAll(): List<DnsLogEntry> {
        return synchronized(entries) { ArrayList(entries) }
    }

    fun clear() {
        synchronized(entries) {
            entries.clear()
        }
        notifyListeners()
    }

    fun addListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        synchronized(listeners) {
            for (listener in listeners) {
                try { listener.invoke() } catch (_: Exception) {}
            }
        }
    }
}
