# Architecture and persistence

Singlenote is a native Kotlin/Compose Android app with one active note, an archive,
and three ways to surface the active note outside the editor. It supports Android
10+ (API 29), compiles/targets API 36, and uses JVM 17. Dependencies are pinned in
`gradle/libs.versions.toml`; follow the existing stack when changing one area.

## Entry points and navigation

`SinglenoteApplication` owns the shared repository. `MainActivity` applies the
persisted theme and bundled app font, coordinates locale transitions, and hosts
Navigation Compose. Note/archive/settings ViewModels are activity-scoped so
pending saves and undo work survive in-app navigation.

The settings routes are `settings`, `settings/appearance`, `settings/typography`,
`settings/language`, `settings/notifications`, `settings/updates`,
`settings/backup`, `settings/widget`, and `settings/about`. The editor,
archive and legal screens (`terms`, `privacy`, `license` and `license/{id}`)
retain their own routes. Widget actions arrive through
validated intents and return to the note screen.

Windows 600 dp and wider use large-screen layouts: the editor and long-form
pages sit in a readable column, the archive is list-detail, and Settings
uses a hub-plus-detail pair from 840 dp. Compact windows keep the phone
layouts. Landscape onboarding on those large screens uses two columns.
`MainActivity` handles orientation, fold and resize in place so
the note being edited survives those changes.

On a fresh install, `MainActivity` opens on the first-launch onboarding screen
as its navigation start destination. Actions that start the app from outside
(widget, tile, notification, share sheet or launcher shortcut) bypass it and
open on the note screen instead.

Every cold start first shows the platform splash
(`Theme.Singlenote.Starting`, installed before `super.onCreate`) with the
logo glyph on the themed launch background — visible from the first
instant on every launch. Once loading is done and the editor's first
frame is drawn, a plain non-onboarding launch fades the splash view out
over the editor (~190ms with a decelerate interpolator, the logo swelling
very slightly to ~1.03×; no Compose overlay and no extra hold — the
provider is removed when the fade ends or is cancelled). The onboarding
handover, external launches and reduced-motion launches remove it
instantly instead, so the Compose logo takes over without double-fading.
Only a plain first launch heading for
onboarding holds it (`FirstLaunchSplash`, process-wide so a recreation
neither restarts the clock nor replays a finished reveal): held until
onboarding is ready and at least 900ms have passed, then the Compose logo
inside `OnboardingScreen` — starting at splash size at the window
center — shrinks and moves up into its permanent position, the brand
mark at the top of the welcome page (an ~84dp glyph in a 128dp
accent-tinted rounded square, above the Singlenote wordmark,
“One note. Nothing else.” tagline and welcome body), over a temporary
splash-background panel behind the icon that fades out as it lands, over
500ms as the page elements fade/rise in with a stagger, the screen
underneath staying invisible and untappable until it lands. A reduced-motion first launch
skips the Compose reveal entirely.

## Note data flow

```text
Compose screen → ViewModel → NoteStore / ArchiveStore → NoteRepository → NoteDao → Room
                                                   ↘ PreferencesStore → NotePreferences → DataStore
                                                   ↘ ACTION_NOTE_UPDATED → widget / tile / notification
```

`Note.kt` is the Room entity, including nullable `editedAt` and `archivedAt` timestamps. `NoteDao.kt` owns queries and transactional active /
archive operations. `AppDatabase` in `NotesDatabase.kt` registers schema migrations.
The unique active-slot index protects the one-active-note invariant. A repository
mutex serializes compound note mutations; DAO transactions handle their database
boundaries. Schema version 3 added archive and edit timestamps (existing archived
notes use the previous `updatedAt` as their archive time and start with no edit
time); version 4 adds the `(state, updatedAt)` index that serves both hot reads.
Update schema/migrations and tests together when data changes.

`exportSchema` is on: every version bump writes `app/schemas/<database>/<version>.json`,
and the generated file is committed. `MigrationTest` rebuilds the pre-export v1/v2
schemas by hand, runs the production migrations through a real SQLite open helper
and diffs the result against a freshly created database, so a migration cannot
silently drift from the entity. `NoteDaoTest` runs the DAO against SQLite, including
the unique active-slot guard.

`NoteViewModel` updates editor state immediately, debounce-saves after 500 ms,
and flushes on lifecycle stop. It also watches the active-note row, so a write
from another writer (the notification's inline reply) reaches a resumed editor:
the row's content is compared with the content the ViewModel last wrote or read,
so its own echo is ignored while a real outside change is adopted, with
unsaved keystrokes kept and the outside addition carried over. A row that is
older than the one already handled is a late snapshot from Room's flow and is
dropped, so it can never replace what is on screen. Stored notes
remain intact when changing font or
size. Repository content-change broadcasts are throttled with a trailing update;
archive, restore, delete and other explicit mutations notify immediately. Avoid
adding a second writer or bypassing repository invalidation. Full-backup restores
are the one bulk writer: `BackupRepository` implements `BackupStore` on top of the
same repository/preferences/widget store, flushes the pending editor save first,
and writes notes through `NoteDao.replaceAllNotes` inside one transaction. A
broadcast after the restore repaints the widget, tile and notification.

Swap and Replace capture an `ArchiveRestoreUndo` snapshot inside the same Room
transaction as the state change. The main ViewModel owns the undo snackbar and
flushes incoming-note edits before reversing it. Archive and delete Undo writes
also run through the editor's persistence mutex, so a pending flush finishes
before the restored note is written. The transaction refuses to overwrite a
different active note. Delayed archive deletions re-check row state, and a
clear-archive job clears pending state only while it is still the current job,
so a cancelled cleanup cannot wipe a newer clear or delete recovered notes.
These snapshots are in memory, like the existing editor undo state; they are not
a durable history or a database schema change.

## Preferences and locale

`PreferencesStore` abstracts DataStore and `NoteStore` exposes settings to
ViewModels. Theme, accent, app font, note font type, line spacing, text size, archive sort/order, notification/lock-screen switches,
dynamic colors, AMOLED, app font, launcher icon choice and the onboarding
completion flag use `NotePreferences`.
Settings ViewModels generally expose flows with `SharingStarted.WhileSubscribed(5000)`;
the editor observes text size eagerly so changes are ready when returning from Settings.
Preserve existing keys and stored values when changing their presentation.
`NotePreferences.snapshot()` / `restore()` read and replace the raw DataStore keys
for backups; `WidgetStyleStore.snapshot()` / `restore()` do the same for the
`widget_styles` SharedPreferences (per-widget entries plus `remembered`). App
language is backed up separately from `AppLanguage`. The per-install action token
and diagnostics logs are never exported. The onboarding flag is install state,
so it stays out of backups and a restore keeps the local value.

Restored language tags are applied immediately on Android 13+; on Android 10–12
the tag is stored and applied on the next launch, because a restore runs on the
application context with no activity to reconfigure.

At process start the settings file is warmed on IO and the first frame waits on
one `StartupAppearance` snapshot (`NotePreferences.startupAppearance`), so the
no-flash theme gate never pays for a cold disk read. Auto-backup compares a
stored schedule fingerprint before touching WorkManager, which is initialized
on demand rather than by a startup provider. Launch update checks and successful
manual checks in Updates share the 24-hour `update_check_at` cooldown in
`maintenance` SharedPreferences; a failed fetch does not stamp it, so it stays
retryable on the next launch.

Debug builds additionally install `StrictModeHarness` from
`SinglenoteApplication.attachBaseContext`, before any ContentProvider: thread
and VM policies with `penaltyLog` only, so main-thread disk/network work, slow
calls and leaked resources show up in logcat. Release builds return before
touching the policy.

Language is separate: `AppLanguage` uses Android per-app locales on Android 13+
and SharedPreferences plus a context/resource override on Android 10–12. An empty
tag follows the system. The activity handles locale/layout-direction changes in
place and crossfades a snapshot over the themed window. New languages normally
need resources, one list entry, and a locale-config entry; see
[TRANSLATE-APP.md](TRANSLATE-APP.md).

Launcher icon variants are packaged adaptive icons selected through activity
aliases. `AppIcon` enables the destination alias before disabling the others with
`DONT_KILL_APP`. After a user selection changes the active alias, the activity
closes its task so the user can reopen it from the launcher. Preset icons use
packaged colors; the dynamic icon uses an Android 12+ system wallpaper accent.
Launcher caching and monochrome themed icons remain under launcher control.

## External note surfaces

- `widget/`: direct RemoteViews app widget (`WidgetRenderer` renders static or
  list-backed views, `SinglenoteWidgetService` serves the long-note row),
  per-widget configuration in `WidgetStyleStore`, and update receivers. Short
  notes render under a single clickable root; long notes use a single-row
  `ListView` whose root and note TextView carry fill-in intents so a tap opens
  the action while a drag scrolls. A launcher controls outer size. The store
  keeps the settings of every widget and the settings changed last, so a widget
  that is added again starts with them. In-app customization and the system
  configuration screen keep a saveable draft, update the preview live, and
  write the remembered/per-widget settings only on explicit Save/confirm; cancel
  keeps the remembered style and rotation keeps the draft.
- `tile/`: quick-settings service displays a note preview and launches the editor for a new note, archiving the active note first.
- `notify/`: pinned-note notification, content visibility, actions and boot/update
  restoration. The channel is silent. `PinnedNotificationContent` also decides
  whether the post is hidden entirely from the lock screen; `PinActionReceiver`
  is the notification's delete intent and unpins the note when the user swipes
  the post away (it never respawns). `NotificationReplyReceiver` handles the
  Edit action's inline reply in the background, so the app never opens; Edit
  appends to the note, while the New note action archives the note on screen
  when it has content and starts the reply as a new note. Turning off
  notifications also clears the pinned preference. `PinNotification.refresh`
  is serialized and owns the pinned service lifetime: it starts
  `PinnedNoteService` only after posting while the app is foreground and
  unlocked, and stops it when nothing is shown. `PinnedServiceGate` defers a
  stop requested while a foreground-service start is still pending until
  `onStartCommand()` has called `startForeground()`, because bringing a
  pending foreground service down crashes the app.
- `util/AppShortcuts.kt`: dynamic launcher shortcuts (New note, Archive,
  Settings). They are published at runtime and republished only when their
  labels or the locale change, and their intents carry the same action token as
  the widget and notification.
- `ShareNoteActivity`: exported `ACTION_SEND` / `text/plain` share-sheet target.
  It forwards only the shared text to MainActivity with the app's own token;
  NoteScreen shows a bottom sheet to replace the current note or append the
  text to its end. The notification's Edit action is a RemoteInput reply
  delivered to a receiver that edits the note in the background (Edit appends
  on a new line; New note archives the note on screen when it has content).

Keep notification permission handling, intent validation and broadcast package
scoping intact. Follow-app widget accents refresh when the app accent changes.

## Shared UI and text

`SettingsGroup` applies segmented card shapes with rounded outer corners; `SettingsSectionHeader` styles
category labels. Shared overflow measurement controls settings scrolling.
`NoteEditorField` retains local selection/composition state and scrolls the cursor
into the available viewport while preserving manual scrolling between edits;
`listContinuationForNewline` in `util/Texts.kt` continues bullet and numbered
lists on a newline while preserving leading indentation. `LinkedText` /
`MarkdownText` render links and lightweight markup from resources. `ValueRow`
descriptions wrap instead of truncating so longer summaries stay readable.
All user-visible copy belongs in `res/values/strings.xml` with matching keys and
placeholders in every shipped translation.

## Licenses

`util/Licenses.kt` is the single source for the License screen: the app's own MIT
entry plus the sections of libraries, icons and fonts, each with its version,
license kind, copyright years/holder and project/license URLs. Full texts are
assets under `assets/licenses/` (Apache-2.0.txt, MIT.txt and the per-font files),
so the detail screen reads them offline. The Apache template is rewrapped for a
phone-width screen (`reflowLicenseText`) and its `[yyyy]` / `[name of copyright
owner]` placeholders are filled from the entry (`fillCopyrightPlaceholders`);
MIT and OFL texts are shown as bundled. The bottom links use the same compact
labels as Terms and Privacy (`github.com/…/LICENSE`,
`github.com/…/THIRD_PARTY_LICENSES.md`). `LicensesTest` checks that every entry
has a bundled, non-empty text and filled placeholders, and `THIRD_PARTY_LICENSES`
mirrors the same list. Adding or removing a dependency means updating all three.

## Tests and privacy boundaries

JVM tests use store/DAO fakes instead of Android storage. Interface changes must
update every implementation and fake. UI timing, keyboard behavior, launcher
scrolling and locale transitions additionally need device verification.

Notes live in a SQLCipher-encrypted Room database whose passphrase is wrapped by an Android Keystore key; app settings remain unencrypted and cloud backup is disabled.
Explicit backups use SAF and are unencrypted files in a location the user picks;
imports read one chosen file through `readBackupText`, cap it at
`BACKUP_MAX_BYTES` UTF-8 bytes and deduplicate notes before writing. Notes-only
JSON exports mark the active note with an explicit `active` flag while legacy
files without it fall back to the first entry with no archive time; both note
formats share the parsing helpers in `util/NoteJson.kt`. There are no accounts,
analytics or tracking. `GithubReleases`
fetches public release notes/update metadata only on demand. The update prompt
hands the browser the release asset that matches the build — release or debug
APK — and keeps the release page available for provenance; the app never
downloads or installs the file itself. The legal statements in
[PRIVACY.md](PRIVACY.md) and [TERMS.md](TERMS.md) describe the user-facing policy.
