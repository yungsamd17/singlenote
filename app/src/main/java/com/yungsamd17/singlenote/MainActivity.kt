package com.yungsamd17.singlenote

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.Surface
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yungsamd17.singlenote.BuildConfig
import com.yungsamd17.singlenote.backup.AutoBackupManager
import com.yungsamd17.singlenote.data.BackupRepository
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.notify.PinNotification
import com.yungsamd17.singlenote.ui.AboutScreen
import com.yungsamd17.singlenote.ui.applySinglenoteOrientation
import com.yungsamd17.singlenote.ui.isExpandedScreen
import com.yungsamd17.singlenote.ui.AppMotion
import com.yungsamd17.singlenote.ui.ArchiveScreen
import com.yungsamd17.singlenote.ui.ArchiveViewModel
import com.yungsamd17.singlenote.ui.BackupScreen
import com.yungsamd17.singlenote.ui.BackupViewModel
import com.yungsamd17.singlenote.ui.LicenseDetailScreen
import com.yungsamd17.singlenote.ui.LicenseListScreen
import com.yungsamd17.singlenote.ui.NoteScreen
import com.yungsamd17.singlenote.ui.NoteViewModel
import com.yungsamd17.singlenote.ui.OnboardingScreen
import com.yungsamd17.singlenote.ui.PrivacyScreen
import com.yungsamd17.singlenote.ui.SettingsScreen
import com.yungsamd17.singlenote.ui.SettingsTwoPane
import com.yungsamd17.singlenote.ui.SettingsViewModel
import com.yungsamd17.singlenote.ui.TermsScreen
import com.yungsamd17.singlenote.ui.UpdateDialog
import com.yungsamd17.singlenote.ui.WidgetCustomizationScreen
import com.yungsamd17.singlenote.ui.UpdatesScreen
import com.yungsamd17.singlenote.ui.accentScheme
import com.yungsamd17.singlenote.ui.motionSpec
import com.yungsamd17.singlenote.ui.motionOffsetSpec
import com.yungsamd17.singlenote.ui.toGray
import com.yungsamd17.singlenote.ui.toMonochrome
import com.yungsamd17.singlenote.util.AppLanguage
import com.yungsamd17.singlenote.util.AppShortcuts
import com.yungsamd17.singlenote.util.Diagnostics
import com.yungsamd17.singlenote.util.ActionSecurity
import com.yungsamd17.singlenote.util.FirstLaunchSplash
import com.yungsamd17.singlenote.util.firstLaunchSplash
import com.yungsamd17.singlenote.util.startupTrace
import com.yungsamd17.singlenote.util.GithubReleases
import com.yungsamd17.singlenote.widget.refreshSinglenoteWidgets
import androidx.lifecycle.lifecycleScope
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    companion object {
        // Debounce (ms) before re-establishing the widget session on resume.
        private const val WIDGET_REFRESH_DEBOUNCE = 5_000L
        const val EXTRA_WIDGET_ACTION = "widget_action"
        /**
         * Quick capture from the notification shade: archive the note on
         * screen and start a new one, with the cursor in it.
         */
        const val EXTRA_QUICK_CAPTURE = "quick_capture"

        /** The pinned notification's Open action: always land on the note. */
        const val EXTRA_OPEN_FROM_NOTIFICATION = "open_from_notification"

        /** Text handed over by the system share sheet's "Save as note" target. */
        const val EXTRA_SHARE_TEXT = "share_text"

        /**
         * Hidden diagnostics fixture: pretends the newest release is v99.0.0.
         * It reuses the newest real release body and APK asset links, so the
         * prompt shows long, scrollable notes and Download fetches the matching
         * APK. Offline it falls back to the short test copy and the latest
         * release page.
         */
        internal suspend fun testRelease(context: Context): GithubReleases.Release {
            val latest = runCatching { GithubReleases.fetch(limit = 1).firstOrNull() }.getOrNull()
            return GithubReleases.Release(
                tag = "v99.0.0",
                name = context.getString(R.string.update_test_name),
                body =
                    latest?.body?.takeIf { it.isNotBlank() }
                        ?: context.getString(R.string.update_test_body),
                htmlUrl = "https://github.com/yungsamd17/singlenote/releases/latest",
                apkUrl = latest?.apkUrl,
                debugApkUrl = latest?.debugApkUrl,
                publishedAt = "2026-12-01T09:00:00Z",
            )
        }
    }
    private var widgetAction by mutableStateOf<String?>(null)
    private var quickCapture by mutableStateOf(false)
    private var sharedText by mutableStateOf<String?>(null)
    private var updateRelease by mutableStateOf<GithubReleases.Release?>(null)
    private var openFromNotification by mutableStateOf(false)
    // Launcher shortcut route to open once the NavHost exists (cold start).
    private var pendingRoute by mutableStateOf<String?>(null)
    private var navControllerRef: NavController? = null
    private var testUpdateJob: Job? = null

    /**
     * Reads the actions our own widgets, tiles, notification and launcher
     * shortcuts can trigger. They all arrive as intents on this exported
     * activity, so the token decides which ones are ours.
     */
    private fun receiveExternalAction(intent: Intent?) {
        if (ActionSecurity.valid(this, intent?.getStringExtra(ActionSecurity.EXTRA_TOKEN))) {
            val incomingWidgetAction = intent?.getStringExtra(EXTRA_WIDGET_ACTION)
            if (incomingWidgetAction != null) {
                Diagnostics.event("widget", "tap received action=$incomingWidgetAction")
            }
            widgetAction = incomingWidgetAction?.takeIf {
                it in setOf("open", "edit", "archive")
            }
            quickCapture = intent?.getBooleanExtra(EXTRA_QUICK_CAPTURE, false) == true
            // ShareNoteActivity adds our own token before forwarding, so this
            // never trusts text from an arbitrary intent directly.
            val incoming = intent?.getStringExtra(EXTRA_SHARE_TEXT)
            if (!incoming.isNullOrBlank()) sharedText = incoming
            when (AppShortcuts.target(intent)) {
                // Reuse quick capture: the note on screen is archived, never
                // deleted, and the new editor gets the cursor.
                AppShortcuts.TARGET_NEW_NOTE -> quickCapture = true
                AppShortcuts.TARGET_ARCHIVE -> openShortcutRoute("archive")
                AppShortcuts.TARGET_SETTINGS -> openShortcutRoute("settings")
            }
        }
        // Notification opens are navigation only: no token needed, and they
        // must reset the back stack to the editor even from recents.
        if (intent?.getBooleanExtra(EXTRA_OPEN_FROM_NOTIFICATION, false) == true) {
            // A warm start (singleTask onNewIntent) has a live NavController:
            // pop back to the note with the same transition as the system back
            // button before the next frame can show the previous screen.
            val controller = navControllerRef
            if (controller != null) {
                controller.popBackStack("note", inclusive = false)
            } else {
                // Cold start: the graph doesn't exist yet, handle it in Compose.
                openFromNotification = true
            }
        }
        intent?.removeExtra(EXTRA_WIDGET_ACTION)
        intent?.removeExtra(EXTRA_QUICK_CAPTURE)
        intent?.removeExtra(EXTRA_SHARE_TEXT)
        intent?.removeExtra(EXTRA_OPEN_FROM_NOTIFICATION)
        intent?.removeExtra(AppShortcuts.EXTRA_TARGET)
        intent?.removeExtra(ActionSecurity.EXTRA_TOKEN)
    }

    /**
     * Opens a launcher shortcut destination. A warm start navigates directly;
     * a cold start stores the route until the NavHost exists. Popping to the
     * note first makes Back from a shortcut return to the editor instead of
     * whatever page happened to be underneath.
     */
    private fun openShortcutRoute(route: String) {
        val controller = navControllerRef
        if (controller == null) {
            pendingRoute = route
            return
        }
        if (controller.currentDestination?.route == route) return
        controller.navigate(route) {
            popUpTo("note") { inclusive = false }
            launchSingleTop = true
        }
    }



    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Fold/unfold and freeform resize can cross the 600 dp threshold:
        // phones stay portrait, large windows may rotate.
        applySinglenoteOrientation()
        AppLanguage.finishTransition(this)
        // Shortcut labels are snapshots: republish so a language switch also
        // updates what the launcher shows under the app icon.
        lifecycleScope.launch(Dispatchers.IO) { AppShortcuts.publish(this@MainActivity) }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    /** True when an outside action started (or relaunched) the app. */
    private fun isExternalStart(): Boolean =
        widgetAction != null || quickCapture || sharedText != null ||
            openFromNotification || pendingRoute != null

    /**
     * The system's remove-animations accessibility/developer setting (zero
     * animator or transition duration scale): the first launch then skips
     * the logo reveal entirely and lands straight on onboarding, and every
     * launch removes the platform splash instantly instead of fading it.
     */
    private fun isReducedMotion(): Boolean = try {
        val resolver = contentResolver
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f ||
            Settings.Global.getFloat(resolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f) == 0f
    } catch (_: Exception) {
        false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The external-action fields depend only on the intent and the
        // token prefs, not on lifecycle state, so read them before
        // super.onCreate: installSplashScreen() must run before it, and the
        // splash decision needs to know whether this cold start is external
        // (widget, tile, shortcut, share, notification) or plain.
        receiveExternalAction(intent)
        val splashScreen = installSplashScreen()
        firstLaunchSplash.install(
            externalStart = isExternalStart(),
            reducedMotion = isReducedMotion(),
        )
        // The splash logo shows from the first instant on every launch.
        // The exit listener runs once loading is done and the first frame
        // is drawn: a plain non-onboarding launch fades the splash view
        // out over the editor (the logo swelling very slightly), with no
        // extra hold. The onboarding handover, external starts and
        // reduced-motion launches remove it instantly instead — see
        // FirstLaunchSplash.shouldFadeOnExit. A plain first launch holds
        // it for the minimum, then the Compose logo in onboarding (same
        // size/place) takes over the motion.
        splashScreen.setKeepOnScreenCondition { firstLaunchSplash.shouldKeepOnScreen() }
        splashScreen.setOnExitAnimationListener { provider ->
            if (!firstLaunchSplash.shouldFadeOnExit()) {
                provider.remove()
                return@setOnExitAnimationListener
            }
            val removed = AtomicBoolean(false)
            fun removeOnce() {
                if (removed.compareAndSet(false, true)) provider.remove()
            }
            // A task restored from Recents after an update hands over a
            // splash view with no icon view: ViewImpl31.getIconView() then
            // throws inside the getter, so the logo swell is best-effort
            // and the fade below carries the exit on its own.
            val iconView = try {
                provider.iconView
            } catch (_: NullPointerException) {
                null
            }
            iconView?.animate()
                ?.scaleX(FirstLaunchSplash.EXIT_LOGO_SCALE)
                ?.scaleY(FirstLaunchSplash.EXIT_LOGO_SCALE)
                ?.setDuration(FirstLaunchSplash.EXIT_FADE_MS)
                ?.setInterpolator(DecelerateInterpolator())
                ?.start()
            try {
                provider.view.animate()
                    .alpha(0f)
                    .setDuration(FirstLaunchSplash.EXIT_FADE_MS)
                    .setInterpolator(DecelerateInterpolator())
                    .setListener(
                        object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) = removeOnce()

                            override fun onAnimationCancel(animation: Animator) = removeOnce()
                        },
                    )
                    .start()
            } catch (_: Exception) {
                // No fade to run (e.g. the handed-over view is already
                // detached): remove the splash now rather than strand it.
                removeOnce()
            }
        }
        // Apply before the window is shown so a large screen is not
        // letterboxed into a portrait phone frame on Android 10–15.
        applySinglenoteOrientation()
        super.onCreate(savedInstanceState)
        applySinglenoteOrientation()
        // Launcher shortcuts are published at runtime so their intents can
        // carry the per-install action token; republishing also refreshes the
        // labels after an app update. Off the main thread because the token
        // lives in SharedPreferences.
        lifecycleScope.launch(Dispatchers.IO) { AppShortcuts.publish(this@MainActivity) }
        // Match the launch window to the system theme before the first
        // frame. The stored theme needs a DataStore read, which must never
        // block the UI thread — so the launch background uses the system
        // value, and the async theme gate in setContent applies the stored
        // theme (and corrects the bars) as soon as it emits.
        val startDark = isSystemDark()
        lastDarkTheme = startDark
        val launchDynamic = getSharedPreferences("launch_theme", Context.MODE_PRIVATE).getBoolean("dynamic", false)
        val launchMonochrome = getSharedPreferences("launch_theme", Context.MODE_PRIVATE).getBoolean("monochrome", false)
        val launchColor = if (launchDynamic && Build.VERSION.SDK_INT >= 31) {
            val background = (if (startDark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)).background
            (if (launchMonochrome) background.toGray() else background).toArgb()
        } else ContextCompat.getColor(this, if (startDark) R.color.launch_background_dark else R.color.launch_background)
        window.setBackgroundDrawable(ColorDrawable(launchColor))
        enableEdgeToEdge()
        // Status/navigation icon colors must follow the app theme, not the
        // system: enableEdgeToEdge() defaults to the system, leaving
        // invisible icons whenever the two disagree (or after re-entry
        // from recents, which re-applies the system styling).
        applyBarAppearance(startDark)
        val repository = (application as SinglenoteApplication).repository

        // One on-demand GitHub read at most once a day, only while the user
        // has the update prompt enabled, and after the first screen has had a
        // chance to settle. Failures are silent — the manual check in About
        // still covers offline / rate-limited cases.
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (!NotePreferences.get(applicationContext).updateChecksEnabled.first()) {
                    return@launch
                }
                // The timestamp lives outside DataStore on purpose: it is
                // device-local bookkeeping, never part of a backup.
                val maintenance = getSharedPreferences("maintenance", Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                if (now - maintenance.getLong("update_check_at", 0L) < 24 * 60 * 60 * 1000L) {
                    return@launch
                }
                delay(2_000)
                val latest = GithubReleases.fetch(limit = 5).firstOrNull() ?: return@launch
                // Record the check only after GitHub actually answered, so a
                // failed/offline attempt stays retryable on the next launch.
                maintenance.edit().putLong("update_check_at", System.currentTimeMillis()).apply()
                if (GithubReleases.isNewerTag(latest.tag, BuildConfig.VERSION_NAME)) {
                    withContext(Dispatchers.Main) { updateRelease = latest }
                }
            } catch (_: Exception) {
                // Offline or GitHub unavailable: nothing to prompt about.
            }
        }

        setContent {
            val release = updateRelease
            val preferences = NotePreferences.get(applicationContext)
            // One subscription for the whole first frame. The gate below still
            // waits for the real stored values, so the no-flash behavior is
            // unchanged; it just costs one collector instead of one per field.
            val startup by produceState<NotePreferences.StartupAppearance?>(null) {
                preferences.startupAppearance.collect { value = it }
            }
            // Paint nothing until the stored theme arrives: falling back to
            // the system theme/default accent first would flash a wrong-theme
            // frame over the matched launch window (see onCreate) on every
            // cold start where the two disagree.
            val appearance = startup ?: return@setContent
            // Locals: delegated properties keep their nullable type (and
            // can't be smart-cast), so re-assert non-null here.
            val theme: String = appearance.themeMode
            val accentKey: String = appearance.accentColor
            val dynamic = appearance.dynamicColors
            val amoled = appearance.amoled
            val monochrome = appearance.monochrome
            val appFont = appearance.appFont
            val appIcon = appearance.appIcon
            // The theme gate is the last thing between launch and the first
            // real composition: marked so the diagnostics can split preference
            // loading from note loading.
            startupTrace.mark("ui:content")
            // First-launch intro. The decision is made here, synchronously
            // with the first composition, from the onboarding flag that rides
            // along with the gated appearance above: no second read after the
            // editor is already showing, and no Room check for saved notes.
            // An install that predates the intro and already has notes sees
            // it once (Skip is on the first page); a fresh install has no
            // notes to check for, so waiting on that query only delayed the
            // intro. Actions that started the app (a widget tap, quick
            // capture, a shared text, a notification or a launcher shortcut)
            // keep their destination instead of being covered by the intro.
            // The intro waits for a plain launch.
            var onboardingFinished by rememberSaveable { mutableStateOf(false) }
            val startOnboarding = !onboardingFinished && !isExternalStart() &&
                !appearance.onboardingCompleted
            val startDestination = if (startOnboarding) "onboarding" else "note"
            // The Compose logo belongs to this same verdict: a plain
            // onboarding-bound launch only, never a later or external launch,
            // and never under reduced motion. Recording it in the
            // process-wide splash state also keeps the hold clock honest
            // across recreations.
            val reducedMotion = remember { isReducedMotion() }
            val showSplashLogo = startOnboarding && !reducedMotion &&
                !firstLaunchSplash.isRevealFinished()
            SideEffect { firstLaunchSplash.decide(showSplashLogo) }
            var iconInitialized by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            LaunchedEffect(appIcon, accentKey) {
                // Component toggles are PackageManager IPC: keep them off the
                // frame that is still building the first screen.
                val changed = withContext(Dispatchers.IO) {
                    com.yungsamd17.singlenote.util.AppIcon.apply(this@MainActivity, appIcon, accentKey)
                }
                if (iconInitialized && changed) finishAndRemoveTask()
                iconInitialized = true
            }
            val darkTheme = when (theme) {
                NotePreferences.THEME_DARK -> true
                NotePreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }
            // Rebuilt only when an input actually changes: the root
            // recomposes on every DataStore emission while the activity
            // lives, and Typography/ColorScheme construction is not free.
            val colorScheme = remember(accentKey, darkTheme, dynamic, monochrome, amoled) {
                val baseScheme = if (dynamic && Build.VERSION.SDK_INT >= 31) {
                    if (darkTheme) dynamicDarkColorScheme(this@MainActivity)
                    else dynamicLightColorScheme(this@MainActivity)
                } else {
                    accentScheme(accentKey, darkTheme)
                }
                // Monochrome replaces every color role with a shade of gray,
                // so it wins over both the accent and the wallpaper colors.
                val scheme = if (monochrome) baseScheme.toMonochrome() else baseScheme
                if (amoled && darkTheme) {
                    scheme.copy(
                        background = androidx.compose.ui.graphics.Color.Black,
                        surface = androidx.compose.ui.graphics.Color.Black,
                    )
                } else {
                    scheme
                }
            }
            // Bar icons follow the background actually painted, not the
            // theme-mode/system-night detection: following the system theme
            // could disagree with the composed scheme (white icons on a
            // light background), while manual Light/Dark never hit that
            // path. Luminance of the scheme background is ground truth for
            // every combination (accent, dynamic, monochrome, AMOLED).
            // Cached so onResume can re-apply synchronously without disk I/O.
            SideEffect {
                val darkBackground = colorScheme.background.luminance() <= 0.5f
                lastDarkTheme = darkBackground
                applyBarAppearance(darkBackground)
            }
            val typography = remember(appFont) { com.yungsamd17.singlenote.ui.appTypography(appFont) }
            MaterialTheme(typography = typography, colorScheme = colorScheme) {
                // Dialogs must be composed inside MaterialTheme so they pick
                // up the stored theme, accent, monochrome/AMOLED mode and font.
                val navController = rememberNavController()
                SideEffect { navControllerRef = navController }
                // The first-launch intro comes first: an update prompt waits
                // until the intro is closed instead of stacking on top of it.
                val currentDestination by navController.currentBackStackEntryAsState()
                if (release != null && currentDestination?.destination?.route != "onboarding") {
                    UpdateDialog(
                        release = release,
                        onDismiss = { updateRelease = null },
                        onDontShowAgain = {
                            updateRelease = null
                            lifecycleScope.launch(Dispatchers.IO) {
                                NotePreferences.get(applicationContext).setUpdateChecksEnabled(false)
                            }
                        },
                    )
                }
                val background = MaterialTheme.colorScheme.background.toArgb()
                SideEffect {
                    window.setBackgroundDrawable(ColorDrawable(background))
                    window.decorView.setBackgroundColor(background)
                }
                Surface(modifier = Modifier.fillMaxSize()) {
                    LaunchedEffect(pendingRoute) {
                        val route = pendingRoute ?: return@LaunchedEffect
                        navController.navigate(route) {
                            popUpTo("note") { inclusive = false }
                            launchSingleTop = true
                        }
                        pendingRoute = null
                    }
                    // Rapid taps on a settings row must not stack duplicate
                    // destinations: singleTop reuses the existing top entry.
                    fun navigateOnce(route: String) {
                        navController.navigate(route) { launchSingleTop = true }
                    }
                    LaunchedEffect(widgetAction, quickCapture, sharedText) {
                        if ((widgetAction != null || quickCapture || sharedText != null) &&
                            navController.currentDestination?.route != "note"
                        ) {
                            navController.navigate("note") { popUpTo("note") { inclusive = false }; launchSingleTop = true }
                        }
                    }
                    // Activity-scoped on purpose: entry-scoped ViewModels die
                    // on pop, cancelling a pending delayed undo write — a
                    // note deleted in the archive would resurrect when
                    // backing out and returning. Surviving in-app nav keeps
                    // the commit (and the Undo window) alive.
                    val noteViewModel: NoteViewModel =
                        viewModel(factory = NoteViewModel.factory(repository))
                    val archiveViewModel: ArchiveViewModel =
                        viewModel(factory = ArchiveViewModel.factory(repository))
                    val settingsViewModel: SettingsViewModel =
                        viewModel(factory = SettingsViewModel.factory(repository))
                    val autoBackup =
                        remember {
                            AutoBackupManager(applicationContext, NotePreferences.get(applicationContext), repository)
                        }
                    // WorkManager jobs survive reboots, but re-enqueue here so
                    // the schedule also follows a restored/changed preference.
                    // ensureScheduled skips WorkManager entirely when nothing
                    // changed, and it runs off-main: opening its database must
                    // not compete with the first frame.
                    LaunchedEffect(Unit) {
                        withContext(Dispatchers.IO) { autoBackup.ensureScheduled() }
                    }
                    LaunchedEffect(openFromNotification) {
                        if (openFromNotification) {
                            // Pop rather than navigate: this plays the same
                            // pop transition as pressing system back and drops
                            // the stale screens from the back stack.
                            navController.popBackStack("note", inclusive = false)
                            openFromNotification = false
                        }
                    }
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        // Slide + fade page transitions, kept short on purpose:
                        // sliding full screens recomposes every frame, so a
                        // long slide janks on slower devices.
                        enterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                            ) + fadeIn(animationSpec = motionSpec(AppMotion.FAST_MS))
                        },
                        exitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { -it },
                                animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                            ) + fadeOut(animationSpec = motionSpec(AppMotion.FAST_MS))
                        },
                        popEnterTransition = {
                            slideInHorizontally(
                                initialOffsetX = { -it },
                                animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                            ) + fadeIn(animationSpec = motionSpec(AppMotion.FAST_MS))
                        },
                        popExitTransition = {
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                            ) + fadeOut(animationSpec = motionSpec(AppMotion.FAST_MS))
                        }
                    ) {
                        // The first screen on a fresh install. Leaving it
                        // pops it off the stack, so Back from the editor
                        // never returns to it. No NavHost entrance: the
                        // Compose splash reveal inside the screen owns the
                        // entrance motion, and a container fade/slide on top
                        // of it would double-animate (and ghost the logo).
                        composable(
                            "onboarding",
                            enterTransition = { androidx.compose.animation.EnterTransition.None },
                            exitTransition = {
                                fadeOut(animationSpec = motionSpec(AppMotion.MEDIUM_MS))
                            },
                            popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                            popExitTransition = {
                                fadeOut(animationSpec = motionSpec(AppMotion.MEDIUM_MS))
                            },
                        ) {
                            OnboardingScreen(
                                viewModel = settingsViewModel,
                                splashLogo = showSplashLogo,
                                onFinished = { languageTag ->
                                    // Leave the intro before applying the
                                    // previewed language, so the configuration
                                    // change lands on the note screen instead
                                    // of restarting the intro. The flag write
                                    // below is async, so remember it here too:
                                    // a configuration change that recreates
                                    // the activity before the write lands must
                                    // not replay the intro.
                                    onboardingFinished = true
                                    navController.navigate("note") {
                                        popUpTo("onboarding") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        NotePreferences.get(applicationContext).setOnboardingCompleted(true)
                                    }
                                    // Re-applying the same tag is a cheap no-op and
                                    // clears a leftover platform locale when the
                                    // user went back to following the device.
                                    AppLanguage.setLanguage(this@MainActivity, languageTag)
                                },
                            )
                        }
                        composable(
                            "note",
                            // The archive is the one screen that comes from
                            // the left, so the note slides to the right
                            // while it opens. Every other page keeps the
                            // default leftwards exit.
                            exitTransition = {
                                if (targetState.destination.route == "archive") {
                                    slideOutHorizontally(
                                        targetOffsetX = { it },
                                        animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                                    ) + fadeOut(animationSpec = motionSpec(AppMotion.FAST_MS))
                                } else {
                                    slideOutHorizontally(
                                        targetOffsetX = { -it },
                                        animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                                    ) + fadeOut(animationSpec = motionSpec(AppMotion.FAST_MS))
                                }
                            },
                            // Closing the archive brings the note back from
                            // the right; popping back from any other page
                            // keeps the default leftwards entrance.
                            popEnterTransition = {
                                if (initialState.destination.route == "archive") {
                                    slideInHorizontally(
                                        initialOffsetX = { it },
                                        animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                                    ) + fadeIn(animationSpec = motionSpec(AppMotion.FAST_MS))
                                } else {
                                    slideInHorizontally(
                                        initialOffsetX = { -it },
                                        animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                                    ) + fadeIn(animationSpec = motionSpec(AppMotion.FAST_MS))
                                }
                            },
                        ) {
                            NoteScreen(
                                viewModel = noteViewModel,
                                widgetAction = widgetAction,
                                onWidgetActionHandled = { widgetAction = null },
                                quickCapture = quickCapture,
                                onQuickCaptureHandled = { quickCapture = false },
                                sharedText = sharedText,
                                onSharedTextHandled = { sharedText = null },
                                onOpenArchive = { navigateOnce("archive") },
                                onOpenSettings = { navigateOnce("settings") }
                            )
                        }
                        composable(
                            "archive",
                            // The archive slides in from the left and leaves
                            // to the left again, mirroring the note screen.
                            enterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { -it },
                                    animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                                ) + fadeIn(animationSpec = motionSpec(AppMotion.FAST_MS))
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { -it },
                                    animationSpec = motionOffsetSpec(AppMotion.MEDIUM_MS)
                                ) + fadeOut(animationSpec = motionSpec(AppMotion.FAST_MS))
                            },
                        ) {
                            ArchiveScreen(
                                viewModel = archiveViewModel,
                                onBack = { navController.popBackStack() },
                                onRestored = {
                                    noteViewModel.onArchiveRestored(archiveViewModel.takeRestoreUndo())
                                    navController.popBackStack()
                                },
                                onOpenBackup = { navigateOnce("settings/backup") },
                            )
                        }
                        composable("settings") {
                            val hub: @androidx.compose.runtime.Composable () -> Unit = {
                                SettingsScreen(
                                    viewModel = settingsViewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenScreen = { navigateOnce("settings/$it") }
                                )
                            }
                            if (isExpandedScreen()) {
                                SettingsTwoPane(hub = hub) {
                                    SettingsScreen(
                                        settingsViewModel,
                                        { navController.popBackStack() },
                                        { navigateOnce("settings/$it") },
                                        "appearance",
                                    )
                                }
                            } else {
                                hub()
                            }
                        }
                        listOf("appearance", "typography", "language", "notifications").forEach { screen ->
                            composable("settings/$screen") {
                                val detail: @androidx.compose.runtime.Composable () -> Unit = {
                                    SettingsScreen(settingsViewModel, { navController.popBackStack() },
                                        { navigateOnce("settings/$it") }, screen)
                                }
                                if (isExpandedScreen()) {
                                    SettingsTwoPane(
                                        hub = {
                                            SettingsScreen(
                                                viewModel = settingsViewModel,
                                                onBack = { navController.popBackStack() },
                                                onOpenScreen = { navigateOnce("settings/$it") },
                                            )
                                        },
                                        detail = detail,
                                    )
                                } else {
                                    detail()
                                }
                            }
                        }
                        composable("settings/updates") {
                            val detail: @androidx.compose.runtime.Composable () -> Unit = {
                                UpdatesScreen(
                                    viewModel = settingsViewModel,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                            if (isExpandedScreen()) {
                                SettingsTwoPane(
                                    hub = {
                                        SettingsScreen(
                                            viewModel = settingsViewModel,
                                            onBack = { navController.popBackStack() },
                                            onOpenScreen = { navigateOnce("settings/$it") },
                                        )
                                    },
                                    detail = detail,
                                )
                            } else {
                                detail()
                            }
                        }
                        composable("settings/widget") {
                            val detail: @androidx.compose.runtime.Composable () -> Unit = {
                                WidgetCustomizationScreen(onBack = { navController.popBackStack() })
                            }
                            if (isExpandedScreen()) {
                                SettingsTwoPane(
                                    hub = {
                                        SettingsScreen(
                                            viewModel = settingsViewModel,
                                            onBack = { navController.popBackStack() },
                                            onOpenScreen = { navigateOnce("settings/$it") },
                                        )
                                    },
                                    detail = detail,
                                )
                            } else {
                                detail()
                            }
                        }
                        composable("settings/backup") {
                            // Created when the screen opens: its initial load
                            // reads the whole archive, which must not compete
                            // with the editor's first frame. Entry-scoped is
                            // safe here: no delayed undo write outlives it.
                            val backupViewModel: BackupViewModel =
                                viewModel(
                                    factory = BackupViewModel.factory(
                                        BackupRepository(
                                            applicationContext,
                                            repository,
                                            NotePreferences.get(applicationContext),
                                            // Flushes the editor's debounced save before notes are
                                            // replaced, so a restore can't be overwritten by a stale
                                            // write that was still in flight.
                                            flushNotes = { noteViewModel.flushSaveAndAwait() },
                                        ),
                                        autoBackup,
                                    )
                                )
                            val detail: @androidx.compose.runtime.Composable () -> Unit = {
                                BackupScreen(
                                    viewModel = backupViewModel,
                                    onBack = { navController.popBackStack() },
                                )
                            }
                            if (isExpandedScreen()) {
                                SettingsTwoPane(
                                    hub = {
                                        SettingsScreen(
                                            viewModel = settingsViewModel,
                                            onBack = { navController.popBackStack() },
                                            onOpenScreen = { navigateOnce("settings/$it") },
                                        )
                                    },
                                    detail = detail,
                                )
                            } else {
                                detail()
                            }
                        }
                        composable("settings/about") {
                            val detail: @androidx.compose.runtime.Composable () -> Unit = {
                                AboutScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenTerms = { navigateOnce("terms") },
                                    onOpenPrivacy = { navigateOnce("privacy") },
                                    onOpenLicense = { navigateOnce("license") },
                                    onTestUpdate = {
                                        navController.navigate("note") {
                                            popUpTo("note") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                        testUpdateJob?.cancel()
                                        testUpdateJob =
                                            lifecycleScope.launch {
                                                delay(3_000L)
                                                updateRelease = testRelease(applicationContext)
                                            }
                                    }
                                )
                            }
                            if (isExpandedScreen()) {
                                SettingsTwoPane(
                                    hub = {
                                        SettingsScreen(
                                            viewModel = settingsViewModel,
                                            onBack = { navController.popBackStack() },
                                            onOpenScreen = { navigateOnce("settings/$it") },
                                        )
                                    },
                                    detail = detail,
                                )
                            } else {
                                detail()
                            }
                        }
                        composable("terms") {
                            TermsScreen(onBack = { navController.popBackStack() })
                        }
                        composable("privacy") {
                            PrivacyScreen(onBack = { navController.popBackStack() })
                        }
                        composable("license") {
                            LicenseListScreen(
                                onBack = { navController.popBackStack() },
                                onOpenLicense = { navigateOnce("license/$it") },
                            )
                        }
                        composable(
                            "license/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType }),
                        ) { backStackEntry ->
                            LicenseDetailScreen(
                                licenseId = backStackEntry.arguments?.getString("id"),
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }

    // Last theme applied from stored prefs (or the system fallback before
    // prefs emit). Lets onResume re-apply the bars without disk I/O.
    private var lastDarkTheme: Boolean? = null

    // Debounced so fast resume churn (rotation, re-entry from recents) doesn't
    // schedule a widget update per blip.
    private var widgetRefreshJob: Job? = null

    override fun onResume() {
        super.onResume()
        // HyperOS can resume the activity while the keyguard is still up, so
        // verify with a synchronous check before revealing anything.
        val locked = (getSystemService(KeyguardManager::class.java)?.isKeyguardLocked ?: false) ||
            !(getSystemService(PowerManager::class.java)?.isInteractive ?: true)
        PinNotification.setAppInForeground(!locked)
        if (locked) PinNotification.markConcealed(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                // refresh() owns the service lifecycle: when the note is
                // actually posted and the app is foreground (unlocked), it
                // starts the pinned service itself. Doing it here separately
                // could race a broadcast refresh that still saw pinned=false.
                PinNotification.refresh(applicationContext, forceConcealed = locked)
                Diagnostics.event("lifecycle", "onResume locked=$locked")
            } catch (e: Exception) {
                Diagnostics.failure("pin", e)
            }
        }
        // Re-render widgets from the foreground process as a safety net: a
        // launcher or OEM that dropped a background broadcast catches up on
        // the next app open (including a tap on the widget itself).
        widgetRefreshJob?.cancel()
        widgetRefreshJob = lifecycleScope.launch(Dispatchers.IO) {
            delay(WIDGET_REFRESH_DEBOUNCE)
            try {
                refreshSinglenoteWidgets(applicationContext)
            } catch (e: Exception) {
                Diagnostics.failure("widget", e)
            }
        }
        // Re-apply on return (e.g. from recents): the system styling, not
        // the app theme, may have driven the bars while away. Synchronous
        // from the cache — never a blocking store read on the main thread.
        lastDarkTheme?.let { applyBarAppearance(it) }
        // No async convergence here: the composed scheme's SideEffect owns
        // bar appearance from the painted background, and a preference
        // changed while away arrives through that same flow on the next
        // composition. Re-deriving darkness from the stored mode here is
        // what made system-following launches flip the icons back.
    }

    /**
     * Keeps the pinned notification in sync when the activity leaves the
     * foreground. Both callbacks conceal only when the screen is really off or
     * the keyguard is up, so closing the app or pulling down the shade while
     * unlocked leaves the note visible. [PinnedNoteService] keeps the process
     * (and its live receiver) alive to handle the later lock/unlock events.
     */
    private fun syncNotificationOnBackground(where: String, alwaysConceal: Boolean) {
        val keyguard = getSystemService(KeyguardManager::class.java)
            ?.isKeyguardLocked ?: false
        val interactive = getSystemService(PowerManager::class.java)
            ?.isInteractive ?: true
        val shouldConceal = alwaysConceal || keyguard || !interactive
        Diagnostics.event("lifecycle", "$where keyguard=$keyguard interactive=$interactive")
        // Do this before the lock screen renders: the async refresh below has
        // to read prefs and Room, which is slow enough to show the note for a
        // fraction of a second otherwise.
        PinNotification.setAppInForeground(false)
        if (shouldConceal) PinNotification.markConcealed(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (shouldConceal) {
                    PinNotification.refresh(applicationContext, forceConcealed = true)
                }
            } catch (e: Exception) {
                Diagnostics.failure("pin", e)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Minimizing with the screen on and no keyguard leaves the note visible;
        // locking (screen off / keyguard up) conceals it. The SECRET visibility
        // on the full note covers any gap before SCREEN_OFF is delivered.
        syncNotificationOnBackground("onPause", alwaysConceal = false)
    }

    override fun onStop() {
        super.onStop()
        syncNotificationOnBackground("onStop", alwaysConceal = false)
    }

    // singleTask relaunches (launcher icon, notification Open action)
    // arrive here instead of a new onCreate: keep the latest intent so
    // getIntent() never serves a stale one.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        receiveExternalAction(intent)
    }

    private fun applyBarAppearance(darkTheme: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).let {
            it.isAppearanceLightStatusBars = !darkTheme
            it.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    // Synchronous system-theme read for launch/resume, before any compose
    // state exists. Stored prefs resolve asynchronously in setContent and
    // onResume instead — never via a blocking read on the main thread.
    private fun isSystemDark(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
}
