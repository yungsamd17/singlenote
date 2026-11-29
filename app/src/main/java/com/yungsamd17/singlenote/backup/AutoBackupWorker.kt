package com.yungsamd17.singlenote.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.yungsamd17.singlenote.SinglenoteApplication
import com.yungsamd17.singlenote.data.NotePreferences
import kotlinx.coroutines.flow.first

/** Performs one scheduled backup; WorkManager retries transient write failures. */
class AutoBackupWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SinglenoteApplication ?: return Result.failure()
        val manager =
            AutoBackupManager(
                applicationContext,
                NotePreferences.get(applicationContext),
                app.repository,
            )
        if (!manager.enabled.first()) return Result.success()
        return when (val outcome = manager.perform()) {
            is BackupOutcome.Success -> Result.success()
            // Disabled or no folder: the user may have turned it off after the
            // work was enqueued. Nothing to do, and no reason to retry.
            is BackupOutcome.Skipped -> Result.success()
            is BackupOutcome.Failed ->
                if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
