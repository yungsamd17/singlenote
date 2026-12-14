package com.yungsamd17.singlenote.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.view.ViewTreeObserver
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.ShareNoteActivity
import com.yungsamd17.singlenote.util.acceptEditorInput
import com.yungsamd17.singlenote.util.startupTrace
import com.yungsamd17.singlenote.util.wordRangeAt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val LIMIT_HINT_COOLDOWN_MS = 3000L

// Closed-state settle before a system-hide exits editing: transient
// isImeVisible edges last a frame or two, a real landing settles for
// good, so this margin keeps reopens alive without a visible lag.
private const val LANDING_SETTLE_MS = 75L

// The character counter only shows up once the note is long enough to
// need it - half of the smallest font budget.
private const val LIMIT_INDICATOR_THRESHOLD = 500

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun noShadowElevation() = FloatingActionButtonDefaults.elevation(
    defaultElevation = 0.dp,
    pressedElevation = 0.dp,
    focusedElevation = 0.dp,
    hoveredElevation = 0.dp
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteScreen(
    viewModel: NoteViewModel,
    widgetAction: String? = null,
    onWidgetActionHandled: () -> Unit = {},
    quickCapture: Boolean = false,
    onQuickCaptureHandled: () -> Unit = {},
    sharedText: String? = null,
    onSharedTextHandled: () -> Unit = {},
    onOpenArchive: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val text by viewModel.text.collectAsStateWithLifecycle()
    val pinned by viewModel.pinned.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val fontFamilyKey by viewModel.fontFamily.collectAsStateWithLifecycle()
    val appFontKey by viewModel.appFont.collectAsStateWithLifecycle()
    val lineSpacingKey by viewModel.lineSpacing.collectAsStateWithLifecycle()
    val textSizeKey by viewModel.textSize.collectAsStateWithLifecycle()
    val ready by viewModel.ready.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val widgetFocusRequester = remember { FocusRequester() }
    var widgetCursorRequest by remember { mutableIntStateOf(0) }
    LaunchedEffect(widgetAction, quickCapture, ready) {
        val action = widgetAction
        if (!ready) return@LaunchedEffect
        if (action == null && !quickCapture) return@LaunchedEffect
        if (action == "archive") {
            // The widget and the quick-settings tile archive the note and
            // start a new one: a pinned note stays pinned, the new note
            // takes over the notification.
            viewModel.archiveCurrent(keepPinned = true).join()
        }
        // Quick capture from the notification shade: the note on screen is
        // archived, never deleted, and the editor starts empty with the
        // cursor in it.
        if (quickCapture) viewModel.quickCapture().join()
        if (action == "edit" || action == "archive" || quickCapture) {
            widgetCursorRequest++
            androidx.compose.runtime.withFrameNanos { }
            widgetFocusRequester.requestFocus()
            keyboard?.show()
        }
        onWidgetActionHandled()
        onQuickCaptureHandled()
    }

    // Shared text opens a sheet instead of changing the note behind the
    // user's back. It works from a cold start too: MainActivity navigates
    // here before the note screen is composed. The notification's Edit action
    // is an inline reply handled in the background, so it never comes here.
    var sharedSheetText by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(sharedText, ready) {
        if (!ready || sharedText.isNullOrBlank()) return@LaunchedEffect
        sharedSheetText = sharedText
        onSharedTextHandled()
    }

    // Tapjacking defense: drop touches that land while another visible
    // window obscures the app, so one-tap Archive/Delete/Pin can't fire
    // through an overlay. One flag on the Compose host view covers every
    // clickable in this hierarchy.
    SideEffect { view.filterTouchesWhenObscured = true }

    var showNotificationSettings by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.togglePinned() else showNotificationSettings = true
    }

    fun requestPinToggle() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        if (pinned) {
            viewModel.togglePinned()
        } else if (needsPermission) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else if (!androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            showNotificationSettings = true
        } else {
            viewModel.togglePinned()
        }
    }

    if (showNotificationSettings) {
        AlertDialog(
            onDismissRequest = { showNotificationSettings = false },
            icon = { Icon(Icons.Outlined.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.notification_settings_title)) },
            text = { Text(stringResource(R.string.notification_settings_message)) },
            confirmButton = { TextButton(onClick = {
                showNotificationSettings = false
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName))
            }) { Text(stringResource(R.string.notification_settings_open)) } },
            dismissButton = { TextButton(onClick = { showNotificationSettings = false }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) { Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant) } },
        )
    }

    DisposableEffect(lifecycleOwner, view) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshFromDatabase()
                Lifecycle.Event.ON_STOP -> viewModel.flushSave()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        // Persist before the foreground is lost (e.g. the notification shade
        // opens): a shade action like Archive must operate on the saved text,
        // not on a note whose last keystrokes are still debouncing.
        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener { hasFocus ->
            if (!hasFocus) viewModel.flushSave()
        }
        val treeObserver = view.viewTreeObserver
        treeObserver.addOnWindowFocusChangeListener(focusListener)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (treeObserver.isAlive) {
                treeObserver.removeOnWindowFocusChangeListener(focusListener)
            }
        }
    }

    var menuOpen by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val hasContent = text.isNotBlank()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val limitShake = remember { androidx.compose.animation.core.Animatable(0f) }
    var limitBlink by remember { mutableStateOf(false) }
    var lastLimitAnnounce by remember { mutableLongStateOf(0L) }
    var limitJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val pendingUndo by viewModel.pendingUndo.collectAsStateWithLifecycle()
    val undoArchiveLabel = stringResource(R.string.note_archived)
    val undoDeleteLabel = stringResource(R.string.note_deleted)
    val undoSwapLabel = stringResource(R.string.notes_swapped)
    val undoReplaceLabel = stringResource(R.string.note_replaced)
    val undoActionLabel = stringResource(R.string.action_undo)

    // Undo window: ViewModel holds the snapshot so rotation re-shows the
    // bar instead of losing the chance to restore — but only inside the
    // window: navigating away cancels the bar without resolving it, so a
    // stale snapshot must not resurrect the bar on return.
    LaunchedEffect(pendingUndo) {
        val pending = pendingUndo ?: return@LaunchedEffect
        if (System.currentTimeMillis() - pending.createdAtMs > NoteViewModel.UNDO_WINDOW_MS) {
            viewModel.consumePendingUndo()
            return@LaunchedEffect
        }
        val message = when (pending.kind) {
            NoteViewModel.UndoKind.ARCHIVE -> undoArchiveLabel
            NoteViewModel.UndoKind.DELETE -> undoDeleteLabel
            NoteViewModel.UndoKind.SWAP -> undoSwapLabel
            NoteViewModel.UndoKind.REPLACE -> undoReplaceLabel
        }
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = undoActionLabel,
            // Short on purpose: the bar is a 4s Undo window, and a swipe
            // settles exactly like the timeout (the pending op commits).
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoPending()
        } else {
            viewModel.consumePendingUndo()
        }
    }

    // Editing starts the moment the note field gains focus (a tap puts the
    // cursor exactly where it landed) and ends when Done clears focus.
    val fieldInteraction = remember { MutableInteractionSource() }
    val isEditing by fieldInteraction.collectIsFocusedAsState()

    val noteFontFamily =
        noteFontFamilyFor(fontFamilyKey, appFontFamilyFor(appFontKey))
    val noteFontSize = noteFontSizeFor(textSizeKey)
    // Button labels stay at the default size for "small" and grow with the setting.
    val buttonFontSize = when (textSizeKey) {
        "small" -> 14.sp
        "large" -> 20.sp
        else -> 16.sp
    }
    // Keep the original minimum viewport, then grow to fit laid-out content.
    // Once available screen space is exhausted, the field itself scrolls.
    val noteMaxLength = NoteViewModel.MAX_LENGTH_SMALL
    val noteMaxLines = NoteViewModel.maxLinesForTextSize(textSizeKey)
    val noteLineHeight = noteLineHeightFor(textSizeKey, lineSpacingKey)
    val density = LocalDensity.current
    val noteCardHeight = with(density) {
        (noteLineHeight * noteMaxLines.toFloat()).toDp() + 42.dp
    }

    val noteMeasurer = androidx.compose.ui.text.rememberTextMeasurer()

    // Keyboard already closed on every path below (landing flip,
    // hidden back-press, closed Done tap): just release focus and save.
    // Never hide() here — a hide into the IME's settle window bounces
    // Gboard back up for ~600ms. Hides are issued only by the Done tap.
    fun finishEditing() {
        focusManager.clearFocus(force = true)
        viewModel.flushSave()
    }

    // Copy always confirms: same snackbar position as the limit hint,
    // so it floats above Done/actions whether the keyboard is open or not.
    // Plain-text clip on purpose: marking it sensitive (API 33+) makes
    // Gboard mask it as a password (******) in suggestions and history.
    // Share stays a plain-text chooser to the app you pick (see the
    // Privacy Policy for both caveats, including keyboard history).
    fun copyNoteWithFeedback() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
        scope.launch {
            snackbarHostState.showSnackbar(context.getString(R.string.note_copied))
        }
    }

    // Called by the editor when input hits the note limit. Over-limit
    // keystrokes are swallowed silently; this hint fires at most once per
    // cooldown so holding a key doesn't spam snackbars.
    fun notifyLimitReached() {
        view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        // The haptic and the shake are invisible to a screen reader: also
        // announce the limit, throttled by the same hint cooldown so key
        // repeat cannot flood the queue.
        val announceNow = SystemClock.elapsedRealtime()
        if (announceNow - lastLimitAnnounce >= LIMIT_HINT_COOLDOWN_MS) {
            lastLimitAnnounce = announceNow
            view.announceForAccessibility(context.getString(R.string.note_limit_reached))
        }
        limitJob?.cancel()
        limitJob = scope.launch {
            limitShake.snapTo(0f)
            repeat(2) {
                limitBlink = true
                limitShake.animateTo(7f, tween(55))
                limitShake.animateTo(-7f, tween(110))
                limitBlink = false
                limitShake.animateTo(0f, tween(55))
                kotlinx.coroutines.delay(70)
            }
            limitBlink = false
        }
    }

    // Preserve the input connection until the keyboard has settled closed.
    // Clearing focus earlier can make the IME switch layouts mid-dismissal,
    // changing its height and pushing the Done bar upward for a frame.
    // A reopen cancels this pending focus clear through the effect keys.
    val isKeyboardOpen = WindowInsets.isImeVisible
    val keyboardTargetOpen = WindowInsets.imeAnimationTarget.getBottom(density) > 0
    val imeInsets = WindowInsets.ime
    val keyboardHasInsets by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    val keyboardNearClosed by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) <= with(density) { 64.dp.toPx() } }
    }
    var keyboardWasOpen by remember { mutableStateOf(false) }
    // A keyboard that closes because the app was backgrounded must NOT clear
    // focus: clearing it restarts the IME and loses the composition, so
    // Gboard drops word suggestions and falls back to a bare strip + number
    // row. Only a keyboard closed while the app is resumed ends editing.
    var appResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> appResumed = false
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> appResumed = true
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(isKeyboardOpen, keyboardTargetOpen, keyboardHasInsets, isEditing, appResumed) {
        if (isKeyboardOpen || keyboardTargetOpen || keyboardHasInsets) {
            keyboardWasOpen = true
        } else if (isEditing && keyboardWasOpen && appResumed) {
            delay(LANDING_SETTLE_MS)
            finishEditing()
            keyboardWasOpen = false
        } else if (isEditing && keyboardWasOpen) {
            // App switched away; keep focus and composition intact.
        } else if (!isEditing) {
            keyboardWasOpen = false
        }
    }

    // Guaranteed way out: with the keyboard already hidden, back ends
    // editing (with it open, the IME consumes the press instead).
    BackHandler(enabled = isEditing && !isKeyboardOpen && !keyboardTargetOpen && !keyboardHasInsets) {
        finishEditing()
    }

    // Hide while keeping the editor's input connection alive. The closed-state
    // observer above clears focus only after the dismissal finishes, shared
    // by Done and system back. Do not send a second hide after focus changes.
    fun requestFinishEditing() {
        viewModel.flushSave()
        if (isKeyboardOpen || keyboardTargetOpen || keyboardHasInsets) {
            keyboard?.hide()
        } else {
            finishEditing()
        }
    }

    // First frame waits for stored truth (see viewModel.ready): the whole
    // screen — toolbar included — appears together after one blank beat,
    // so nothing staggers in pieces and no spinner flashes.
    if (!ready) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }

    // The first frame the user can actually see and touch: marked once so the
    // diagnostics measure tap-to-visible, not only tap-to-state.
    LaunchedEffect(Unit) { startupTrace.mark("ui:drawn") }

    Scaffold(
        // The limit shake is a pure visual nudge: translating in the draw
        // phase keeps the whole screen from re-measuring on every frame.
        modifier = Modifier.graphicsLayer { translationX = limitShake.value.dp.toPx() },
        // Lifted above the 88dp bottom bar (and the keyboard via
        // imePadding) so limit hints never cover Done or the actions.
        snackbarHost = {
            SwipeableSnackbarHost(
                snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 88.dp)
            )
        },
        topBar = {
            AppTopBar(
                title = { BrandText() },
                navigationIcon = {
                    TooltipIconButton(
                        tooltip = stringResource(R.string.cd_open_archive),
                        onClick = {
                            scope.launch {
                                viewModel.flushSaveAndAwait()
                                onOpenArchive()
                            }
                        }
                    ) {
                        Icon(
                            Icons.Outlined.Inventory2,
                            contentDescription = stringResource(R.string.cd_open_archive)
                        )
                    }
                },
                actions = {
                    Box {
                        TooltipIconButton(
                            tooltip = stringResource(R.string.more_options),
                            onClick = {
                                // Close editing first so the keyboard glides
                                // down and the bar fades before the menu pops
                                // in, instead of everything snapping at once.
                                if (isEditing) requestFinishEditing()
                                menuOpen = true
                            }
                        ) {
                            Icon(
                                Icons.Outlined.MoreVert,
                                contentDescription = stringResource(R.string.more_options)
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            shape = RoundedCornerShape(28.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            shadowElevation = 8.dp,
                            tonalElevation = 0.dp,
                            // Fixed width a tad under the upstream 220dp floor,
                            // so the menu never grows wider than before.
                            modifier = Modifier.widthIn(min = 208.dp, max = 208.dp)
                        ) {
                            // Inset, rounded press state like the app's other
                            // rows: the ripple stops short of the menu edges
                            // instead of filling it edge to edge. The 48dp
                            // rows also keep the menu a tad shorter than
                            // upstream despite the divider and the insets.
                            val menuItemModifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 1.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .heightIn(min = 48.dp)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.menu_share),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Share,
                                        contentDescription = null,
                                        // Accent while the note has content;
                                        // match the disabled label dimming
                                        // when it does not.
                                        tint = if (hasContent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                alpha = 0.38f
                                            )
                                        }
                                    )
                                },
                                modifier = menuItemModifier,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                enabled = hasContent,
                                onClick = {
                                    menuOpen = false
                                    shareNote(context, text)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.menu_copy),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        // Same accent / disabled-dim match as Share above.
                                        tint = if (hasContent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                alpha = 0.38f
                                            )
                                        }
                                    )
                                },
                                modifier = menuItemModifier,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                enabled = hasContent,
                                onClick = {
                                    menuOpen = false
                                    copyNoteWithFeedback()
                                }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.menu_settings),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.Settings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        Icons.Outlined.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                modifier = menuItemModifier,
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                onClick = {
                                    menuOpen = false
                                    onOpenSettings()
                                }
                            )
                        }
                    }
                },
                // M3 defaults tint navigation (onSurface) and actions
                // (onSurfaceVariant) differently — force both to onSurface
                // so archive and overflow match.
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        // Subtle entrance after the blank gate: a fast fade with a small
        // rise so the card and bar arrive together instead of popping in.
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(motionSpec(AppMotion.FAST_MS)) + slideInVertically(
                motionOffsetSpec(AppMotion.FAST_MS)
            ) { it / 16 },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val measuredNoteHeight = with(density) {
                    noteMeasurer.measure(
                        text = text,
                        style = TextStyle(fontFamily = noteFontFamily, fontSize = noteFontSize, lineHeight = noteLineHeight),
                        constraints = androidx.compose.ui.unit.Constraints(maxWidth = (maxWidth - 72.dp).roundToPx().coerceAtLeast(1))
                    ).size.height.toDp()
                }
                Card(
                    shape = AppCardShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxOf(noteCardHeight, measuredNoteHeight + 48.dp).coerceAtMost(maxHeight))
                        .padding(horizontal = NoteCardHorizontalPadding, vertical = NoteCardTopPadding)
                ) {
                    Box(Modifier.fillMaxSize()) {
                    NoteEditorField(
                        externalText = text,
                        cursorToEndRequest = widgetCursorRequest,
                        onTextChange = viewModel::onTextChange,
                        onLimitReached = ::notifyLimitReached,
                        interactionSource = fieldInteraction,
                        fontFamily = noteFontFamily,
                        fontSize = noteFontSize,
                        lineHeight = noteLineHeight,
                        maxLength = noteMaxLength,
                        modifier = Modifier.fillMaxSize().focusRequester(widgetFocusRequester)
                    )
                    val remaining = (noteMaxLength - text.length).coerceAtLeast(0)
                    // Warning amber that clears 4.5:1 against the surface it
                    // sits on: the stock #FFB300 washes out on light cards,
                    // the darker tone keeps the countdown readable there.
                    val warningColor =
                        if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) {
                            androidx.compose.ui.graphics.Color(0xFF8A5A00)
                        } else {
                            androidx.compose.ui.graphics.Color(0xFFFFB300)
                        }
                    val indicatorColor = when {
                        remaining == 0 -> MaterialTheme.colorScheme.error
                        remaining <= 20 -> warningColor
                        else -> MaterialTheme.colorScheme.primary
                    }
                    // The indicator only exists once the note is long enough
                    // to need it: it grows and fades in instead of popping
                    // over the text, and fades back out when it is not needed.
                    AnimatedVisibilityBox(
                        visible = text.length > LIMIT_INDICATOR_THRESHOLD,
                        enter = fadeIn(motionSpec(AppMotion.FAST_MS)) +
                            scaleIn(
                                motionSpec(AppMotion.FAST_MS),
                                initialScale = 0.7f,
                            ),
                        exit = fadeOut(motionSpec(AppMotion.FAST_MS)) +
                            scaleOut(
                                motionSpec(AppMotion.FAST_MS),
                                targetScale = 0.7f,
                            ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                    ) {
                        // The blink is a color change: animating it keeps the
                        // flash from snapping between two colors.
                        val background by animateColorAsState(
                            targetValue = if (limitBlink) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f)
                            },
                            animationSpec = motionColorSpec(AppMotion.FAST_MS),
                            label = "limitIndicatorBackground",
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (limitBlink) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                indicatorColor
                            },
                            animationSpec = motionColorSpec(AppMotion.FAST_MS),
                            label = "limitIndicatorLabel",
                        )
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(background, androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                progress = { (text.length.toFloat() / noteMaxLength).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxSize(),
                                color = indicatorColor,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                strokeWidth = 3.dp,
                            )
                            if (remaining <= 20) Text("$remaining", style = MaterialTheme.typography.labelSmall, color = labelColor)
                        }
                    }
                    }
                }

            }

            // Follow the platform keyboard directly. The content swap starts
            // near its landing; focus clearing waits until it settles closed.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // Bottom inset comes from Scaffold's `innerPadding`; do
                    // not add navigationBarsPadding again or the FABs get
                    // pushed up twice as far on 3-button nav / gesture.
                    .imePadding()
            ) {
                // Begin the visual swap during the final 64dp of dismissal.
                // Focus remains intact until the separate closed-state observer
                // clears it safely; a reopen immediately keeps Done visible.
                val barDone = if (keyboardWasOpen && !keyboardTargetOpen) {
                    !keyboardNearClosed
                } else {
                    isEditing || keyboardHasInsets || keyboardTargetOpen
                }
                AnimatedContent(
                    targetState = barDone,
                    label = "bottomBar",
                    transitionSpec = {
                        // Fade-only swap: no scale, so the button itself
                        // never grows or shifts while the glide carries it
                        // — the swap dissolves in place, in the same
                        // accent-tinted container family both ways.
                        if (targetState) {
                            fadeIn(motionSpec(AppMotion.MEDIUM_MS)) togetherWith
                                fadeOut(motionSpec(AppMotion.FAST_MS))
                        } else {
                            fadeIn(motionSpec(AppMotion.SLOW_MS)) togetherWith
                                fadeOut(motionSpec(AppMotion.MEDIUM_MS))
                        }
                    },
                    // Fixed box: both bars are 56dp content + 16dp vertical
                    // padding = 88dp, so the crossfade dissolves in place with
                    // no size morph while the keyboard glides.
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                ) { done ->
                    if (done) {
                        Button(
                            onClick = ::requestFinishEditing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                                .height(56.dp)
                        ) {
                            Text(
                                stringResource(R.string.action_done),
                                fontSize = buttonFontSize
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                            // The alignment lives on a plain box, not on the
                            // tooltip: Material 3 nests the tooltip anchor
                            // two layouts deep, so an `align` modifier handed
                            // to the tooltip never reaches this parent box
                            // and both buttons would stack on the same spot.
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .alpha(if (hasContent) 1f else 0.38f),
                            ) {
                                TooltipBubble(
                                    tooltip = stringResource(R.string.cd_archive),
                                ) {
                                    FloatingActionButton(
                                        onClick = { if (hasContent) viewModel.archiveCurrent() },
                                        modifier = Modifier.semantics { if (!hasContent) disabled() },
                                        shape = CircleShape,
                                        elevation = noShadowElevation()
                                    ) {
                                        Icon(
                                            Icons.Outlined.Archive,
                                            contentDescription = stringResource(R.string.cd_archive)
                                        )
                                    }
                                }
                            }

                            if (notificationsEnabled) {
                                PinButton(
                                    pinned = pinned,
                                    onClick = ::requestPinToggle,
                                    fontSize = buttonFontSize,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .alpha(if (hasContent) 1f else 0.38f),
                            ) {
                                TooltipBubble(
                                    tooltip = stringResource(R.string.cd_delete),
                                ) {
                                    FloatingActionButton(
                                        onClick = { if (hasContent) showDeleteDialog = true },
                                        modifier = Modifier.semantics { if (!hasContent) disabled() },
                                        shape = CircleShape,
                                        elevation = noShadowElevation()
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.cd_delete)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.delete_dialog_title)) },
            text = { Text(stringResource(R.string.delete_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCurrent()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    val shared = sharedSheetText
    if (shared != null) {
        SharedTextSheet(
            text = shared,
            onMakeNewNote = { viewModel.quickCapture(it) },
            onAdd = {
                if (!viewModel.appendActiveText(it, noteMaxLength)) notifyLimitReached()
            },
            onDismiss = { sharedSheetText = null },
        )
    }
}

/** Bottom sheet for text handed in by the system share sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SharedTextSheet(
    text: String,
    onMakeNewNote: (String) -> Unit,
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.share_sheet_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = "“$text”",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 4,
            )
            Button(
                onClick = {
                    onMakeNewNote(text)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.share_sheet_new_note))
            }
            OutlinedButton(
                onClick = {
                    onAdd(text)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(R.string.share_sheet_add))
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteEditorField(
    externalText: String,
    cursorToEndRequest: Int,
    onTextChange: (String) -> Unit,
    onLimitReached: () -> Unit,
    interactionSource: MutableInteractionSource,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    maxLength: Int,
    modifier: Modifier = Modifier,
) {
    // Local editing state: keystrokes recompose only this field, not the
    // whole screen, which keeps typing smooth on slower devices.
    // Over-limit input is swallowed synchronously (the previous value is
    // kept untouched, so nothing flashes and the cursor never jumps) and
    // only genuinely new, fitting content is accepted.
    // Stored content is never truncated here: a note saved under a smaller
    // font holds more than a larger font allows, and must survive relaunch
    // and font-size changes unchanged. Within the absolute cap the field
    // scrolls, so pasted content stays reachable at any font scale.
    var fieldValue by androidx.compose.runtime.saveable.rememberSaveable(
        stateSaver = TextFieldValue.Saver,
    ) { mutableStateOf(TextFieldValue(externalText)) }
    val currentValue by rememberUpdatedState(fieldValue)
    val scrollState = rememberScrollState()
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val currentLayout by rememberUpdatedState(textLayout)
    var viewportHeight by remember { mutableIntStateOf(0) }
    val focused by interactionSource.collectIsFocusedAsState()
    // True while the keyboard is on screen: the editor only leaves the
    // keyboard alone while the user is actually typing into it.
    val imeVisible = WindowInsets.isImeVisible

    val contentPadding = with(LocalDensity.current) { 16.dp.roundToPx() }
    // Handle to the Compose view so the double tap can drive the text
    // field's own semantics (see selectEditorRange). The framework's
    // legacy BasicTextField(TextFieldValue) has no touch double-tap.
    val composeView = LocalView.current
    val semanticsEcho = remember { mutableStateOf(false) }
    // The outer scroll container owns the viewport, so explicitly follow the caret
    // after text/selection changes and keyboard, font, or card-size changes.
    // Scroll position is deliberately not an effect key: manual scrolling stays put.
    LaunchedEffect(fieldValue.text, fieldValue.selection, textLayout, viewportHeight,
        scrollState.maxValue, focused) {
        val layout = textLayout ?: return@LaunchedEffect
        if (!focused || viewportHeight <= 0 || layout.layoutInput.text.text != fieldValue.text) {
            return@LaunchedEffect
        }
        // Selection-range changes from a handle drag are NOT touched: moving
        // the viewport to the (unchanged) other end would jump the view.
        if (!fieldValue.selection.collapsed) return@LaunchedEffect
        val caret = layout.getCursorRect(fieldValue.selection.end.coerceIn(0, fieldValue.text.length))
        val target = caretScrollOffset(
            caretTop = kotlin.math.floor(caret.top).toInt() + contentPadding,
            caretBottom = kotlin.math.ceil(caret.bottom).toInt() + contentPadding,
            viewportHeight = viewportHeight,
            currentOffset = scrollState.value,
            maxOffset = scrollState.maxValue,
            margin = contentPadding,
        )
        // Keep the caret visible while typing or dragging its handle. Never
        // animate here: an animation racing the pointer stream is what made
        // long-press selection flicker and land on the wrong characters.
        if (target != scrollState.value) scrollState.scrollTo(target)
    }

// Sync external truth (database load, restore, archive clear) whole —
    // never capped. Deliberately keyed on externalText only so a font-size
    // change never resets the field or moves the cursor. Jumps back to the
    // top so restored content starts visible.
    //
    // The keyboard's own state survives the sync: while the user is typing,
    // a note that only grew (the notification's inline reply appended to it)
    // keeps the caret where they left it, and a word that is still being
    // composed stays composed. Replacing the whole value would end the
    // IME's composing region, and Gboard answers that by dropping the word
    // suggestions and falling back to a bare strip (or its number row).
    // A change that lands while the app sits in the background moves the
    // caret to the end instead, so the newest text is what the user sees
    // when they come back to it.
    LaunchedEffect(externalText) {
        if (externalText != fieldValue.text) {
            val value = fieldValue
            val typing = focused && imeVisible
            val grew = externalText.startsWith(value.text)
            val caret = if (typing && grew) {
                value.selection.end.coerceIn(0, externalText.length)
            } else {
                externalText.length
            }
            val composition = if (typing && grew) {
                value.composition?.takeIf { range ->
                    range.start >= 0 && range.end <= externalText.length &&
                        externalText.regionMatches(
                            range.start, value.text, range.start, range.end - range.start,
                        )
                }
            } else null
            fieldValue = TextFieldValue(
                text = externalText,
                selection = TextRange(caret),
                composition = composition,
            )
            if (!grew) scrollState.scrollTo(0)
        }
    }

    LaunchedEffect(cursorToEndRequest) {
        if (cursorToEndRequest > 0) {
            fieldValue = fieldValue.copy(selection = TextRange(fieldValue.text.length), composition = null)
            androidx.compose.runtime.withFrameNanos { }
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    // Accessible label: the visual hint overlay below is invisible to
    // TalkBack, so expose it as the text field's content description.
    val editorHint = stringResource(R.string.hint_write_one_thing)
    // The selection menu is the platform floating toolbar, plus an Open
    // link item when the selection is a link (see LinkTextToolbar). The
    // toolbar reads the live selection through the provider, so it always
    // sees the value the field just committed.
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val linkToolbar = remember(composeView) {
        LinkTextToolbar(
            view = composeView,
            copyTitle = { context.getString(R.string.text_action_copy) },
            pasteTitle = { context.getString(R.string.text_action_paste) },
            cutTitle = { context.getString(R.string.text_action_cut) },
            selectAllTitle = { context.getString(R.string.text_action_select_all) },
            openLinkTitle = { context.getString(R.string.editor_open_link) },
            selectedText = {
                val selection = fieldValue.selection
                if (selection.collapsed) null
                else fieldValue.text.substring(selection.min, selection.max)
            },
            onOpenLink = { url -> uriHandler.openUri(url) },
        )
    }
    CompositionLocalProvider(LocalTextToolbar provides linkToolbar) {
    BasicTextField(
        value = fieldValue,
        onValueChange = { incoming ->
            val old = fieldValue
            if (semanticsEcho.value) {
                fieldValue = incoming
                return@BasicTextField
            }
            // Gboard glide-delete first sends a selection-only change that
            // highlights the range it will delete. With a cursor handle
            // already up the field would draw both the cursor teardrop and a
            // selection handle at the start; leave selection mode through the
            // public SetSelection action (relativeToOriginalText=true) so no
            // handles appear during glide-delete.
            if (
                incoming.text == old.text && old.selection.collapsed &&
                !incoming.selection.collapsed && focused && imeVisible
            ) {
                semanticsEcho.value = true
                val exited = selectEditorRange(
                    view = composeView,
                    start = minOf(incoming.selection.start, incoming.selection.end),
                    end = maxOf(incoming.selection.start, incoming.selection.end),
                    relativeToOriginalText = true,
                )
                semanticsEcho.value = false
                if (exited) return@BasicTextField
            }
            // Gboard's glide-delete sends a run of edits. The framework hides
            // every drag handle itself on any text change; collapsing the
            // incoming selection here would put a stale cursor back at the
            // start of the deleted range, so leave the IME's selection alone.
            val cursor = old.selection.start
            val insertedNewline = old.selection.collapsed && old.composition == null &&
                incoming.composition == null &&
                incoming.text.length == old.text.length + 1 &&
                incoming.text == old.text.substring(0, cursor) + "\n" + old.text.substring(cursor)
            val lineStart = old.text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(-1)) + 1
            val line = old.text.substring(lineStart, cursor)
            val prefix = if (line.startsWith("- ")) "- " else if (line.startsWith("-")) "-" else ""
            val new = if (insertedNewline && prefix.isNotEmpty() && incoming.text.length + prefix.length <= maxLength) {
                incoming.copy(
                    text = incoming.text.substring(0, cursor + 1) + prefix + incoming.text.substring(cursor + 1),
                    selection = TextRange(cursor + 1 + prefix.length)
                )
            } else incoming
            // A full note accepts deletions and same-length replacements,
            // but an insertion is swallowed whole. Truncating it would drop
            // the character at the end of the note and replace it with the
            // one typed in the middle (see acceptEditorInput).
            val accepted = acceptEditorInput(fieldValue.text, new.text, maxLength)
            if (accepted == null) {
                // The insertion is swallowed whole, but the keyboard still
                // holds it as composing text. The old value is re-asserted
                // as it is - composition included - so the keyboard pulls the
                // rejected character back out of its buffer without the word
                // being ended. Clearing the composition here would end the
                // word, and Gboard answers that by dropping the word
                // suggestions and falling back to a bare strip.
                fieldValue = old
                onLimitReached()
                return@BasicTextField
            }
            if (accepted != new.text) {
                // A paste from below the limit: keep only the fitting prefix.
                fieldValue = fieldValue.copy(text = accepted, selection = TextRange(accepted.length))
                onTextChange(accepted)
                onLimitReached()
                return@BasicTextField
            }
            if (new.text.length == maxLength && fieldValue.text.length < maxLength) onLimitReached()
            val textChanged = new.text != old.text
            fieldValue = new
            // A selection-only change (double tap, handle drag, the
            // keyboard's own cursor moves) must not schedule a save.
            if (textChanged) onTextChange(new.text)
        },
        onTextLayout = { textLayout = it },
        interactionSource = interactionSource,
        // A plain autocorrecting text field, stated explicitly: the word
        // suggestions in the keyboard's strip depend on the IME keeping its
        // composing region, and this is the contract the editor wants. The
        // other options stay at their defaults so the keyboard's layout is
        // exactly what it was before.
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = true,
            keyboardType = KeyboardType.Text,
        ),
        modifier = modifier
            .onSizeChanged { viewportHeight = it.height }
            .verticalScroll(scrollState)
            .semantics { contentDescription = editorHint }
            // Keep the cursor/selection handles on top; they render in
            // popups, so field clipping cannot flicker them.
            .zIndex(1f),
        textStyle = TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = MaterialTheme.colorScheme.onSurface
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.TopStart
            ) {
                if (fieldValue.text.isEmpty()) {
                    Text(
                        text = stringResource(R.string.hint_write_one_thing),
                        style = TextStyle(
                            fontFamily = fontFamily,
                            fontSize = fontSize,
                            lineHeight = lineHeight
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // Visual hint only: the field already exposes it as
                        // its content description, so keep it out of the
                        // accessibility tree to avoid reading it twice.
                        modifier = Modifier.clearAndSetSemantics {},
                    )
                }
                // The wrapper sits exactly where the text is laid out, so
                // tap coordinates match TextLayoutResult.getOffsetForPosition.
                Box(
                    modifier = Modifier.pointerInput(Unit) {
                        // Double-tap word selection.
                        //
                        // Compose 1.7.6's legacy BasicTextField(TextFieldValue)
                        // has no touch double-tap, and an app-side
                        // `value.copy(selection = ...)` leaves the framework in
                        // its cursor state, which draws a stray teardrop at
                        // selection.start instead of native selection handles.
                        // The framework's public `SemanticsActions.SetSelection`
                        // action (the one accessibility services use) calls
                        // `manager.enterSelectionMode()` + `state.onValueChange`,
                        // so the framework itself shows both selection handles
                        // and the Copy/Paste toolbar.
                        //
                        // This observer never consumes pointer events, runs in
                        // `PointerEventPass.Final` (after the framework's own
                        // tap in Main), and only counts genuine taps: down +
                        // up, movement under `touchSlop`, shorter than
                        // `longPressTimeoutMillis`. Long-press word selection,
                        // selection-handle drags, scrolls and every IME gesture
                        // are left untouched.
                        var lastTapAt = 0L
                        var lastTapRange: IntRange? = null
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Final,
                            )
                            val downPosition = down.position
                            val downTime = down.uptimeMillis
                            val pointerId = down.id
                            val slop = viewConfiguration.touchSlop
                            var dragged = 0f
                            var upTime = downTime
                            var released = false
                            while (!released) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                val change = event.changes.firstOrNull { it.id == pointerId }
                                if (change == null) break
                                val moved = (change.position - downPosition).getDistance()
                                if (moved > dragged) dragged = moved
                                if (change.changedToUpIgnoreConsumed()) {
                                    upTime = change.uptimeMillis
                                    released = true
                                } else if (event.changes.none { it.pressed }) {
                                    released = true
                                }
                            }
                            val isTap = released && dragged <= slop &&
                                (upTime - downTime) < viewConfiguration.longPressTimeoutMillis
                            if (isTap) {
                                val range = wordRangeAtTap(downPosition, currentLayout, currentValue.text)
                                if (range != null) {
                                    val isDoubleTap = lastTapRange == range &&
                                        (upTime - lastTapAt) <= viewConfiguration.doubleTapTimeoutMillis
                                    if (isDoubleTap) {
                                        lastTapAt = 0L
                                        lastTapRange = null
                                        // Ask the framework to select the word.
                                        // If its semantics action is not
                                        // reachable, at least highlight it.
                                        if (!selectEditorRange(composeView, range.first, range.last + 1)) {
                                            val current = currentValue
                                            fieldValue = current.copy(
                                                selection = TextRange(range.first, range.last + 1)
                                            )
                                        }
                                    } else {
                                        lastTapAt = upTime
                                        lastTapRange = range
                                    }
                                }
                            }
                        }
                    }
                ) {
                    innerTextField()
                }
            }
        }
    )
    }
}

/** Word under [position] in the laid-out text, or null when nothing is there. */
private fun wordRangeAtTap(
    position: Offset,
    layout: TextLayoutResult?,
    text: String,
): IntRange? {
    if (layout == null || text.isEmpty()) return null
    val offset = layout.getOffsetForPosition(position).coerceIn(0, text.length)
    val range = wordRangeAt(text, offset)
    return if (range.isEmpty()) null else range
}

/**
 * Selects `[start, end)` through the text field's own `SemanticsActions.SetSelection`
 * action - the same entry point accessibility services use.
 *
 * On Compose 1.7.6's legacy `BasicTextField(TextFieldValue)`, an app-side
 * `value.copy(selection = ...)` leaves the framework in its cursor state, so
 * a stray teardrop is drawn at `selection.start` and no selection handles or
 * toolbar appear. `SetSelection` runs `manager.enterSelectionMode()` and
 * `state.onValueChange(...)`, so the framework draws both selection handles
 * and the floating toolbar. `relativeToOriginalText = false` is required:
 * `true` would make the framework *exit* selection mode.
 *
 * Returns false when the action is not reachable, so the caller can fall back.
 */
@android.annotation.SuppressLint("VisibleForTests")
private fun selectEditorRange(
    view: android.view.View?,
    start: Int,
    end: Int,
    relativeToOriginalText: Boolean = false,
): Boolean {
    if (view == null || start < 0 || end <= start) return false
    // The Compose root view exposes its semantics tree; AndroidComposeView
    // itself is internal, `ViewRootForTest` is the public entry point.
    val semanticsOwner =
        (view as? androidx.compose.ui.platform.ViewRootForTest)?.semanticsOwner ?: return false
    // The merged tree is preferred; the unmerged tree is a fallback in case
    // a merging ancestor hid the action from the merged traversal.
    val node = semanticsOwner.rootSemanticsNode.findSetSelectionNode()
        ?: semanticsOwner.unmergedRootSemanticsNode.findSetSelectionNode()
        ?: return false
    val action = node.config
        .getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.SetSelection) { null }
        ?.action ?: return false
    return action.invoke(start, end, relativeToOriginalText)
}

/** The first node in the semantics tree exposing `SetSelection`. */
private fun androidx.compose.ui.semantics.SemanticsNode.findSetSelectionNode(): androidx.compose.ui.semantics.SemanticsNode? {
    if (config.contains(androidx.compose.ui.semantics.SemanticsActions.SetSelection)) return this
    for (child in children) {
        child.findSetSelectionNode()?.let { return it }
    }
    return null
}

@Composable
fun PinButton(
    pinned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
) {
    // The visible label and the icon would otherwise both land in the
    // merged FAB semantics ("Pinned, Unpin note"): describe the action once
    // and keep the decorative children out of the tree.
    val description = stringResource(if (pinned) R.string.cd_unpin else R.string.cd_pin)
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = description },
        shape = CircleShape,
        elevation = noShadowElevation(),
    ) {
        AnimatedContent(
            targetState = pinned,
            transitionSpec = {
                (fadeIn(motionSpec(AppMotion.MEDIUM_MS)) togetherWith
                    fadeOut(motionSpec(AppMotion.FAST_MS))) using
                    SizeTransform(clip = true) { _, _ -> motionSizeSpec(AppMotion.SLOW_MS) }
            },
            contentAlignment = Alignment.Center,
            label = "pinButton",
        ) { isPinned ->
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .clearAndSetSemantics {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null
                )
                Spacer(Modifier.width(12.dp))
                Text(stringResource(if (isPinned) R.string.pinned else R.string.pin_note), maxLines = 1, fontSize = fontSize)
            }
        }
    }
}

/**
 * Visibility animation without a layout scope.
 *
 * Material 3 ships scope-specific `AnimatedVisibility` overloads, and the
 * note card sits inside two column scopes at once (the card content and the
 * screen column), which makes the scoped overload ambiguous. This wrapper has
 * no scope receiver, so it always resolves to the plain one.
 */
@Composable
private fun AnimatedVisibilityBox(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition,
    exit: ExitTransition,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enter,
        exit = exit,
    ) {
        content()
    }
}

private fun shareNote(context: Context, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    // Sharing from Singlenote must not offer our own "Save as note" target:
    // the note is already here. EXTRA_EXCLUDE_COMPONENTS is honoured from
    // Android 11 on (below that the chooser simply ignores it).
    context.startActivity(
        Intent.createChooser(sendIntent, null).apply {
            putExtra(
                Intent.EXTRA_EXCLUDE_COMPONENTS,
                arrayOf(android.content.ComponentName(context, ShareNoteActivity::class.java))
            )
        }
    )
}

/**
 * Undo/feedback bars dismiss by swiping left or right instead of a
 * dedicated close button. A swipe settles exactly like the timeout does
 * (the pending op commits), while Undo stays tappable the whole time.
 */
@Composable
internal fun SwipeableSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
        snackbar = { data ->
            // Fresh swipe state per message: without the key a swiped-away
            // bar would leave the next message pre-dismissed.
            key(data) {
                val dismissState = rememberSwipeToDismissBoxState()
                val swipedAway = dismissState.currentValue != SwipeToDismissBoxValue.Settled
                LaunchedEffect(swipedAway) {
                    if (swipedAway) hostState.currentSnackbarData?.dismiss()
                }
                SwipeToDismissBox(
                    state = dismissState,
                    // Explicit directions so short swipes always clear
                    // the bar instead of snapping it back.
                    enableDismissFromStartToEnd = true,
                    enableDismissFromEndToStart = true,
                    backgroundContent = {},
                    content = {
                        AppSnackbar(data)
                    }
                )
            }
        }
    )
}
