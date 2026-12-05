package com.crestpoint.datatracker.data

import kotlin.math.max

data class DepletionForecast(
    val usedBytes: Long,
    val remainingBytes: Long,
    val bytesPerHour: Double,
    val estimatedDepletionMs: Long?,
    val hoursRemaining: Double?,
    val willExpireBeforeExhaustion: Boolean,
    val estimatedNairaSpent: Double
)

object PlanDepletionPredictor {

    fun predict(
        sizeBytes: Long,
        usedBytes: Long,
        startMs: Long,
        expiryMs: Long,
        snapshots: List<PlanSnapshot>,
        priceNaira: Double = 0.0,
        nowMs: Long = System.currentTimeMillis()
    ): DepletionForecast {
        val safeUsed = max(0L, usedBytes)
        val remaining = max(0L, sizeBytes - safeUsed)
        val ordered = snapshots.sortedBy { it.capturedMs }

        val rateFromSnapshots = if (ordered.size >= 2) {
            val first = ordered.first()
            val last = ordered.last()
            val elapsedHours = (last.capturedMs - first.capturedMs) / 3_600_000.0
            val deltaBytes = last.usageBytes - first.usageBytes
            if (elapsedHours > 0.05 && deltaBytes > 0L) deltaBytes / elapsedHours else null
        } else {
            null
        }

        val elapsedSinceStartHours = max(0.25, (nowMs - startMs) / 3_600_000.0)
        val fallbackRate = safeUsed / elapsedSinceStartHours
        val bytesPerHour = max(0.0, rateFromSnapshots ?: fallbackRate)

        val hoursLeft = if (remaining == 0L) {
            0.0
        } else if (bytesPerHour > 0.0) {
            remaining / bytesPerHour
        } else {
            null
        }

        val etaMs = hoursLeft?.let { nowMs + (it * 3_600_000.0).toLong() }
        val expiresBeforeDepletion = etaMs != null && etaMs > expiryMs
        val usedRatio = if (sizeBytes > 0L) (safeUsed.toDouble() / sizeBytes.toDouble()).coerceIn(0.0, 1.0) else 0.0
        val nairaSpent = priceNaira * usedRatio

        return DepletionForecast(
            usedBytes = safeUsed,
            remainingBytes = remaining,
            bytesPerHour = bytesPerHour,
            estimatedDepletionMs = etaMs,
            hoursRemaining = hoursLeft,
            willExpireBeforeExhaustion = expiresBeforeDepletion,
            estimatedNairaSpent = nairaSpent
        )
    }
}
