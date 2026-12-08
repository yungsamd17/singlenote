package com.yungsamd17.singlenote.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatPaint
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.lifecycle.lifecycleScope
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.ui.AppTopBar
import com.yungsamd17.singlenote.ui.SettingsGroup
import com.yungsamd17.singlenote.ui.SettingsSectionHeader
import com.yungsamd17.singlenote.ui.ToggleRow
import com.yungsamd17.singlenote.ui.accentScheme
import com.yungsamd17.singlenote.ui.toGray
import com.yungsamd17.singlenote.ui.toMonochrome
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalGlanceRemoteViewsApi::class, ExperimentalMaterial3Api::class)
class WidgetConfigurationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        val widgetId =
            intent?.getIntExtra(
                AppWidgetManager.EXTRA_APPWIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (
            widgetId == AppWidgetManager.INVALID_APPWIDGET_ID ||
                AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider !=
                    android.content.ComponentName(this, SinglenoteWidgetReceiver::class.java)
        ) {
            finish()
            return
        }
        val isEditingWidget = WidgetStyleStore.exists(this, widgetId)
        // The stored theme lives in DataStore, so it cannot be read before the
        // first frame without blocking the UI thread. Match the launch window
        // to the system theme (like MainActivity) and let the content wait for
        // the stored theme instead of flashing the system one.
        val startDark = isSystemDark()
        val launchDynamic =
            getSharedPreferences("launch_theme", Context.MODE_PRIVATE).getBoolean("dynamic", false)
        val launchMonochrome =
            getSharedPreferences("launch_theme", Context.MODE_PRIVATE).getBoolean("monochrome", false)
        val launchColor =
            if (launchDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val background =
                    (if (startDark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this))
                        .background
                (if (launchMonochrome) background.toGray() else background).toArgb()
            } else {
                ContextCompat.getColor(
                    this,
                    if (startDark) R.color.launch_background_dark else R.color.launch_background,
                )
            }
        window.setBackgroundDrawable(ColorDrawable(launchColor))
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !startDark
            isAppearanceLightNavigationBars = !startDark
        }
        setContent {
            val systemDark = isSystemInDarkTheme()
            val prefs = NotePreferences.get(applicationContext)
            // Null until DataStore emits: the first frame must not fall back to
            // the system theme or the default accent, or the toolbar flashes
            // the wrong theme for a frame before the stored one arrives.
            val appTheme by produceState<String?>(null) { prefs.themeMode.collect { value = it } }
            val appAccent by produceState<String?>(null) { prefs.accentColor.collect { value = it } }
            val dynamic by produceState<Boolean?>(null) { prefs.dynamicColors.collect { value = it } }
            val amoled by produceState<Boolean?>(null) { prefs.amoled.collect { value = it } }
            val monochrome by produceState<Boolean?>(null) { prefs.monochrome.collect { value = it } }
            val appFont by produceState<String?>(null) { prefs.appFont.collect { value = it } }
            val noteFont by produceState<String?>(null) { prefs.fontFamily.collect { value = it } }
            // Paint nothing until every stored value that shapes the theme
            // has arrived.
            if (appTheme == null || appAccent == null || dynamic == null || amoled == null ||
                monochrome == null || appFont == null || noteFont == null
            ) {
                return@setContent
            }
            // Locals: delegated properties keep their nullable type (and can't
            // be smart-cast), so re-assert non-null here.
            val theme: String = appTheme ?: return@setContent
            val accentKey: String = appAccent ?: return@setContent
            val dynamicColors: Boolean = dynamic ?: return@setContent
            val amoledColors: Boolean = amoled ?: return@setContent
            val monochromeColors: Boolean = monochrome ?: return@setContent
            val appFontKey: String = appFont ?: return@setContent
            val noteFontKey: String = noteFont ?: return@setContent
            val appDark =
                when (theme) {
                    NotePreferences.THEME_LIGHT -> false
                    NotePreferences.THEME_DARK -> true
                    else -> systemDark
                }
            val baseScheme =
                if (
                    dynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ) {
                    if (appDark) dynamicDarkColorScheme(this) else dynamicLightColorScheme(this)
                } else accentScheme(accentKey, appDark)
            // Monochrome wins over the accent and the wallpaper colors.
            val colorScheme = if (monochromeColors) baseScheme.toMonochrome() else baseScheme
            val scheme =
                if (amoledColors && appDark)
                    colorScheme.copy(
                        surface = androidx.compose.ui.graphics.Color.Black,
                        background = androidx.compose.ui.graphics.Color.Black,
                    )
                else colorScheme
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !appDark
                    isAppearanceLightNavigationBars = !appDark
                }
                window.setBackgroundDrawable(ColorDrawable(scheme.background.toArgb()))
            }
            var options by remember { mutableStateOf(WidgetStyleStore.get(this, widgetId)) }
            // The settings are remembered while they change, so a widget that
            // is added later starts with them instead of the defaults. The
            // settings of this widget itself are stored when it is confirmed.
            LaunchedEffect(options) {
                WidgetStyleStore.remember(this@WidgetConfigurationActivity, options)
            }
            val previewText = stringResource(R.string.widget_preview_note)
            val brand = stringResource(R.string.app_name)
            val renderer = remember { GlanceRemoteViews() }
            var previewViews by remember {
                mutableStateOf<android.widget.RemoteViews?>(
                    widgetPreviewPlaceholder(this@WidgetConfigurationActivity),
                )
            }
            LaunchedEffect(options, accentKey, dynamicColors, monochromeColors, noteFontKey, appFontKey, previewText, brand, scheme.background) {
                previewViews =
                    renderer
                        .compose(
                            context = this@WidgetConfigurationActivity,
                            size = DpSize(320.dp, 120.dp),
                        ) {
                            WidgetContent(
                                openIntent = null,
                                content = previewText,
                                fallbackHint = previewText,
                                style = options,
                                appAccent = accentKey,
                                noteFont = noteFontKey,
                                appFont = appFontKey,
                                context = this@WidgetConfigurationActivity,
                                brand = brand,
                                appDynamicColors = dynamicColors,
                                appMonochrome = monochromeColors,
                                scrollable = false,
                                // The preview sits on the activity background,
                                // not on the home-screen wallpaper.
                                backdropColor = scheme.background,
                            )
                        }
                        .remoteViews
            }
            MaterialTheme(
                colorScheme = scheme,
                typography = com.yungsamd17.singlenote.ui.appTypography(appFontKey),
            ) {
                Scaffold(
                    containerColor = scheme.surface,
                    topBar = {
                        // Same title as the in-app screen, with no extra actions:
                        // the system owns the finish/cancel flow here.
                        AppTopBar(
                            title = { Text(stringResource(R.string.widget_customize)) },
                            colors =
                                TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = scheme.surface,
                                    navigationIconContentColor = scheme.onSurface,
                                    titleContentColor = scheme.onSurface,
                                    actionIconContentColor = scheme.onSurface,
                                ),
                        )
                    },
                ) { padding ->
                    // Scaffold's padding already accounts for the top bar;
                    // adding safeDrawingPadding here would inset the content
                    // twice and push the preview far below the toolbar.
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        Column(
                            Modifier.weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                        ) {
                            WidgetEditorContent(
                                options = options,
                                onOptionsChange = { options = it },
                                previewViews = previewViews,
                            )
                        }
                        Button(
                            onClick = {
                                WidgetStyleStore.set(this@WidgetConfigurationActivity, widgetId, options)
                                lifecycleScope.launch {
                                    refreshSinglenoteWidgets(this@WidgetConfigurationActivity)
                                    setResult(
                                        Activity.RESULT_OK,
                                        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
                                    )
                                    finish()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                stringResource(
                                    if (isEditingWidget) R.string.widget_config_update
                                    else R.string.widget_config_add
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    // Synchronous system-theme read for the launch window, before any Compose
    // state exists. The stored theme resolves asynchronously in setContent.
    private fun isSystemDark(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
}
