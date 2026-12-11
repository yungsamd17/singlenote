package com.yungsamd17.singlenote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yungsamd17.singlenote.BuildConfig
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.util.GithubReleases
import com.yungsamd17.singlenote.util.MarkdownText
import com.yungsamd17.singlenote.util.shortenFullChangelogLink
import com.yungsamd17.singlenote.util.stripLeadingVersionHeading

/**
 * Launch-time prompt for a newer GitHub release. **Download update** opens the
 * APK asset that matches this install (release builds get the release APK,
 * debug builds the debug APK); only when that asset is missing does it fall
 * back to the release page. The browser handles the download, not the app.
 *
 * The prompt follows the app's update card design: a download badge, the
 * installed → available versions, the release date and the release notes in a
 * scrollable inset card, with one prominent download action and a quieter
 * "Later / Release page" row. "Don't show again" is a roomy checkbox row under
 * a divider, so it reads as a real choice instead of a footnote. Either action
 * still carries the opt-out with it.
 * Must be composed inside the app's MaterialTheme so it follows the selected
 * theme, accent, monochrome/AMOLED mode and app font.
 */
@Composable
fun UpdateDialog(
    release: GithubReleases.Release,
    onDismiss: () -> Unit,
    onDontShowAgain: () -> Unit,
) {
    val context = LocalContext.current
    var dontShowAgain by remember { mutableStateOf(false) }
    val installed = BuildConfig.VERSION_NAME
    val latest = release.tag.trimStart('v', 'V').ifBlank { release.tag }
    val released = GithubReleases.formatReleaseDate(release.publishedAt)
    val downloadUrl = release.downloadUrl(BuildConfig.DEBUG) ?: release.htmlUrl
    val notes =
        remember(release.body, release.tag) {
            shortenFullChangelogLink(
                    stripLeadingVersionHeading(
                        release.body,
                        listOf(release.tag, latest, "v$latest"),
                    )
                )
                .ifBlank { context.getString(R.string.changelog_empty_notes) }
        }

    fun finish(after: () -> Unit) {
        if (dontShowAgain) onDontShowAgain()
        after()
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // Dialog windows measure their content with an unbounded height, so a
        // long release body would push the card past the bottom edge. Bound it
        // from the screen height and keep a margin on both sides.
        val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.9f).dp
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier =
                    Modifier.fillMaxWidth()
                        .widthIn(max = 480.dp)
                        .heightIn(max = maxDialogHeight),
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(60.dp).align(Alignment.CenterHorizontally),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.update_prompt_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp),
                    ) {
                        VersionChip(installed)
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        VersionChip(latest)
                    }
                    if (released != null) {
                        Text(
                            text = released,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier =
                            Modifier.fillMaxWidth()
                                .padding(top = 22.dp)
                                .weight(1f, fill = false),
                    ) {
                        Column(
                            modifier =
                                Modifier.verticalScroll(rememberScrollState()).padding(20.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.update_prompt_whats_new),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            MarkdownText(
                                markdown = notes,
                                bodyStyle = MaterialTheme.typography.bodyMedium,
                                bodyColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 10.dp),
                            )
                        }
                    }
                    Button(
                        onClick = { finish { openUrl(context, downloadUrl) } },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(top = 20.dp).height(52.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.update_prompt_download))
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    ) {
                        TextButton(
                            onClick = { finish {} },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.update_prompt_later),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { finish { openUrl(context, release.htmlUrl) } },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NorthEast,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.update_prompt_release_page))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clickable { dontShowAgain = !dontShowAgain }
                                    .padding(horizontal = 10.dp),
                        ) {
                            Checkbox(
                                checked = dontShowAgain,
                                onCheckedChange = { dontShowAgain = it },
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.update_prompt_dont_show),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionChip(text: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
