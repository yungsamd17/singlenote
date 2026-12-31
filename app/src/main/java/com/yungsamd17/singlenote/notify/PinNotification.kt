package com.yungsamd17.singlenote.notify

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.yungsamd17.singlenote.MainActivity
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.data.AppDatabase
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.util.ActionSecurity
import com.yungsamd17.singlenote.util.Diagnostics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object PinNotification {

    // Internal so the channel migration can be tested.
    internal const val CHANNEL_ID = "pinned_note_v5"
    internal const val LEGACY_CHANNEL_ID = "pinned_note"
    internal const val LEGACY_CHANNEL_ID_V2 = "pinned_note_v2"
    internal const val LEGACY_CHANNEL_ID_V3 = "pinned_note_v3"
    internal const val LEGACY_CHANNEL_ID_V4 = "pinned_note_v4"
    internal const val NOTIFICATION_ID = 1
    private const val REQUEST_OPEN_APP = 2
    private const val REQUEST_QUICK_CAPTURE = 3

    private data class NoteIntents(
        val open: PendingIntent,
        val openAction: PendingIntent,
        val quickCapture: PendingIntent,
        val edit: PendingIntent?,
    )

    // The last posted content, cached so a lock event can re-post the concealed
    // version synchronously. Without this, reading DataStore + Room takes long
    // enough (hundreds of ms on HyperOS) that the full note is visible on the
    // lock screen for a moment before the async refresh catches up.
    @Volatile private var cachedContent: PinnedNotificationContent? = null
    @Volatile private var cachedIntents: NoteIntents? = null
    // Either privacy option can require a synchronous conceal on screen off.
    @Volatile private var cachedHideUntilUnlocked: Boolean = false
    @Volatile private var cachedHideOnLockscreen: Boolean = false
    // Channel ids are immutable and its legacy cleanup is a one-time job:
    // refresh runs on every resume and lock event, so don't redo the binder
    // calls each time.
    @Volatile private var channelEnsured: Boolean = false

    // Starts concealed: a notification posted before any unlock evidence must
    // never carry the note. Only USER_PRESENT or an unlocked resume flips it.
    @Volatile private var noteRevealed: Boolean = false

    // The app being on screen, unlocked, is itself proof the user can see the
    // note — e.g. pinning it right after a stale background conceal.
    @Volatile private var appInForeground: Boolean = false

    // Refreshes arrive from the activity, broadcasts, the service and the lock
    // screen at the same time (e.g. the permission result broadcast racing the
    // activity resume). Serialize them so a refresh that read pinned=false
    // cannot clear/stop a service another refresh just posted/started.
    private val refreshMutex = Mutex()

    fun setAppInForeground(value: Boolean) {
        appInForeground = value
        if (value) noteRevealed = true
    }

    /** The last notification built, used as the foreground service notification. */
    @Volatile var lastNotification: Notification? = null
        private set

    /** Positive unlock signal: later refreshes may show the note again. */
    fun markRevealed() {
        noteRevealed = true
    }

    /** Any screen/lock event: hide immediately and keep hiding until unlocked. */
    fun markConcealed(context: Context) {
        noteRevealed = false
        concealNow(context)
    }

    fun ensureChannel(context: Context) {
        if (channelEnsured) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        // Channels are immutable once created: the old LOW-importance
        // channels never surfaced on the lock screen (and the first two
        // exposed full note text), so the DEFAULT-importance channel below
        // gets a new id and the legacy ones are removed (their settings
        // would otherwise stick forever).
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID_V2)
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID_V3)
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID_V4)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_pinned_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_pinned_description)
                setShowBadge(false)
                // The pinned note doesn't need to make a sound when the
                // notification is (re)posted. Channels are immutable, so the
                // new id above drops the older channel's sound setting.
                setSound(null, null)
                // Channel default hides content on the lock screen; the
                // notification below stays PRIVATE unless the user opts
                // in via Settings.
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }
            manager.createNotificationChannel(channel)
        }
        channelEnsured = true
    }

    /**
     * Test hook: the per-process channel flag outlives a Robolectric context,
     * so each test starts with a fresh one.
     */
    internal fun resetChannelCacheForTests() {
        channelEnsured = false
    }

    /**
     * @param forceConcealed set by [LockScreenReceiver] on both screen off and
     * screen on: neither event is proof the user is past the lock screen, so
     * the note stays hidden until USER_PRESENT arrives.
     */
    suspend fun refresh(context: Context, forceConcealed: Boolean = false) {
        refreshMutex.withLock { refreshLocked(context, forceConcealed) }
    }

    private suspend fun refreshLocked(context: Context, forceConcealed: Boolean) {
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        val prefs = NotePreferences.get(context)

        val notificationsEnabled = prefs.notificationsEnabled.first()
        val pinned = prefs.pinned.first()
        fun clearPosted() {
            manager.cancel(NOTIFICATION_ID)
            cachedContent = null
            cachedIntents = null
            lastNotification = null
            PinnedNoteService.stop(context)
        }
        // Nothing to pin: stop before the remaining preference reads and,
        // more importantly, before the database. This runs on every resume,
        // and its first note read must not compete with the editor's.
        if (!notificationsEnabled || !pinned) {
            clearPosted()
            return
        }
        val lockscreenVisible = prefs.lockscreenVisible.first()
        val hideOnLockscreen = prefs.hideOnLockscreen.first()
        val titleFirstLine = prefs.notificationTitleFirstLine.first()
        val note = AppDatabase.get(context).noteDao().getActive()

        if (note == null || note.content.isBlank()) {
            clearPosted()
            return
        }
        if (!manager.areNotificationsEnabled()) return

        // Both app-entry intents carry a flag so the activity returns to the
        // note screen instead of whatever page was left in the back stack.
        // The inline-reply PendingIntents carry the per-install action token
        // (verified by NotificationReplyReceiver); the open ones target the
        // app's own activity and need none. They stay cached until cleared.
        val intents = cachedIntents ?: NoteIntents(
            open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPEN_FROM_NOTIFICATION, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ),
            openAction = PendingIntent.getActivity(
                context,
                REQUEST_OPEN_APP,
                Intent(context, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPEN_FROM_NOTIFICATION, true),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            ),
            // New note from the shade: same inline input as Edit, but starts
            // a fresh note (the current note is archived, never deleted; a
            // pinned note keeps its pin). No setting; always shown.
            quickCapture =
                NotificationReplyReceiver.replyIntent(
                    context,
                    NotePreferences.EDIT_ACTION_NEW_NOTE,
                    NotificationReplyReceiver.REQUEST_NEW_NOTE_REPLY,
                ),
            // Inline reply: the text goes straight to a background receiver,
            // which edits the note without bringing the app to the foreground.
            // Gated by the same token as the other notification actions.
            edit = NotificationReplyReceiver.replyIntent(context, NotePreferences.EDIT_ACTION_ADD_TO_NOTE),
        ).also { cachedIntents = it }
        val openIntent = intents.open
        val openAction = intents.openAction
        val quickCaptureAction = intents.quickCapture
        val editAction = intents.edit

        // The title/body and lock-screen rules live in
        // PinnedNotificationContent.kt so they can be tested on the JVM. The
        // reveal flag is only set by a positive unlock signal; the keyguard
        // API is logged for diagnosis but never trusted to reveal the note.
        val keyguardLocked = context.getSystemService(KeyguardManager::class.java)
            ?.isKeyguardLocked ?: false
        val foreground = appInForeground && !keyguardLocked
        // A background conceal queued before the app came back must not land
        // after a foreground refresh and leave the placeholder showing.
        val staleBackgroundConceal = forceConcealed && foreground
        val effectiveForceConcealed = forceConcealed && !staleBackgroundConceal
        val content = pinnedNotificationContent(
            note = note,
            notificationsEnabled = notificationsEnabled,
            pinned = pinned,
            titleFirstLine = titleFirstLine,
            lockscreenVisible = lockscreenVisible,
            hideOnLockscreen = hideOnLockscreen,
            noteRevealed = noteRevealed || foreground,
            forceConcealed = effectiveForceConcealed,
            defaultTitle = context.getString(R.string.notification_pinned_title),
            hiddenBody = context.getString(R.string.notification_hidden_body),
        ) ?: return

        cachedContent = content
        cachedHideUntilUnlocked = !lockscreenVisible
        cachedHideOnLockscreen = hideOnLockscreen

        Diagnostics.event(
            "pin",
            "refresh lockVisible=$lockscreenVisible keyguard=$keyguardLocked revealed=$noteRevealed " +
                "forceConcealed=$forceConcealed concealed=${content.body == context.getString(R.string.notification_hidden_body)}"
        )

        // A generic public version is attached to every post. On a secure
        // lock screen Android shows this instead of the full notification,
        // so the note (and its first-line title) cannot leak there even in
        // the instant before the keyguard receiver re-posts the concealed
        // version.
        val publicNotification = buildNotification(
            context = context,
            title = content.publicTitle,
            body = content.publicBody,
            visibility = NotificationCompat.VISIBILITY_PRIVATE,
            openIntent = openIntent,
            openAction = openAction,
            quickCaptureAction = quickCaptureAction,
            editAction = editAction,
            // The public version is what a lock screen renders: no buttons
            // or big text there, so neither an action nor a cached expanded
            // row can reveal the note from the lock screen.
            includeActions = false,
            expanded = false,
            hidePublicVersion = content.hidePublicVersion,
        )
        val concealedNow = content.body == context.getString(R.string.notification_hidden_body)
        val notification = buildNotification(
            context = context,
            title = content.title,
            body = content.body,
            visibility = content.visibility,
            openIntent = openIntent,
            openAction = openAction,
            quickCaptureAction = quickCaptureAction,
            editAction = if (concealedNow) null else editAction,
            publicVersion = publicNotification,
            includeActions = !concealedNow,
            expanded = !concealedNow,
            hidePublicVersion = content.hidePublicVersion,
        )

        lastNotification = notification
        try {
            manager.notify(NOTIFICATION_ID, notification)
            PinnedNoteService.updateNotification(notification)
        } catch (_: SecurityException) {
        }
        // One owner for the service lifecycle: only a foreground (unlocked)
        // refresh starts it, after the notification is actually posted. The
        // service itself tolerates a stop racing an in-flight start.
        if (foreground) PinnedNoteService.start(context)
    }

    /**
     * Re-posts the concealed version immediately, without any disk reads.
     *
     * Called synchronously from the activity lifecycle and from the receiver
     * before their async work starts, so the full note is never left posted
     * while the lock screen comes up. Only the cached generic fields are used:
     * no part of the note text is present in this notification, not even in
     * its public version or its expanded style.
     */
    fun concealNow(context: Context) {
        val content = cachedContent ?: return
        val intents = cachedIntents ?: return
        if (!cachedHideUntilUnlocked && !cachedHideOnLockscreen) return
        val app = context.applicationContext
        // With "Hide note on lock screen" the whole post is secret: even the
        // generic placeholder must not appear on the lock screen.
        val visibility =
            if (cachedHideOnLockscreen) NotificationCompat.VISIBILITY_SECRET
            else NotificationCompat.VISIBILITY_PRIVATE
        try {
            val publicNotification = buildNotification(
                context = app,
                title = content.publicTitle,
                body = content.publicBody,
                visibility = NotificationCompat.VISIBILITY_PRIVATE,
                openIntent = intents.open,
                openAction = intents.openAction,
                quickCaptureAction = intents.quickCapture,
                editAction = null,
                includeActions = false,
                expanded = false,
                hidePublicVersion = cachedHideOnLockscreen,
            )
            val hidden = buildNotification(
                context = app,
                title = content.publicTitle,
                body = content.publicBody,
                visibility = visibility,
                openIntent = intents.open,
                openAction = intents.openAction,
                quickCaptureAction = intents.quickCapture,
                editAction = null,
                publicVersion = publicNotification,
                includeActions = false,
                expanded = false,
                hidePublicVersion = cachedHideOnLockscreen,
            )
            NotificationManagerCompat.from(app).notify(NOTIFICATION_ID, hidden)
            PinnedNoteService.updateNotification(hidden)
            Diagnostics.event("pin", "concealNow applied")
        } catch (_: SecurityException) {
        }
    }

    private fun buildNotification(
        context: Context,
        title: String,
        body: String,
        visibility: Int,
        openIntent: PendingIntent,
        openAction: PendingIntent,
        quickCaptureAction: PendingIntent,
        editAction: PendingIntent? = null,
        publicVersion: Notification? = null,
        includeActions: Boolean = true,
        expanded: Boolean = true,
        hidePublicVersion: Boolean = false,
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(visibility)
            // Deliberately not ongoing: an ongoing notification cannot be
            // swiped away on ROMs that honour the flag in the shade
            // (ColorOS 13 springs it straight back), so the swipe-to-unpin
            // gesture would never fire its delete intent there. Without the
            // flag the swipe dismisses the post on every ROM and the delete
            // intent below unpins the note, which also stops the foreground
            // service. The title, visibility and public version are
            // unchanged, so the note stays pinned on the lock screen and in
            // the shade exactly as before until the user dismisses it.
            .setOngoing(false)
            .setOnlyAlertOnce(true)
            // Swiping away is a deliberate unpin, not a glitch to undo: the
            // pin stays off until the user pins the note again.
            .setDeleteIntent(PinActionReceiver.dismissIntent(context))
            .setShowWhen(false)
            .setContentIntent(openIntent)
        // A concealed post intentionally has no big text: some OEM lock
        // screens keep the previous expanded row in their render cache, and
        // leaving a style out gives them nothing stale to paint on wake.
        if (expanded) builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        if (includeActions) {
            // Both actions open the app on purpose: buttons that need
            // background work go dead on restrictive ROMs once the app is
            // closed, but an explicit open always works (user-initiated
            // activity start). They are omitted from concealed posts so
            // nobody can archive the note from the lock screen.
            builder.addAction(
                R.drawable.ic_notification,
                context.getString(R.string.notification_action_open),
                openAction
            )
            val newNoteInput =
                RemoteInput.Builder(NotificationReplyReceiver.KEY_TEXT_REPLY)
                    .setLabel(context.getString(R.string.notification_edit_reply_label))
                    .build()
            builder.addAction(
                NotificationCompat.Action.Builder(
                    R.drawable.ic_new_note,
                    context.getString(R.string.notification_action_new_note),
                    quickCaptureAction
                )
                    .addRemoteInput(newNoteInput)
                    .setAllowGeneratedReplies(true)
                    .build()
            )
            if (editAction != null) {
                val replyInput =
                    RemoteInput.Builder(NotificationReplyReceiver.KEY_TEXT_REPLY)
                        .setLabel(context.getString(R.string.notification_edit_reply_label))
                        .build()
                builder.addAction(
                    NotificationCompat.Action.Builder(
                        android.R.drawable.ic_menu_edit,
                        context.getString(R.string.notification_action_edit),
                        editAction
                    )
                        .addRemoteInput(replyInput)
                        .setAllowGeneratedReplies(true)
                        .build()
                )
            }
        }
        // A SECRET post with a public version would still show that public
        // version on a secure lock screen — exactly what this option hides.
        if (publicVersion != null && !hidePublicVersion) builder.setPublicVersion(publicVersion)
        return builder.build()
    }
}
