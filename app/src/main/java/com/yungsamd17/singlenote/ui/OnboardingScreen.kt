package com.yungsamd17.singlenote.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yungsamd17.singlenote.R
import com.yungsamd17.singlenote.data.NotePreferences
import com.yungsamd17.singlenote.data.NotePreferences.Companion.ACCENTS
import com.yungsamd17.singlenote.data.NotePreferences.Companion.FONT_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.FONT_MONO
import com.yungsamd17.singlenote.data.NotePreferences.Companion.FONT_SERIF
import com.yungsamd17.singlenote.data.NotePreferences.Companion.LINE_SPACING_DEFAULT
import com.yungsamd17.singlenote.data.NotePreferences.Companion.SIZES
import com.yungsamd17.singlenote.data.NotePreferences.Companion.THEMES
import com.yungsamd17.singlenote.util.AppLanguage
import com.yungsamd17.singlenote.util.MarkdownText
import com.yungsamd17.singlenote.util.firstLaunchSplash
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val ONBOARDING_PAGE_COUNT = 4

/**
 * First-launch introduction: four pages as the first screen on a fresh
 * install. The intro is a NavHost destination, not a dialog over the editor,
 * so no editor is visible or tappable before it.
 *
 * Only the current page and its neighbours compose; each fills the same
 * pager area above the pinned footer, so stepping or swiping never resizes
 * the screen. A page keeps one even gap between its sections: the welcome
 * page centers its group, pages 2-4 pin their header block to the top, and
 * a page that cannot fit scrolls vertically instead.
 *
 * On a plain first launch ([splashLogo]) this screen composes invisible
 * and untappable underneath the centered Compose logo; the logo then
 * shrinks and moves up into the welcome page's permanent brand hero as
 * the wordmark, tagline, body, features and footer fade/rise in around
 * it — one motion, background unchanged.
 */
@Composable
fun OnboardingScreen(
    viewModel: SettingsViewModel,
    onFinished: (String) -> Unit,
    splashLogo: Boolean = false,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var pageWidthPx by remember { mutableFloatStateOf(0f) }
    // Breathing room between pages while swiping: pages step by width+gap,
    // so their edges never touch mid-transition.
    val pagerGapPx = with(LocalDensity.current) { 24.dp.toPx() }
    val activityContext = LocalContext.current
    // The localized preview context is not an Activity, so pass the activity's
    // result registry owner down explicitly for the notification permission
    // launcher on page 3.
    val activityResultOwner =
        checkNotNull(LocalActivityResultRegistryOwner.current) {
            "Onboarding needs the activity's ActivityResultRegistryOwner"
        }
    // The intro previews a language without applying it: the localized context
    // keeps the first switch from restarting the screen through an activity
    // configuration change. The choice is applied once, on Done.
    var languageTag by rememberSaveable { mutableStateOf(AppLanguage.getLanguageTag(activityContext)) }
    val localizedContext =
        remember(languageTag, activityContext) {
            AppLanguage.localizedContext(activityContext, languageTag)
        }
    // Reading the same preferences inside every page multiplied the DataStore
    // collectors (and the recomposition fan-out) by four: one snapshot here,
    // passed down, keeps the live previews without the duplicate work.
    val look = rememberOnboardingLook(viewModel)

    // First-launch logo reveal: onboarding is composed underneath from the
    // first frame, but every element sits at reveal progress 0 (invisible)
    // and the overlay blocks touches until the logo has flown into the
    // hero card. Without the logo (later/external/reduced-motion launches
    // never reach this screen, but a recreation after the reveal can) the
    // progress starts finished and there is no overlay.
    val reveal = remember(splashLogo) { Animatable(if (splashLogo) 0f else 1f) }
    val logoEntrance = remember(splashLogo) { Animatable(if (splashLogo) 0f else 1f) }
    var splashVisible by remember(splashLogo) { mutableStateOf(splashLogo) }
    var heroBounds by remember { mutableStateOf<Rect?>(null) }
    var overlayBounds by remember { mutableStateOf<Rect?>(null) }
    LaunchedEffect(splashLogo) {
        if (!splashLogo) {
            reveal.snapTo(1f)
            return@LaunchedEffect
        }
        // The logo fades/scales in gently over the plain background, rests
        // for the remainder of the minimum hold, then settles into the
        // brand hero as the reveal runs.
        val waitMs = firstLaunchSplash.remainingHoldMs()
        launch {
            logoEntrance.animateTo(
                1f,
                tween(AppMotion.FAST_MS, easing = FastOutSlowInEasing),
            )
        }
        if (waitMs > 0) delay(waitMs)
        reveal.animateTo(
            1f,
            tween(AppMotion.REVEAL_MS, easing = FastOutSlowInEasing),
        )
        splashVisible = false
        firstLaunchSplash.markRevealFinished()
    }

    fun goToPage(target: Int) {
        if (target == page || target !in 0 until ONBOARDING_PAGE_COUNT) return
        scope.launch {
            val direction = if (target > page) 1f else -1f
            page = target
            offset.snapTo(direction * (pageWidthPx + pagerGapPx))
            offset.animateTo(0f, motionSpec(AppMotion.MEDIUM_MS))
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        LocalActivityResultRegistryOwner provides activityResultOwner,
    ) {
        // A full screen on the theme background, not a card over the editor:
        // the intro is the first thing the user sees, and there is nothing
        // behind it to peek at or tap. Portrait keeps a readable 560 dp
        // column. Landscape on a large screen widens that column so the
        // two-pane pages can use the extra width.
        val landscapeLayout = useOnboardingLandscapeLayout()
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = if (landscapeLayout) 1120.dp else 560.dp)
                        .padding(
                            horizontal = if (landscapeLayout) 32.dp else 24.dp,
                            vertical = 16.dp,
                        )
                        // While the logo rests/reveals the intro underneath
                        // is not actionable yet: no semantics either.
                        .then(if (splashVisible) Modifier.clearAndSetSemantics { } else Modifier),
                ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                // Takes all the room above the fixed footer,
                                // so the footer stays pinned at the bottom
                                // and every page is the same height.
                                .weight(1f)
                                .clipToBounds()
                                .onSizeChanged { pageWidthPx = it.width.toFloat() }
                                .draggable(
                                    orientation = Orientation.Horizontal,
                                    state = rememberDraggableState { delta ->
                                        scope.launch {
                                            offset.snapTo(
                                                (offset.value + delta).coerceIn(-(pageWidthPx + pagerGapPx), pageWidthPx + pagerGapPx)
                                            )
                                        }
                                    },
                                    onDragStopped = { velocity ->
                                        val width = pageWidthPx + pagerGapPx
                                        val threshold = width * 0.2f
                                        val target = when {
                                            velocity < -800f || offset.value < -threshold -> page + 1
                                            velocity > 800f || offset.value > threshold -> page - 1
                                            else -> page
                                        }.coerceIn(0, ONBOARDING_PAGE_COUNT - 1)
                                        if (target != page) {
                                            // Carry the current drag into the new
                                            // page's coordinate space so the card
                                            // doesn't jump on release.
                                            val carry = offset.value + (target - page) * width
                                            page = target
                                            offset.snapTo(carry)
                                        }
                                        offset.animateTo(0f, motionSpec(AppMotion.MEDIUM_MS))
                                    },
                                )
                        ) {
                            val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                            // The pager's height is the viewport each page
                            // fills; see OnboardingPage.
                            val pageMinHeight = maxHeight
                            repeat(ONBOARDING_PAGE_COUNT) { index ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            translationX = (index - page) * (widthPx + pagerGapPx) + offset.value
                                        }
                                        .then(
                                            if (index == page) Modifier
                                            else Modifier.clearAndSetSemantics { }
                                        )
                                ) {
                                    // Only the current page and its neighbours
                                    // compose: the far pages cost real jank at
                                    // launch and while the pager settles, and
                                    // never show during a swipe anyway.
                                    if (index in page - 1..page + 1) when (index) {
                                        0 -> WelcomePage(
                                            active = page == 0,
                                            languageTag = languageTag,
                                            onLanguageSelected = { languageTag = it },
                                            minHeight = pageMinHeight,
                                            reveal = reveal,
                                            onHeroBounds = { heroBounds = it },
                                        )
                                        1 -> CustomizePage(
                                            viewModel,
                                            active = page == 1,
                                            minHeight = pageMinHeight,
                                            look = look,
                                        )
                                        2 -> PinnedPage(
                                            viewModel,
                                            active = page == 2,
                                            minHeight = pageMinHeight,
                                            look = look,
                                        )
                                        else -> DonePage(
                                            active = page == 3,
                                            languageTag = languageTag,
                                            minHeight = pageMinHeight,
                                            look = look,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        OnboardingFooter(
                            reveal = reveal,
                            page = page,
                            onPageSelected = { goToPage(it) },
                            onBack = { goToPage(page - 1) },
                            onSkip = { onFinished(languageTag) },
                            onNext = {
                                if (page < ONBOARDING_PAGE_COUNT - 1) {
                                    goToPage(page + 1)
                                } else {
                                    // The intro previews the language locally; hand
                                    // the choice to the host so it can close the
                                    // screen before applying it.
                                    onFinished(languageTag)
                                }
                            },
                        )
                    }
                    // The centered logo over a temporary splash backdrop:
                    // the panel continues the system splash's background
                    // behind the icon through the hold, then fades out as
                    // the logo lands and the page reveals through it. The
                    // logo itself never fades — it becomes the brand mark.
                    // Blocks every touch until it lands.
                    if (splashVisible) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { overlayBounds = it.boundsInWindow() }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = 1f - revealWindow(reveal.value, 0.55f, 1f)
                                    }
                                    .background(colorResource(R.color.launch_background)),
                            )
                            val hero = heroBounds
                            val overlay = overlayBounds
                            val dx = if (hero != null && overlay != null) {
                                hero.center.x - overlay.center.x
                            } else {
                                0f
                            }
                            val dy = if (hero != null && overlay != null) {
                                hero.center.y - overlay.center.y
                            } else {
                                0f
                            }
                            // Start at full-window center (this overlay sits
                            // in the inset-padded content box) at splash
                            // size, and end exactly on the brand hero glyph.
                            val configuration = LocalConfiguration.current
                            val density = LocalDensity.current
                            val startDx = if (overlay != null) {
                                with(density) { configuration.screenWidthDp.dp.toPx() } / 2f -
                                    overlay.center.x
                            } else {
                                0f
                            }
                            val startDy = if (overlay != null) {
                                with(density) { configuration.screenHeightDp.dp.toPx() } / 2f -
                                    overlay.center.y
                            } else {
                                0f
                            }
                            Icon(
                                painter = painterResource(R.drawable.ic_logo_glyph),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier
                                    .size(115.dp)
                                    .graphicsLayer {
                                        val p = reveal.value
                                        translationX = startDx * (1f - p) + dx * p
                                        translationY = startDy * (1f - p) + dy * p
                                        // Starts at splash-glyph size (~120dp
                                        // of ink), settles to the hero's glyph.
                                        val scale = (1.43f - 0.43f * p) *
                                            (0.94f + 0.06f * logoEntrance.value)
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = logoEntrance.value
                                    },
                            )
                        }
                    }
                }
            }
        }
    }

/** One element's slice of the splash reveal: 0 before [start], 1 after [end]. */
private fun revealWindow(progress: Float, start: Float, end: Float): Float =
    if (end <= start) {
        if (progress >= end) 1f else 0f
    } else {
        ((progress - start) / (end - start)).coerceIn(0f, 1f)
    }

/**
 * Fade + slight rise for one intro element during the splash reveal.
 * Transform/alpha only (draw phase, no layout), read from the shared
 * [reveal] animation so a frame never recomposes the page.
 */
@Composable
private fun Modifier.splashReveal(
    reveal: Animatable<Float, AnimationVector1D>,
    start: Float,
    end: Float,
    rise: Dp = 18.dp,
): Modifier {
    val risePx = with(LocalDensity.current) { rise.toPx() }
    return graphicsLayer {
        val local = revealWindow(reveal.value, start, end)
        alpha = local
        translationY = (1f - local) * risePx
    }
}

@Composable
private fun OnboardingFooter(
    reveal: Animatable<Float, AnimationVector1D>,
    page: Int,
    onPageSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
) {
    val lastPage = page == ONBOARDING_PAGE_COUNT - 1
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .splashReveal(reveal, 0.45f, 0.95f, rise = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(ONBOARDING_PAGE_COUNT) { index ->
            val active = index == page
            val pageDescription = stringResource(R.string.onboarding_page, index + 1)
            // The active pill owns an 18dp cell; the other dots sit in 12dp
            // cells, so the inactive dots read as one tight group instead of
            // floating apart.
            val cellWidth by animateDpAsState(
                targetValue = if (active) 18.dp else 12.dp,
                animationSpec = tween(AppMotion.MEDIUM_MS, easing = FastOutSlowInEasing),
                label = "onboardingDotCell",
            )
            val dotWidth by animateDpAsState(
                targetValue = if (active) 18.dp else 6.dp,
                animationSpec = tween(AppMotion.MEDIUM_MS, easing = FastOutSlowInEasing),
                label = "onboardingDotWidth",
            )
            val dotColor by animateColorAsState(
                targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                animationSpec = motionColorSpec(),
                label = "onboardingDotColor",
            )
            Box(
                modifier = Modifier
                    .width(cellWidth)
                    .height(36.dp)
                    .selectable(
                        selected = active,
                        role = Role.Tab,
                        onClick = { onPageSelected(index) },
                    )
                    .semantics {
                        contentDescription = pageDescription
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(dotWidth)
                        .height(6.dp)
                        .background(dotColor, CircleShape)
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (page == 0) {
            // Skip is an exit, not a step back, so it has no border like
            // the Back button on the other pages.
            TextButton(
                onClick = onSkip,
                modifier = Modifier.width(76.dp).height(36.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(stringResource(R.string.onboarding_skip), maxLines = 1)
            }
        } else {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.width(76.dp).height(36.dp),
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(stringResource(R.string.cd_back), maxLines = 1)
            }
        }
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = onNext,
            modifier = Modifier.width(88.dp).height(36.dp),
            contentPadding = PaddingValues(0.dp),
        ) {
            Text(
                text = stringResource(if (lastPage) R.string.action_done else R.string.action_next),
                maxLines = 1,
            )
        }
    }
}

/**
 * Landscape large-screen pages: two independently scrolling columns, with
 * the pager footer still pinned underneath. Short heights scroll instead
 * of clipping.
 */
@Composable
private fun OnboardingLandscapeSplit(
    start: @Composable () -> Unit,
    end: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            start()
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            end()
        }
    }
}

// A page fills the pager area with one even rhythm between its sections.
// An optional bottom slot stays pinned under the scrolling content (just
// above the footer) instead of scrolling with it.
// The scrolling column is given the pager height as its minimum — a
// scrolling region measures its content with an unbounded height, so without
// that floor the column would wrap its content and the group would sit at
// the top. The sections keep a fixed 20dp gap and the group is centered in
// the area, so a sparse page has balanced margins instead of the giant
// stretched gaps SpaceBetween left between its sections. A page that cannot
// fit still scrolls vertically; the horizontal swipe stays with the pager.
@Composable
private fun OnboardingPage(
    minHeight: Dp,
    topAligned: Boolean = false,
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .defaultMinSize(minHeight = if (bottom == null) minHeight else 0.dp),
            // Pages 2-4 pin their header block to the top so the title sits at
            // the same height on every page when flipping; the brand page
            // keeps the centered group.
            verticalArrangement = if (topAligned) {
                Arrangement.spacedBy(20.dp)
            } else {
                Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
            },
        ) {
            content()
        }
        if (bottom != null) {
            Spacer(Modifier.height(20.dp))
            bottom()
        }
    }
}
private val SENTENCE_BREAK = Regex("(?<=[.!?])\\s+")

/**
 * The one title style every onboarding page shares: large semibold on the
 * surface colour, left-aligned, no decoration (the brand page's centered
 * wordmark + tagline are the same semibold family, centered instead).
 * A title with more than one sentence breaks at the sentence boundaries
 * once it would wrap, instead of leaving a fragment such as "else." on
 * its own line; single-sentence titles keep their normal wrapping.
 */
@Composable
private fun PageHeadline(text: String, trailingCheck: Boolean = false) {
    val sentences = remember(text) { text.split(SENTENCE_BREAK).filter { it.isNotBlank() } }
    var breakAtSentences by remember(text) { mutableStateOf(false) }
    val display =
        if (breakAtSentences && sentences.size > 1) sentences.joinToString("\n") else text
    val onLayout: (androidx.compose.ui.text.TextLayoutResult) -> Unit = { result ->
        if (!breakAtSentences && sentences.size > 1 && result.lineCount > 1) {
            breakAtSentences = true
        }
    }
    if (trailingCheck) {
        // The done page ends its title with the check itself, sized to the
        // title type, instead of a separate badge over the preview card.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = display,
                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                // Wrap the text itself so the check sits right after the
                // last word, not pushed to the page's right edge.
                modifier = Modifier.weight(1f, fill = false),
                onTextLayout = onLayout,
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(32.dp),
            )
        }
    } else {
        Text(
            text = display,
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
            onTextLayout = onLayout,
        )
    }
}
@Composable
private fun FeatureRow(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The permanent brand mark on the welcome page: the glyph in a subtle
 * accent-tinted rounded square. The tint fades in while the splash logo
 * settles toward it, but the square stays EMPTY during the flight — the
 * glyph appears only at the swap: the moment the reveal completes (and
 * the identical overlay logo is removed), never before it lands.
 */
@Composable
private fun BrandHero(
    reveal: Animatable<Float, AnimationVector1D>,
    onBounds: (Rect) -> Unit,
) {
    Box(
        modifier = Modifier
            .size(128.dp)
            .onGloballyPositioned { onBounds(it.boundsInWindow()) }
            .graphicsLayer {
                alpha = revealWindow(reveal.value, 0f, 0.55f)
            }
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_logo_glyph),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .size(115.dp)
                .graphicsLayer {
                    alpha = if (reveal.value >= 1f) 1f else 0f
                },
        )
    }
}

@Composable
private fun WelcomePage(
    active: Boolean,
    languageTag: String,
    onLanguageSelected: (String) -> Unit,
    minHeight: Dp,
    reveal: Animatable<Float, AnimationVector1D>,
    onHeroBounds: (Rect) -> Unit,
) {
    val brand: @Composable () -> Unit = {
        Box(
            Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            BrandHero(reveal = reveal, onBounds = onHeroBounds)
        }
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandText(
                modifier = Modifier.splashReveal(reveal, 0.38f, 0.78f),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 38.sp,
                    letterSpacing = (-0.5).sp,
                ),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.onboarding_page1_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.splashReveal(reveal, 0.48f, 0.85f),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.onboarding_welcome_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.splashReveal(reveal, 0.56f, 0.9f),
            )
        }
    }
    val features: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            FeatureRow(
                Icons.Outlined.PushPin,
                stringResource(R.string.onboarding_bullet_pin),
                modifier = Modifier.splashReveal(reveal, 0.62f, 0.92f),
            )
            FeatureRow(
                Icons.Outlined.Bolt,
                stringResource(R.string.onboarding_bullet_quick),
                modifier = Modifier.splashReveal(reveal, 0.68f, 0.97f),
            )
            FeatureRow(
                Icons.Outlined.WifiOff,
                stringResource(R.string.onboarding_bullet_offline),
                modifier = Modifier.splashReveal(reveal, 0.74f, 1f),
            )
        }
    }
    val language: @Composable () -> Unit = {
        LanguageCard(
            selectedTag = languageTag,
            onSelect = onLanguageSelected,
            modifier = Modifier.splashReveal(reveal, 0.8f, 1f),
        )
    }
    if (useOnboardingLandscapeLayout()) {
        OnboardingLandscapeSplit(
            start = { brand() },
            end = {
                features()
                Spacer(Modifier.height(20.dp))
                language()
            },
        )
    } else {
        OnboardingPage(
            minHeight,
            bottom = { language() },
        ) {
            brand()
            features()
        }
    }
}

/**
 * Compact language picker for the first page: the card opens an anchored,
 * rounded panel of the same entries the Settings picker uses, so a new install
 * can switch language before the first note is written.
 */
@Composable
private fun LanguageCard(
    selectedTag: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf<Rect?>(null) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(role = Role.Button) { expanded = true }
                .onGloballyPositioned { anchor = it.boundsInWindow() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = stringResource(R.string.settings_app_language),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = languageLabel(context, selectedTag),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val rect = anchor
        if (expanded && rect != null) {
            val density = LocalDensity.current
            val screen = LocalConfiguration.current
            val margin = with(density) { 12.dp.roundToPx() }
            val gap = with(density) { 8.dp.roundToPx() }
            val wanted = with(density) { 360.dp.roundToPx() }
            val screenWidth = with(density) { screen.screenWidthDp.dp.roundToPx() }
            val screenHeight = with(density) { screen.screenHeightDp.dp.roundToPx() }
            val belowSpace = screenHeight - rect.bottom.roundToInt() - margin
            val aboveSpace = rect.top.roundToInt() - margin
            val below = belowSpace >= wanted || belowSpace >= aboveSpace
            val available = (if (below) belowSpace else aboveSpace).coerceAtLeast(0)
            val height = minOf(wanted, available)
            val x = rect.left.roundToInt()
                .coerceIn(margin, (screenWidth - rect.width.roundToInt() - margin).coerceAtLeast(margin))
            val y = if (below) rect.bottom.roundToInt() + gap else rect.top.roundToInt() - gap - height
            val position =
                remember(rect, x, y, height) {
                    object : PopupPositionProvider {
                        override fun calculatePosition(
                            anchorBounds: IntRect,
                            windowSize: IntSize,
                            layoutDirection: LayoutDirection,
                            popupContentSize: IntSize,
                        ): IntOffset = IntOffset(x, y)
                    }
                }
            Popup(
                popupPositionProvider = position,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(focusable = true),
            ) {
                Surface(
                    modifier = Modifier
                        .width(with(density) { rect.width.toDp() })
                        .height(with(density) { height.toDp() }),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 6.dp,
                    shadowElevation = 12.dp,
                ) {
                    LanguageMenu(
                        selectedTag = selectedTag,
                        onSelect = { tag ->
                            expanded = false
                            onSelect(tag)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageMenu(selectedTag: String, onSelect: (String) -> Unit) {
    val scroll = rememberScrollState()
    val thumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
    val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 18.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            languageEntries.forEach { entry ->
                LanguageMenuRow(
                    entry = entry,
                    selected = entry.code == selectedTag,
                    onClick = { onSelect(entry.code) },
                )
            }
        }
        Canvas(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(vertical = 22.dp, horizontal = 6.dp)
                .fillMaxHeight()
                .width(4.dp)
        ) {
            if (scroll.maxValue <= 0) return@Canvas
            val track = size.height
            val viewport = scroll.viewportSize.toFloat()
            val content = (viewport + scroll.maxValue).coerceAtLeast(1f)
            val thumb = (track * viewport / content).coerceIn(24.dp.toPx(), track)
            val maxOffset = track - thumb
            val offset =
                (scroll.value.toFloat() / scroll.maxValue * maxOffset).coerceIn(0f, maxOffset)
            drawRoundRect(color = trackColor, cornerRadius = CornerRadius(size.width / 2f))
            drawRoundRect(
                color = thumbColor,
                topLeft = Offset(0f, offset),
                size = Size(size.width, thumb),
                cornerRadius = CornerRadius(size.width / 2f),
            )
        }
    }
}

@Composable
private fun LanguageMenuRow(entry: LanguageEntry, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LanguageBadge(entry, selected)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(entry.englishName),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(entry.nativeName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class OnboardingNoteStyle(
    val family: FontFamily,
    val size: TextUnit,
    val lineHeight: TextUnit,
)

private data class OnboardingLook(
    val style: OnboardingNoteStyle,
    val theme: String,
    val accent: String,
    val amoled: Boolean,
    val font: String,
    val size: String,
    val notificationsEnabled: Boolean,
    val lockscreenVisible: Boolean,
)

@Composable
private fun rememberOnboardingLook(viewModel: SettingsViewModel): OnboardingLook {
    val font by viewModel.fontFamily.collectAsStateWithLifecycle()
    val size by viewModel.textSize.collectAsStateWithLifecycle()
    val appFont by viewModel.appFont.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val accent by viewModel.accentColor.collectAsStateWithLifecycle()
    val amoled by viewModel.amoled.collectAsStateWithLifecycle()
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val lockscreenVisible by viewModel.lockscreenVisible.collectAsStateWithLifecycle()
    // One snapshot instance until a value actually changes: pages receive
    // this as a parameter, so a fresh instance per recomposition would
    // defeat their skipping and recompose the whole pager for nothing.
    return remember(
        font, size, appFont, theme, accent, amoled, notificationsEnabled, lockscreenVisible,
    ) {
        OnboardingLook(
            style = OnboardingNoteStyle(
                family = noteFontFamilyFor(font, appFontFamilyFor(appFont)),
                size = noteFontSizeFor(size),
                lineHeight = noteLineHeightFor(size, LINE_SPACING_DEFAULT),
            ),
            theme = theme,
            accent = accent,
            amoled = amoled,
            font = font,
            size = size,
            notificationsEnabled = notificationsEnabled,
            lockscreenVisible = lockscreenVisible,
        )
    }
}

@Composable
private fun noteTextStyle(style: OnboardingNoteStyle): TextStyle =
    TextStyle(
        fontFamily = style.family,
        fontSize = style.size,
        lineHeight = style.lineHeight,
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizePage(
    viewModel: SettingsViewModel,
    active: Boolean,
    minHeight: Dp,
    look: OnboardingLook,
) {
    val header: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            PageHeadline(stringResource(R.string.onboarding_customize_title))
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_customize_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        WidgetPreviewCard(look.style, R.string.typography_preview)
    }
    val controls: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.fillMaxWidth()) {
                ControlLabel(stringResource(R.string.settings_theme))
                Spacer(Modifier.height(6.dp))
                SegmentedOptions(
                    options = THEMES,
                    selected = look.theme,
                    label = { themeOptionLabel(it) },
                    onSelect = viewModel::setThemeMode,
                )
            }
            Column(Modifier.fillMaxWidth()) {
                ControlLabel(stringResource(R.string.settings_accent))
                Spacer(Modifier.height(8.dp))
                AccentSwatches(selected = look.accent, onSelect = viewModel::setAccentColor)
            }
            AmoledCard(
                checked = look.amoled,
                onCheckedChange = { enabled ->
                    viewModel.setAmoled(enabled)
                    // AMOLED only paints a pure black background in dark mode,
                    // so switching it on from Light moves the app to Dark.
                    if (enabled && look.theme == NotePreferences.THEME_LIGHT) {
                        viewModel.setThemeMode(NotePreferences.THEME_DARK)
                    }
                },
            )
            Column(Modifier.fillMaxWidth()) {
                ControlLabel(stringResource(R.string.settings_font))
                Spacer(Modifier.height(6.dp))
                SegmentedOptions(
                    options = listOf(FONT_DEFAULT, FONT_MONO, FONT_SERIF),
                    selected = look.font,
                    label = { fontOptionLabel(it) },
                    onSelect = viewModel::setFontFamily,
                )
            }
            Column(Modifier.fillMaxWidth()) {
                ControlLabel(stringResource(R.string.settings_text_size))
                Spacer(Modifier.height(6.dp))
                SegmentedOptions(
                    options = SIZES,
                    selected = look.size,
                    label = { sizeOptionLabel(it) },
                    onSelect = viewModel::setTextSize,
                )
            }
        }
    }
    if (useOnboardingLandscapeLayout()) {
        OnboardingLandscapeSplit(
            start = { header() },
            end = { controls() },
        )
    } else {
        OnboardingPage(
            minHeight,
            topAligned = true,
            bottom = { controls() },
        ) {
            header()
        }
    }
}

/**
 * The customize/done previews in the widget's own look (see
 * `widget/SinglenoteWidget` and the widget-customization preview): a
 * 16dp-radius card in the theme surface, the brand title in the accent
 * colour ("Single" bold, the rest medium), then the note text in the
 * font/size being previewed.
 *
 * A 120dp minimum height on both pages: the card keeps its usual size at
 * normal sizes, but grows when a large font size or wide line spacing
 * needs more room, instead of clipping the sample text's last line.
 * The text itself stays capped at two lines.
 */
@Composable
private fun WidgetPreviewCard(
    style: OnboardingNoteStyle,
    @androidx.annotation.StringRes textRes: Int,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp),
    ) {
        BrandText(
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(textRes),
            style = noteTextStyle(style),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
@Composable
private fun AccentSwatches(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ACCENTS.forEach { key ->
            val color = accentPreviewColor(key)
            val isSelected = key == selected
            val label = accentOptionLabel(key)
            Box(
                modifier = Modifier.weight(1f).height(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (isSelected) {
                                Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            } else {
                                Modifier
                            }
                        )
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onSelect(key) },
                        )
                        .semantics {
                            contentDescription = label
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SegmentedOptions(
    options: List<String>,
    selected: String,
    label: @Composable (String) -> String,
    onSelect: (String) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, key ->
            SegmentedButton(
                selected = key == selected,
                onClick = { onSelect(key) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                modifier = Modifier.height(36.dp),
                // No leading check mark: the label stays centred and the
                // options keep equal widths in every language.
                icon = {},
            ) {
                Text(label(key), maxLines = 1)
            }
        }
    }
}

@Composable
private fun ControlLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun AmoledCard(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = stringResource(R.string.onboarding_amoled),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.settings_amoled_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            thumbContent = SwitchThumb(checked),
        )
    }
}

@Composable
private fun PinnedPage(
    viewModel: SettingsViewModel,
    active: Boolean,
    minHeight: Dp,
    look: OnboardingLook,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionGranted by remember { mutableStateOf(hasNotificationPermission(context)) }

    // The permission prompt lives in the system window; refresh the switch
    // when the user comes back instead of only trusting the result callback.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        if (granted) viewModel.setNotificationsEnabled(true)
    }
    val allowed = permissionGranted && look.notificationsEnabled

    val header: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            PageHeadline(stringResource(R.string.onboarding_pin_title))
            Spacer(Modifier.height(8.dp))
            MarkdownText(
                markdown = stringResource(R.string.onboarding_pin_body, stringResource(R.string.pin_note)),
                bodyStyle = MaterialTheme.typography.bodyMedium,
                bodyColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        NotificationPreviewCard()
    }
    val controls: @Composable () -> Unit = {
        Column {
            ControlLabel(stringResource(R.string.settings_section_notifications))
            Spacer(Modifier.height(6.dp))
            OnboardingToggleCard(
                title = stringResource(R.string.onboarding_pin_permission_title),
                subtitle = stringResource(
                    if (allowed) {
                        R.string.onboarding_pin_permission_granted
                    } else {
                        R.string.onboarding_pin_permission_summary
                    }
                ),
                checked = allowed,
                onCheckedChange = { enabled ->
                    if (!enabled) {
                        viewModel.setNotificationsEnabled(false)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionGranted) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.setNotificationsEnabled(true)
                    }
                },
            )
            Spacer(Modifier.height(20.dp))
            OnboardingToggleCard(
                title = stringResource(R.string.onboarding_lockscreen_title),
                subtitle = stringResource(R.string.onboarding_lockscreen_summary),
                checked = look.lockscreenVisible,
                enabled = allowed,
                onCheckedChange = viewModel::setLockscreenVisible,
            )
        }
    }
    if (useOnboardingLandscapeLayout()) {
        OnboardingLandscapeSplit(
            start = { header() },
            end = { controls() },
        )
    } else {
        OnboardingPage(
            minHeight,
            topAligned = true,
            bottom = { controls() },
        ) {
            header()
        }
    }
}

/**
 * The pinned page's preview, remade to match the real pinned
 * notification in the shade (see `notify/PinNotification`): launcher
 * icon at the left, title and note stacked in two single lines to its
 * right, then Open / New note / Edit as small pill actions at the
 * platform notification's 28dp corner radius — no timestamp (the real
 * builder hides it), no invented pin or border. Typography is
 * deliberately fixed theme type, never the note font/size being
 * previewed elsewhere: a system notification does not restyle with
 * note settings.
 */
@Composable
private fun NotificationPreviewCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The launcher icon from its own layers (dark gradient tile +
            // cream glyph): painterResource cannot load the adaptive-icon
            // mipmap itself — it only supports vectors and bitmaps.
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF11131A), Color(0xFF080A0F)),
                            start = Offset(0f, 0f),
                            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_logo_glyph),
                    contentDescription = null,
                    tint = Color(0xFFF5F2EA),
                    // 70% of the tile, the adaptive icon's own scale (see
                    // ic_launcher_foreground's safe-zone comment).
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notification_pinned_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.hint_write_one_thing),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NotificationPill(stringResource(R.string.notification_action_open))
            NotificationPill(stringResource(R.string.notification_action_new_note))
            NotificationPill(stringResource(R.string.notification_action_edit))
        }
    }
}

@Composable
private fun NotificationPill(label: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun DonePage(
    active: Boolean,
    languageTag: String,
    minHeight: Dp,
    look: OnboardingLook,
) {
    val context = LocalContext.current

    val header: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth()) {
            PageHeadline(stringResource(R.string.onboarding_done_title), trailingCheck = true)
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_done_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        WidgetPreviewCard(look.style, R.string.typography_preview)
    }
    val summary: @Composable () -> Unit = {
        // The five overview tiles form one grid with a single gap in both
        // directions, so the spacing between tiles is the same horizontally
        // and vertically instead of 8dp across and 20dp down.
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummaryTile(
                    icon = Icons.Outlined.Palette,
                    label = stringResource(R.string.settings_theme),
                    value = themeOptionLabel(look.theme),
                    modifier = Modifier.weight(1f),
                )
                SummaryTile(
                    swatch = accentPreviewColor(look.accent),
                    label = stringResource(R.string.settings_accent),
                    value = accentOptionLabel(look.accent),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SummaryTile(
                    iconPainter = painterResource(R.drawable.ic_symbol_serif),
                    label = stringResource(R.string.settings_font),
                    value = fontOptionLabel(look.font),
                    modifier = Modifier.weight(1f),
                )
                SummaryTile(
                    icon = Icons.Outlined.TextFields,
                    label = stringResource(R.string.settings_text_size),
                    value = sizeOptionLabel(look.size),
                    modifier = Modifier.weight(1f),
                )
            }
            SummaryTile(
                icon = Icons.Outlined.Language,
                label = stringResource(R.string.settings_app_language),
                value = languageLabel(context, languageTag),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (useOnboardingLandscapeLayout()) {
        OnboardingLandscapeSplit(
            start = { header() },
            end = { summary() },
        )
    } else {
        OnboardingPage(
            minHeight,
            topAligned = true,
            bottom = { summary() },
        ) {
            header()
        }
    }
}

@Composable
private fun SummaryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    swatch: Color? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp)
    ) {
        if (swatch != null) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
        } else if (iconPainter != null) {
            Icon(
                painter = iconPainter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun OnboardingToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .toggleable(
                value = checked,
                role = Role.Switch,
                enabled = enabled,
                onValueChange = onCheckedChange,
            )
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            thumbContent = SwitchThumb(checked),
        )
    }
}

@Composable
private fun SwitchThumb(checked: Boolean): @Composable () -> Unit = {
    Icon(
        imageVector = if (checked) Icons.Filled.Check else Icons.Outlined.Close,
        contentDescription = null,
        modifier = Modifier.size(SwitchDefaults.IconSize),
    )
}

@Composable
private fun themeOptionLabel(key: String): String =
    when (key) {
        NotePreferences.THEME_LIGHT -> stringResource(R.string.theme_light)
        NotePreferences.THEME_DARK -> stringResource(R.string.theme_dark)
        else -> stringResource(R.string.onboarding_theme_system)
    }

@Composable
private fun accentOptionLabel(key: String): String =
    when (key) {
        NotePreferences.ACCENT_BLUE -> stringResource(R.string.accent_blue)
        NotePreferences.ACCENT_TEAL -> stringResource(R.string.accent_teal)
        NotePreferences.ACCENT_GREEN -> stringResource(R.string.accent_green)
        NotePreferences.ACCENT_ORANGE -> stringResource(R.string.accent_orange)
        NotePreferences.ACCENT_PINK -> stringResource(R.string.accent_pink)
        else -> stringResource(R.string.accent_default)
    }

@Composable
private fun fontOptionLabel(key: String): String =
    when (key) {
        FONT_MONO -> stringResource(R.string.onboarding_font_mono)
        FONT_SERIF -> stringResource(R.string.onboarding_font_serif)
        else -> stringResource(R.string.onboarding_font_default)
    }

@Composable
private fun sizeOptionLabel(key: String): String =
    when (key) {
        NotePreferences.SIZE_SMALL -> stringResource(R.string.size_small)
        NotePreferences.SIZE_LARGE -> stringResource(R.string.size_large)
        else -> stringResource(R.string.size_medium)
    }

/** Older Android versions have no runtime notification permission. */
private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
