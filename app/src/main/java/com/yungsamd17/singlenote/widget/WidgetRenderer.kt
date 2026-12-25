package com.yungsamd17.singlenote.widget

import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.yungsamd17.singlenote.MainActivity
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.ui.toMonochrome
import com.yungsamd17.singlenote.util.Diagnostics
import kotlin.math.roundToInt

/** App-level values every widget render shares. */
internal data class WidgetAppearance(
    val appAccent: String,
    val appDynamicColors: Boolean,
    val appMonochrome: Boolean,
    val noteFont: String,
    val appFont: String,
)

/** The RemoteViews and which layout branch they use. */
internal data class RenderedWidget(
    val views: RemoteViews,
    val scrollable: Boolean,
)

internal const val EXTRA_WIDGET_NOTE_TEXT = "widget_note_text"
internal const val EXTRA_WIDGET_TEXT_COLOR = "widget_text_color"
internal const val EXTRA_WIDGET_TEXT_SIZE_SP = "widget_text_size_sp"
internal const val EXTRA_WIDGET_FONT_FAMILY = "widget_font_family"
internal const val EXTRA_WIDGET_MIN_HEIGHT_PX = "widget_min_height_px"

/**
 * Builds a widget RemoteViews tree with direct Android RemoteViews.
 *
 * Interaction is deliberately explicit:
 *  - A note that fits renders as static TextViews under a root that owns the
 *    only click target. Nothing inside the card intercepts touches, so any
 *    press opens the app and the launcher highlights the whole card.
 *  - A note that overflows renders in a ListView. The root still handles taps
 *    on the title/padding, while the single tall list item owns taps and drags
 *    in the note viewport: the note TextView and the row root both carry a
 *    fill-in intent that opens through the collection template, while the
 *    ListView intercepts drags to scroll. The item fills the visible viewport,
 *    so its click target and press feedback cover the note area too.
 */
internal fun renderWidget(
    context: Context,
    widgetId: Int,
    content: String,
    style: WidgetOptions,
    appearance: WidgetAppearance,
    size: DpSize,
    openIntent: Intent?,
    scrollable: Boolean = true,
    backdropColor: Color? = null,
    brand: String = context.getString(R.string.app_name),
    fallbackHint: String = context.getString(R.string.hint_write_one_thing),
): RenderedWidget {
    val noteTypeface = widgetSystemFontFamily(appearance.noteFont, appearance.appFont)
    val followApp = widgetAccentSetting(style.accent) == "app"
    val accentKey = if (followApp) appearance.appAccent else style.accent
    val monochrome = followApp && appearance.appMonochrome
    val materialYou =
        followApp && appearance.appDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dynamicLight = if (materialYou) dynamicLightColorScheme(context) else null
    val dynamicDark = if (materialYou) dynamicDarkColorScheme(context) else null
    val lightScheme = if (monochrome) dynamicLight?.toMonochrome() else dynamicLight
    val darkScheme = if (monochrome) dynamicDark?.toMonochrome() else dynamicDark
    val opacity = style.opacity.coerceIn(0, 100) / 100f
    val lightCard = lightScheme?.surfaceContainerHigh ?: Color(0xFFECE6F0)
    val darkCard = darkScheme?.surfaceContainerHigh ?: Color(0xFF2B2930)
    val lightText = lightScheme?.onSurface ?: Color(0xFF1D1B20)
    val darkText = darkScheme?.onSurface ?: Color(0xFFE6E0E9)
    val lightAccent = widgetAccent(context, accentKey, false, materialYou, monochrome)
    val darkAccent = widgetAccent(context, accentKey, true, materialYou, monochrome)

    val systemDark =
        context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
    val darkTheme =
        when (style.theme) {
            "light" -> false
            "dark" -> true
            else -> systemDark
        }
    val themeBackground = if (darkTheme) darkCard else lightCard

    // Pick the ink by WCAG contrast against the card composited over the real
    // backdrop at this opacity. At full opacity that is the card itself.
    val backdrop = backdropColor ?: wallpaperBackdrop(context)
    val effectiveBackground =
        backdrop?.let { WidgetContrast.composite(themeBackground, it, opacity) }
    val prefersDarkInk =
        effectiveBackground?.let { WidgetContrast.prefersDarkInk(lightText, darkText, it) }
    val foregroundColor =
        when {
            prefersDarkInk == null -> if (darkTheme) darkText else lightText
            prefersDarkInk -> lightText
            else -> darkText
        }
    val accentColor =
        if (prefersDarkInk == null) {
            if (darkTheme) darkAccent else lightAccent
        } else {
            widgetAccent(context, accentKey, !prefersDarkInk, materialYou, monochrome)
        }
    val backgroundAlpha = (opacity * 255f).roundToInt().coerceIn(0, 255)

    val textSize = widgetFontSize(style.size)
    val noteText = content.ifBlank { fallbackHint }
    val topPadding = if (style.showTitle) 10.dp else widgetNoteTopPadding(context, textSize)
    val titleHeight = if (style.showTitle) widgetTextHeight(context, style.titleSize) else 0.dp
    val viewportHeight =
        (size.height - topPadding - 14.dp - titleHeight).coerceAtLeast(0.dp)

    val displayMetrics = context.resources.displayMetrics
    val density = displayMetrics.density.coerceAtLeast(0.1f)
    val textSizePx =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP,
            textSize.toFloat(),
            displayMetrics,
        )
    val availableWidthPx = ((size.width.value - 28f) * density).coerceAtLeast(0f)
    val availableHeightPx = (viewportHeight.value * density).coerceAtLeast(0f)
    val noteFits =
        runCatching {
            widgetNoteFits(noteText, textSizePx, availableWidthPx, availableHeightPx)
        }.getOrDefault(false)
    val useList = scrollable && !noteFits

    runCatching {
        Diagnostics.event(
            "widget",
            "size=${size.width.value}x${size.height.value}dp" +
                " viewport=$viewportHeight" +
                " branch=${if (useList) "scrolling" else "static"}" +
                " scrollableParam=$scrollable" +
                " noteFits=$noteFits" +
                " viewportPx=${availableWidthPx.toInt()}x${availableHeightPx.toInt()}",
        )
    }

    val layout = if (useList) R.layout.widget_card_scroll else R.layout.widget_card
    val views = RemoteViews(context.packageName, layout)
    // Tint the white shape to the theme card color and set the alpha on the
    // ImageView itself: ImageView.setColorFilter uses SRC_ATOP, which keeps
    // the opaque drawable's alpha and would ignore a translucent color.
    views.setInt(R.id.widget_background, "setColorFilter", themeBackground.copy(alpha = 1f).toArgb())
    views.setInt(R.id.widget_background, "setImageAlpha", backgroundAlpha)
    views.setViewPadding(
        R.id.widget_content,
        dpToPx(context, 14f),
        dpToPx(context, topPadding.value),
        dpToPx(context, 14f),
        dpToPx(context, 14f),
    )

    if (style.showTitle) {
        views.setViewVisibility(R.id.widget_title_row, View.VISIBLE)
        views.setTextViewTextSize(
            R.id.widget_title_bold,
            TypedValue.COMPLEX_UNIT_SP,
            style.titleSize.toFloat(),
        )
        views.setTextViewTextSize(
            R.id.widget_title_rest,
            TypedValue.COMPLEX_UNIT_SP,
            style.titleSize.toFloat(),
        )
        views.setTextColor(R.id.widget_title_bold, accentColor.toArgb())
        views.setTextColor(R.id.widget_title_rest, accentColor.toArgb())
        val boldPrefix = context.getString(R.string.brand_bold_prefix)
        if (brand.startsWith(boldPrefix)) {
            val rest = brand.removePrefix(boldPrefix)
            views.setViewVisibility(R.id.widget_title_bold, View.VISIBLE)
            views.setTextViewText(R.id.widget_title_bold, boldPrefix)
            views.setViewVisibility(
                R.id.widget_title_rest,
                if (rest.isEmpty()) View.GONE else View.VISIBLE,
            )
            views.setTextViewText(R.id.widget_title_rest, rest)
        } else {
            views.setViewVisibility(R.id.widget_title_bold, View.GONE)
            views.setViewVisibility(R.id.widget_title_rest, View.VISIBLE)
            views.setTextViewText(R.id.widget_title_rest, brand)
        }
    } else {
        views.setViewVisibility(R.id.widget_title_row, View.GONE)
    }

    if (openIntent != null) {
        val rootIntent = PendingIntent.getActivity(
            context,
            widgetId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, rootIntent)
    }

    if (!useList) {
        views.setTextViewText(R.id.widget_note_text, widgetStyledText(noteText, noteTypeface))
        views.setTextViewTextSize(
            R.id.widget_note_text,
            TypedValue.COMPLEX_UNIT_SP,
            textSize.toFloat(),
        )
        views.setTextColor(R.id.widget_note_text, foregroundColor.toArgb())
    } else {
        val foregroundArgb = foregroundColor.toArgb()
        val minHeightPx = (viewportHeight.value * density).toInt().coerceAtLeast(0)
        // The data URI keys the bound factory: include every baked value so a
        // resize or style change rebinds instead of reusing stale row extras.
        val revision =
            listOf(
                noteText.hashCode(),
                noteText.length,
                textSize,
                minHeightPx,
                foregroundArgb,
                noteTypeface.orEmpty(),
            ).joinToString("-")
        val adapterIntent =
            Intent(context, SinglenoteWidgetService::class.java).apply {
                data = Uri.parse("singlenote://widget/$widgetId/list?rev=$revision")
                putExtra(EXTRA_WIDGET_NOTE_TEXT, noteText)
                putExtra(EXTRA_WIDGET_TEXT_COLOR, foregroundArgb)
                putExtra(EXTRA_WIDGET_TEXT_SIZE_SP, textSize.toFloat())
                putExtra(EXTRA_WIDGET_FONT_FAMILY, noteTypeface)
                putExtra(EXTRA_WIDGET_MIN_HEIGHT_PX, minHeightPx)
            }
        views.setRemoteAdapter(widgetId, R.id.widget_list, adapterIntent)
        if (openIntent != null) {
            // Fill-in intents are merged into this template, so it must stay
            // mutable; set the component explicitly and keep the action behind
            // the same token check as any other widget launch.
            val templateIntent =
                Intent(context, MainActivity::class.java)
                    .putExtras(openIntent)
                    .setData(Uri.parse("singlenote://widget/$widgetId/list-action"))
            val template =
                PendingIntent.getActivity(
                    context,
                    widgetId,
                    templateIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )
            views.setPendingIntentTemplate(R.id.widget_list, template)
        }
    }

    return RenderedWidget(views = views, scrollable = useList)
}

/** Builds the same RemoteViews look for the customization previews. */
internal fun renderWidgetPreview(
    context: Context,
    options: WidgetOptions,
    noteText: String,
    appearance: WidgetAppearance,
    backdropColor: Color? = null,
    brand: String = context.getString(R.string.app_name),
): RemoteViews =
    renderWidget(
        context = context,
        widgetId = 0,
        content = noteText,
        style = options,
        appearance = appearance,
        size = DpSize(320.dp, 120.dp),
        openIntent = null,
        scrollable = false,
        backdropColor = backdropColor,
        brand = brand,
        fallbackHint = noteText,
    ).views

/** A note text with the same system font family choice the editor/widget uses. */
internal fun widgetStyledText(noteText: String, fontFamily: String?): CharSequence {
    if (fontFamily.isNullOrBlank() || noteText.isEmpty()) return noteText
    return SpannableString(noteText).apply {
        setSpan(TypefaceSpan(fontFamily), 0, noteText.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
    }
}

/**
 * RemoteViews cannot load the app's bundled TTFs, so map the note font to the
 * closest system family instead of ignoring the choice.
 */
internal fun widgetSystemFontFamily(noteFont: String, appFont: String): String? =
    when (noteFont) {
        "mono" -> "monospace"
        "serif" -> "serif"
        "app" -> if (appFont == "slab") "serif" else "sans-serif"
        else -> null
    }

private fun dpToPx(context: Context, dp: Float): Int =
    (dp * context.resources.displayMetrics.density + 0.5f).toInt()

/**
 * The wallpaper color behind the widget, or null when unavailable. The primary
 * swatch is used rather than the system's light/dark hints: a wallpaper with a
 * small bright subject (e.g. a light car on a dark background) gets a "light"
 * hint even where the widget actually sits, which produced unreadable text.
 */
private fun wallpaperBackdrop(context: Context): Color? =
    try {
        val primary =
            WallpaperManager.getInstance(context)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                ?.primaryColor ?: return null
        Color(primary.red(), primary.green(), primary.blue())
    } catch (_: Exception) {
        null
    }
