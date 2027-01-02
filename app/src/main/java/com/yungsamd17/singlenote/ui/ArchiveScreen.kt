package com.yungsamd17.singlenote.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.data.Note
import com.yungsamd17.singlenote.data.NotePreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ArchiveScreen(
    viewModel: ArchiveViewModel,
    onBack: () -> Unit,
    onRestored: () -> Unit,
    onOpenBackup: () -> Unit,
) {
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val loaded by viewModel.loaded.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFocus = remember { FocusRequester() }
    var searchFocused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeVisible = WindowInsets.isImeVisible
    val imeTargetOpen = WindowInsets.imeAnimationTarget.getBottom(density) > 0
    val imeInsets = WindowInsets.ime
    val imeHasInsets by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    val keyboardOpen = imeVisible || imeTargetOpen || imeHasInsets
    var keyboardWasOpen by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val preferences = remember { NotePreferences.get(context.applicationContext) }
    // Start as null, not with a made-up default: rendering the list before the
    // stored sort/order arrive would show it in the wrong order for a frame and
    // then animate every card (including overlaps) into place. Paint nothing
    // until the real values are known instead.
    val sort by preferences.archiveSort.collectAsStateWithLifecycle(initialValue = null)
    val order by preferences.archiveOrder.collectAsStateWithLifecycle(initialValue = null)
    val fontFamilyKey by preferences.fontFamily.collectAsStateWithLifecycle(initialValue = NotePreferences.FONT_DEFAULT)
    val appFontKey by preferences.appFont.collectAsStateWithLifecycle(initialValue = "system")
    val textSizeKey by preferences.textSize.collectAsStateWithLifecycle(initialValue = NotePreferences.SIZE_MEDIUM)
    val lineSpacingKey by preferences.lineSpacing.collectAsStateWithLifecycle(initialValue = NotePreferences.LINE_SPACING_DEFAULT)
    val archivedFont = noteFontFamilyFor(fontFamilyKey, appFontFamilyFor(appFontKey))
    val archivedFontSize = noteFontSizeFor(textSizeKey)
    val archivedLineHeight = noteLineHeightFor(textSizeKey, lineSpacingKey)
    val listState = rememberLazyListState()
    var showSort by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var previewNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val twoPane = isLargeScreen()
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) now = System.currentTimeMillis() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    // The archive always opens at the top: the NavHost restores the last scroll
    // offset, so coming back to a screen that was left half-scrolled looked
    // like the list had opened in the middle.
    LaunchedEffect(Unit) { listState.scrollToItem(0) }
    // Changing the sort or the search builds a different list, so the previous
    // offset belongs to rows that may no longer exist. Starting from the first
    // row is the only predictable outcome — opening and clearing the search
    // included.
    LaunchedEffect(sort, order, searchQuery) { listState.scrollToItem(0) }

    fun clearSearchAndBlur() {
        viewModel.setQuery("")
        focusManager.clearFocus()
        keyboard?.hide()
    }

    // Closing the keyboard ends the search focus too, so a later Back is not
    // spent only unfocusing the field. A quick reopen keeps focus.
    LaunchedEffect(keyboardOpen, searchFocused) {
        if (keyboardOpen) {
            keyboardWasOpen = true
        } else if (keyboardWasOpen) {
            keyboardWasOpen = false
            if (searchFocused) focusManager.clearFocus()
        } else if (!searchFocused) {
            keyboardWasOpen = false
        }
    }

    // While the keyboard is open the IME consumes Back to close it. Once it is
    // closed, Back leaves the archive immediately (clearing any query or focus
    // on the way out) instead of only blurring the field. While the preview
    // sheet is open it owns Back (dismissing itself) instead.
    BackHandler(enabled = (twoPane || previewNoteId == null) && !keyboardOpen && (query.isNotEmpty() || searchFocused)) {
        clearSearchAndBlur()
        onBack()
    }

    val pendingDelete by viewModel.pendingDelete.collectAsStateWithLifecycle()
    val pendingDeleteIds by viewModel.pendingDeleteIds.collectAsStateWithLifecycle()
    val pendingClear by viewModel.pendingClear.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showClearDialog by remember { mutableStateOf(false) }
    val undoLabel = stringResource(R.string.action_undo)
    val deletedLabel = stringResource(R.string.archived_note_deleted)
    val clearedLabel = stringResource(R.string.archive_cleared)
    val scope = rememberCoroutineScope()
    // An Undo puts the deleted card back into the list. Give the returning
    // row a fresh state generation so its swipe offset/collapse/completion
    // never leak back in, and hold off the lazy list's placement animation
    // while the row expands its own height open — sliding the neighbours
    // down under the returning card is what caused overlap and ghosting.
    val reentryGenerations = remember { mutableStateMapOf<Long, Int>() }
    var reentryIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var reentryTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(reentryTick) {
        if (reentryTick > 0) {
            delay(AppMotion.MEDIUM_MS + ARCHIVE_REENTRY_SETTLE_MS)
            reentryIds = emptySet()
        }
    }
    // Snap placement during re-entry: the returning row expands its own height
    // every frame, so the neighbours already follow it smoothly. Letting the
    // lazy list also animate their placement would draw them at stale offsets
    // underneath the new card for the length of the placement tween.
    val itemPlacementSpec: FiniteAnimationSpec<IntOffset> = if (reentryIds.isEmpty()) {
        motionOffsetSpec(AppMotion.MEDIUM_MS)
    } else {
        snap()
    }

    // Optimistic hiding: pending rows vanish at once while the DB write
    // waits out the Undo window. Survives rotation via the ViewModel.
    val pendingClearIds = remember(pendingClear) {
        pendingClear?.map { it.id }?.toSet() ?: emptySet()
    }
    // Sorted, pending-filtered notes before search is applied below: the
    // search bar's availability and the clear action's enabled state read
    // this unfiltered list, so a query hiding all but one match must not
    // shrink it.
    val sortedNotes = remember(notes, pendingDeleteIds, pendingClearIds, sort, order) {
        val sortKey = sort
        val orderKey = order
        if (sortKey == null || orderKey == null) {
            emptyList()
        } else {
            val filtered = notes.filter { !pendingDeleteIds.contains(it.id) && !pendingClearIds.contains(it.id) }
            val sorted = when (sortKey) {
                "title" -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.content.trim() })
                "archived" -> filtered.sortedBy { it.archivedAt ?: it.updatedAt }
                else -> filtered.sortedBy { it.editedAt ?: it.archivedAt ?: it.updatedAt }
            }
            if (orderKey == "descending" && sortKey != "title" || orderKey == "ascending" && sortKey == "title") sorted.reversed() else sorted
        }
    }
    // Sorting is the expensive part and only changes with the sort keys, so
    // the search filters the already-sorted list instead of re-sorting it.
    val visibleNotes = remember(sortedNotes, searchQuery) {
        filterArchivedNotes(sortedNotes, searchQuery)
    }
    val previewNote = previewNoteId?.let { id -> notes.firstOrNull { it.id == id } }
    // Large windows keep a selection so the detail pane is never a blank
    // slab next to a non-empty list. Compact windows keep the sheet closed
    // until the user opens a card.
    LaunchedEffect(twoPane, visibleNotes, previewNoteId) {
        if (!twoPane) return@LaunchedEffect
        val selectedVisible = previewNoteId != null && visibleNotes.any { it.id == previewNoteId }
        if (!selectedVisible) {
            previewNoteId = visibleNotes.firstOrNull()?.id
        }
    }
    // Date sorts group under Today/Yesterday/This week/Earlier; title sort
    // stays one flat alphabetical list.
    val groupedNotes = remember(visibleNotes, sort, now) {
        val sortKey = sort
        if (sortKey == null || sortKey == "title") {
            emptyList()
        } else {
            groupedArchivedNotes(visibleNotes, { archiveSortTimestamp(it, sortKey) }, now)
        }
    }

    LaunchedEffect(pendingDelete) {
        val pending = pendingDelete ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = deletedLabel,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            reentryTick += 1
            reentryGenerations[pending.id] = reentryTick
            reentryIds = setOf(pending.id)
            viewModel.undoDelete()
        }
        // On timeout/dismiss the ViewModel job commits the delete itself.
    }

    LaunchedEffect(pendingClear) {
        val pending = pendingClear ?: return@LaunchedEffect
        if (pending.isEmpty()) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = clearedLabel,
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) {
            reentryTick += 1
            val ids = pending.map { it.id }.toSet()
            ids.forEach { reentryGenerations[it] = reentryTick }
            reentryIds = ids
            viewModel.undoClear()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                // Back on the main note: the restored/swapped/replaced note
                // is already visible there, so the archive closes itself.
                ArchiveEvent.Restored -> onRestored()
                ArchiveEvent.Cleared ->
                    snackbarHostState.showSnackbar(message = context.getString(R.string.archive_cleared))
            }
        }
    }

    fun restoreNote(note: Note) {
        previewNoteId = null
        viewModel.restore(note)
    }

    fun deleteNote(note: Note) {
        previewNoteId = null
        viewModel.deleteWithUndo(note)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = { Text(stringResource(R.string.archive_title)) },
                navigationIcon = {
                    TooltipIconButton(
                        onClick = {
                            if (keyboardOpen && (query.isNotEmpty() || searchFocused)) {
                                clearSearchAndBlur()
                            } else {
                                clearSearchAndBlur()
                                onBack()
                            }
                        },
                        tooltip = stringResource(R.string.cd_back),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                actions = {
                    Box {
                        TooltipIconButton(
                            onClick = { menuOpen = true },
                            tooltip = stringResource(R.string.archive_more),
                        ) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.archive_more))
                        }
                        // Same shared menu as the editor: inset rounded rows,
                        // bodyLarge labels, and a width that follows the
                        // longest label in the current language/font scale.
                        val sortLabel = stringResource(R.string.archive_sort)
                        val backupLabel = stringResource(R.string.settings_backup)
                        val clearLabel = stringResource(R.string.clear_archive)
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            shape = RoundedCornerShape(28.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            shadowElevation = 8.dp,
                            tonalElevation = 0.dp,
                            modifier =
                                appOverflowMenuWidthModifier(
                                    listOf(sortLabel, backupLabel, clearLabel)
                                ),
                        ) {
                            AppOverflowMenuItem(
                                text = sortLabel,
                                trailingIcon = { tint ->
                                    Icon(
                                        painterResource(R.drawable.ic_symbol_sort),
                                        contentDescription = null,
                                        tint = tint,
                                    )
                                },
                                onClick = { menuOpen = false; showSort = true },
                            )
                            AppOverflowMenuItem(
                                text = backupLabel,
                                trailingIcon = { tint ->
                                    Icon(
                                        painterResource(R.drawable.ic_symbol_upload),
                                        contentDescription = null,
                                        tint = tint,
                                    )
                                },
                                onClick = { menuOpen = false; onOpenBackup() },
                            )
                            AppOverflowMenuItem(
                                text = clearLabel,
                                trailingIcon = { tint ->
                                    Icon(Icons.Outlined.Delete, contentDescription = null, tint = tint)
                                },
                                enabled = sortedNotes.isNotEmpty(),
                                onClick = { menuOpen = false; showClearDialog = true },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        snackbarHost = {
            SwipeableSnackbarHost(snackbarHostState, modifier = AppSnackbarHostModifier)
        }
    ) { innerPadding ->
        // Wait for the stored sort/order and Room's first snapshot. Painting
        // the list before either arrives flashes "Nothing archived yet" on a
        // cold start — most visibly from the Archive launcher shortcut — and
        // then swaps that message for the real notes.
        val loadedSort = sort
        val loadedOrder = order
        if (loadedSort == null || loadedOrder == null || !loaded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                // The bar exists with at least two notes, and stays while a
                // query is typed or the field is focused — deleting or
                // restoring down to one note while searching must not yank
                // the field (and the whole list) away mid-gesture. The
                // visibility is animated (shrink + fade), and the count it
                // derives from only drops when a swipe's exit and collapse
                // have finished and the action actually fires, so the bar
                // leaving never shifts the screen under the card exit.
                val showSearchBar = archiveSearchAvailable(sortedNotes.size) || query.isNotEmpty() || searchFocused
                AnimatedVisibility(
                    visible = showSearchBar,
                    enter = fadeIn(motionSpec(AppMotion.MEDIUM_MS)) +
                        expandVertically(motionSizeSpec(AppMotion.MEDIUM_MS), expandFrom = Alignment.Top),
                    exit = fadeOut(motionSpec(AppMotion.MEDIUM_MS)) +
                        shrinkVertically(motionSizeSpec(AppMotion.MEDIUM_MS), shrinkTowards = Alignment.Top),
                ) {
                    ArchiveSearchBar(
                        query = query,
                        onQueryChange = viewModel::setQuery,
                        onClear = {
                            viewModel.setQuery("")
                            // Clearing the text keeps the search going: focus
                            // and the keyboard stay exactly where they were.
                            searchFocus.requestFocus()
                            keyboard?.show()
                        },
                        focusRequester = searchFocus,
                        onFocusChanged = { searchFocused = it },
                    )
                }
                // The list stays composed while the search filters it away.
                // A list that is created at the very moment the search is
                // cleared has no previous state to animate from, so the notes
                // would pop in instead of fading back.
                val archiveList: @Composable (Modifier) -> Unit = { listModifier ->
                LazyColumn(
                    state = listState,
                    modifier = listModifier,
                    contentPadding = PaddingValues(start = NoteCardHorizontalPadding, top = NoteCardTopPadding, end = NoteCardHorizontalPadding, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (visibleNotes.isEmpty()) {
                        item(key = "archive-empty") {
                            ArchiveEmptyState(
                                // Crossfade in (with a short delay so a dying
                                // section header clears first) and fade out
                                // when notes return, instead of popping in the
                                // frame the list empties.
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = tween(
                                            durationMillis = AppMotion.MEDIUM_MS,
                                            delayMillis = AppMotion.FAST_MS,
                                            easing = FastOutSlowInEasing,
                                        ),
                                        placementSpec = itemPlacementSpec,
                                        fadeOutSpec = motionSpec(AppMotion.MEDIUM_MS),
                                    )
                                    .fillParentMaxSize(),
                                searchEmpty = sortedNotes.isNotEmpty(),
                                onClearSearch = {
                                    viewModel.setQuery("")
                                    searchFocus.requestFocus()
                                    keyboard?.show()
                                },
                            )
                        }
                    } else if (loadedSort == "title") {
                        items(visibleNotes, key = { it.id }, contentType = { "archivedNote" }) { note ->
                            ArchivedNoteRow(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = motionSpec(AppMotion.MEDIUM_MS),
                                    placementSpec = itemPlacementSpec,
                                    fadeOutSpec = motionSpec(AppMotion.FAST_MS),
                                ),
                                note = note,
                                date = archiveHeader(context, note, loadedSort, now),
                                searchQuery = searchQuery,
                                fontFamily = archivedFont,
                                fontSize = archivedFontSize,
                                lineHeight = archivedLineHeight,
                                resetKey = reentryGenerations[note.id] ?: 0,
                                animateIn = note.id in reentryIds,
                                onRestore = { restoreNote(note) },
                                onDelete = { deleteNote(note) },
                                onPreview = { previewNoteId = note.id },
                                selected = twoPane && previewNoteId == note.id,
                            )
                        }
                    } else {
                        groupedNotes.forEach { (group, groupNotes) ->
                            item(key = "archive-group-$group", contentType = { "archiveGroup" }) {
                                Text(
                                    text = archiveGroupLabel(group),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        // Fade in/out and let the placement
                                        // animation slide the notes below when
                                        // a section appears or its last note
                                        // leaves, instead of the header (and
                                        // everything under it) jumping.
                                        .animateItem(
                                            fadeInSpec = motionSpec(AppMotion.MEDIUM_MS),
                                            placementSpec = itemPlacementSpec,
                                            fadeOutSpec = motionSpec(AppMotion.MEDIUM_MS),
                                        )
                                        .padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
                                        .semantics { heading() },
                                )
                            }
                            items(groupNotes, key = { it.id }, contentType = { "archivedNote" }) { note ->
                                ArchivedNoteRow(
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = motionSpec(AppMotion.MEDIUM_MS),
                                        placementSpec = itemPlacementSpec,
                                        fadeOutSpec = motionSpec(AppMotion.FAST_MS),
                                    ),
                                    note = note,
                                    date = archiveHeader(context, note, loadedSort, now),
                                    searchQuery = searchQuery,
                                    fontFamily = archivedFont,
                                    fontSize = archivedFontSize,
                                    lineHeight = archivedLineHeight,
                                    resetKey = reentryGenerations[note.id] ?: 0,
                                    animateIn = note.id in reentryIds,
                                    onRestore = { restoreNote(note) },
                                    onDelete = { deleteNote(note) },
                                    onPreview = { previewNoteId = note.id },
                                    selected = twoPane && previewNoteId == note.id,
                                )
                            }
                        }
                    }
                }
                }
                if (twoPane) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        archiveList(
                            Modifier
                                .weight(0.42f)
                                .fillMaxHeight()
                                .testTag("archive_list_pane"),
                        )
                        ArchivedNotePreviewPane(
                            note = previewNote,
                            date = previewNote?.let { archiveAbsoluteHeader(context, it, sort ?: "changed") }.orEmpty(),
                            searchQuery = searchQuery,
                            fontFamily = archivedFont,
                            fontSize = archivedFontSize,
                            lineHeight = archivedLineHeight,
                            onRestore = { previewNote?.let(::restoreNote) },
                            onDelete = { previewNote?.let(::deleteNote) },
                            modifier = Modifier
                                .weight(0.58f)
                                .fillMaxHeight()
                                .testTag("archive_detail_pane"),
                        )
                    }
                } else {
                    archiveList(Modifier.fillMaxSize())
                }
            }
        }
    }

    if (!twoPane) {
        previewNote?.let { note ->
            ArchivedNotePreviewSheet(
                note = note,
                date = archiveAbsoluteHeader(context, note, sort ?: "changed"),
                searchQuery = searchQuery,
                fontFamily = archivedFont,
                fontSize = archivedFontSize,
                lineHeight = archivedLineHeight,
                onDismiss = { previewNoteId = null },
                onRestore = { restoreNote(note) },
                onDelete = { deleteNote(note) },
            )
        }
    }

    if (showSort) {
        AlertDialog(onDismissRequest = { showSort = false }, icon = { Icon(painterResource(R.drawable.ic_symbol_sort), null, tint = MaterialTheme.colorScheme.primary) }, title = { Text(stringResource(R.string.archive_sort_title)) }, text = {
            Column {
                Column(Modifier.selectableGroup()) {
                    listOf("changed" to R.string.archive_sort_changed, "archived" to R.string.archive_sort_archived, "title" to R.string.archive_sort_name).forEach { (key, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = sort == key,
                                    role = Role.RadioButton,
                                    onClick = { scope.launch { preferences.setArchiveSort(key) } },
                                ),
                        ) {
                            RadioButton(selected = sort == key, onClick = null)
                            Text(stringResource(label), modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
                Text(stringResource(R.string.archive_order), modifier = Modifier.padding(top = 12.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("descending", "ascending").forEachIndexed { index, key ->
                        val label = if (sort == "title") { if (index == 0) R.string.archive_order_az else R.string.archive_order_za } else { if (index == 0) R.string.archive_order_newest else R.string.archive_order_oldest }
                        SegmentedButton(selected = order == key, onClick = { scope.launch { preferences.setArchiveOrder(key) } }, shape = SegmentedButtonDefaults.itemShape(index, 2)) { Text(stringResource(label)) }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { showSort = false }) { Text(stringResource(R.string.action_done)) } })
    }
    viewModel.restoreConflict?.let { note ->
        val activeNote = viewModel.restoreConflictActiveNote
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestoreConflict() },
            icon = {
                Icon(
                    Icons.Outlined.Unarchive,
                    contentDescription = null
                )
            },
            title = { Text(stringResource(R.string.restore_conflict_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.restore_conflict_message))
                    ConflictSnippet(
                        label = stringResource(R.string.archive_current_note),
                        content = activeNote?.content.orEmpty(),
                    )
                    ConflictSnippet(
                        label = stringResource(R.string.archive_archived_note),
                        content = note.content,
                    )
                }
            },
            confirmButton = {
                // Keep the requested reading order, wrapping rather than clipping at large text sizes.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = { viewModel.dismissRestoreConflict() }) {
                        Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { viewModel.swap(note) }) {
                        Text(stringResource(R.string.action_swap))
                    }
                    TextButton(
                        onClick = { viewModel.replace(note) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text(stringResource(R.string.action_replace)) }
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            icon = {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text(stringResource(R.string.clear_archive_title)) },
            text = { Text(stringResource(R.string.clear_archive_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearWithUndo(notes)
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.delete_dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun archiveGroupLabel(group: ArchiveGroup): String = stringResource(
    when (group) {
        ArchiveGroup.TODAY -> R.string.archive_group_today
        ArchiveGroup.YESTERDAY -> R.string.archive_group_yesterday
        ArchiveGroup.THIS_WEEK -> R.string.archive_group_this_week
        ArchiveGroup.EARLIER -> R.string.archive_group_earlier
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArchiveSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    focusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
) {
    val container = MaterialTheme.colorScheme.surfaceContainerHigh
    // The pill has no indicator line, so keyboard/switch focus needs its
    // own visible ring: a primary outline appears only while focused.
    var focused by remember { mutableStateOf(false) }
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = NoteCardHorizontalPadding, end = NoteCardHorizontalPadding, top = 12.dp, bottom = 4.dp)
            .shadow(2.dp, CircleShape)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = CircleShape,
            )
            .heightIn(min = 56.dp)
            .focusRequester(focusRequester)
            .onFocusChanged {
                focused = it.isFocused
                onFocusChanged(it.isFocused)
            },
        placeholder = {
            Text(
                text = stringResource(R.string.archive_search),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        leadingIcon = {
            Icon(
                Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                TooltipIconButton(
                    onClick = onClear,
                    tooltip = stringResource(R.string.cd_clear_search),
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            disabledContainerColor = container,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
}

@Composable
private fun ArchiveEmptyState(
    searchEmpty: Boolean,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (searchEmpty) Icons.Outlined.SearchOff else Icons.Outlined.Archive,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Text(
                text = stringResource(
                    if (searchEmpty) R.string.archive_search_empty else R.string.archive_empty
                ),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(
                    if (searchEmpty) R.string.archive_search_empty_body else R.string.archive_empty_body
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (searchEmpty) {
                Button(
                    onClick = onClearSearch,
                    shape = CircleShape,
                    modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.archive_clear_search))
                }
            }
        }
    }
}

/**
 * One card in the lazy list. The [modifier] (the list's animateItem) is
 * built by the caller in item scope and passed through, and the timestamp
 * cross-fades on its own so a resume-time relabel never jumps the row.
 * [resetKey] keys the row state so an Undo re-entry starts clean, and
 * [animateIn] makes that returning row expand its clipped height open.
 */
@Composable
private fun ArchivedNoteRow(
    note: Note,
    date: String,
    searchQuery: String,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onPreview: () -> Unit,
    resetKey: Int = 0,
    animateIn: Boolean = false,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    // Keying the whole row on the note id and its re-entry generation
    // guarantees an undone note starts from a clean neutral swipe state even
    // if the lazy list reuses the composition slot.
    key(note.id, resetKey) {
    val preview = archivedCardPreview(note.content)
    val firstLine = preview.firstLine.ifBlank { stringResource(R.string.empty_note_placeholder) }
    // Swipe right restores, swipe left deletes. Hand-rolled instead of
    // SwipeToDismissBox so the travel is capped and the release plays in
    // phases: while the finger is down the card tracks it 1:1 up to the
    // commit point (rubber-banded and hard-capped past it, over the coloured
    // action surface). Below the threshold the swipe is still free: dragging
    // back across the centre follows the finger into the other side and
    // cross-fades Restore/Delete with no snap. Crossing the commit point
    // latches that direction and buzzes once; dragging back out of it or
    // through the centre cancels for the rest of the gesture, so the
    // opposite action can never arm until a new touch starts. On release
    // past the threshold the completion surface takes over for a brief hold
    // (Deleted/Restored, icon and label animating into the centre) before
    // the row collapses/fades and the action fires; below the threshold the
    // card springs back seeded with the fling velocity. In RTL the two
    // directions mirror, like the platform pattern.
    val density = LocalDensity.current
    val baseCommitPx = with(density) { ARCHIVE_SWIPE_COMMIT.dp.toPx() }
    val baseMaxSlidePx = with(density) { ARCHIVE_SWIPE_MAX.dp.toPx() }
    val overDragPx = with(density) { ARCHIVE_SWIPE_OVERDRAG.dp.toPx() }
    val tickStepPx = with(density) { ARCHIVE_SWIPE_TICK.dp.toPx() }
    val dirSign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val haptics = LocalHapticFeedback.current
    val rowContext = LocalContext.current
    val reducedMotion = remember(rowContext) {
        try {
            val resolver = rowContext.contentResolver
            android.provider.Settings.Global.getFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f ||
                android.provider.Settings.Global.getFloat(resolver, android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE, 1f) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val restoreLabel = stringResource(R.string.action_restore)
    val restoredLabel = stringResource(R.string.action_restored)
    val deleteLabel = stringResource(R.string.action_delete)
    val deletedLabel = stringResource(R.string.action_deleted)
    val actionTextStyle = MaterialTheme.typography.labelLarge
    val textMeasurer = rememberTextMeasurer()
    val actionGapPx = with(density) { ARCHIVE_SWIPE_ACTION_GAP.dp.toPx() }
    val actionIconPx = with(density) { ARCHIVE_SWIPE_ACTION_ICON.dp.toPx() }
    val actionMarginPx = with(density) { ARCHIVE_SWIPE_ACTION_MARGIN.dp.toPx() }
    // The commit point has to fit the whole action inside the revealed
    // strip so the icon and label are fully readable the moment the buzz
    // says a release will act. Measure both the present and past-tense labels
    // rather than assuming the shorter one fits: the label switches to
    // Deleted/Restored right at the trigger, while the revealed strip is still
    // only as wide as the commit point. The base distance remains the floor
    // for very short labels.
    fun commitForLabel(label: String): Float {
        val labelWidth = textMeasurer
            .measure(AnnotatedString(label), actionTextStyle, maxLines = 1, softWrap = false)
            .size.width
        return maxOf(baseCommitPx, actionIconPx + actionGapPx + labelWidth + actionMarginPx * 2)
    }
    val restoreCommitPx = remember(restoreLabel, restoredLabel, actionTextStyle, density, textMeasurer) {
        maxOf(commitForLabel(restoreLabel), commitForLabel(restoredLabel))
    }
    val deleteCommitPx = remember(deleteLabel, deletedLabel, actionTextStyle, density, textMeasurer) {
        maxOf(commitForLabel(deleteLabel), commitForLabel(deletedLabel))
    }
    val swipeMetrics = remember(
        baseMaxSlidePx,
        overDragPx,
        tickStepPx,
        restoreCommitPx,
        deleteCommitPx,
    ) {
        ArchiveSwipeMetrics(
            baseMaxSlidePx = baseMaxSlidePx,
            overDragPx = overDragPx,
            tickStepPx = tickStepPx,
            restoreCommitPx = restoreCommitPx,
            deleteCommitPx = deleteCommitPx,
        )
    }
    val offset = remember { Animatable(0f) }
    var rawOffset by remember { mutableFloatStateOf(0f) }
    // Before the threshold the swipe is free to reverse across the centre;
    // reaching the threshold latches one direction, and dragging back out of
    // it moves to Cancelled for the rest of the gesture.
    var swipeMachine by remember { mutableStateOf(ArchiveSwipeMachine()) }
    // Measured row width while idle: the exit phase animates the card just
    // past the row width.
    var rowWidthPx by remember { mutableFloatStateOf(0f) }
    // Fraction of the natural row height shown by the collapsible row. An
    // undone card starts at zero and expands smoothly open; a committing
    // swipe collapses it away.
    val collapse = remember { Animatable(if (animateIn) 0f else 1f) }
    // True from the committing release until the row is gone (or back):
    // second drags/clicks on a leaving card are ignored.
    var exiting by remember { mutableStateOf(false) }
    // Finished action shown in the completion surface: +1 Restored, -1
    // Deleted, 0 while dragging.
    var completedAction by remember { mutableIntStateOf(0) }
    val swipeScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (animateIn) {
            if (reducedMotion) {
                collapse.snapTo(1f)
            } else {
                collapse.animateTo(1f, tween(AppMotion.MEDIUM_MS, easing = FastOutSlowInEasing))
            }
        }
    }
    val draggableState = rememberDraggableState { delta ->
        rawOffset += delta
        val step = swipeMachine.onDrag(
            logicalRaw = archiveSwipeLogicalOffset(rawOffset, dirSign),
            metrics = swipeMetrics,
        )
        swipeMachine = step.machine
        swipeScope.launch {
            offset.snapTo(
                archiveSwipePhysicalOffset(step.offsetDirection, step.displayMagnitude, dirSign)
            )
        }
        when (step.haptic) {
            ArchiveSwipeHaptic.Tick -> haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            ArchiveSwipeHaptic.Commit -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            null -> Unit
        }
    }
    // Read the animated values only in layout/draw/layer blocks so a drag frame
    // moves the card instead of recomposing the whole row.
    val offsetProvider = remember(offset) { { offset.value } }
    val collapseProvider = remember(collapse) { { collapse.value } }
    CollapsibleSwipeRow(
        collapse = collapseProvider,
        onRowWidthChanged = { rowWidthPx = it },
        modifier = modifier,
        background = { backgroundModifier ->
            ArchivedSwipeBackground(
                offsetPx = offsetProvider,
                dirSign = dirSign,
                restoreCommitPx = restoreCommitPx,
                deleteCommitPx = deleteCommitPx,
                backgroundAlpha = collapseProvider,
                completedAction = completedAction,
                modifier = backgroundModifier,
            )
        },
    ) {
        Card(
            shape = AppCardShape,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (selected) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, AppCardShape)
                    } else {
                        Modifier
                    },
                )
                .graphicsLayer { translationX = offset.value }
                .semantics(mergeDescendants = true) {
                    // A swipe is invisible to switch/TalkBack users, so the
                    // same two actions ride along as custom accessibility
                    // actions on the card itself. Drop them while the row is
                    // exiting so a second invoke cannot race the animation's
                    // committed action.
                    customActions = if (exiting) {
                        emptyList()
                    } else {
                        listOf(
                            CustomAccessibilityAction(restoreLabel) { onRestore(); true },
                            CustomAccessibilityAction(deleteLabel) { onDelete(); true },
                        )
                    }
                }
                .clip(AppCardShape)
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Horizontal,
                    enabled = !exiting,
                    onDragStarted = {
                        swipeScope.launch { offset.stop() }
                        rawOffset = offset.value
                        // A new touch starts a fresh gesture: nothing is
                        // latched or cancelled from the previous one.
                        swipeMachine = swipeMachine.startTouch(
                            displayOffsetPx = offset.value,
                            dirSign = dirSign,
                            tickStepPx = tickStepPx,
                        )
                    },
                    onDragStopped = { velocity ->
                        val machine = swipeMachine
                        // Use the raw finger offset, not offset.value: the
                        // visual Animatable is snapped by launched coroutines
                        // and can trail the last delta by a frame.
                        val logicalRaw = archiveSwipeLogicalOffset(rawOffset, dirSign)
                        val logicalVelocity = velocity * dirSign
                        val commit = machine.settle(logicalRaw, logicalVelocity, tickStepPx)
                        // Gesture over: reset the latch before the
                        // spring/completion so the next touch starts clean.
                        swipeMachine = ArchiveSwipeMachine()
                        if (commit != null) {
                            val restore = commit == ArchiveSwipeCommit.Restore
                            // Already buzzed on crossing into the commit
                            // zone, so only a flick that commits without ever
                            // crossing it (velocity-only) buzzes here.
                            if (machine.state !is ArchiveSwipeState.ThresholdHit) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            val exitDirection = if (restore) 1 else -1
                            exiting = true
                            completedAction = exitDirection
                            val runCommittedAction = { if (restore) onRestore() else onDelete() }
                            swipeScope.launch {
                                val exitDistancePx = rowWidthPx + with(density) { ARCHIVE_SWIPE_EXIT_MARGIN.dp.toPx() }
                                val exitOffset = exitDirection * dirSign * exitDistancePx
                                try {
                                    if (reducedMotion) {
                                        offset.snapTo(exitOffset)
                                        collapse.snapTo(0f)
                                    } else {
                                        offset.animateTo(
                                            exitOffset,
                                            tween(AppMotion.FAST_MS, easing = FastOutSlowInEasing),
                                        )
                                        // Hold briefly as the full action card
                                        // with the completed label centred; the
                                        // action row slides into centre as the
                                        // card leaves the strip.
                                        delay(ARCHIVE_SWIPE_COMPLETE_HOLD_MS)
                                        collapse.animateTo(0f, tween(AppMotion.MEDIUM_MS, easing = FastOutSlowInEasing))
                                    }
                                } catch (_: CancellationException) {
                                    // The Deleted/Restored state was already
                                    // shown, so leaving composition mid-exit
                                    // (scrolled away / screen gone) must not
                                    // drop the committed action.
                                    runCommittedAction()
                                    return@launch
                                }
                                runCommittedAction()
                                // A successful delete/restore removes this row
                                // from the list, which cancels this scope and
                                // ends the coroutine here. If the row is still
                                // composed after a grace delay the action did
                                // not take it away (restore stopped at the
                                // conflict dialog, note still archived), so
                                // reset the completion state, expand and slide
                                // it back instead of leaving an invisible
                                // collapsed row behind the dialog.
                                try {
                                    delay(ARCHIVE_SWIPE_RETURN_DELAY_MS)
                                    // Neutralise the off-screen offset first so
                                    // clearing completedAction cannot flash a
                                    // full-width action-colour bar while the
                                    // card springs back.
                                    offset.snapTo(0f)
                                    completedAction = 0
                                    if (reducedMotion) {
                                        collapse.snapTo(1f)
                                    } else {
                                        collapse.animateTo(
                                            1f,
                                            tween(AppMotion.FAST_MS, easing = FastOutSlowInEasing),
                                        )
                                    }
                                } catch (_: CancellationException) {
                                    return@launch
                                }
                                exiting = false
                                rawOffset = 0f
                                swipeMachine = ArchiveSwipeMachine()
                            }
                        } else {
                            rawOffset = 0f
                            swipeMachine = ArchiveSwipeMachine()
                            swipeScope.launch {
                                if (reducedMotion) {
                                    offset.snapTo(0f)
                                } else {
                                    offset.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = ARCHIVE_SWIPE_SPRING_DAMPING,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                        initialVelocity = velocity,
                                    )
                                }
                            }
                        }
                    },
                )
                .clickable(enabled = !exiting, onClick = onPreview),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = highlightedText(firstLine, if (preview.firstLine.isBlank()) "" else searchQuery),
                    style = TextStyle(fontFamily = fontFamily, fontSize = fontSize, lineHeight = lineHeight, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (preview.body.isNotBlank()) {
                    Text(
                        text = highlightedText(preview.body, searchQuery),
                        style = TextStyle(fontFamily = fontFamily, fontSize = fontSize, lineHeight = lineHeight),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                // The timestamp is secondary metadata: it sits under the note in
                // a font smaller than even the smallest note text option, so the
                // archived note itself stays the first thing you read. Only this
                // line cross-fades, never the whole card.
                androidx.compose.animation.AnimatedContent(
                    targetState = date,
                    transitionSpec = {
                        fadeIn(motionSpec(AppMotion.FAST_MS)) togetherWith fadeOut(motionSpec(AppMotion.FAST_MS))
                    },
                    label = "archive timestamp",
                ) { header ->
                    Text(
                        text = header,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
    }
}

/**
 * One swipeable row whose visible height follows [collapse] while its content
 * is always measured at its natural height. Notes below follow the shrinking
 * or expanding height each frame without any overlapping placement slide, and
 * clipping the layer keeps a collapsing completion card or an expanding undo
 * card inside its own slot.
 */
@Composable
private fun CollapsibleSwipeRow(
    collapse: () -> Float,
    onRowWidthChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
    background: @Composable (Modifier) -> Unit,
    content: @Composable () -> Unit,
) {
    Layout(
        // clipToBounds keeps the full-size card inside the currently visible
        // (collapsing/expanding) height: the child is always measured at its
        // natural height, so without a clip on this node it would draw over
        // the next card while the row's slot grows or shrinks.
        modifier = modifier.fillMaxWidth().clipToBounds(),
        content = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onRowWidthChanged(it.width.toFloat()) },
            ) {
                background(Modifier.matchParentSize())
                content()
            }
        },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(
            constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val visibleHeight = (placeable.height * collapse().coerceIn(0f, 1f))
            .roundToInt()
            .coerceAtLeast(0)
        layout(placeable.width, visibleHeight) {
            placeable.placeWithLayer(0, 0) {
                clip = true
            }
        }
    }
}

/** Minimum hard cap on how far a card can slide, however far the finger travels. */
private const val ARCHIVE_SWIPE_MAX = 112

/**
 * Minimum display distance at which releasing the swipe commits the action.
 * The real commit point is at least this far, and expands to fit the action's
 * icon and label inside the revealed strip so the buzz never lands on clipped
 * or half-faded text.
 */
private const val ARCHIVE_SWIPE_COMMIT = 64

/** Extra rubber-band travel past the commit point before the slide hard-caps. */
private const val ARCHIVE_SWIPE_OVERDRAG = 40

/** Space kept between the action content and both edges of the revealed strip. */
private const val ARCHIVE_SWIPE_ACTION_MARGIN = 16

/** Icon-to-label gap and icon size of the revealed swipe action. */
private const val ARCHIVE_SWIPE_ACTION_GAP = 8
private const val ARCHIVE_SWIPE_ACTION_ICON = 24

/** Haptic tick spacing while sliding, in dp of displayed travel. */
private const val ARCHIVE_SWIPE_TICK = 24

/** Release springiness: below 1 overshoots a touch on the way back. */
private const val ARCHIVE_SWIPE_SPRING_DAMPING = 0.75f

/** Extra travel past the row width so the exiting card clears the row entirely. */
private const val ARCHIVE_SWIPE_EXIT_MARGIN = 32

/**
 * How long the completed action card (Restored/Deleted with its centered
 * icon and label) holds after the icon and label finish sliding into the
 * centre, before the row collapses and the action fires. Together with the
 * [AppMotion.FAST_MS] slide the full action surface shows for ~450ms.
 */
private const val ARCHIVE_SWIPE_COMPLETE_HOLD_MS = 300L

/**
 * Extra settle time after an undone row's height-expansion animation before
 * the lazy list's placement animation is allowed back on for other rows.
 */
private const val ARCHIVE_REENTRY_SETTLE_MS = 80L

/**
 * Grace delay between firing a committed swipe action and returning the
 * card if it is still composed: a delete hides its row synchronously and
 * a successful restore removes it from Room within a frame or two, while
 * a restore stopped by the conflict dialog leaves the note archived —
 * only then does the card come back.
 */
private const val ARCHIVE_SWIPE_RETURN_DELAY_MS = 600L

/**
 * What a swipe reveals on an archived card: the primary surface with the
 * Restore action when swiping toward the start side, the vibrant error
 * surface with Delete toward the end side. The surface, icon and label all
 * fade in together from the drag fraction, so the start of a swipe shows
 * nothing yet and the full action only reaches 100% at the commit point.
 * The action row is centred in the exposed strip (not pinned to the outer
 * edge), clipped with the card shape, and the commit distance is measured
 * to fit it, so it is fully readable at the haptic threshold and never
 * clipped by the card or the rounded corners. When [completedAction] is
 * non-zero (+1 Restored, -1 Deleted) the surface is fully opaque and carries
 * the past-tense label while the action row settles in the card centre during
 * the completion hold. [backgroundAlpha] fades the whole surface out while
 * the row height collapses after the card has left, so no coloured bar
 * lingers in the shrinking slot. Decorative only — hidden from accessibility
 * services, since the card carries the real actions as custom actions.
 */
@Composable
private fun ArchivedSwipeBackground(
    offsetPx: () -> Float,
    dirSign: Float,
    restoreCommitPx: Float,
    deleteCommitPx: Float,
    backgroundAlpha: () -> Float = { 1f },
    completedAction: Int = 0,
    modifier: Modifier = Modifier,
) {
    // Only the side is read in composition (via derivedStateOf), so changing
    // drag magnitude updates draw/layout without recomposing the row. The
    // offset itself is read lazily by progress/draw/measure lambdas.
    val side by remember(completedAction, dirSign) {
        derivedStateOf {
            when {
                completedAction == 1 -> 1
                completedAction == -1 -> -1
                else -> archiveSwipeDirection(offsetPx() * dirSign)
            }
        }
    }
    val restoring = side > 0
    val deleting = side < 0
    val commitPx = if (deleting) deleteCommitPx else restoreCommitPx
    val progress = {
        if (completedAction != 0) {
            1f
        } else {
            (abs(offsetPx() * dirSign) / commitPx).coerceIn(0f, 1f)
        }
    }
    val container = when {
        restoring -> MaterialTheme.colorScheme.primary
        deleting -> MaterialTheme.colorScheme.error
        else -> Color.Transparent
    }
    val contentColor = if (restoring) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onError
    Box(
        modifier = modifier
            .graphicsLayer { alpha = backgroundAlpha() }
            .clip(AppCardShape)
            .drawBehind {
                val fraction = progress()
                if (fraction > 0f) drawRect(container.copy(alpha = fraction))
            }
            .clearAndSetSemantics { },
    ) {
        if (completedAction != 0 || side != 0) {
            Layout(
                content = {
                    Row(
                        modifier = Modifier.graphicsLayer { alpha = progress() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ARCHIVE_SWIPE_ACTION_GAP.dp),
                    ) {
                        if (restoring) {
                            Icon(
                                imageVector = Icons.Outlined.Unarchive,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(ARCHIVE_SWIPE_ACTION_ICON.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (completedAction == 1) R.string.action_restored else R.string.action_restore,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                        } else {
                            // Delete first, icon after it: the icon stays on
                            // the outermost side, so it still leads as the
                            // card slides away, while the whole row is centred
                            // in the strip rather than pinned to the edge.
                            Text(
                                text = stringResource(
                                    if (completedAction == -1) R.string.action_deleted else R.string.action_delete,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(ARCHIVE_SWIPE_ACTION_ICON.dp),
                            )
                        }
                    }
                },
                modifier = Modifier.matchParentSize(),
            ) { measurables, constraints ->
                val currentOffset = offsetPx()
                val placeable = measurables.first().measure(
                    Constraints(maxWidth = constraints.maxWidth),
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val rowWidth = constraints.maxWidth.toFloat()
                    // Always follow the card's actual travel: during the
                    // completion exit the action row slides from the revealed
                    // strip into the centre of the full card as the card
                    // leaves, instead of jumping there at the trigger.
                    val revealed = min(abs(currentOffset), rowWidth)
                    val centerX = if (currentOffset < 0f) rowWidth - revealed / 2f else revealed / 2f
                    placeable.place(
                        x = (centerX - placeable.width / 2f).roundToInt(),
                        y = ((constraints.maxHeight - placeable.height) / 2f).roundToInt(),
                    )
                }
            }
        }
    }
}

/**
 * Read-only preview of one archived note: the full text (scrollable, with
 * search matches highlighted) over the same Restore/Delete actions as the
 * card, so nothing needs a second confirmation round-trip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArchivedNotePreviewSheet(
    note: Note,
    date: String,
    searchQuery: String,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetTopInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.windowInsetsPadding(sheetTopInsets).sheetMaxWidth(),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            // No title and no close button: the sheet opens straight on the
            // note (dismiss by swiping down, tapping the scrim or Back,
            // like every other sheet in the app), and the date sits at the
            // end of the note, below the text.
            SelectionContainer {
                Text(
                    text = highlightedText(
                        note.content.ifBlank { stringResource(R.string.empty_note_placeholder) },
                        searchQuery,
                    ),
                    style = TextStyle(fontFamily = fontFamily, fontSize = fontSize, lineHeight = lineHeight),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }
            Text(
                text = date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onRestore,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Icon(
                        Icons.Outlined.Unarchive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_restore))
                }
                // Delete is the same vibrant error fill as the swipe
                // surface behind the card: one loud, unmistakable red for
                // "this deletes", in the list and in the sheet alike.
                Button(
                    onClick = onDelete,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_delete))
                }
            }
        }
    }
}

/**
 * Large-screen archive detail: the same read-only preview as the phone
 * sheet, parked beside the list so a tablet or unfolded foldable does not
 * stretch a single card across the window.
 */
@Composable
private fun ArchivedNotePreviewPane(
    note: Note?,
    date: String,
    searchQuery: String,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (note == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.archive_select_note),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.archive_select_note_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        } else {
            SelectionContainer(modifier = Modifier.weight(1f)) {
                Text(
                    text = highlightedText(
                        note.content.ifBlank { stringResource(R.string.empty_note_placeholder) },
                        searchQuery,
                    ),
                    style = TextStyle(fontFamily = fontFamily, fontSize = fontSize, lineHeight = lineHeight),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                )
            }
            Text(
                text = date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onRestore,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Icon(
                        Icons.Outlined.Unarchive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_restore))
                }
                Button(
                    onClick = onDelete,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Icon(
                        Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.action_delete))
                }
            }
        }
    }
}

@Composable
private fun ConflictSnippet(label: String, content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = content.ifBlank { stringResource(R.string.empty_note_placeholder) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

/**
 * [text] with every search match highlighted in the on-primary-container
 * pair over the primary container, so a match reads even inside a link or
 * a bold span. Matching is the same folding the filter uses, so what is
 * highlighted is exactly what matched.
 */
@Composable
private fun highlightedText(text: String, query: String): AnnotatedString {
    val background = MaterialTheme.colorScheme.primaryContainer
    val foreground = MaterialTheme.colorScheme.onPrimaryContainer
    val ranges = remember(text, query) { searchMatchRanges(text, query) }
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var pos = 0
        for (range in ranges) {
            if (range.first > pos) append(text.substring(pos, range.first))
            withStyle(
                SpanStyle(background = background, color = foreground, fontWeight = FontWeight.Bold)
            ) {
                append(text.substring(range.first, range.last + 1))
            }
            pos = range.last + 1
        }
        if (pos < text.length) append(text.substring(pos))
    }
}

/**
 * The sheet's date line: the same Edited/Archived pick as the card's
 * relative header, but as a real date and time — in a detail view
 * "Archived 14 Dec 2026, 03:31" says more than "just now" already can.
 */
private fun archiveAbsoluteHeader(context: android.content.Context, note: Note, sort: String): String {
    val edited = sort != "archived" && note.editedAt != null
    val timestamp = if (edited) note.editedAt ?: note.updatedAt else note.archivedAt ?: note.updatedAt
    val formatted = java.text.DateFormat.getDateTimeInstance(
        java.text.DateFormat.MEDIUM,
        java.text.DateFormat.SHORT,
    ).format(java.util.Date(timestamp))
    return context.getString(if (edited) R.string.archive_edited_time else R.string.archive_archived_time, formatted)
}

private fun archiveHeader(context: android.content.Context, note: Note, sort: String, now: Long): String {
    val edited = sort != "archived" && note.editedAt != null
    val timestamp = if (edited) note.editedAt!! else note.archivedAt ?: note.updatedAt
    val elapsed = (now - timestamp).coerceAtLeast(0)
    val time = when {
        elapsed < 60_000 -> context.getString(R.string.archive_just_now)
        elapsed < 3_600_000 -> context.resources.getQuantityString(R.plurals.archive_minutes_ago, (elapsed / 60_000).toInt(), (elapsed / 60_000).toInt())
        elapsed < 86_400_000 -> context.resources.getQuantityString(R.plurals.archive_hours_ago, (elapsed / 3_600_000).toInt(), (elapsed / 3_600_000).toInt())
        elapsed < 7 * 86_400_000L -> context.resources.getQuantityString(R.plurals.archive_days_ago, (elapsed / 86_400_000).toInt(), (elapsed / 86_400_000).toInt())
        else -> {
            val current = java.util.Calendar.getInstance().apply { timeInMillis = now }
            val then = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
            val flags = android.text.format.DateUtils.FORMAT_SHOW_DATE or android.text.format.DateUtils.FORMAT_ABBREV_MONTH or if (current.get(java.util.Calendar.YEAR) != then.get(java.util.Calendar.YEAR)) android.text.format.DateUtils.FORMAT_SHOW_YEAR else android.text.format.DateUtils.FORMAT_NO_YEAR
            android.text.format.DateUtils.formatDateTime(context, timestamp, flags)
        }
    }
    return context.getString(if (edited) R.string.archive_edited_time else R.string.archive_archived_time, time)
}

/**
 * The archive only offers its search bar once it holds more than one note.
 * With none or a single row there is nothing to filter, and a search that
 * can only return the same row is noise under the title.
 */
internal fun archiveSearchAvailable(noteCount: Int): Boolean = noteCount >= 2
