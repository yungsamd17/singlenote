package com.yungsamd17.singlenote.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.util.DisplayMetrics
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Window-size breakpoints used by the large-screen layouts.
 *
 * Compact (under 600 dp wide) keeps the existing phone layouts. 600 dp is
 * also the width at which Android 16 ignores a portrait lock, so tablets,
 * unfolded foldables and freeform windows at that size get the large-screen
 * layouts. Expanded (840 dp and wider) is wide enough for a settings
 * list-detail pair without squeezing either pane.
 *
 * These helpers read the current window, not the physical display, so a
 * freeform or split-screen window that drops under 600 dp falls back to the
 * phone layout without losing navigation or the note being edited.
 */
const val LARGE_SCREEN_MIN_WIDTH_DP = 600
const val EXPANDED_SCREEN_MIN_WIDTH_DP = 840

/** Readable column for the editor, legal text and similar long-form content. */
val ReadingContentMaxWidth = 720.dp

/** Settings, backup, about and widget forms stay a single readable column. */
val SettingsContentMaxWidth = 720.dp

/** Bottom sheets on a tablet should not stretch edge to edge. */
val SheetContentMaxWidth = 640.dp

/** Archive list pane on a large screen: wide enough for a card, not a second editor. */
val ArchiveListPaneWidth = 360.dp

/** Settings hub pane: the same grouped cards as the phone hub. */
val SettingsListPaneWidth = 360.dp

fun isLargeScreenWidth(widthDp: Int): Boolean = widthDp >= LARGE_SCREEN_MIN_WIDTH_DP

fun isExpandedScreenWidth(widthDp: Int): Boolean = widthDp >= EXPANDED_SCREEN_MIN_WIDTH_DP

/**
 * Phones stay portrait-locked. A device whose smallest width is already
 * 600 dp (tablet, unfolded foldable) may rotate: Android 16 ignores the
 * lock there anyway, and older large-screen devices should too once the
 * layouts support landscape.
 */
fun shouldLockPortrait(smallestScreenWidthDp: Int): Boolean =
    smallestScreenWidthDp < LARGE_SCREEN_MIN_WIDTH_DP

fun Activity.applySinglenoteOrientation() {
    requestedOrientation =
        if (shouldLockPortrait(displaySmallestWidthDp())) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
}

/** Smallest width of the physical display, ignoring a letterboxed activity window. */
fun Activity.displaySmallestWidthDp(): Int {
    val density = resources.displayMetrics.density.coerceAtLeast(0.1f)
    val (widthPx, heightPx) =
        if (Build.VERSION.SDK_INT >= 30) {
            val bounds = windowManager.maximumWindowMetrics.bounds
            bounds.width() to bounds.height()
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels to metrics.heightPixels
        }
    return (minOf(widthPx, heightPx) / density).toInt()
}

@Composable
fun windowWidthDp(): Int = LocalConfiguration.current.screenWidthDp

@Composable
fun isLargeScreen(): Boolean = isLargeScreenWidth(windowWidthDp())

@Composable
fun isExpandedScreen(): Boolean = isExpandedScreenWidth(windowWidthDp())

@Composable
fun isLandscapeWindow(): Boolean =
    LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

/**
 * Landscape onboarding on a large screen uses two columns so the intro is
 * not a narrow strip with empty sides. Portrait, and any compact window,
 * keep the existing single-column pages.
 */
fun useOnboardingLandscapeLayout(widthDp: Int, landscape: Boolean): Boolean =
    landscape && isLargeScreenWidth(widthDp)

@Composable
fun useOnboardingLandscapeLayout(): Boolean =
    useOnboardingLandscapeLayout(windowWidthDp(), isLandscapeWindow())

/**
 * Centers [content] in a column no wider than [maxWidth] on large screens.
 * Compact windows keep the existing full-width phone layout.
 */
@Composable
fun LargeScreenContent(
    modifier: Modifier = Modifier,
    maxWidth: Dp = SettingsContentMaxWidth,
    content: @Composable BoxScope.() -> Unit,
) {
    val large = isLargeScreen()
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .then(
                        if (large) {
                            Modifier.widthIn(max = maxWidth).fillMaxWidth()
                        } else {
                            Modifier.fillMaxWidth()
                        },
                    ),
            content = content,
        )
    }
}

fun Modifier.sheetMaxWidth(): Modifier = widthIn(max = SheetContentMaxWidth).fillMaxWidth()
