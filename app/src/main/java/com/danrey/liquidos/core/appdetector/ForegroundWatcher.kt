package com.danrey.liquidos.core.appdetector

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/**
 * Tracks which package is in the foreground using Usage Access (the user grants this explicitly).
 * Incremental: each poll only reads events since the previous one.
 */
class ForegroundWatcher(context: Context) {
    private val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private var lastQuery = System.currentTimeMillis() - INITIAL_LOOKBACK_MS
    private var current: String? = null

    @Suppress("DEPRECATION")
    fun poll(): String? {
        val now = System.currentTimeMillis()
        val events = runCatching { usm.queryEvents(lastQuery, now) }.getOrNull() ?: return current
        lastQuery = now
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> current = e.packageName
                UsageEvents.Event.MOVE_TO_BACKGROUND -> if (current == e.packageName) current = null
            }
        }
        return current
    }

    private companion object { const val INITIAL_LOOKBACK_MS = 10 * 60 * 1000L }
}
