package com.yungsamd17.singlenote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

/**
 * Center-aligned top app bar whose container color follows the theme in the
 * same frame as the rest of the screen.
 *
 * Material3's [CenterAlignedTopAppBar] animates its container color with a
 * ~300 ms spring, so on a theme switch the toolbar keeps the old theme while
 * the content repaints instantly. Painting the container here and keeping the
 * bar itself transparent removes that animation without changing the bar's
 * layout or its content colors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.centerAlignedTopAppBarColors(),
) {
    Box(Modifier.fillMaxWidth().background(colors.containerColor)) {
        CenterAlignedTopAppBar(
            title = title,
            modifier = modifier,
            navigationIcon = navigationIcon,
            actions = actions,
            colors = colors.copy(containerColor = Color.Transparent),
        )
    }
}

/**
 * Width for an overflow menu that grows to its longest label instead of
 * forcing that label onto a second line. The 208dp floor keeps short menus
 * at the size they have always been. The cap — 280dp, and never more than
 * three quarters of the screen width — keeps a very long label (or a very
 * large system font) from ballooning the menu across most of the screen:
 * past the cap the label wraps between words onto a second line inside a
 * normally sized menu, which is the point where it genuinely does not fit
 * (e.g. the Russian archive backup label, ~39 characters).
 *
 * The 80dp added to the measured text is the menu chrome around it: the
 * 8dp item inset and 8dp item content padding on each side, the 24dp
 * trailing icon, the text/icon gap and a little breathing room.
 */
@Composable
internal fun appOverflowMenuWidthModifier(labels: List<String>): Modifier {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = MaterialTheme.typography.bodyLarge
    val longest =
        remember(labels, style, density) {
            labels.maxOfOrNull { label ->
                with(density) {
                    measurer
                        .measure(AnnotatedString(label), style, maxLines = 1)
                        .size
                        .width
                        .toDp()
                }
            } ?: 0.dp
        }
    val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val cap = minOf(280.dp, maxOf(208.dp, (screenWidthDp * 0.75f).dp))
    val width = (longest + 80.dp).coerceIn(208.dp, cap)
    return Modifier.widthIn(min = width, max = width)
}

/**
 * One row of an overflow menu, in the shared new-menu look: bodyLarge text,
 * a trailing icon in onSurfaceVariant (dimmed to match the text when the
 * item is disabled), a 48dp minimum height and an inset rounded press
 * state that stops short of the menu edges. Used by both the editor and
 * the archive menus so they cannot drift apart again.
 */
@Composable
internal fun AppOverflowMenuItem(
    text: String,
    trailingIcon: @Composable (Color) -> Unit,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tint =
        if (enabled) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        }
    DropdownMenuItem(
        text = { Text(text, style = MaterialTheme.typography.bodyLarge) },
        trailingIcon = { trailingIcon(tint) },
        modifier =
            Modifier
                .padding(horizontal = 8.dp, vertical = 1.dp)
                .clip(RoundedCornerShape(20.dp))
                .heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        enabled = enabled,
        onClick = onClick,
    )
}
