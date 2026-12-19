package com.yungsamd17.singlenote

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import com.yungsamd17.singlenote.data.AppDatabase
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.data.NoteRepository
import com.yungsamd17.singlenote.data.StartupNoteCache
import com.yungsamd17.singlenote.notify.LockScreenReceiver
import com.yungsamd17.singlenote.util.AppLanguage
import com.yungsamd17.singlenote.util.Diagnostics
import com.yungsamd17.singlenote.util.StrictModeHarness
import com.yungsamd17.singlenote.util.startupTrace
import com.yungsamd17.singlenote.widget.WidgetThemeWatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SinglenoteApplication : Application(), Configuration.Provider {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * WorkManager initializes on first use instead of in a startup provider,
     * so its database does not open on the main thread before this class runs.
     */
    override fun getWorkManagerConfiguration(): Configuration =
        Configuration.Builder().build()

    override fun attachBaseContext(base: Context) {
        // Debug builds only: log main-thread disk/network work and leaks
        // from the earliest point on, including ContentProvider startup.
        StrictModeHarness.install()
        // Runs before every ContentProvider, so the gap to app:create is the
        // provider/initializer cost that used to be invisible in the trace.
        startupTrace.mark("app:attach")
        super.attachBaseContext(AppLanguage.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        startupTrace.mark("app:create")
        // Records crashes and widget faults for the hidden diagnostics dialog.
        Diagnostics.install(this)
        // HyperOS drops the manifest receiver for screen/lock broadcasts, so
        // keep a live one too while this process is around.
        LockScreenReceiver.registerDynamically(this)
        // Re-render "system" theme widgets when day/night actually flips.
        WidgetThemeWatcher.register(this)
        // The first composed frame waits for the stored theme: start that
        // read now so the gate finds it cached instead of reading on the
        // frame that is already busy.
        appScope.launch {
            runCatching { NotePreferences.get(applicationContext).warmUp() }
                .onFailure { Diagnostics.failure("preferences", it) }
                .onSuccess { startupTrace.mark("prefs:warm") }
        }
        // Open the note database while the first screen inflates: the Keystore
        // unwrap, the SQLCipher load and the first query are the slow part of
        // the first note read, and they belong on the database executor.
        appScope.launch {
            runCatching {
                val database = AppDatabase.get(applicationContext)
                database.openHelper.writableDatabase
                startupTrace.mark("db:open")
                // Warm the exact read the editor makes first: the query plan
                // and the decrypted pages are ready before the UI asks, and
                // the result feeds the editor's first frame.
                StartupNoteCache.put(database.noteDao().getActive())
                startupTrace.mark("db:firstQuery")
                val open = startupTrace.duration("app:create", "db:open")
                val key = startupTrace.duration("db:key.start", "db:key")
                val query = startupTrace.duration("db:open", "db:firstQuery")
                Diagnostics.event(
                    "startup",
                    "database open ${open ?: "?"}ms (key ${key ?: "?"}ms, " +
                        "first query ${query ?: "?"}ms)",
                )
            }.onFailure { Diagnostics.failure("database", it) }
        }
    }

    val repository: NoteRepository by lazy {
        NoteRepository(AppDatabase.get(this).noteDao(), this)
    }
}
