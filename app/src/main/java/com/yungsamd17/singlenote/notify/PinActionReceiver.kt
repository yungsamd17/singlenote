package com.yungsamd17.singlenote.notify

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.yungsamd17.singlenote.data.NotePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Handles a user dismissing the pinned notification from the shade. The
 * post is deliberately not ongoing, so the swipe dismisses it on every
 * ROM (ongoing posts just spring back on some, e.g. ColorOS 13); that is
 * treated as an explicit unpin, so the note stays unpinned instead of the
 * notification respawning. The delete intent fires only on user dismissal,
 * never on a programmatic cancel, so this cannot unpin a note the user
 * never dismissed. Work runs on IO with goAsync held so the process
 * survives the write.
 */
class PinActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_UNPIN) return
        val pendingResult = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = NotePreferences.get(app)
                if (prefs.pinned.first()) prefs.setPinned(false)
                PinNotification.refresh(app)
            } catch (e: Exception) {
                // Never swallow silently: a dead unpin with no trace is
                // undebuggable, and logcat is the only witness when the app
                // itself was closed.
                Log.w(TAG, "unpinning dismissed note failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "PinActionReceiver"
        const val ACTION_UNPIN = "com.yungsamd17.singlenote.UNPIN_NOTE"

        private const val REQUEST_UNPIN = 1003

        fun dismissIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                REQUEST_UNPIN,
                Intent(context, PinActionReceiver::class.java).setAction(ACTION_UNPIN),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
