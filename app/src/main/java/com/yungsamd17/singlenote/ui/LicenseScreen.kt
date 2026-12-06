package com.yungsamd17.singlenote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.util.LicenseEntry
import com.yungsamd17.singlenote.util.LinkedText
import com.yungsamd17.singlenote.util.appLicenseEntry
import com.yungsamd17.singlenote.util.findLicenseEntry
import com.yungsamd17.singlenote.util.licenseSections
import com.yungsamd17.singlenote.util.readLicenseText

/**
 * Every shipped component as a tappable card, its license named in the second
 * line. The card opens [LicenseDetailScreen] with the full text bundled in the
 * APK, so reading a license never needs a browser or a connection.
 */
@Composable
fun LicenseListScreen(
    onBack: () -> Unit,
    onOpenLicense: (String) -> Unit,
) {
    SettingsPage(
        title = stringResource(R.string.about_license),
        onBack = onBack,
    ) {
        Text(
            text = stringResource(R.string.license_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        )
        SettingsGroup(listOf({ LicenseCardRow(appLicenseEntry, onOpenLicense) }))
        licenseSections.forEach { section ->
            SettingsSectionHeader(stringResource(section.titleRes))
            SettingsGroup(
                section.entries.map { entry ->
                    { LicenseCardRow(entry, onOpenLicense) }
                }
            )
        }
        LinkedText(
            text = stringResource(R.string.license_full),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 24.dp),
        )
        LinkedText(
            text = stringResource(R.string.license_third_party),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun LicenseCardRow(entry: LicenseEntry, onOpenLicense: (String) -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clickable(role = Role.Button) { onOpenLicense(entry.id) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = entry.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = entry.meta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The full license text for one component, read from the bundled asset. The
 * header keeps the metadata (version, license, links) visible at the top; the
 * text itself is monospace and selectable so it can be copied out.
 */
@Composable
fun LicenseDetailScreen(licenseId: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val entry = remember(licenseId) { findLicenseEntry(licenseId) }
    val text = remember(entry) { entry?.let { readLicenseText(context, it) } }

    // An id from a restored/odd back stack is not worth a blank screen.
    LaunchedEffect(entry) { if (entry == null) onBack() }
    if (entry == null) return

    SettingsPage(
        title = stringResource(R.string.license_notice_title),
        onBack = onBack,
    ) {
        SettingsGroup(
            listOf({
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = entry.meta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        modifier = Modifier.padding(top = 16.dp),
                    ) {
                        LicenseLink(
                            label = stringResource(R.string.license_project_source),
                            onClick = { openUrl(context, entry.sourceUrl) },
                        )
                        LicenseLink(
                            label = stringResource(R.string.about_license),
                            onClick = { openUrl(context, entry.licenseUrl) },
                        )
                    }
                }
            })
        )
        Spacer(modifier = Modifier.height(16.dp))
        Card(
            shape = RoundedCornerShape(24.dp),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(
                    text = text ?: stringResource(R.string.license_text_error),
                    style =
                        MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 20.sp,
                        ),
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
    }
}

@Composable
private fun LicenseLink(label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier.clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Icon(
            imageVector = Icons.Outlined.NorthEast,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 2.dp).size(14.dp),
        )
    }
}
