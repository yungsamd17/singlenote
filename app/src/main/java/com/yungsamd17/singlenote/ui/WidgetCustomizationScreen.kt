package com.yungsamd17.singlenote.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.widget.SinglenoteWidgetReceiver
import com.yungsamd17.singlenote.widget.WidgetAppearance
import com.yungsamd17.singlenote.widget.WidgetEditorContent
import com.yungsamd17.singlenote.widget.WidgetOptions
import com.yungsamd17.singlenote.widget.WidgetOptionsSaver
import com.yungsamd17.singlenote.widget.WidgetStyleStore
import com.yungsamd17.singlenote.widget.refreshSinglenoteWidgets
import com.yungsamd17.singlenote.widget.rememberAddWidgetRequest
import com.yungsamd17.singlenote.widget.renderWidgetPreview
import kotlinx.coroutines.launch

/**
 * In-app widget customization. Unlike the add-widget configuration activity,
 * this works on the remembered style and applies it to every widget already on
 * the home screen, with a save FAB that only appears after a real change.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetCustomizationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val addWidget = rememberAddWidgetRequest(snackbarHostState)
    val systemDark = isSystemInDarkTheme()

    val prefs = remember { NotePreferences.get(context.applicationContext) }
    val appAccent by prefs.accentColor.collectAsStateWithLifecycle(initialValue = NotePreferences.ACCENT_DEFAULT)
    val appTheme by prefs.themeMode.collectAsStateWithLifecycle(initialValue = NotePreferences.THEME_SYSTEM)
    val dynamic by prefs.dynamicColors.collectAsStateWithLifecycle(initialValue = false)
    val amoled by prefs.amoled.collectAsStateWithLifecycle(initialValue = false)
    val monochrome by prefs.monochrome.collectAsStateWithLifecycle(initialValue = false)
    val appFont by prefs.appFont.collectAsStateWithLifecycle(initialValue = "system")
    val noteFont by prefs.fontFamily.collectAsStateWithLifecycle(initialValue = NotePreferences.FONT_DEFAULT)

    val appDark =
        when (appTheme) {
            NotePreferences.THEME_LIGHT -> false
            NotePreferences.THEME_DARK -> true
            else -> systemDark
        }
    val baseScheme =
        if (dynamic && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            if (appDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            accentScheme(appAccent, appDark)
        }
    val colored = if (monochrome) baseScheme.toMonochrome() else baseScheme
    val scheme =
        if (amoled && appDark) {
            colored.copy(
                surface = androidx.compose.ui.graphics.Color.Black,
                background = androidx.compose.ui.graphics.Color.Black,
            )
        } else {
            colored
        }
    val initialOptions =
        remember {
            try {
                WidgetStyleStore.remembered(context) ?: WidgetOptions()
            } catch (_: Exception) {
                WidgetOptions()
            }
        }
    var options by rememberSaveable(stateSaver = WidgetOptionsSaver) {
        mutableStateOf(initialOptions)
    }
    var savedOptions by rememberSaveable(stateSaver = WidgetOptionsSaver) {
        mutableStateOf(initialOptions)
    }
    val dirty = options != savedOptions

    // Live preview built with the same renderer as the home-screen widget.
    val previewText = stringResource(R.string.widget_preview_note)
    val brand = stringResource(R.string.app_name)
    val previewViews =
        remember(
            options,
            appAccent,
            dynamic,
            monochrome,
            noteFont,
            appFont,
            previewText,
            brand,
            scheme.background,
        ) {
            renderWidgetPreview(
                context = context,
                options = options,
                noteText = previewText,
                appearance =
                    WidgetAppearance(
                        appAccent = appAccent,
                        appDynamicColors = dynamic,
                        appMonochrome = monochrome,
                        noteFont = noteFont,
                        appFont = appFont,
                    ),
                backdropColor = scheme.background,
                brand = brand,
            )
        }

    fun save() {
        val persisted =
            try {
                WidgetStyleStore.remember(context, options)
                val ids =
                    try {
                        AppWidgetManager.getInstance(context)
                            .getAppWidgetIds(ComponentName(context, SinglenoteWidgetReceiver::class.java))
                    } catch (_: Exception) {
                        // The remembered style is enough for the next widget
                        // even when the launcher refuses to enumerate the
                        // current ones.
                        IntArray(0)
                    }
                ids.forEach { WidgetStyleStore.set(context, it, options) }
                true
            } catch (_: Exception) {
                false
            }
        if (!persisted) {
            scope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.widget_save_failed))
            }
            return
        }
        savedOptions = options
        scope.launch {
            try { refreshSinglenoteWidgets(context) } catch (_: Exception) { }
            snackbarHostState.showSnackbar(context.getString(R.string.widget_saved))
        }
    }

    MaterialTheme(colorScheme = scheme, typography = appTypography(appFont)) {
        SettingsPage(
            stringResource(R.string.widget_customize),
            onBack,
            snackbarHost = {
                SwipeableSnackbarHost(snackbarHostState, modifier = AppSnackbarHostModifier)
            },
            floatingActionButton = {
                if (dirty) {
                    TooltipBubble(tooltip = stringResource(R.string.widget_save)) {
                        FloatingActionButton(onClick = ::save, shape = CircleShape) {
                            Icon(Icons.Filled.Save, contentDescription = null)
                        }
                    }
                }
            },
            actions = {
                TooltipIconButton(
                    tooltip = stringResource(R.string.widget_add_home),
                    onClick = addWidget,
                ) {
                    Icon(
                        Icons.Outlined.DashboardCustomize,
                        contentDescription = stringResource(R.string.widget_add_home),
                    )
                }
            },
        ) {
            WidgetEditorContent(
                options = options,
                onOptionsChange = { options = it },
                previewViews = previewViews,
            )
        }
    }
}
