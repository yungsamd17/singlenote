package com.yungsamd17.singlenote.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yungsamd17.singlenote.data.NoteStore
import com.yungsamd17.singlenote.data.NotePreferences.Companion.ACCENT_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.EDIT_ACTION_NEW_NOTE
import com.yungsamd17.singlenote.data.NotePreferences.Companion.FONT_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.LINE_SPACING_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZE_MEDIUM
import com.yungsamd17.singlenote.data.NotePreferences.Companion.THEME_SYSTEM
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val store: NoteStore) : ViewModel() {

    // False until the stored prefs have emitted their disk truth. The
    // settings screen waits for it so rows show the saved values on the
    // first frame instead of flashing the display defaults (e.g. "Medium"
    // when Large is stored).
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    val themeMode: StateFlow<String> = store.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), THEME_SYSTEM)

    val fontFamily: StateFlow<String> = store.fontFamily
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FONT_DEFAULT)

    val lineSpacing: StateFlow<String> = store.lineSpacing
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LINE_SPACING_DEFAULT)

    val textSize: StateFlow<String> = store.textSize
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SIZE_MEDIUM)

    val accentColor: StateFlow<String> = store.accentColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ACCENT_DEFAULT)

    val notificationsEnabled: StateFlow<Boolean> = store.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Initial matches the DataStore default (on = visible on the lock screen,
    // i.e. the inverted "Hide note until unlocked" toggle starts off): the
    // toggle's own flow starts cold when the rows first compose, so a
    // mismatched initial would flash the wrong state for a frame.
    val lockscreenVisible: StateFlow<Boolean> = store.lockscreenVisible
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    // Off by default: the pinned notification stays on the lock screen.
    val hideOnLockscreen: StateFlow<Boolean> = store.hideOnLockscreen
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // Off by default: the notification keeps its own title until the user
    // asks for the note's first line instead.
    val notificationTitleFirstLine: StateFlow<Boolean> = store.notificationTitleFirstLine
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    // New note by default, matching the DataStore default: the inline reply
    // starts a new note and archives the one on screen, so a reply never
    // overwrites it.
    val notificationEditAction: StateFlow<String> = store.notificationEditAction
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EDIT_ACTION_NEW_NOTE)

    fun setNotificationTitleFirstLine(value: Boolean) {
        viewModelScope.launch { store.setNotificationTitleFirstLine(value) }
    }

    fun setHideOnLockscreen(value: Boolean) {
        viewModelScope.launch { store.setHideOnLockscreen(value) }
    }

    fun setNotificationEditAction(value: String) {
        viewModelScope.launch { store.setNotificationEditAction(value) }
    }

    // On by default, matching the DataStore default: a launch-time GitHub
    // check offers a "new version" dialog until the user opts out.
    val updateChecksEnabled: StateFlow<Boolean> = store.updateChecksEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setUpdateChecksEnabled(value: Boolean) {
        viewModelScope.launch { store.setUpdateChecksEnabled(value) }
    }

    val dynamicColors: StateFlow<Boolean> = store.dynamicColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setDynamicColors(value: Boolean) {
        viewModelScope.launch { store.setDynamicColors(value) }
    }

    val amoled: StateFlow<Boolean> = store.amoled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setAmoled(value: Boolean) {
        viewModelScope.launch { store.setAmoled(value) }
    }

    // Off by default: the interface keeps its colors until the user turns
    // the grayscale mode on.
    val monochrome: StateFlow<Boolean> = store.monochrome
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setMonochrome(value: Boolean) {
        viewModelScope.launch { store.setMonochrome(value) }
    }

    val appFont: StateFlow<String> = store.appFont
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "system")

    fun setAppFont(value: String) {
        viewModelScope.launch { store.setAppFont(value) }
    }

    val appIcon: StateFlow<String> = store.appIcon
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "default")

    fun setAppIcon(value: String) {
        viewModelScope.launch { store.setAppIcon(value) }
    }

    init {
        viewModelScope.launch {
            // Raw store flows, not the stateIn'd ones above (those start
            // from display defaults): first emissions are the stored truth.
            combine(
                store.themeMode,
                store.fontFamily,
                store.textSize,
                store.accentColor,
                store.notificationsEnabled
            ) { _, _, _, _, _ -> Unit }.first()
            // Separate first: the typed combine overloads stop at five
            // flows, so the new pref is awaited on its own.
            store.lineSpacing.first()
            store.lockscreenVisible.first()
            store.hideOnLockscreen.first()
            store.notificationTitleFirstLine.first()
            store.notificationEditAction.first()
            store.updateChecksEnabled.first()
            store.dynamicColors.first()
            store.amoled.first()
            store.monochrome.first()
            store.appFont.first()
            store.appIcon.first()
            _ready.value = true
        }
    }

    fun setThemeMode(value: String) {
        viewModelScope.launch { store.setThemeMode(value) }
    }

    fun setFontFamily(value: String) {
        viewModelScope.launch { store.setFontFamily(value) }
    }

    fun setLineSpacing(value: String) {
        viewModelScope.launch { store.setLineSpacing(value) }
    }

    fun setTextSize(value: String) {
        viewModelScope.launch { store.setTextSize(value) }
    }

    fun setAccentColor(value: String) {
        viewModelScope.launch { store.setAccentColor(value) }
    }

    fun setNotificationsEnabled(value: Boolean) {
        viewModelScope.launch { store.setNotificationsEnabled(value) }
    }

    fun setLockscreenVisible(value: Boolean) {
        viewModelScope.launch { store.setLockscreenVisible(value) }
    }

    companion object {
        fun factory(store: NoteStore) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(store) as T
        }
    }
}
