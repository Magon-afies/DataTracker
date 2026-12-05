package com.crestpoint.datatracker.data

import java.util.concurrent.TimeUnit

data class LocalTip(
    val code: String,
    val title: String,
    val detail: String,
    val severity: Int // 1 = info, 2 = warning
)

object LocalInsightsEngine {

    fun generateTips(
        forecast: DepletionForecast,
        expiryMs: Long,
        pendingSyncCount: Int,
        lastBackupMs: Long?,
        nowMs: Long = System.currentTimeMillis()
    ): List<LocalTip> {
        val tips = ArrayList<LocalTip>()

        if (forecast.remainingBytes == 0L) {
            tips.add(
                LocalTip(
                    code = "PLAN_EXHAUSTED",
                    title = "Data bundle exhausted",
                    detail = "Remaining bytes hit zero. Top up or start a fresh plan cycle to resume accurate tracking.",
                    severity = 2
                )
            )
        } else if (!forecast.willExpireBeforeExhaustion && forecast.hoursRemaining != null && forecast.hoursRemaining <= 24.0) {
            val hrs = forecast.hoursRemaining.toInt().coerceAtLeast(1)
            tips.add(
                LocalTip(
                    code = "FAST_BURN_24H",
                    title = "High burn rate (~${hrs}h left)",
                    detail = "At current speed, your bundle may run out before expiry. Restrict heavy background apps.",
                    severity = 2
                )
            )
        } else if (forecast.willExpireBeforeExhaustion) {
            tips.add(
                LocalTip(
                    code = "PACE_SAFE",
                    title = "On track to outlast plan window",
                    detail = "Your current consumption pace is slower than the plan expiry window.",
                    severity = 1
                )
            )
        }

        if (forecast.estimatedNairaSpent > 0.0) {
            val formattedNaira = String.format("%.2f", forecast.estimatedNairaSpent)
            tips.add(
                LocalTip(
                    code = "NAIRA_PACE",
                    title = "Estimated Naira burn: ₦$formattedNaira",
                    detail = "Calculated proportionally from your plan price and bytes used so far.",
                    severity = 1
                )
            )
        }

        val daysSinceBackup = lastBackupMs?.let {
            TimeUnit.MILLISECONDS.toDays((nowMs - it).coerceAtLeast(0L))
        }
        if (daysSinceBackup == null || daysSinceBackup >= 7L) {
            tips.add(
                LocalTip(
                    code = "BACKUP_REMINDER",
                    title = "Export a local JSON backup",
                    detail = "Keep a local copy of your history, plans, and snapshots on device storage.",
                    severity = 1
                )
            )
        }

        if (pendingSyncCount > 0) {
            tips.add(
                LocalTip(
                    code = "QUEUE_READY",
                    title = "$pendingSyncCount local items queued",
                    detail = "Stored locally offline. Ready whenever you choose to connect cloud sync later.",
                    severity = 1
                )
            )
        }

        val msLeft = (expiryMs - nowMs).coerceAtLeast(0L)
        if (msLeft in 1L..TimeUnit.HOURS.toMillis(12) && forecast.remainingBytes > 0L) {
            tips.add(
                LocalTip(
                    code = "EXPIRING_SOON",
                    title = "Plan expiring within 12 hours",
                    detail = "Check remaining megabytes before the validity window closes.",
                    severity = 2
                )
            )
        }

        return tips
    }
}
