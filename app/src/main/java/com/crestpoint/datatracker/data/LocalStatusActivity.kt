package com.crestpoint.datatracker.data

import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.DateFormat
import java.util.Date

class LocalStatusActivity : AppCompatActivity() {

    private lateinit var summaryView: TextView
    private lateinit var tipsView: TextView
    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val icon = ImageView(this).apply {
            setImageResource(SvgIcons.insights)
            layoutParams = LinearLayout.LayoutParams(72, 72)
        }

        val title = TextView(this).apply {
            text = "Local Data Insights & Backup"
            textSize = 20f
            setPadding(24, 0, 0, 0)
        }

        headerRow.addView(icon)
        headerRow.addView(title)
        root.addView(headerRow)

        summaryView = TextView(this).apply {
            setPadding(0, 28, 0, 16)
            textSize = 14f
        }
        root.addView(summaryView)

        tipsView = TextView(this).apply {
            setPadding(0, 0, 0, 24)
            textSize = 14f
        }
        root.addView(tipsView)

        val snapshotBtn = Button(this).apply {
            text = "Record Snapshot (Local + Queue)"
            setOnClickListener {
                val planStore = PlanStore(this@LocalStatusActivity)
                val activePlan = planStore.active()
                if (activePlan != null) {
                    val prev = planStore.latestSnapshot(activePlan.id)?.usageBytes ?: 0L
                    PlanSnapshotRecorder(this@LocalStatusActivity).record(
                        planId = activePlan.id,
                        usageBytes = prev + 10_485_760L,
                        trafficCounter = prev + 10_485_760L,
                        enqueueOfflineEvent = true
                    )
                    statusView.text = "Recorded +10 MB local snapshot & queued offline item."
                } else {
                    LocalSyncQueue(this@LocalStatusActivity).enqueue(
                        entityType = "check_in",
                        entityKey = "manual_${System.currentTimeMillis()}",
                        payload = org.json.JSONObject().put("note", "no_active_plan")
                    )
                    statusView.text = "No active plan; queued local check-in event."
                }
                refresh()
            }
        }
        root.addView(snapshotBtn)

        val backupBtn = Button(this).apply {
            text = "Export Local JSON Backup"
            setOnClickListener {
                val file = LocalBackupManager(this@LocalStatusActivity).exportToJson()
                statusView.text = "Exported backup to: ${file.absolutePath}"
                refresh()
            }
        }
        root.addView(backupBtn)

        val restoreBtn = Button(this).apply {
            text = "Restore Local JSON Backup"
            setOnClickListener {
                val ok = LocalBackupManager(this@LocalStatusActivity).restoreFromJson()
                statusView.text = if (ok) "Restored local SQLite data from JSON." else "No local backup file found."
                refresh()
            }
        }
        root.addView(restoreBtn)

        statusView = TextView(this).apply {
            setPadding(0, 20, 0, 0)
            textSize = 13f
        }
        root.addView(statusView)

        scroll.addView(root)
        setContentView(scroll)
        refresh()
    }

    private fun refresh() {
        val planStore = PlanStore(this)
        val syncQueue = LocalSyncQueue(this)
        val backupMgr = LocalBackupManager(this)
        val active = planStore.active()
        val pending = syncQueue.pendingCount()
        val backupFile = backupMgr.defaultBackupFile()
        val lastBackupMs = if (backupFile.exists()) backupFile.lastModified() else null

        if (active == null) {
            summaryView.text = "Active Plan: None\nOffline Sync Queue Pending: $pending"
            val tips = LocalInsightsEngine.generateTips(
                forecast = PlanDepletionPredictor.predict(0L, 0L, 0L, 0L, emptyList()),
                expiryMs = 0L,
                pendingSyncCount = pending,
                lastBackupMs = lastBackupMs
            )
            tipsView.text = tips.joinToString("\n\n") { "• ${it.title}: ${it.detail}" }
            return
        }

        val snaps = listOfNotNull(planStore.latestSnapshot(active.id))
        val usedBytes = snaps.lastOrNull()?.usageBytes ?: 0L
        val forecast = PlanDepletionPredictor.predict(
            sizeBytes = active.sizeBytes,
            usedBytes = usedBytes,
            startMs = active.startMs,
            expiryMs = active.expiryMs,
            snapshots = snaps,
            priceNaira = active.priceNaira
        )

        val etaText = forecast.estimatedDepletionMs?.let {
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
        } ?: "Calculating..."

        summaryView.text = buildString {
            appendLine("Carrier: ${active.carrier}")
            appendLine("Used: ${forecast.usedBytes / (1024 * 1024)} MB / ${active.sizeBytes / (1024 * 1024)} MB")
            appendLine("Estimated Depletion: $etaText")
            appendLine("Offline Queue Pending: $pending (Local only, Supabase off)")
        }

        val tips = LocalInsightsEngine.generateTips(
            forecast = forecast,
            expiryMs = active.expiryMs,
            pendingSyncCount = pending,
            lastBackupMs = lastBackupMs
        )
        tipsView.text = if (tips.isEmpty()) {
            "No local warnings right now."
        } else {
            tips.joinToString("\n\n") { "• ${it.title}: ${it.detail}" }
        }
    }
}
