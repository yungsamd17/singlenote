package com.yungsamd17.singlenote.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.service.quicksettings.TileService
import android.util.Log
import com.yungsamd17.singlenote.data.ACTION_NOTE_UPDATED
import com.yungsamd17.singlenote.notify.PinNotification
import com.yungsamd17.singlenote.tile.NoteTileService
import com.yungsamd17.singlenote.util.Diagnostics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NoteChangedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_NOTE_UPDATED) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        // Room and RemoteViews rendering are blocking IO: Default would starve
        // compute work, and the silent catch-all made dead updates undebuggable.
        // The process-wide supervised scope tracks every in-flight broadcast.
        scope.launch {
            try {
                refreshSinglenoteWidgets(appContext)
                PinNotification.refresh(appContext)
                TileService.requestListeningState(appContext, NoteTileService.componentName(appContext))
            } catch (e: Exception) {
                Diagnostics.failure("widget", e)
                Log.e(TAG, "handling note update failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "NoteChangedReceiver"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
