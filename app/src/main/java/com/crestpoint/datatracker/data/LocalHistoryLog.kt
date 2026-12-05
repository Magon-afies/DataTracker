package com.crestpoint.datatracker.data

import android.content.Context
import java.text.DateFormat
import java.util.Date

/** Builds a clean local-only audit summary of stored history, snapshots, and queued items. */
class LocalHistoryLog(context: Context) {
    private val db = Db.get(context)
    private val syncQueue = LocalSyncQueue(context)

    fun buildSummary(maxDays: Int = 7, maxQueueItems: Int = 10): String {
        val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        val dayLines = ArrayList<String>()

        db.readableDatabase.rawQuery(
            "SELECT day, SUM(mobile), SUM(wifi), SUM(bg) FROM daily_usage " +
                "GROUP BY day ORDER BY day DESC LIMIT ?",
            arrayOf(maxDays.coerceAtLeast(1).toString())
        ).use { c ->
            while (c.moveToNext()) {
                val day = c.getString(0)
                val mobileMb = c.getLong(1) / (1024 * 1024)
                val wifiMb = c.getLong(2) / (1024 * 1024)
                val bgMb = c.getLong(3) / (1024 * 1024)
                dayLines.add("• $day: Mobile ${mobileMb}MB | Wi-Fi ${wifiMb}MB | BG ${bgMb}MB")
            }
        }

        val queueLines = syncQueue.pendingItems(maxQueueItems).map { item ->
            val whenStr = fmt.format(Date(item.createdMs))
            "• [${item.entityType}] ${item.entityKey} ($whenStr)"
        }

        return buildString {
            appendLine("=== Recent Daily Usage (Local DB) ===")
            if (dayLines.isEmpty()) appendLine("No daily usage rows recorded yet.")
            else dayLines.forEach { appendLine(it) }

            appendLine()
            appendLine("=== Offline Sync Queue (Pending: ${syncQueue.pendingCount()}) ===")
            if (queueLines.isEmpty()) appendLine("No pending offline items.")
            else queueLines.forEach { appendLine(it) }
        }.trim()
    }
}
