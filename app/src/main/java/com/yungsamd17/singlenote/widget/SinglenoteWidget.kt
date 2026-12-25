package com.yungsamd17.singlenote.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yungsamd17.singlenote.MainActivity
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.data.AppDatabase
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.ui.accentScheme
import com.yungsamd17.singlenote.ui.toMonochrome
import com.yungsamd17.singlenote.util.ActionSecurity
import com.yungsamd17.singlenote.util.Diagnostics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val LOG_TAG = "widget"

/** Serializes renders so an older refresh can never overwrite a newer one. */
private val widgetRenderMutex = Mutex()

/**
 * Refreshes every Singlenote widget by rendering RemoteViews directly.
 *
 * There is no background worker session to lose: the app updates
 * AppWidgetManager on an IO coroutine and the launcher gets a finished
 * RemoteViews tree immediately.
 */
internal suspend fun refreshSinglenoteWidgets(context: Context) {
    val appContext = context.applicationContext
    withContext(Dispatchers.IO) {
        renderWidgets(appContext, widgetIdsOf(appContext), trigger = "refresh")
    }
}

private suspend fun renderWidgets(
    context: Context,
    ids: IntArray,
    trigger: String,
) {
    if (ids.isEmpty()) return
    withContext(Dispatchers.IO) {
        widgetRenderMutex.withLock {
            renderWidgetsLocked(context, ids, trigger)
        }
    }
}

private suspend fun renderWidgetsLocked(
    context: Context,
    ids: IntArray,
    trigger: String,
) {
    val dao = AppDatabase.get(context).noteDao()
    val note = dao.getActive()?.content.orEmpty()
    val prefs = NotePreferences.get(context)
    val appearance =
        WidgetAppearance(
            appAccent = prefs.accentColor.first(),
            appDynamicColors = prefs.dynamicColors.first(),
            appMonochrome = prefs.monochrome.first(),
            noteFont = prefs.fontFamily.first(),
            appFont = prefs.appFont.first(),
        )
    val manager = AppWidgetManager.getInstance(context)
    ids.forEach { id ->
        try {
            val style = WidgetStyleStore.get(context, id)
            val size = widgetSize(context, id)
            val openIntent =
                Intent(context, MainActivity::class.java)
                    .setData(Uri.parse("singlenote://widget/$id"))
                    .putExtra(MainActivity.EXTRA_WIDGET_ACTION, style.action)
                    .putExtra(ActionSecurity.EXTRA_TOKEN, ActionSecurity.token(context))
            val rendered =
                renderWidget(
                    context = context,
                    widgetId = id,
                    content = note,
                    style = style,
                    appearance = appearance,
                    size = size,
                    openIntent = openIntent,
                    scrollable = true,
                )
            manager.updateAppWidget(id, rendered.views)
            if (rendered.scrollable) {
                manager.notifyAppWidgetViewDataChanged(id, R.id.widget_list)
            }
            Diagnostics.event(
                LOG_TAG,
                "widget rendered (id=$id, trigger=$trigger, " +
                    "scrollable=${rendered.scrollable}, size=${size.width.value}x${size.height.value}dp)",
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Diagnostics.failure(LOG_TAG, error)
        }
    }
}

private fun widgetIdsOf(context: Context): IntArray =
    AppWidgetManager.getInstance(context)
        .getAppWidgetIds(ComponentName(context, SinglenoteWidgetReceiver::class.java))

internal data class WidgetSizeDip(val width: Int, val height: Int)

/**
 * Resolve the widget size in dp.
 *
 * Orientation-aware, like the platform does: portrait uses
 * (MIN_WIDTH, MAX_HEIGHT), landscape uses (MAX_WIDTH, MIN_HEIGHT). On
 * Android 12+ `OPTION_APPWIDGET_SIZES` (dips) is preferred, choosing the
 * entry matching the current orientation. Missing or zero values fall back
 * to the other bound, then to the provider's declared minimum, then to
 * sensible defaults. [providerMinWidthPx] / [providerMinHeightPx] come from
 * `AppWidgetProviderInfo` and are converted from pixels with [density].
 */
internal fun resolveWidgetSize(
    minWidthDp: Int,
    maxWidthDp: Int,
    minHeightDp: Int,
    maxHeightDp: Int,
    sizesDp: List<WidgetSizeDip>,
    density: Float,
    portrait: Boolean,
    providerMinWidthPx: Int,
    providerMinHeightPx: Int,
    defaultWidthDp: Int = 110,
    defaultHeightDp: Int = 40,
): Pair<Float, Float> {
    val safeDensity = density.coerceAtLeast(0.1f)
    val candidates = sizesDp.filter { it.width > 0 && it.height > 0 }
    if (candidates.isNotEmpty()) {
        val match =
            candidates.firstOrNull { if (portrait) it.height >= it.width else it.width >= it.height }
                ?: candidates.first()
        return match.width.toFloat() to match.height.toFloat()
    }
    val widthPrimary = if (portrait) minWidthDp else maxWidthDp
    val widthSecondary = if (portrait) maxWidthDp else minWidthDp
    val heightPrimary = if (portrait) maxHeightDp else minHeightDp
    val heightSecondary = if (portrait) minHeightDp else maxHeightDp
    val width =
        firstPositive(widthPrimary, widthSecondary, minWidthDp, maxWidthDp)?.toFloat()
            ?: ((providerMinWidthPx / safeDensity).takeIf { it > 0f } ?: defaultWidthDp.toFloat())
    val height =
        firstPositive(heightPrimary, heightSecondary, minHeightDp, maxHeightDp)?.toFloat()
            ?: ((providerMinHeightPx / safeDensity).takeIf { it > 0f } ?: defaultHeightDp.toFloat())
    return width to height
}

private fun firstPositive(vararg values: Int): Int? = values.firstOrNull { it > 0 }

/**
 * Conservative estimate of whether the note fits the viewport without
 * scrolling. A slightly wide advance per character over-counts wrapped
 * lines, so anything borderline returns false (use the scrolling branch)
 * and the tap target is never shrunk. [lineSpacingMultiplier] approximates
 * Android line height.
 */
internal fun widgetNoteFits(
    noteText: String,
    textSizePx: Float,
    availableWidthPx: Float,
    availableHeightPx: Float,
    lineSpacingMultiplier: Float = 1.3f,
): Boolean {
    if (availableWidthPx <= 0f || availableHeightPx <= 0f) return false
    if (noteText.isEmpty()) return true
    val advance = (textSizePx * 0.62f).coerceAtLeast(1f)
    val charsPerLine = (availableWidthPx / advance).coerceAtLeast(1f)
    val lineHeight = (textSizePx * lineSpacingMultiplier).coerceAtLeast(1f)
    var lines = 0
    for (rawLine in noteText.split('\n')) {
        val len = rawLine.length
        lines += if (len == 0) 1 else kotlin.math.ceil(len / charsPerLine).toInt()
    }
    return lines * lineHeight <= availableHeightPx
}

/** The size the launcher gave the widget, used to lay the content out. */
private fun widgetSize(context: Context, appWidgetId: Int): DpSize {
    val appWidgetManager = AppWidgetManager.getInstance(context)
    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
    val density = context.resources.displayMetrics.density
    val portrait =
        context.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // AppWidgetManager documents OPTION_APPWIDGET_SIZES as dips already; do
    // not divide by density (that shrank the computed viewport to a few dp).
    val sizesDp: List<WidgetSizeDip> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION", "UNCHECKED_CAST")
            val raw =
                try {
                    (options.getParcelableArrayList<android.os.Parcelable>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                        as? java.util.List<*>).orEmpty()
                } catch (_: Throwable) {
                    emptyList<Any?>()
                }
            raw.mapNotNull { element ->
                when (element) {
                    is android.util.SizeF -> WidgetSizeDip(element.width.toInt(), element.height.toInt())
                    is android.util.Size -> WidgetSizeDip(element.width, element.height)
                    else -> null
                }
            }
        } else {
            emptyList()
        }
    val info = appWidgetManager.getAppWidgetInfo(appWidgetId)
    val (widthDp, heightDp) =
        resolveWidgetSize(
            minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
            maxWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0),
            minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
            maxHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0),
            sizesDp = sizesDp,
            density = density,
            portrait = portrait,
            providerMinWidthPx = info?.minWidth ?: 0,
            providerMinHeightPx = info?.minHeight ?: 0,
        )
    return DpSize(widthDp.dp, heightDp.dp)
}

class SinglenoteWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateAsync(context, appWidgetIds, trigger = "update")
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        updateAsync(context, intArrayOf(appWidgetId), trigger = "options")
    }

    override fun onRestored(
        context: Context,
        oldWidgetIds: IntArray,
        newWidgetIds: IntArray,
    ) {
        updateAsync(context, newWidgetIds, trigger = "restore")
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetStyleStore.remove(context, it) }
        super.onDeleted(context, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            // Our own resource changes repaint every widget: day/night/system
            // colors, wallpaper contrast and the localized brand text.
            Intent.ACTION_CONFIGURATION_CHANGED,
            Intent.ACTION_WALLPAPER_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            -> updateAsync(context, ids = null, trigger = "system")
            else -> super.onReceive(context, intent)
        }
    }

    private fun updateAsync(context: Context, ids: IntArray?, trigger: String) {
        val pendingResult = runCatching { goAsync() }.getOrNull()
        val appContext = context.applicationContext
        receiverScope.launch {
            try {
                val targets = ids ?: widgetIdsOf(appContext)
                renderWidgets(appContext, targets, trigger)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                Diagnostics.failure(LOG_TAG, error)
            } finally {
                pendingResult?.finish()
            }
        }
    }
}

/** The receiver's renders outlive the broadcast, but not the process. */
private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

internal fun widgetFontSize(size: String): Int =
    when (size) {
        "small" -> 14
        "medium" -> 16
        "large" -> 20
        else -> size.toIntOrNull()?.coerceIn(10, 36) ?: 16
    }

internal fun widgetAccent(
    context: Context,
    key: String,
    dark: Boolean,
    dynamic: Boolean = false,
    monochrome: Boolean = false,
): Color {
    val scheme =
        if (dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            accentScheme(key, dark)
        }
    return if (monochrome) scheme.toMonochrome().primary else scheme.primary
}

/**
 * Match the visible top and left edges when the note is the first line. Android TextView includes
 * font padding, which grows with the chosen sp size.
 */
internal fun widgetNoteTopPadding(context: Context, fontSize: Int): androidx.compose.ui.unit.Dp {
    val metrics = context.resources.displayMetrics
    val paint =
        android.graphics.Paint().apply {
            textSize =
                android.util.TypedValue.applyDimension(
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    fontSize.toFloat(),
                    metrics,
                )
            typeface = android.graphics.Typeface.DEFAULT
        }
    // Use a stable cap-height sample so edits do not make the card jump.
    val sample = "H"
    val bounds = android.graphics.Rect()
    paint.getTextBounds(sample, 0, sample.length, bounds)
    val glyphInsetTop = bounds.top - paint.fontMetricsInt.top
    val glyphInsetLeft = bounds.left
    return (14f + (glyphInsetLeft - glyphInsetTop) / metrics.density).coerceIn(0f, 14f).dp
}

/** Legacy per-widget wallpaper selection now follows the app's Dynamic colors setting. */
internal fun widgetAccentSetting(stored: String?): String =
    if (stored == null || stored == NotePreferences.ACCENT_SYSTEM) "app" else stored

internal fun widgetTextHeight(context: Context, fontSize: Int): androidx.compose.ui.unit.Dp {
    val metrics = context.resources.displayMetrics
    val paint =
        android.graphics.Paint().apply {
            textSize =
                android.util.TypedValue.applyDimension(
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    fontSize.toFloat(),
                    metrics,
                )
            typeface = android.graphics.Typeface.DEFAULT
        }
    val font = paint.fontMetricsInt
    return ((font.bottom - font.top) / metrics.density).dp
}
