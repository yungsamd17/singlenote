package com.yungsamd17.singlenote.util

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.withLink
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

private const val ISSUE_BASE_URL = "https://github.com/yungsamd17/singlenote/issues"
private const val PROFILE_BASE_URL = "https://github.com"

// [label](url) | bare https://… | email | #1234 | @user | **bold** — in
// this order so emails and URLs win over the looser @-mention match.
private val LINK_PATTERN = Regex(
    """\[([^]]+)]\((https?://[^)\s]+|mailto:[^)\s]+)\)""" +
        """|(https?://[^\s)<\]]+)""" +
        """|([A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,})""" +
        """|(?<!\S)#(\d{2,6})\b""" +
        """|(?<!\S)@([A-Za-z0-9][A-Za-z0-9-]*)""" +
        """|\*\*([^*]+?)\*\*"""
)

/**
 * Inline links rendered accent-colored and underlined, shown without the
 * https:// prefix. Clicks open via the ambient UriHandler (Text handles
 * LinkAnnotation automatically): web links in the browser, mailto: in mail.
 */
@Composable
fun LinkedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = TextStyle.Default,
    color: Color = Color.Unspecified,
) {
    val linkColor = MaterialTheme.colorScheme.primary
    val annotated = remember(text, linkColor) { linkify(text, linkColor) }
    Text(text = annotated, modifier = modifier, style = style, color = color)
}

/**
 * Minimal block markdown for release notes and legal text: "# " / "## " /
 * "### " headings, "- " bullets, **bold**, blank-line spacing — everything
 * else is a [LinkedText] paragraph so inline links keep working in blocks.
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    bodyStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    bodyColor: Color = Color.Unspecified,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        markdown.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.startsWith("#") -> {
                    val level = line.takeWhile { it == '#' }.length
                    val rest = line.drop(level)
                    // "#1062 …" is an issue ref, not a heading: only a space
                    // after the #'s makes it one.
                    if (rest.startsWith(" ") && rest.trim().isNotEmpty()) {
                        val style = when {
                            level <= 1 -> MaterialTheme.typography.titleLarge
                            level == 2 -> MaterialTheme.typography.titleMedium
                            else -> MaterialTheme.typography.titleSmall
                        }.copy(fontWeight = FontWeight.Bold)
                        Text(
                            text = rest.trim(),
                            style = style,
                            modifier = Modifier.semantics { heading() },
                        )
                    } else {
                        LinkedText(text = line.trim(), style = bodyStyle, color = bodyColor)
                    }
                }
                line.startsWith("- ") || line.startsWith("* ") -> Row {
                    Text(text = "•  ", style = bodyStyle, color = bodyColor)
                    LinkedText(
                        text = line.drop(2).trim(),
                        style = bodyStyle,
                        color = bodyColor,
                        modifier = Modifier.weight(1f)
                    )
                }
                line.isBlank() -> Spacer(modifier = Modifier.height(4.dp))
                else -> LinkedText(text = line.trim(), style = bodyStyle, color = bodyColor)
            }
        }
    }
}

/**
 * Parses the inline markup into an [AnnotatedString].
 *
 * Public so the rules can be tested without a Compose tree: [LinkedText] only
 * adds the theme color on top of it.
 */
fun linkify(source: String, linkColor: Color = Color.Unspecified): AnnotatedString {

    val link = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
    return AnnotatedString.Builder().apply {
        var pos = 0
        for (match in LINK_PATTERN.findAll(source)) {
            if (match.range.first > pos) append(source.substring(pos, match.range.first))
            val mdLabel = match.groups[1]?.value
            val mdUrl = match.groups[2]?.value
            val url = match.groups[3]?.value
            val email = match.groups[4]?.value
            val issue = match.groups[5]?.value
            val mention = match.groups[6]?.value
            val bold = match.groups[7]?.value
            when {
                mdLabel != null -> withLink(LinkAnnotation.Url(mdUrl!!)) {
                    withStyle(link) { append(mdLabel) }
                }
                url != null -> {
                    val clean = url.trimEnd('.', ',', ';', ':', '!', '?', ')')
                    withLink(LinkAnnotation.Url(clean)) {
                        withStyle(link) {
                            append(clean.removePrefix("https://").removePrefix("http://"))
                        }
                    }
                    append(url.substring(clean.length))
                }
                email != null -> withLink(LinkAnnotation.Url("mailto:$email")) {
                    withStyle(link) { append(email) }
                }
                issue != null -> withLink(LinkAnnotation.Url("$ISSUE_BASE_URL/$issue")) {
                    withStyle(link) { append("#$issue") }
                }
                mention != null -> withLink(LinkAnnotation.Url("$PROFILE_BASE_URL/$mention")) {
                    withStyle(link) { append("@$mention") }
                }
                bold != null -> {
                    // Bold first, links inside stay clickable: the inner
                    // parse keeps its spans, the push adds weight over all.
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(linkify(bold, linkColor))
                    pop()
                }
            }
            pos = match.range.last + 1
        }
        if (pos < source.length) append(source.substring(pos))
    }.toAnnotatedString()
}

/**
 * Turns the release-notes footer "**Full Changelog**: <compare-url>" into a
 * short "[Full Changelog](<url>)" link, so the changelog shows one short
 * label instead of the long compare URL. The destination is unchanged, and
 * lines in any other shape are left alone.
 */
fun shortenFullChangelogLink(markdown: String): String {
    val pattern = Regex("""^\*\*Full Changelog\*\*:\s*(https?://\S+)\s*$""")
    return markdown.lines().joinToString("\n") { line ->
        val match = pattern.matchEntire(line.trim())
        if (match == null) line
        else "[Full Changelog](${match.groupValues[1].trimEnd('.', ',', ';', ':', '!', '?', ')')})"
    }
}

/**
 * Drops a leading version line ("v0.3.3", "# v0.3.3") from release notes —
 * the sheet title already shows the version, so repeating it is noise.
 */
fun stripLeadingVersionHeading(markdown: String, names: List<String>): String {
    val lines = markdown.lines().toMutableList()
    while (lines.isNotEmpty() && lines.first().isBlank()) lines.removeAt(0)
    val first = lines.firstOrNull()?.trim()?.trimStart('#')?.trim()
    if (first != null && names.any { it.isNotBlank() && it.equals(first, ignoreCase = true) }) {
        lines.removeAt(0)
        while (lines.isNotEmpty() && lines.first().isBlank()) lines.removeAt(0)
    }
    return lines.joinToString("\n")
}
