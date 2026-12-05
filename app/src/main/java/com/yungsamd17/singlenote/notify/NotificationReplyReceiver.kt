package com.yungsamd17.singlenote.notify

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.RemoteInput
import com.yungsamd17.singlenote.SinglenoteApplication
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.util.ActionSecurity
import com.yungsamd17.singlenote.util.MAX_NOTE_LENGTH
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Handles the pinned notification's inline reply. Android delivers the text
 * straight to this receiver, so the note is edited in the background and the
 * app never comes to the foreground — the user stays in whatever app they
 * were in. [goAsync] keeps the process alive while Room is written.
 */
class NotificationReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REPLY) return
        val pendingResult = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!ActionSecurity.valid(app, intent.getStringExtra(ActionSecurity.EXTRA_TOKEN))) {
                    return@launch
                }
                val reply = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(KEY_TEXT_REPLY)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                if (reply.isEmpty()) return@launch

                val mode = intent.getStringExtra(EXTRA_MODE) ?: NotePreferences.EDIT_ACTION_NEW_NOTE
                val repository = (app as SinglenoteApplication).repository
                when (mode) {
                    NotePreferences.EDIT_ACTION_NEW_NOTE -> {
                        // The note on screen is archived, never deleted, and a
                        // pinned note keeps its pin on the new note. An empty
                        // note has nothing worth keeping, so it is replaced
                        // instead of filling the archive with a blank entry.
                        val wasPinned = NotePreferences.get(app).pinned.first()
                        val current = repository.getActive()
                        if (!current?.content.isNullOrBlank()) {
                            repository.archiveActive()
                        }
                        repository.saveActive(reply.take(MAX_REPLY_LENGTH))
                        if (wasPinned) repository.setPinned(true)
                    }
                    else -> {
                        val current = repository.getActive()?.content.orEmpty()
                        val updated =
                            if (current.isBlank()) reply else "$current\n$reply"
                        repository.saveActive(updated.take(MAX_REPLY_LENGTH))
                    }
                }
                PinNotification.refresh(app)
            } catch (e: Exception) {
                Log.w(TAG, "editing the note from the notification failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "NotificationReplyReceiver"
        private const val MAX_REPLY_LENGTH = MAX_NOTE_LENGTH
        const val ACTION_REPLY = "com.yungsamd17.singlenote.REPLY_TO_NOTE"
        const val KEY_TEXT_REPLY = "notification_reply"
        const val EXTRA_MODE = "notification_edit_mode"
        private const val REQUEST_REPLY = 1004
        const val REQUEST_NEW_NOTE_REPLY = 1005

        fun replyIntent(context: Context, mode: String, requestCode: Int = REQUEST_REPLY): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                // Distinct request codes: New note and Edit must NOT share a
                // PendingIntent, or FLAG_UPDATE_CURRENT lets the last-built
                // one overwrite EXTRA_MODE and both actions behave alike.
                requestCode,
                Intent(context, NotificationReplyReceiver::class.java)
                    .setAction(ACTION_REPLY)
                    .putExtra(EXTRA_MODE, mode)
                    .putExtra(ActionSecurity.EXTRA_TOKEN, ActionSecurity.token(context)),
                // System UI fills in the RemoteInput result, so this one must
                // be mutable (the other notification actions stay immutable).
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
    }
}
