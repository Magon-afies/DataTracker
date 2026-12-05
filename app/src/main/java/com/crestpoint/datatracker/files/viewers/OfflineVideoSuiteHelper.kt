package com.crestpoint.datatracker.files.viewers

import android.content.Context
import kotlin.math.max

/**
 * Pure offline helpers for local video editing:
 * - Estimated output file size before exporting (helps avoid storage surprises)
 * - Quick caption starter templates (offline, no network)
 * - Preset listing combining built-in and user-saved presets
 */
object OfflineVideoSuiteHelper {

    val quickCaptions: List<String> = listOf(
        "Watch till the end",
        "Pro tip",
        "Before vs After",
        "Save data offline",
        "New update"
    )

    fun allPresets(context: Context): List<SavedVideoPreset> =
        VideoEditPresets.builtInPresets + VideoEditPresets.getCustomPresets(context)

    /**
     * Estimates exported MP4 size in bytes using output duration, target height, and speed.
     * Returns null when audio-only mode is selected.
     */
    fun estimateExportBytes(
        durationMs: Long,
        sourceWidth: Int,
        sourceHeight: Int,
        targetHeight: Int,
        speed: Float,
        audioOnly: Boolean
    ): Long? {
        if (audioOnly) return null
        val safeSpeed = speed.coerceAtLeast(0.25f)
        val effectiveSec = ((durationMs.coerceAtLeast(0L)) / safeSpeed) / 1000.0
        val outH = if (targetHeight > 0) targetHeight else max(240, sourceHeight)
        val outW = if (sourceHeight > 0 && sourceWidth > 0) {
            max(240, (outH.toDouble() * sourceWidth.toDouble() / sourceHeight.toDouble()).toInt())
        } else {
            max(240, (outH * 16) / 9)
        }
        val pixels = outW.toLong() * outH.toLong()
        // Conservative mobile H.264 + AAC estimate (~0.075 bits per pixel at 30fps + 128kbps audio)
        val videoBitsPerSec = pixels * 30.0 * 0.075
        val audioBitsPerSec = 128_000.0
        val totalBytes = ((videoBitsPerSec + audioBitsPerSec) / 8.0) * effectiveSec
        return max(0L, totalBytes.toLong())
    }

    fun formatEstimateLabel(bytes: Long?): String {
        if (bytes == null) return "Est. size: Audio M4A"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            "Est. export size: ~%.1f MB".format(mb)
        } else {
            val kb = max(1L, bytes / 1024L)
            "Est. export size: ~${kb} KB"
        }
    }
}
