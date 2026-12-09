package com.yungsamd17.singlenote.ui

import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus

/**
 * The editor's text toolbar: the platform floating menu (Copy, Paste, Cut,
 * Select all) with an Open link item added whenever the selection is a link.
 *
 * Compose's platform toolbar classes are internal, so the link item cannot
 * be added to the platform menu itself. This toolbar therefore builds the
 * same floating ActionMode the platform builds — same items, in the same
 * order, shown as action when there is room, each finishing the mode after
 * its action — and adds Open link after them when the selection is a link.
 * The titles come from the app's strings so they follow the app language,
 * not the system one.
 */
class LinkTextToolbar(
    private val view: View,
    private val copyTitle: () -> String,
    private val pasteTitle: () -> String,
    private val cutTitle: () -> String,
    private val selectAllTitle: () -> String,
    private val openLinkTitle: () -> String,
    private val selectedText: () -> String?,
    private val onOpenLink: (String) -> Unit,
) : TextToolbar {

    private var actionMode: ActionMode? = null
    private var toolbarStatus = TextToolbarStatus.Hidden
    private var menuState: LinkMenuState? = null

    private val modeCallback = object : ActionMode.Callback2() {
        override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
            // Every item is added once; visibility follows the callbacks
            // and the link, refreshed in onPrepareActionMode.
            addItem(menu, MENU_ITEM_COPY, 0, copyTitle())
            addItem(menu, MENU_ITEM_PASTE, 1, pasteTitle())
            addItem(menu, MENU_ITEM_CUT, 2, cutTitle())
            addItem(menu, MENU_ITEM_SELECT_ALL, 3, selectAllTitle())
            addItem(menu, MENU_ITEM_OPEN_LINK, 4, openLinkTitle())
            updateMenu(menu)
            return true
        }

        override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
            updateMenu(menu)
            return true
        }

        override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
            val state = menuState ?: return false
            when (item.itemId) {
                MENU_ITEM_COPY -> state.onCopyRequested?.invoke()
                MENU_ITEM_PASTE -> state.onPasteRequested?.invoke()
                MENU_ITEM_CUT -> state.onCutRequested?.invoke()
                MENU_ITEM_SELECT_ALL -> state.onSelectAllRequested?.invoke()
                MENU_ITEM_OPEN_LINK -> {
                    val url = linkUrlFromSelection(selectedText()) ?: return false
                    onOpenLink(url)
                }
                else -> return false
            }
            mode.finish()
            return true
        }

        override fun onDestroyActionMode(mode: ActionMode) {
            actionMode = null
            toolbarStatus = TextToolbarStatus.Hidden
            menuState = null
        }

        override fun onGetContentRect(mode: ActionMode, view: View, outRect: android.graphics.Rect) {
            val rect = menuState?.rect ?: return
            outRect.set(rect.left.toInt(), rect.top.toInt(), rect.right.toInt(), rect.bottom.toInt())
        }

        private fun addItem(menu: Menu, id: Int, order: Int, title: String) {
            menu.add(Menu.NONE, id, order, title)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
        }

        private fun updateMenu(menu: Menu) {
            val state = menuState
            menu.findItem(MENU_ITEM_COPY)?.isVisible = state?.onCopyRequested != null
            menu.findItem(MENU_ITEM_PASTE)?.isVisible = state?.onPasteRequested != null
            menu.findItem(MENU_ITEM_CUT)?.isVisible = state?.onCutRequested != null
            menu.findItem(MENU_ITEM_SELECT_ALL)?.isVisible = state?.onSelectAllRequested != null
            menu.findItem(MENU_ITEM_OPEN_LINK)?.isVisible =
                linkUrlFromSelection(selectedText()) != null
        }
    }

    override val status: TextToolbarStatus get() = toolbarStatus

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        menuState = LinkMenuState(rect, onCopyRequested, onPasteRequested, onCutRequested, onSelectAllRequested)
        val mode = actionMode
        if (mode == null) {
            val started = view.startActionMode(modeCallback, ActionMode.TYPE_FLOATING)
            actionMode = started
            toolbarStatus =
                if (started == null) TextToolbarStatus.Hidden else TextToolbarStatus.Shown
        } else {
            // The selection moved while the menu was open: refresh the
            // Open link item (and the rect) without restarting the mode.
            mode.invalidate()
        }
    }

    override fun hide() {
        actionMode?.finish()
        actionMode = null
        toolbarStatus = TextToolbarStatus.Hidden
        menuState = null
    }

    companion object {
        private const val MENU_ITEM_COPY = 0
        private const val MENU_ITEM_PASTE = 1
        private const val MENU_ITEM_CUT = 2
        private const val MENU_ITEM_SELECT_ALL = 3
        private const val MENU_ITEM_OPEN_LINK = 4
    }
}

/** A shown menu: the selection rect it anchors to and the actions it offers. */
private data class LinkMenuState(
    val rect: Rect,
    val onCopyRequested: (() -> Unit)?,
    val onPasteRequested: (() -> Unit)?,
    val onCutRequested: (() -> Unit)?,
    val onSelectAllRequested: (() -> Unit)?,
)

private val MARKDOWN_LINK_REGEX = Regex("""\[([^]]+)]\((https?://[^)\s]+)\)""")

/**
 * The URL behind a selection, or null when the selection is not a link.
 * Accepts a bare http(s) URL or a markdown `[label](url)` span; trailing
 * punctuation the user did not mean as part of the address is dropped,
 * matching how links render elsewhere in the app.
 */
internal fun linkUrlFromSelection(selectedText: String?): String? {
    val text = selectedText?.trim().orEmpty()
    if (text.isEmpty()) return null
    val markdown = MARKDOWN_LINK_REGEX.matchEntire(text)
    if (markdown != null) return markdown.groupValues[2]
    val bare = text.trimEnd('.', ',', ';', ':', '!', '?', ')')
    if ((bare.startsWith("https://") || bare.startsWith("http://")) &&
        bare.none { it.isWhitespace() }
    ) {
        return bare
    }
    return null
}
