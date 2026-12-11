package com.yungsamd17.singlenote.data

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.yungsamd17.singlenote.util.AUTO_BACKUP_DAILY
import com.yungsamd17.singlenote.util.AUTO_BACKUP_OFF
import com.yungsamd17.singlenote.util.AUTO_UNIT_DAYS
import com.yungsamd17.singlenote.util.migrateScheduledBackupTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/**
 * Preferences surface the repository depends on. The app wires the real [NotePreferences]
 * singleton; unit tests wire a fake with no DataStore.
 */
interface PreferencesStore {
    val pinned: Flow<Boolean>
    val notificationsEnabled: Flow<Boolean>
    val lockscreenVisible: Flow<Boolean>
    val hideOnLockscreen: Flow<Boolean>
    val notificationTitleFirstLine: Flow<Boolean>
    val updateChecksEnabled: Flow<Boolean>
    val themeMode: Flow<String>
    val fontFamily: Flow<String>
    val lineSpacing: Flow<String>
    val textSize: Flow<String>
    val dynamicColors: Flow<Boolean>
    val amoled: Flow<Boolean>
    val monochrome: Flow<Boolean>
    val appFont: Flow<String>
    val appIcon: Flow<String>
    val accentColor: Flow<String>

    suspend fun setPinned(value: Boolean)

    suspend fun setNotificationsEnabled(value: Boolean)

    suspend fun setLockscreenVisible(value: Boolean)

    suspend fun setHideOnLockscreen(value: Boolean)

    suspend fun setNotificationTitleFirstLine(value: Boolean)


    suspend fun setUpdateChecksEnabled(value: Boolean)

    suspend fun setThemeMode(value: String)

    suspend fun setFontFamily(value: String)

    suspend fun setLineSpacing(value: String)

    suspend fun setTextSize(value: String)

    suspend fun setDynamicColors(value: Boolean)

    suspend fun setAmoled(value: Boolean)

    suspend fun setMonochrome(value: Boolean)

    suspend fun setAppFont(value: String)

    suspend fun setAppIcon(value: String)

    suspend fun setAccentColor(value: String)
}

/**
 * App-scoped preferences holder. Use [get] everywhere instead of constructing instances per call
 * site: N wrappers on one DataStore file contend on the same file and obscure the single source of
 * truth.
 */
class NotePreferences private constructor(private val context: Context) : PreferencesStore {

    val archiveSort: Flow<String> = context.settingsDataStore.data.map { it[stringPreferencesKey("archive_sort")] ?: "changed" }
    val archiveOrder: Flow<String> = context.settingsDataStore.data.map { it[stringPreferencesKey("archive_order")] ?: "descending" }
    suspend fun setArchiveSort(value: String) { context.settingsDataStore.edit { it[stringPreferencesKey("archive_sort")] = value } }
    suspend fun setArchiveOrder(value: String) { context.settingsDataStore.edit { it[stringPreferencesKey("archive_order")] = value } }

    /**
     * Raw preferences for a full backup. The values are keyed by their
     * DataStore key names so the backup format does not depend on the flow
     * surface, and unknown keys are kept out by the backup sanitizer.
     */
    suspend fun snapshot(): Map<String, Any> =
        context.settingsDataStore.data.first().asMap().mapNotNull { (key, value) ->
            when (value) {
                is String, is Boolean, is Int, is Long -> key.name to value
                else -> null
            }
        }.toMap()

    /**
     * Reads the settings file once so the first composition finds it cached
     * instead of paying the file read on the frame that is already busy.
     */
    suspend fun warmUp() {
        context.settingsDataStore.data.first()
    }

    /**
     * Everything the first composed frame needs, read in one subscription.
     * Collecting the individual flows would subscribe seven times to the same
     * DataStore snapshot.
     */
    data class StartupAppearance(
        val themeMode: String,
        val accentColor: String,
        val dynamicColors: Boolean,
        val amoled: Boolean,
        val monochrome: Boolean,
        val appFont: String,
        val appIcon: String,
        // The first screen is decided from this same snapshot, so the
        // onboarding choice resolves with the first composition instead
        // of a second read after the editor is already showing.
        val onboardingCompleted: Boolean,
    )

    val startupAppearance: Flow<StartupAppearance> =
        context.settingsDataStore.data.map { prefs ->
            val dynamic =
                resolveDynamicColors(
                    prefs[KEY_DYNAMIC_COLORS],
                    prefs[KEY_ACCENT],
                    Build.VERSION.SDK_INT >= 31,
                )
            val monochrome = prefs[KEY_MONOCHROME] ?: false
            // The launch window is painted before the first frame: keep the
            // flags there so it can match the scheme.
            context.getSharedPreferences("launch_theme", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("dynamic", dynamic)
                .putBoolean("monochrome", monochrome)
                .apply()
            StartupAppearance(
                themeMode = prefs[KEY_THEME] ?: THEME_SYSTEM,
                accentColor = resolveAccentColor(prefs[KEY_ACCENT]),
                dynamicColors = dynamic,
                amoled = prefs[KEY_AMOLED] ?: false,
                monochrome = monochrome,
                appFont = prefs[KEY_APP_FONT] ?: "system",
                appIcon = prefs[KEY_APP_ICON] ?: "default",
                onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
            )
        }

    /**
     * Auto-backup settings belong to this install (a backup from another
     * device must not repoint the folder or change the schedule), so they are
     * deliberately absent from the backup format and survive a restore.
     */
    val autoBackupFolder: Flow<String?> =
        context.settingsDataStore.data.map { it[KEY_AUTO_BACKUP_FOLDER] }

    /**
     * On/off is stored separately from the frequency so picking a new interval
     * doesn't silently enable backups. Installs from the first version of this
     * feature had only the frequency, so a non-"off" value is migrated on.
     */
    val autoBackupEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { prefs ->
            prefs[KEY_AUTO_BACKUP_ENABLED]
                ?: (prefs[KEY_AUTO_BACKUP_FREQUENCY]?.let { it != AUTO_BACKUP_OFF } ?: false)
        }

    val autoBackupFrequency: Flow<String> =
        context.settingsDataStore.data.map {
            it[KEY_AUTO_BACKUP_FREQUENCY]?.takeUnless { value -> value == AUTO_BACKUP_OFF }
                ?: AUTO_BACKUP_DAILY
        }

    /**
     * The last schedule handed to WorkManager. Startup compares it before
     * touching WorkManager, so an unchanged schedule never initializes it.
     * Install-local like the other auto-backup settings and therefore not in
     * the backup format.
     */
    val autoBackupSchedule: Flow<String?> =
        context.settingsDataStore.data.map { it[KEY_AUTO_BACKUP_SCHEDULE] }

    suspend fun setAutoBackupSchedule(value: String) {
        context.settingsDataStore.edit { it[KEY_AUTO_BACKUP_SCHEDULE] = value }
    }

    val autoBackupLastAt: Flow<Long> =
        context.settingsDataStore.data.map { it[KEY_AUTO_BACKUP_LAST_AT] ?: 0L }

    /**
     * When the last manual "Create backup" write succeeded, in epoch millis.
     * A failed or cancelled export never writes this.
     */
    val manualBackupLastAt: Flow<Long?> =
        context.settingsDataStore.data.map { it[KEY_MANUAL_BACKUP_LAST_AT]?.takeIf { value -> value > 0 } }

    /**
     * When the last scheduled backup write succeeded, in epoch millis.
     * Installs from before this split stored the scheduled time under the
     * old [KEY_AUTO_BACKUP_LAST_AT] key, so that value is migrated here
     * on read: it is the scheduled backup time, and it is not lost.
     */
    val scheduledBackupLastAt: Flow<Long?> =
        context.settingsDataStore.data.map { prefs ->
            migrateScheduledBackupTime(
                prefs[KEY_SCHEDULED_BACKUP_LAST_AT],
                prefs[KEY_AUTO_BACKUP_LAST_AT],
            )
        }

    val autoBackupCustomValue: Flow<Int> =
        context.settingsDataStore.data.map { it[KEY_AUTO_BACKUP_CUSTOM_VALUE] ?: 1 }

    val autoBackupCustomUnit: Flow<String> =
        context.settingsDataStore.data.map { it[KEY_AUTO_BACKUP_CUSTOM_UNIT] ?: AUTO_UNIT_DAYS }

    suspend fun setAutoBackupFolder(value: String?) {
        context.settingsDataStore.edit { prefs ->
            if (value == null) prefs.remove(KEY_AUTO_BACKUP_FOLDER)
            else prefs[KEY_AUTO_BACKUP_FOLDER] = value
        }
    }

    suspend fun setAutoBackupFrequency(value: String) {
        context.settingsDataStore.edit { it[KEY_AUTO_BACKUP_FREQUENCY] = value }
    }

    suspend fun setAutoBackupEnabled(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_AUTO_BACKUP_ENABLED] = value }
    }

    suspend fun setAutoBackupLastAt(value: Long) {
        setScheduledBackupLastAt(value)
    }

    suspend fun setManualBackupLastAt(value: Long) {
        context.settingsDataStore.edit { it[KEY_MANUAL_BACKUP_LAST_AT] = value }
    }

    /**
     * Records a successful scheduled backup. Writes the new key and keeps
     * the legacy key in sync, so the old value never goes stale.
     */
    suspend fun setScheduledBackupLastAt(value: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_SCHEDULED_BACKUP_LAST_AT] = value
            prefs[KEY_AUTO_BACKUP_LAST_AT] = value
        }
    }

    suspend fun setAutoBackupCustom(value: Int, unit: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[KEY_AUTO_BACKUP_CUSTOM_VALUE] = value
            prefs[KEY_AUTO_BACKUP_CUSTOM_UNIT] = unit
        }
    }

    /** Replaces all stored preferences with the values from a backup. */
    suspend fun restore(values: Map<String, Any>) {
        val saved = context.settingsDataStore.data.first()
        val folder = saved[KEY_AUTO_BACKUP_FOLDER]
        val frequency = saved[KEY_AUTO_BACKUP_FREQUENCY]
        val enabled = saved[KEY_AUTO_BACKUP_ENABLED]
        val lastAt = saved[KEY_AUTO_BACKUP_LAST_AT]
        val manualLastAt = saved[KEY_MANUAL_BACKUP_LAST_AT]
        val scheduledLastAt = saved[KEY_SCHEDULED_BACKUP_LAST_AT]
        val customValue = saved[KEY_AUTO_BACKUP_CUSTOM_VALUE]
        val customUnit = saved[KEY_AUTO_BACKUP_CUSTOM_UNIT]
        // The intro is local to this install and the backup sanitizer drops
        // it, so a restore must keep the local value: never show the intro
        // again to someone who finished it, and never skip it for someone
        // who has not seen it yet.
        val onboardingCompleted = saved[KEY_ONBOARDING_COMPLETED]
        context.settingsDataStore.edit { prefs ->
            prefs.clear()
            values.forEach { (key, value) ->
                when (value) {
                    is Boolean -> prefs[booleanPreferencesKey(key)] = value
                    is String -> prefs[stringPreferencesKey(key)] = value
                    is Int -> prefs[intPreferencesKey(key)] = value
                    is Long -> prefs[longPreferencesKey(key)] = value
                }
            }
            folder?.let { prefs[KEY_AUTO_BACKUP_FOLDER] = it }
            frequency?.let { prefs[KEY_AUTO_BACKUP_FREQUENCY] = it }
            enabled?.let { prefs[KEY_AUTO_BACKUP_ENABLED] = it }
            lastAt?.let { prefs[KEY_AUTO_BACKUP_LAST_AT] = it }
            manualLastAt?.let { prefs[KEY_MANUAL_BACKUP_LAST_AT] = it }
            scheduledLastAt?.let { prefs[KEY_SCHEDULED_BACKUP_LAST_AT] = it }
            customValue?.let { prefs[KEY_AUTO_BACKUP_CUSTOM_VALUE] = it }
            customUnit?.let { prefs[KEY_AUTO_BACKUP_CUSTOM_UNIT] = it }
            onboardingCompleted?.let { prefs[KEY_ONBOARDING_COMPLETED] = it }
        }
    }

    override val dynamicColors: Flow<Boolean> =
        context.settingsDataStore.data.map {
            resolveDynamicColors(it[KEY_DYNAMIC_COLORS], it[KEY_ACCENT], Build.VERSION.SDK_INT >= 31).also { enabled ->
                context.getSharedPreferences("launch_theme", Context.MODE_PRIVATE).edit().putBoolean("dynamic", enabled).apply()
            }
        }

    override suspend fun setDynamicColors(value: Boolean) {
        context.settingsDataStore.edit {
            if (it[KEY_ACCENT] == ACCENT_SYSTEM) it[KEY_ACCENT] = ACCENT_DEFAULT
            it[KEY_DYNAMIC_COLORS] = value
        }
    }

    override val amoled: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_AMOLED] ?: false }

    override suspend fun setAmoled(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_AMOLED] = value }
    }

    // Off by default: the app keeps its accent colors until the user asks
    // for a grayscale interface.
    override val monochrome: Flow<Boolean> =
        context.settingsDataStore.data.map {
            (it[KEY_MONOCHROME] ?: false).also { enabled ->
                // The launch window is painted before the first frame: keep
                // the flag there so it can match the gray scheme.
                context.getSharedPreferences("launch_theme", Context.MODE_PRIVATE).edit().putBoolean("monochrome", enabled).apply()
            }
        }

    override suspend fun setMonochrome(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_MONOCHROME] = value }
    }

    override val appFont: Flow<String> =
        context.settingsDataStore.data.map { it[KEY_APP_FONT] ?: "system" }

    override suspend fun setAppFont(value: String) {
        context.settingsDataStore.edit { it[KEY_APP_FONT] = value }
    }

    override val appIcon: Flow<String> =
        context.settingsDataStore.data.map { it[KEY_APP_ICON] ?: "default" }

    override suspend fun setAppIcon(value: String) {
        context.settingsDataStore.edit { it[KEY_APP_ICON] = value }
    }

    // Off on a fresh install so the first launch can show the intro. Kept
    // outside [PreferencesStore]: only the activity and the Settings entry
    // need it, not the note repository.
    val onboardingCompleted: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_ONBOARDING_COMPLETED] ?: false }

    override val pinned: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_PINNED] ?: false }
    override val notificationsEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_NOTIFICATIONS] ?: true }
    // On by default: the note is visible on the lock screen, so the inverted
    // "Hide note until unlocked" Setting starts off. Users who changed the
    // setting keep their stored choice.
    override val lockscreenVisible: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_LOCKSCREEN_VISIBLE] ?: true }
    // Off by default: the note stays visible on the lock screen as before.
    // Turning this on hides the whole pinned notification from the lock
    // screen (no note and no placeholder), while keeping it in the shade.
    override val hideOnLockscreen: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_HIDE_ON_LOCKSCREEN] ?: false }
    // Off by default: the pinned notification keeps its own title until the
    // user asks for the note's first line to take its place.
    override val notificationTitleFirstLine: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_NOTIFICATION_TITLE_FIRST_LINE] ?: false }
    // "New note" by default: the notification's inline reply starts a new
    // note and archives the one on screen, so a reply never overwrites it.
    // Off stays available for users who do not want the action at all.
    // On by default: a launch-time check offers a "new version" dialog, which
    // can be dismissed forever from the dialog or from Settings.
    override val updateChecksEnabled: Flow<Boolean> =
        context.settingsDataStore.data.map { it[KEY_UPDATE_CHECKS] ?: true }
    override val themeMode: Flow<String> =
        context.settingsDataStore.data.map { it[KEY_THEME] ?: THEME_SYSTEM }
    override val fontFamily: Flow<String> =
        context.settingsDataStore.data.map { it[KEY_FONT_FAMILY] ?: FONT_DEFAULT }
    override val lineSpacing: Flow<String> =
        context.settingsDataStore.data.map { it[KEY_LINE_SPACING] ?: LINE_SPACING_DEFAULT }
    override val textSize: Flow<String> =
        context.settingsDataStore.data.map { it[KEY_TEXT_SIZE] ?: SIZE_MEDIUM }
    override val accentColor: Flow<String> =
        context.settingsDataStore.data.map { resolveAccentColor(it[KEY_ACCENT]) }

    override suspend fun setPinned(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_PINNED] = value }
    }

    suspend fun setOnboardingCompleted(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_ONBOARDING_COMPLETED] = value }
    }

    override suspend fun setNotificationsEnabled(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_NOTIFICATIONS] = value }
    }

    override suspend fun setLockscreenVisible(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_LOCKSCREEN_VISIBLE] = value }
    }

    override suspend fun setHideOnLockscreen(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_HIDE_ON_LOCKSCREEN] = value }
    }

    override suspend fun setNotificationTitleFirstLine(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_NOTIFICATION_TITLE_FIRST_LINE] = value }
    }


    override suspend fun setUpdateChecksEnabled(value: Boolean) {
        context.settingsDataStore.edit { it[KEY_UPDATE_CHECKS] = value }
    }

    override suspend fun setThemeMode(value: String) {
        context.settingsDataStore.edit { it[KEY_THEME] = value }
    }

    override suspend fun setFontFamily(value: String) {
        context.settingsDataStore.edit { it[KEY_FONT_FAMILY] = value }
    }

    override suspend fun setLineSpacing(value: String) {
        context.settingsDataStore.edit { it[KEY_LINE_SPACING] = value }
    }

    override suspend fun setTextSize(value: String) {
        context.settingsDataStore.edit { it[KEY_TEXT_SIZE] = value }
    }

    override suspend fun setAccentColor(value: String) {
        context.settingsDataStore.edit { it[KEY_ACCENT] = value }
    }

    companion object {
        @Volatile private var instance: NotePreferences? = null

        /**
         * Test hook: drops the cached instance. Every test gets its own data
         * directory, so a test that starts from a fresh context has to drop an
         * instance a previous test may have created.
         */
        internal fun resetForTests() {
            synchronized(this) { instance = null }
        }

        /**
         * Single app-scoped instance (holds the application context, never an activity). Mirrors
         * [AppDatabase.get].
         */
        fun get(context: Context): NotePreferences =
            instance
                ?: synchronized(this) {
                    instance ?: NotePreferences(context.applicationContext).also { instance = it }
                }

        const val KEY_PINNED_NAME = "pin_current_note"

        val KEY_DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
        val KEY_AMOLED = booleanPreferencesKey("amoled")
        val KEY_MONOCHROME = booleanPreferencesKey("monochrome")
        val KEY_APP_FONT = stringPreferencesKey("app_font")
        val KEY_APP_ICON = stringPreferencesKey("app_icon")
        val KEY_PINNED = booleanPreferencesKey(KEY_PINNED_NAME)
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val KEY_LOCKSCREEN_VISIBLE = booleanPreferencesKey("lockscreen_visible")
        val KEY_HIDE_ON_LOCKSCREEN = booleanPreferencesKey("hide_on_lockscreen")
        val KEY_NOTIFICATION_TITLE_FIRST_LINE = booleanPreferencesKey("notification_title_first_line")
        val KEY_UPDATE_CHECKS = booleanPreferencesKey("update_checks_enabled")
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_FONT_FAMILY = stringPreferencesKey("font_family")
        val KEY_LINE_SPACING = stringPreferencesKey("line_spacing")
        val KEY_TEXT_SIZE = stringPreferencesKey("text_size")
        val KEY_ACCENT = stringPreferencesKey("accent_color")
        val KEY_AUTO_BACKUP_FOLDER = stringPreferencesKey("auto_backup_folder")
        val KEY_AUTO_BACKUP_FREQUENCY = stringPreferencesKey("auto_backup_frequency")
        val KEY_AUTO_BACKUP_SCHEDULE = stringPreferencesKey("auto_backup_schedule")
        val KEY_AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val KEY_AUTO_BACKUP_CUSTOM_VALUE = intPreferencesKey("auto_backup_custom_value")
        val KEY_AUTO_BACKUP_CUSTOM_UNIT = stringPreferencesKey("auto_backup_custom_unit")
        val KEY_AUTO_BACKUP_LAST_AT = longPreferencesKey("auto_backup_last_at")
        val KEY_MANUAL_BACKUP_LAST_AT = longPreferencesKey("manual_backup_last_at")
        val KEY_SCHEDULED_BACKUP_LAST_AT = longPreferencesKey("scheduled_backup_last_at")

        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"

        const val FONT_DEFAULT = "default"
        const val FONT_MONO = "mono"
        const val FONT_SERIF = "serif"
        const val FONT_APP = "app"

        const val LINE_SPACING_DEFAULT = "default"
        const val LINE_SPACING_COMPACT = "compact"
        const val LINE_SPACING_COMFORTABLE = "comfortable"

        const val SIZE_SMALL = "small"
        const val SIZE_MEDIUM = "medium"
        const val SIZE_LARGE = "large"

        const val EDIT_ACTION_NEW_NOTE = "new_note"
        const val EDIT_ACTION_ADD_TO_NOTE = "add_to_note"

        const val ACCENT_DEFAULT = "default"
        const val ACCENT_BLUE = "blue"
        const val ACCENT_TEAL = "teal"
        const val ACCENT_GREEN = "green"
        const val ACCENT_ORANGE = "orange"
        const val ACCENT_PINK = "pink"
        const val ACCENT_SYSTEM = "system"

        // Preserve legacy wallpaper colors through the dedicated toggle, without offering
        // a second, hidden way to enable them through the accent picker.
        fun resolveAccentColor(stored: String?): String =
            if (stored == null || stored == ACCENT_SYSTEM) ACCENT_DEFAULT else stored

        fun resolveDynamicColors(stored: Boolean?, legacyAccent: String?, supported: Boolean = true): Boolean =
            supported && (stored ?: (legacyAccent == ACCENT_SYSTEM))

        val THEMES = listOf(THEME_SYSTEM, THEME_LIGHT, THEME_DARK)
        // Inter and Roboto Slab are app fonts now; the note font keeps its own
        // simple choices plus "use app font".
        val FONTS = listOf(FONT_DEFAULT, FONT_MONO, FONT_SERIF, FONT_APP)

        const val APP_FONT_SYSTEM = "system"
        const val APP_FONT_FLEX = "flex"
        const val APP_FONT_INTER = "inter"
        const val APP_FONT_SLAB = "slab"
        val APP_FONTS = listOf(APP_FONT_SYSTEM, APP_FONT_FLEX, APP_FONT_INTER, APP_FONT_SLAB)
        val LINE_SPACINGS = listOf(LINE_SPACING_DEFAULT, LINE_SPACING_COMPACT, LINE_SPACING_COMFORTABLE)
        val SIZES = listOf(SIZE_SMALL, SIZE_MEDIUM, SIZE_LARGE)
        val ACCENTS =
            listOf(
                ACCENT_DEFAULT,
                ACCENT_BLUE,
                ACCENT_TEAL,
                ACCENT_GREEN,
                ACCENT_ORANGE,
                ACCENT_PINK,
            )
    }
}
