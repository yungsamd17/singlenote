package com.yungsamd17.singlenote.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.util.AUTO_BACKUP_FREQUENCIES
import com.yungsamd17.singlenote.util.AUTO_BACKUP_CUSTOM
import com.yungsamd17.singlenote.util.AUTO_BACKUP_DAILY
import com.yungsamd17.singlenote.util.AUTO_BACKUP_MONTHLY
import com.yungsamd17.singlenote.util.AUTO_BACKUP_WEEKLY
import com.yungsamd17.singlenote.util.AUTO_BACKUP_UNITS
import com.yungsamd17.singlenote.util.AUTO_UNIT_DAYS
import com.yungsamd17.singlenote.util.AUTO_UNIT_HOURS
import com.yungsamd17.singlenote.util.AUTO_UNIT_MONTHS
import com.yungsamd17.singlenote.util.AUTO_UNIT_WEEKS
import com.yungsamd17.singlenote.util.BACKUP_MAX_BYTES
import com.yungsamd17.singlenote.util.BackupSelection
import com.yungsamd17.singlenote.util.BackupTimeStrings
import com.yungsamd17.singlenote.util.ExportMessageStrings
import com.yungsamd17.singlenote.util.RestoreMessageStrings
import com.yungsamd17.singlenote.util.RestoreSelection
import com.yungsamd17.singlenote.util.exportResultMessage
import com.yungsamd17.singlenote.util.formatBackupTime
import com.yungsamd17.singlenote.util.formatNextBackupTime
import com.yungsamd17.singlenote.util.isBackupStale
import com.yungsamd17.singlenote.util.manualBackupFileName
import com.yungsamd17.singlenote.util.notesExportFileName
import com.yungsamd17.singlenote.util.restoreResultMessage
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    viewModel: BackupViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preview by viewModel.preview.collectAsStateWithLifecycle()
    val auto by viewModel.auto.collectAsStateWithLifecycle()
    // With no notes anywhere there is nothing to merge or replace, so the
    // restore dialog drops those choices entirely (until counts have loaded).
    val hasNotes = !preview.loaded || preview.activeNote || preview.archivedCount > 0
    val snackbarHostState = remember { SnackbarHostState() }

    var includeActive by rememberSaveable { mutableStateOf(true) }
    var includeArchived by rememberSaveable { mutableStateOf(true) }
    var includeSettings by rememberSaveable { mutableStateOf(true) }
    var includeWidgets by rememberSaveable { mutableStateOf(true) }

    var restoreNotes by rememberSaveable { mutableStateOf(true) }
    var restoreSettings by rememberSaveable { mutableStateOf(true) }
    var restoreWidgets by rememberSaveable { mutableStateOf(true) }
    var replaceNotes by rememberSaveable { mutableStateOf(false) }

    var showFrequency by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    var customDraft by rememberSaveable { mutableStateOf("1") }
    var customUnitDraft by rememberSaveable { mutableStateOf(AUTO_UNIT_DAYS) }
    var showCreate by remember { mutableStateOf(false) }
    var showRestore by remember { mutableStateOf(false) }
    var showNotesExport by remember { mutableStateOf(false) }
    var showNotesImport by remember { mutableStateOf(false) }
    var exportJson by rememberSaveable { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var importMode by rememberSaveable { mutableStateOf("full") }

    // One place decides every backup/restore snackbar (see BackupMessages):
    // a notes export is not a backup, and a notes import is not a full
    // restore, so each says what actually happened.
    val exportStrings =
        ExportMessageStrings(
            backupSaved = stringResource(R.string.backup_saved),
            backupSaveFailed = stringResource(R.string.backup_save_failed),
            notesExported = stringResource(R.string.backup_notes_exported),
            notesExportFailed = stringResource(R.string.backup_notes_export_failed),
        )
    val restoreStrings =
        RestoreMessageStrings(
            restored = stringResource(R.string.backup_restored),
            imported = stringResource(R.string.backup_notes_imported),
            restoredOne = stringResource(R.string.backup_restored_one),
            importedOne = stringResource(R.string.backup_notes_imported_one),
            activeRestored = stringResource(R.string.backup_active_restored),
            activeImported = stringResource(R.string.backup_notes_active_imported),
            settingsRestored = stringResource(R.string.backup_restored_settings),
            widgetSaved = stringResource(R.string.widget_saved),
            settingsWidgetsRestored = stringResource(R.string.backup_restored_settings_widgets),
            nothingRestored = stringResource(R.string.backup_nothing_restored),
            nothingImported = stringResource(R.string.backup_nothing_imported),
            restoreFailed = stringResource(R.string.backup_restore_failed),
            importFailed = stringResource(R.string.backup_notes_import_failed),
        )
    val tooLarge = stringResource(R.string.backup_too_large, BACKUP_MAX_BYTES / (1024 * 1024))
    val folderFailed = stringResource(R.string.backup_auto_picker_failed)

    @Composable
    fun unitLabel(unit: String) =
        when (unit) {
            AUTO_UNIT_HOURS -> stringResource(R.string.backup_auto_unit_hours)
            AUTO_UNIT_WEEKS -> stringResource(R.string.backup_auto_unit_weeks)
            AUTO_UNIT_MONTHS -> stringResource(R.string.backup_auto_unit_months)
            else -> stringResource(R.string.backup_auto_unit_days)
        }

    val frequencyLabel =
        when (auto.frequency) {
            AUTO_BACKUP_DAILY -> stringResource(R.string.backup_auto_frequency_daily)
            AUTO_BACKUP_WEEKLY -> stringResource(R.string.backup_auto_frequency_weekly)
            AUTO_BACKUP_MONTHLY -> stringResource(R.string.backup_auto_frequency_monthly)
            AUTO_BACKUP_CUSTOM -> "${auto.customValue} ${unitLabel(auto.customUnit)}"
            else -> stringResource(R.string.backup_auto_frequency_daily)
        }

    // One shared formatter for every backup time on this screen, loaded
    // from resources so the labels follow the app locale.
    val backupTimeStrings =
        BackupTimeStrings(
            never = stringResource(R.string.backup_time_never),
            today = stringResource(R.string.backup_time_today),
            yesterday = stringResource(R.string.backup_time_yesterday),
            daysAgo = stringResource(R.string.backup_time_days_ago),
            tomorrow = stringResource(R.string.backup_time_tomorrow),
        )
    val lastAnyText = formatBackupTime(auto.lastAnyAt, strings = backupTimeStrings)
    val lastManualText = formatBackupTime(auto.lastManualAt, strings = backupTimeStrings)
    val lastScheduledText = formatBackupTime(auto.lastScheduledAt, strings = backupTimeStrings)
    val stale = isBackupStale(auto.lastAnyAt, auto.enabled)

    // The scheduled row shows its own last run, and the next run once one
    // is enqueued. Until a folder exists the toggle is disabled, so say
    // why instead of showing a misleading "not backed up yet" status.
    val autoStatus =
        if (auto.folderUri == null) {
            stringResource(R.string.backup_auto_needs_folder)
        } else {
            val last =
                if (auto.lastScheduledAt == null) {
                    stringResource(R.string.backup_auto_never)
                } else {
                    stringResource(R.string.backup_last, lastScheduledText)
                }
            val next =
                if (auto.enabled && auto.nextRunAt != null) {
                    // The next run is in the future, so it needs the
                    // future-aware labels ("Tomorrow, …") instead of the
                    // past-oriented ones the last-backup times use.
                    stringResource(
                        R.string.backup_next,
                        formatNextBackupTime(auto.nextRunAt, strings = backupTimeStrings),
                    )
                } else {
                    null
                }
            if (next != null) "$last\n$next" else last
        }

    // The manual action shows its own last run; before the first one it
    // says what creating a backup does.
    val manualStatus =
        if (auto.lastManualAt == null) {
            stringResource(R.string.backup_create_message)
        } else {
            stringResource(R.string.backup_last, lastManualText)
        }

    LaunchedEffect(Unit) { viewModel.refresh() }

    val folderLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null) {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                try {
                    context.contentResolver.takePersistableUriPermission(uri, flags)
                    viewModel.setAutoFolder(uri.toString())
                } catch (_: SecurityException) {
                    scope.launch { snackbarHostState.showSnackbar(folderFailed) }
                }
            }
        }

    // The save picker appends an extension matching its MIME type, so a
    // plain-text export through the JSON picker came back as ".txt.json".
    // Each format gets the picker that matches its own extension.
    val handleExportResult: (Uri?) -> Unit = { uri ->
        val content = viewModel.pendingExport
        val isBackup = viewModel.pendingExportIsBackup
        viewModel.pendingExport = null
        viewModel.pendingExportIsBackup = false
        if (uri != null && content != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(content)
                    } != null
                } catch (_: IOException) {
                    false
                } catch (_: SecurityException) {
                    false
                }
            }
            // Only a write that actually succeeded counts as a manual
            // backup; a failed write or a cancelled picker changes
            // nothing, and a notes-only export is not a backup at all.
            if (ok && isBackup) viewModel.recordManualBackup()
            snackbarHostState.showSnackbar(exportResultMessage(isBackup, ok, exportStrings))
        }
    }

    val exportLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
            handleExportResult,
        )
    val exportTextLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("text/plain"),
            handleExportResult,
        )

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) scope.launch {
                val isNotesImport = importMode == "notes"
                val raw = withContext(Dispatchers.IO) {
                    try {
                        readDocument(context, uri)
                    } catch (_: Exception) {
                        null
                    }
                }
                when {
                    raw == null ->
                        snackbarHostState.showSnackbar(
                            if (isNotesImport) restoreStrings.importFailed else restoreStrings.restoreFailed,
                        )
                    raw.length > BACKUP_MAX_BYTES -> snackbarHostState.showSnackbar(tooLarge)
                    else -> {
                        val selection =
                            if (isNotesImport) {
                                RestoreSelection(notes = true, appSettings = false, widgetSettings = false)
                            } else {
                                RestoreSelection(
                                    restoreNotes,
                                    restoreSettings,
                                    restoreWidgets,
                                    replaceNotes && hasNotes,
                                )
                            }
                        val result =
                            try {
                                withContext(Dispatchers.IO) { viewModel.restore(raw, selection) }
                            } catch (_: Exception) {
                                null
                            }
                        snackbarHostState.showSnackbar(
                            restoreResultMessage(isNotesImport, result, restoreStrings),
                        )
                    }
                }
            }
        }

    fun launchExport(content: String, fileName: String, isBackup: Boolean = false) {
        viewModel.pendingExport = content
        viewModel.pendingExportIsBackup = isBackup
        if (fileName.endsWith(".txt")) exportTextLauncher.launch(fileName) else exportLauncher.launch(fileName)
    }

    SettingsPage(
        stringResource(R.string.backup_title),
        onBack,
        snackbarHost = {
            SwipeableSnackbarHost(snackbarHostState, modifier = AppSnackbarHostModifier)
        },
    ) {
        // Status card: when the last backup was, how it happened, and the
        // reminder that the files live wherever the user put them. The note
        // counts used to live here; they moved to the Backup toggles.
        val statusCaption =
            when {
                stale -> stringResource(R.string.backup_status_overdue)
                auto.lastAnyAt == null -> stringResource(R.string.backup_status_no_backup)
                auto.lastAnyWasScheduled -> stringResource(R.string.backup_status_automatic)
                else -> stringResource(R.string.backup_status_manual)
            }
        SettingsGroup(
            listOf({
                Column {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            stringResource(R.string.backup_status_last),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            lastAnyText,
                            style = MaterialTheme.typography.headlineSmall,
                            color =
                                if (stale) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Text(
                            statusCaption,
                            style = MaterialTheme.typography.bodySmall,
                            color =
                                if (stale) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        stringResource(R.string.backup_status_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            })
        )

        // With no notes at all the two note rows say so, but the toggles
        // stay on: they are what the next backup includes, and dimming
        // them on first open looks like the screen failed to load.
        val noNotesToBackUp = preview.loaded && !preview.activeNote && preview.archivedCount == 0
        val nothingToBackUp = stringResource(R.string.backup_nothing_to_back_up)
        val activeSubtitle =
            when {
                noNotesToBackUp -> nothingToBackUp
                preview.activeNote -> stringResource(R.string.backup_count_one_note)
                else -> stringResource(R.string.backup_count_empty)
            }
        val archivedSubtitle =
            when {
                noNotesToBackUp -> nothingToBackUp
                preview.archivedCount == 1 -> stringResource(R.string.backup_count_one_note)
                preview.archivedCount > 0 -> stringResource(R.string.backup_count_notes, preview.archivedCount)
                else -> stringResource(R.string.backup_count_none)
            }
        val canCreateBackup = includeActive || includeArchived || includeSettings || includeWidgets

        SettingsSectionHeader(stringResource(R.string.backup_section_backup))
        SettingsGroup(
            listOf(
                {
                    ToggleRow(
                        Icons.Outlined.Edit,
                        stringResource(R.string.backup_include_active),
                        activeSubtitle,
                        includeActive,
                        { includeActive = it },
                    )
                },
                {
                    ToggleRow(
                        Icons.Outlined.Archive,
                        stringResource(R.string.backup_include_archived),
                        archivedSubtitle,
                        includeArchived,
                        { includeArchived = it },
                    )
                },
                {
                    ToggleRow(
                        Icons.Outlined.Settings,
                        stringResource(R.string.backup_include_settings),
                        stringResource(R.string.backup_include_settings_desc),
                        includeSettings,
                        { includeSettings = it },
                    )
                },
                {
                    ToggleRow(
                        Icons.Outlined.Widgets,
                        stringResource(R.string.backup_include_widgets),
                        stringResource(R.string.backup_include_widgets_desc),
                        includeWidgets,
                        { includeWidgets = it },
                    )
                },
            ),
        )
        // The primary action, not another list row: a filled button under
        // the toggles, with its own last-run line underneath it.
        Button(
            onClick = { showCreate = true },
            enabled = canCreateBackup,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(56.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_symbol_upload),
                contentDescription = null,
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.backup_create))
        }
        Text(
            manualStatus,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )

        SettingsSectionHeader(stringResource(R.string.backup_section_auto))
        SettingsGroup(
            listOf(
                {
                    ValueRow(
                        Icons.Outlined.Folder,
                        stringResource(R.string.backup_auto_folder),
                        auto.folderLabel ?: stringResource(R.string.backup_auto_folder_unset),
                        { folderLauncher.launch(null) },
                    )
                },
                {
                    ToggleRow(
                        Icons.Outlined.Autorenew,
                        stringResource(R.string.backup_auto_title),
                        autoStatus,
                        auto.enabled,
                        { viewModel.setAutoEnabled(it) },
                        enabled = auto.folderUri != null,
                    )
                },
                {
                    ValueRow(
                        Icons.Outlined.Schedule,
                        stringResource(R.string.backup_auto_frequency),
                        frequencyLabel,
                        {
                            customDraft = auto.customValue.toString()
                            customUnitDraft = auto.customUnit
                            showCustom = auto.frequency == AUTO_BACKUP_CUSTOM
                            showFrequency = true
                        },
                        enabled = auto.enabled && auto.folderUri != null,
                    )
                },
            ),
        )

        SettingsSectionHeader(stringResource(R.string.backup_section_restore))
        SettingsGroup(
            listOf(
                {
                    ValueRow(
                        Icons.Outlined.SaveAlt,
                        stringResource(R.string.backup_restore),
                        stringResource(R.string.backup_restore_message),
                        { showRestore = true },
                        enabled = restoreNotes || restoreSettings || restoreWidgets,
                    )
                },
                {
                    ToggleRow(
                        Icons.Outlined.Description,
                        stringResource(R.string.backup_restore_notes),
                        stringResource(R.string.backup_restore_notes_desc),
                        restoreNotes,
                        { restoreNotes = it },
                    )
                },
                {
                    ToggleRow(
                        Icons.Outlined.Settings,
                        stringResource(R.string.backup_restore_settings),
                        stringResource(R.string.backup_restore_settings_desc),
                        restoreSettings,
                        { restoreSettings = it },
                    )
                },
                {
                    ToggleRow(
                        Icons.Outlined.Widgets,
                        stringResource(R.string.backup_restore_widgets),
                        stringResource(R.string.backup_restore_widgets_desc),
                        restoreWidgets,
                        { restoreWidgets = it },
                    )
                },
            ),
        )

        SettingsSectionHeader(stringResource(R.string.backup_section_notes))
        SettingsGroup(
            listOf(
                {
                    ValueRow(
                        painterResource(R.drawable.ic_symbol_upload),
                        stringResource(R.string.backup_notes_export),
                        stringResource(R.string.backup_notes_export_short),
                        { showNotesExport = true },
                    )
                },
                {
                    ValueRow(
                        Icons.Outlined.SaveAlt,
                        stringResource(R.string.backup_notes_import),
                        stringResource(R.string.backup_notes_import_short),
                        {
                            importMode = "notes"
                            showNotesImport = true
                        },
                    )
                },
            ),
        )
    }

    if (showFrequency) {
        AlertDialog(
            onDismissRequest = { showFrequency = false },
            icon = {
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(stringResource(R.string.backup_auto_frequency)) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.backup_auto_schedule_message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Column(Modifier.selectableGroup()) {
                        AUTO_BACKUP_FREQUENCIES.forEach { value ->
                            val label =
                                when (value) {
                                    AUTO_BACKUP_CUSTOM -> stringResource(R.string.backup_auto_frequency_custom)
                                    AUTO_BACKUP_WEEKLY -> stringResource(R.string.backup_auto_frequency_weekly)
                                    AUTO_BACKUP_MONTHLY -> stringResource(R.string.backup_auto_frequency_monthly)
                                    else -> stringResource(R.string.backup_auto_frequency_daily)
                                }
                            val selected =
                                if (showCustom) value == AUTO_BACKUP_CUSTOM else auto.frequency == value
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .selectable(
                                            selected = selected,
                                            role = Role.RadioButton,
                                            onClick = {
                                                if (value == AUTO_BACKUP_CUSTOM) {
                                                    showCustom = true
                                                } else {
                                                    viewModel.setAutoFrequency(value)
                                                    showFrequency = false
                                                }
                                            },
                                        ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = selected, onClick = null)
                                Text(label, modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                    if (showCustom) {
                        OutlinedTextField(
                            value = customDraft,
                            onValueChange = { customDraft = it.filter(Char::isDigit).take(3) },
                            label = { Text(stringResource(R.string.backup_auto_interval)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                            AUTO_BACKUP_UNITS.forEach { unit ->
                                TextButton(onClick = { customUnitDraft = unit }) {
                                    Text(
                                        unitLabel(unit),
                                        color =
                                            if (customUnitDraft == unit) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            },
            // Like every other dialog here, Cancel sits in the dismiss
            // slot and the action in the confirm slot, so Save ends up at
            // the far right instead of ahead of Cancel.
            confirmButton = {
                if (showCustom) {
                    TextButton(
                        onClick = {
                            viewModel.setAutoSchedule(
                                AUTO_BACKUP_CUSTOM,
                                customDraft.toIntOrNull()?.coerceIn(1, 999) ?: 1,
                                customUnitDraft,
                            )
                            showFrequency = false
                        },
                    ) { Text(stringResource(R.string.backup_auto_save)) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showFrequency = false }) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            icon = {
                Icon(
                    painterResource(R.drawable.ic_symbol_upload),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(stringResource(R.string.backup_create)) },
            text = { Text(stringResource(R.string.backup_create_dialog_message)) },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        showCreate = false
                        busy = true
                        scope.launch {
                            val content =
                                try {
                                    withContext(Dispatchers.IO) {
                                        viewModel.createBackup(
                                            BackupSelection(
                                                includeActive,
                                                includeArchived,
                                                includeSettings,
                                                includeWidgets,
                                            )
                                        )
                                    }
                                } catch (_: Exception) {
                                    null
                                }
                            busy = false
                            if (content != null) {
                                // The suggested name says when this manual
                                // backup was made, so it never overwrites
                                // an earlier one by accident.
                                launchExport(
                                    content,
                                    manualBackupFileName(System.currentTimeMillis()),
                                    isBackup = true,
                                )
                            } else snackbarHostState.showSnackbar(exportStrings.backupSaveFailed)
                        }
                    },
                ) { Text(stringResource(R.string.backup_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    if (showRestore) {
        AlertDialog(
            onDismissRequest = { showRestore = false },
            icon = { Icon(Icons.Outlined.SaveAlt, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.backup_restore)) },
            text = {
                Column {
                    Text(stringResource(R.string.backup_restore_dialog_message))
                    if (hasNotes) {
                        Column(Modifier.selectableGroup().padding(top = 8.dp)) {
                            listOf(false to R.string.backup_merge, true to R.string.backup_replace).forEach { (replace, label) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .selectable(
                                            selected = replaceNotes == replace,
                                            role = Role.RadioButton,
                                            onClick = { replaceNotes = replace },
                                        ),
                                ) {
                                    RadioButton(selected = replaceNotes == replace, onClick = null)
                                    Column(Modifier.padding(start = 8.dp)) {
                                        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            stringResource(if (replace) R.string.backup_replace_desc else R.string.backup_merge_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.backup_restore_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showRestore = false
                    importMode = "full"
                    importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                }) { Text(stringResource(R.string.backup_restore_action)) }
            },
            dismissButton = {
                TextButton(onClick = { showRestore = false }) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    if (showNotesExport) {
        AlertDialog(
            onDismissRequest = { showNotesExport = false },
            icon = {
                Icon(
                    painterResource(R.drawable.ic_symbol_upload),
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(stringResource(R.string.backup_notes_export)) },
            text = {
                Column {
                    Text(stringResource(R.string.backup_notes_export_dialog_message))
                    Column(Modifier.selectableGroup()) {
                        listOf(true to R.string.archive_export_json, false to R.string.archive_export_text).forEach { (json, label) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .selectable(
                                        selected = exportJson == json,
                                        role = Role.RadioButton,
                                        onClick = { exportJson = json },
                                    ),
                            ) {
                                RadioButton(selected = exportJson == json, onClick = null)
                                Text(stringResource(label), modifier = Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        showNotesExport = false
                        busy = true
                        scope.launch {
                            val content =
                                try {
                                    withContext(Dispatchers.IO) { viewModel.createNotesExport(exportJson) }
                                } catch (_: Exception) {
                                    null
                                }
                            busy = false
                            if (content != null) {
                                // Same dated naming as the full backups, so
                                // a notes export never overwrites an older one.
                                launchExport(
                                    content,
                                    notesExportFileName(System.currentTimeMillis(), exportJson),
                                )
                            } else {
                                snackbarHostState.showSnackbar(exportStrings.notesExportFailed)
                            }
                        }
                    },
                ) { Text(stringResource(R.string.export_archive)) }
            },
            dismissButton = {
                TextButton(onClick = { showNotesExport = false }) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    if (showNotesImport) {
        AlertDialog(
            onDismissRequest = { showNotesImport = false },
            icon = { Icon(Icons.Outlined.SaveAlt, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(stringResource(R.string.backup_notes_import)) },
            text = { Text(stringResource(R.string.backup_notes_import_dialog_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showNotesImport = false
                    importMode = "notes"
                    importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                }) { Text(stringResource(R.string.archive_import)) }
            },
            dismissButton = {
                TextButton(onClick = { showNotesImport = false }) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }
}

/** Reads at most [BACKUP_MAX_BYTES] characters, so a huge file is cheap to reject. */
private fun readDocument(context: android.content.Context, uri: android.net.Uri): String {
    val input = context.contentResolver.openInputStream(uri) ?: error("empty document")
    return input.bufferedReader(Charsets.UTF_8).use { reader ->
        val buffer = CharArray(8_192)
        val result = StringBuilder()
        var read: Int
        while (reader.read(buffer).also { read = it } != -1) {
            if (result.length + read > BACKUP_MAX_BYTES) throw IOException("file too large")
            result.append(buffer, 0, read)
        }
        result.toString()
    }
}
