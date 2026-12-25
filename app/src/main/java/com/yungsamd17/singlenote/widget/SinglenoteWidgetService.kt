package com.yungsamd17.singlenote.widget

import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.yungsamd17.singlenote.R

/**
 * Serves the single tall note row for scrolling widgets.
 *
 * The widget renders all style data into the adapter intent, so the service
 * never touches the database or preferences and cannot race a later note edit.
 */
class SinglenoteWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        SinglenoteWidgetFactory(applicationContext, intent)
}

private class SinglenoteWidgetFactory(
    private val context: Context,
    private val intent: Intent,
) : RemoteViewsService.RemoteViewsFactory {

    private val noteText: String by lazy {
        intent.getStringExtra(EXTRA_WIDGET_NOTE_TEXT).orEmpty()
    }
    private val textColor: Int
        get() = intent.getIntExtra(EXTRA_WIDGET_TEXT_COLOR, android.graphics.Color.BLACK)
    private val textSizeSp: Float
        get() = intent.getFloatExtra(EXTRA_WIDGET_TEXT_SIZE_SP, 16f)
    private val fontFamily: String?
        get() = intent.getStringExtra(EXTRA_WIDGET_FONT_FAMILY)
    private val minHeightPx: Int
        get() = intent.getIntExtra(EXTRA_WIDGET_MIN_HEIGHT_PX, 0)

    override fun onCreate() = Unit

    override fun onDataSetChanged() = Unit

    override fun onDestroy() = Unit

    override fun getCount(): Int = 1

    override fun getViewAt(position: Int): RemoteViews? {
        if (position != 0) return null
        val views = RemoteViews(context.packageName, R.layout.widget_scroll_item)
        views.setTextViewText(
            R.id.widget_item_text,
            widgetStyledText(noteText, fontFamily),
        )
        views.setTextViewTextSize(
            R.id.widget_item_text,
            TypedValue.COMPLEX_UNIT_SP,
            textSizeSp,
        )
        views.setTextColor(R.id.widget_item_text, textColor)
        if (minHeightPx > 0) {
            // The row always covers the visible viewport, so a borderline
            // note cannot leave an untappable blank strip under the text.
            views.setInt(R.id.widget_item_root, "setMinimumHeight", minHeightPx)
        }
        // The TextView itself receives the fill-in click, so a tap directly
        // over the note text opens the app; the row root keeps blank-row taps
        // working. A drag is still caught by the ListView and scrolls normally.
        views.setOnClickFillInIntent(R.id.widget_item_root, Intent())
        views.setOnClickFillInIntent(R.id.widget_item_text, Intent())
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = position.toLong()

    override fun hasStableIds(): Boolean = true
}
