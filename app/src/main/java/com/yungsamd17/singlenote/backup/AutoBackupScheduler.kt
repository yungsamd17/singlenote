package com.yungsamd17.singlenote.backup

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.yungsamd17.singlenote.util.autoBackupIntervalMinutes
import java.util.concurrent.TimeUnit

/** Owns the WorkManager jobs so settings changes and the worker agree on names. */
object AutoBackupScheduler {
    const val WORK_NAME = "singlenote_auto_backup"

    /**
     * [force] is used for user-driven changes (replace the pending schedule);
     * startup only ensures work exists and keeps its current timer.
     */
    fun configure(
        context: Context,
        frequency: String,
        enabled: Boolean,
        customValue: Int,
        customUnit: String,
        force: Boolean = false,
    ) {
        val manager = WorkManager.getInstance(context)
        val minutes =
            if (enabled) autoBackupIntervalMinutes(frequency, customValue, customUnit) else null
        if (minutes == null) {
            manager.cancelUniqueWork(WORK_NAME)
            return
        }
        // A flex window keeps WorkManager from waking the phone at an exact
        // second while still landing within the chosen interval.
        val flex = minOf(minutes / 4L, 360L).coerceAtLeast(15L)
        val request =
            PeriodicWorkRequestBuilder<AutoBackupWorker>(
                minutes,
                TimeUnit.MINUTES,
                flex,
                TimeUnit.MINUTES,
            ).setConstraints(Constraints.Builder().build()).build()
        val policy =
            if (force) ExistingPeriodicWorkPolicy.REPLACE else ExistingPeriodicWorkPolicy.KEEP
        manager.enqueueUniquePeriodicWork(WORK_NAME, policy, request)
    }
}
