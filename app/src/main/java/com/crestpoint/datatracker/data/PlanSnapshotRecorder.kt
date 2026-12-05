package com.crestpoint.datatracker.data

import android.content.Context
import org.json.JSONObject

/** Records plan usage snapshots locally and optionally logs an offline queue entry. */
class PlanSnapshotRecorder(context: Context) {
    private val planStore = PlanStore(context)
    private val syncQueue = LocalSyncQueue(context)

    fun record(
        planId: Long,
        usageBytes: Long,
        trafficCounter: Long = -1L,
        enqueueOfflineEvent: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val safeUsage = usageBytes.coerceAtLeast(0L)
        planStore.saveSnapshot(planId = planId, usageBytes = safeUsage, trafficCounter = trafficCounter)

        if (enqueueOfflineEvent) {
            val payload = JSONObject().apply {
                put("plan_id", planId)
                put("usage_bytes", safeUsage)
                put("traffic_counter", trafficCounter)
                put("captured_ms", nowMs)
            }
            syncQueue.enqueue(
                entityType = "plan_snapshot",
                entityKey = "$planId:$nowMs",
                payload = payload,
                nowMs = nowMs
            )
        }
    }
}
