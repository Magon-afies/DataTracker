package com.crestpoint.datatracker.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Exports and restores local SQLite data to a JSON file on device storage. */
class LocalBackupManager(private val context: Context) {
    private val db = Db.get(context)

    fun defaultBackupFile(): File {
        val dir = context.getExternalFilesDir("backups") ?: File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "datatracker_local_backup.json")
    }

    fun exportToJson(targetFile: File = defaultBackupFile()): File {
        val root = JSONObject().apply {
            put("exported_at_ms", System.currentTimeMillis())
            put("daily_usage", dumpTable("daily_usage"))
            put("data_plans", dumpTable("data_plans"))
            put("plan_snapshots", dumpTable("plan_snapshots"))
            put("sync_queue", dumpTable("sync_queue"))
        }
        targetFile.parentFile?.mkdirs()
        targetFile.writeText(root.toString(2))
        return targetFile
    }

    fun restoreFromJson(sourceFile: File = defaultBackupFile()): Boolean {
        if (!sourceFile.exists()) return false
        val root = JSONObject(sourceFile.readText())
        val w = db.writableDatabase
        w.beginTransaction()
        try {
            restoreTable(w, "daily_usage", root.optJSONArray("daily_usage"), skipId = false)
            restoreTable(w, "data_plans", root.optJSONArray("data_plans"), skipId = true)
            restoreTable(w, "plan_snapshots", root.optJSONArray("plan_snapshots"), skipId = true)
            restoreTable(w, "sync_queue", root.optJSONArray("sync_queue"), skipId = true)
            w.setTransactionSuccessful()
            return true
        } finally {
            w.endTransaction()
        }
    }

    private fun dumpTable(table: String): JSONArray {
        val arr = JSONArray()
        db.readableDatabase.rawQuery("SELECT * FROM $table", null).use { c ->
            val cols = c.columnNames
            while (c.moveToNext()) {
                val obj = JSONObject()
                cols.forEachIndexed { idx, col ->
                    when (c.getType(idx)) {
                        android.database.Cursor.FIELD_TYPE_INTEGER -> obj.put(col, c.getLong(idx))
                        android.database.Cursor.FIELD_TYPE_FLOAT -> obj.put(col, c.getDouble(idx))
                        android.database.Cursor.FIELD_TYPE_STRING -> obj.put(col, c.getString(idx))
                        else -> obj.put(col, JSONObject.NULL)
                    }
                }
                arr.put(obj)
            }
        }
        return arr
    }

    private fun restoreTable(w: SQLiteDatabase, table: String, rows: JSONArray?, skipId: Boolean) {
        if (rows == null) return
        for (i in 0 until rows.length()) {
            val item = rows.optJSONObject(i) ?: continue
            val cv = ContentValues()
            val keys = item.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (skipId && key == "id") continue
                if (item.isNull(key)) {
                    cv.putNull(key)
                } else {
                    when (val v = item.get(key)) {
                        is Int -> cv.put(key, v)
                        is Long -> cv.put(key, v)
                        is Double -> cv.put(key, v)
                        is Boolean -> cv.put(key, if (v) 1 else 0)
                        else -> cv.put(key, v.toString())
                    }
                }
            }
            w.insertWithOnConflict(table, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }
}
