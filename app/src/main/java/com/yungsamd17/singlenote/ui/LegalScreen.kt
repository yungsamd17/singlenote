package com.yungsamd17.singlenote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.util.LegalSection
import com.yungsamd17.singlenote.util.LinkedText
import com.yungsamd17.singlenote.util.legalSections

@Composable
fun TermsScreen(onBack: () -> Unit) {
    LegalScreen(
        title = stringResource(R.string.terms_title),
        body = stringResource(R.string.terms_body),
        onBack = onBack,
    )
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    LegalScreen(
        title = stringResource(R.string.privacy_title),
        body = stringResource(R.string.privacy_body) +
            // Contact and the full-policy link stay the final two paragraphs.
            "\n\n" + stringResource(R.string.privacy_contact),
        onBack = onBack,
    )
}

/**
 * A legal document as one selectable card: headings render big and in the
 * accent color, body text stays readable, and any of it can be copied out.
 * Long-press starts a selection, links stay tappable.
 */
@Composable
private fun LegalScreen(
    title: String,
    body: String,
    onBack: () -> Unit,
) {
    val sections = remember(body) { legalSections(body) }
    SettingsPage(title = title, onBack = onBack) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        ) {
            SelectionContainer {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    sections.forEach { section -> LegalSectionBlock(section) }
                }
            }
        }
    }
}

@Composable
private fun LegalSectionBlock(section: LegalSection) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val heading = section.title
        if (heading != null) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
        }
        LinkedText(
            text = section.body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
