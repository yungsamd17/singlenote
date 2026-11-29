package com.yungsamd17.singlenote.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.util.GithubReleases
import kotlinx.coroutines.launch

/**
 * Everything about releases in one place: the launch-prompt toggle, a manual
 * check, and the notes for the installed version. Keeps About focused on app
 * identity and legal docs.
 */
@Composable
fun UpdatesScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val enabled by viewModel.updateChecksEnabled.collectAsStateWithLifecycle()
    var showChangelog by remember { mutableStateOf(false) }
    var changelogRelease by remember { mutableStateOf<GithubReleases.Release?>(null) }
    var changelogFailed by remember { mutableStateOf(false) }

    fun loadChangelog() {
        changelogRelease = null
        changelogFailed = false
        scope.launch {
            val release = loadInstalledChangelog()
            changelogRelease = release
            changelogFailed = release == null
        }
    }

    SettingsPage(
        title = stringResource(R.string.settings_section_updates),
        onBack = onBack,
    ) {
        SettingsSectionHeader(stringResource(R.string.updates_section_checks))
        SettingsGroup(
            listOf(
                {
                    ToggleRow(
                        Icons.Outlined.Notifications,
                        stringResource(R.string.settings_update_checks),
                        stringResource(R.string.settings_update_checks_desc),
                        enabled,
                        viewModel::setUpdateChecksEnabled,
                    )
                },

            )
        )
        // The section name differs from the row inside it ("Changelog"), so
        // TalkBack users navigating by heading get two distinct labels.
        SettingsSectionHeader(stringResource(R.string.updates_section_history))
        SettingsGroup(
            listOf {
                ValueRow(
                    Icons.Outlined.History,
                    stringResource(R.string.changelog_title),
                    stringResource(R.string.changelog_subtitle),
                    { showChangelog = true; loadChangelog() },
                )
            }
        )
    }

    if (showChangelog) {
        ChangelogSheet(
            release = changelogRelease,
            failed = changelogFailed,
            onRetry = ::loadChangelog,
            onDismiss = { showChangelog = false },
        )
    }
}
