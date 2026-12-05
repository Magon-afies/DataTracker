package com.crestpoint.datatracker.files.viewers

import android.content.Context
import org.json.JSONObject

data class SavedVideoPreset(
    val name: String,
    val filter: Int,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val speed: Float,
    val volume: Float,
    val resH: Int
) {
    fun toJson(): String = JSONObject().apply {
        put("name", name)
        put("filter", filter)
        put("brightness", brightness.toDouble())
        put("contrast", contrast.toDouble())
        put("saturation", saturation.toDouble())
        put("speed", speed.toDouble())
        put("volume", volume.toDouble())
        put("resH", resH)
    }.toString()

    companion object {
        fun fromJson(raw: String): SavedVideoPreset? = try {
            val o = JSONObject(raw)
            SavedVideoPreset(
                name = o.optString("name", "Custom"),
                filter = o.optInt("filter", 0),
                brightness = o.optDouble("brightness", 0.0).toFloat(),
                contrast = o.optDouble("contrast", 0.0).toFloat(),
                saturation = o.optDouble("saturation", 0.0).toFloat(),
                speed = o.optDouble("speed", 1.0).toFloat(),
                volume = o.optDouble("volume", 1.0).toFloat(),
                resH = o.optInt("resH", 0)
            )
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Offline-first video grading/export presets stored locally in SharedPreferences.
 * Zero network or Supabase calls.
 */
object VideoEditPresets {
    private const val PREFS_NAME = "datatracker_video_presets_local"
    private const val KEY_LAST = "last_preset_json"
    private const val KEY_CUSTOM = "custom_presets_json"

    val builtInPresets: List<SavedVideoPreset> = listOf(
        SavedVideoPreset(
            name = "Creator Crisp (720p)",
            filter = 5,
            brightness = 0.04f,
            contrast = 0.14f,
            saturation = 18f,
            speed = 1.0f,
            volume = 1.15f,
            resH = 720
        ),
        SavedVideoPreset(
            name = "Warm Story (720p)",
            filter = 3,
            brightness = 0.05f,
            contrast = 0.08f,
            saturation = 12f,
            speed = 1.0f,
            volume = 1.0f,
            resH = 720
        ),
        SavedVideoPreset(
            name = "Data Saver Reel (480p)",
            filter = 0,
            brightness = 0.02f,
            contrast = 0.06f,
            saturation = 8f,
            speed = 1.0f,
            volume = 1.1f,
            resH = 480
        ),
        SavedVideoPreset(
            name = "Fast Recap (1.5x)",
            filter = 8,
            brightness = 0.03f,
            contrast = 0.10f,
            saturation = 10f,
            speed = 1.5f,
            volume = 1.0f,
            resH = 720
        )
    )

    fun saveLastUsed(ctx: Context, preset: SavedVideoPreset) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST, preset.toJson())
            .apply()
    }

    fun getLastUsed(ctx: Context): SavedVideoPreset? {
        val raw = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST, null) ?: return null
        return SavedVideoPreset.fromJson(raw)
    }

    fun saveCustomPreset(ctx: Context, preset: SavedVideoPreset) {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = try {
            org.json.JSONArray(prefs.getString(KEY_CUSTOM, "[]"))
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        arr.put(preset.toJson())
        prefs.edit().putString(KEY_CUSTOM, arr.toString()).apply()
    }

    fun getCustomPresets(ctx: Context): List<SavedVideoPreset> {
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = try {
            org.json.JSONArray(prefs.getString(KEY_CUSTOM, "[]"))
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        val out = ArrayList<SavedVideoPreset>()
        for (i in 0 until arr.length()) {
            val item = arr.optString(i, null) ?: continue
            SavedVideoPreset.fromJson(item)?.let { out.add(it) }
        }
        return out
    }
}
