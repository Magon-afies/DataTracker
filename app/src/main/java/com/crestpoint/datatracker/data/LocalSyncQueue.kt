package com.crestpoint.datatracker.data

import android.content.ContentValues
import android.content.Context
import org.json.JSONObject

data class QueuedSyncItem(
    val id: Long,
    val entityType: String,
    val entityKey: String,
    val payloadJson: String,
    val createdMs: Long
)

/**
 * Buffers local changes on-device without connecting to Supabase yet.
 * When you add Supabase later, read pending items here and mark synced_flag = 1.
 */
class LocalSyncQueue(context: Context) {
    private val db = Db.get(context)

    fun enqueue(entityType: String, entityKey: String, payload: JSONObject, nowMs: Long = System.currentTimeMillis()): Long {
        val values = ContentValues().apply {
            put("entity_type", entityType)
            put("entity_key", entityKey)
            put("payload_json", payload.toString())
            put("created_ms", nowMs)
            put("synced_flag", 0)
        }
        return db.writableDatabase.insert("sync_queue", null, values)
    }

    fun pendingCount(): Int {
        db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM sync_queue WHERE synced_flag = 0",
            null
        ).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun pendingItems(limit: Int = 100): List<QueuedSyncItem> {
        val out = ArrayList<QueuedSyncItem>()
        db.readableDatabase.query(
            "sync_queue",
            arrayOf("id", "entity_type", "entity_key", "payload_json", "created_ms"),
            "synced_flag = 0",
            null,
            null,
            null,
            "id ASC",
            limit.toString()
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    QueuedSyncItem(
                        id = c.getLong(0),
                        entityType = c.getString(1),
                        entityKey = c.getString(2),
                        payloadJson = c.getString(3),
                        createdMs = c.getLong(4)
                    )
                )
            }
        }
        return out
    }

    fun markSynced(ids: List<Long>) {
        if (ids.isEmpty()) return
        val placeholders = ids.joinToString(",") { "?" }
        val args = ids.map { it.toString() }.toTypedArray()
        val cv = ContentValues().apply { put("synced_flag", 1) }
        db.writableDatabase.update("sync_queue", cv, "id IN ($placeholders)", args)
    }

    fun clearSynced() {
        db.writableDatabase.delete("sync_queue", "synced_flag = 1", null)
    }
}
