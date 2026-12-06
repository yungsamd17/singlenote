package com.yungsamd17.singlenote.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FormatSize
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
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.yungsamd17.singlenote.util.MarkdownText
import kotlinx.coroutines.launch

private const val ONBOARDING_PAGE_COUNT = 4

/**
 * First-launch introduction: four pages over the dimmed main screen.
 *
 * Each page is composed side by side and the container takes the tallest one,
 * so stepping or swiping never resizes the dialog. Shorter pages are centred
 * in that space; a page that cannot fit scrolls vertically.
 */
@Composable
fun OnboardingDialog(
    viewModel: SettingsViewModel,
    onFinished: () -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var pageWidthPx by remember { mutableFloatStateOf(0f) }

    /** Slides [target] in from the side, then settles the shared offset. */
    fun goToPage(target: Int) {
        if (target == page || target !in 0 until ONBOARDING_PAGE_COUNT) return
        scope.launch {
            val direction = if (target > page) 1f else -1f
            page = target
            offset.snapTo(direction * pageWidthPx)
            offset.animateTo(0f, motionSpec(AppMotion.MEDIUM_MS))
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Standard Material 3 scrim: the main screen stays readable
                // so the live preview on page 2 is visible behind the card.
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
            ) {
                Column(Modifier.padding(24.dp)) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Takes the tallest page, but never more than the
                            // room left above the fixed footer.
                            .weight(1f, fill = false)
                            .clipToBounds()
                            .onSizeChanged { pageWidthPx = it.width.toFloat() }
                            .draggable(
                                orientation = Orientation.Horizontal,
                                state = rememberDraggableState { delta ->
                                    scope.launch {
                                        offset.snapTo(
                                            (offset.value + delta).coerceIn(-pageWidthPx, pageWidthPx)
                                        )
                                    }
                                },
                                onDragStopped = { velocity ->
                                    val width = pageWidthPx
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
                        repeat(ONBOARDING_PAGE_COUNT) { index ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    // Centre a shorter page in the tallest
                                    // page's space instead of leaving a dead
                                    // band at the bottom.
                                    .align(Alignment.Center)
                                    .graphicsLayer {
                                        translationX = (index - page) * widthPx + offset.value
                                    }
                                    .then(
                                        if (index == page) Modifier
                                        else Modifier.clearAndSetSemantics { }
                                    )
                            ) {
                                when (index) {
                                    0 -> WelcomePage(viewModel, active = page == 0)
                                    1 -> CustomizePage(viewModel, active = page == 1)
                                    2 -> PinnedPage(viewModel, active = page == 2)
                                    else -> DonePage(viewModel, active = page == 3)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OnboardingFooter(
                        page = page,
                        onPageSelected = { goToPage(it) },
                        onBack = { goToPage(page - 1) },
                        onNext = {
                            if (page < ONBOARDING_PAGE_COUNT - 1) goToPage(page + 1) else onFinished()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingFooter(
    page: Int,
    onPageSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val lastPage = page == ONBOARDING_PAGE_COUNT - 1
    Row(
        modifier = Modifier.fillMaxWidth().height(36.dp),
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
        OutlinedButton(
            onClick = onBack,
            enabled = page > 0,
            modifier = Modifier
                .width(76.dp)
                .height(36.dp)
                .alpha(if (page > 0) 1f else 0f)
                .then(if (page > 0) Modifier else Modifier.clearAndSetSemantics { }),
            contentPadding = PaddingValues(0.dp),
        ) {
            Text(stringResource(R.string.cd_back), maxLines = 1)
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

// The page area is scrollable vertically so a short screen never clips the
// content; the horizontal swipe stays with the pager.
@Composable
private fun OnboardingPage(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        content()
    }
}

@Composable
private fun PageHeadline(text: String, active: Boolean) {
    val progress = remember { Animatable(0f) }
    val underlineColor = MaterialTheme.colorScheme.primary
    LaunchedEffect(active) {
        if (active) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(AppMotion.SLOW_MS, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(0f)
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = text,
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Canvas(Modifier.fillMaxWidth(0.58f).height(7.dp)) {
            val path = Path().apply {
                moveTo(0f, size.height * 0.55f)
                quadraticTo(size.width * 0.2f, size.height * 0.1f, size.width * 0.4f, size.height * 0.5f)
                quadraticTo(size.width * 0.62f, size.height * 0.9f, size.width * 0.82f, size.height * 0.38f)
                quadraticTo(size.width * 0.93f, size.height * 0.15f, size.width, size.height * 0.5f)
            }
            clipRect(right = size.width * progress.value) {
                drawPath(
                    path = path,
                    color = underlineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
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

@Composable
private fun WelcomePage(viewModel: SettingsViewModel, active: Boolean) {
    OnboardingPage {
        ShowcaseNoteCard(viewModel, active, completed = false)
        Spacer(Modifier.height(18.dp))
        PageHeadline(stringResource(R.string.onboarding_page1_title), active)
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        FeatureRow(Icons.Outlined.PushPin, stringResource(R.string.onboarding_bullet_pin))
        FeatureRow(Icons.Outlined.Bolt, stringResource(R.string.onboarding_bullet_quick))
        FeatureRow(Icons.Outlined.WifiOff, stringResource(R.string.onboarding_bullet_offline))
        Spacer(Modifier.height(8.dp))
    }
}

private data class OnboardingNoteStyle(
    val family: FontFamily,
    val size: TextUnit,
    val lineHeight: TextUnit,
)

@Composable
private fun rememberNoteStyle(viewModel: SettingsViewModel): OnboardingNoteStyle {
    val font by viewModel.fontFamily.collectAsStateWithLifecycle()
    val size by viewModel.textSize.collectAsStateWithLifecycle()
    val appFont by viewModel.appFont.collectAsStateWithLifecycle()
    return OnboardingNoteStyle(
        family = noteFontFamilyFor(font, appFontFamilyFor(appFont)),
        size = noteFontSizeFor(size),
        lineHeight = noteLineHeightFor(size, LINE_SPACING_DEFAULT),
    )
}

@Composable
private fun noteTextStyle(style: OnboardingNoteStyle): TextStyle =
    TextStyle(
        fontFamily = style.family,
        fontSize = style.size,
        lineHeight = style.lineHeight,
    )

/**
 * A tilted note card: the product itself as the visual anchor of the welcome
 * and done pages. The back sheet and the header pill give it the feel of a
 * note that is already on the home screen.
 */
@Composable
private fun ShowcaseNoteCard(
    viewModel: SettingsViewModel,
    active: Boolean,
    completed: Boolean,
) {
    val style = rememberNoteStyle(viewModel)
    val scale by animateFloatAsState(
        targetValue = if (active) 1f else 0.96f,
        animationSpec = tween(AppMotion.SLOW_MS, easing = FastOutSlowInEasing),
        label = "showcaseCardScale",
    )
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier.fillMaxWidth().height(200.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(158.dp)
                .graphicsLayer {
                    rotationZ = 5f
                    translationX = 12.dp.toPx()
                    translationY = 10.dp.toPx()
                }
                .clip(shape)
                .background(MaterialTheme.colorScheme.primaryContainer)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .graphicsLayer {
                    rotationZ = -2.5f
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(12.dp, shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (completed) Icons.Filled.Check else Icons.Outlined.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(if (completed) R.string.action_done else R.string.pinned),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.hint_write_one_thing),
                style = noteTextStyle(style),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizePage(viewModel: SettingsViewModel, active: Boolean) {
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val accent by viewModel.accentColor.collectAsStateWithLifecycle()
    val font by viewModel.fontFamily.collectAsStateWithLifecycle()
    val size by viewModel.textSize.collectAsStateWithLifecycle()
    val amoled by viewModel.amoled.collectAsStateWithLifecycle()
    val style = rememberNoteStyle(viewModel)

    OnboardingPage {
        PageHeadline(stringResource(R.string.onboarding_customize_title), active)
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.onboarding_customize_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        NotePreviewCard(style)
        Spacer(Modifier.height(16.dp))
        ControlLabel(stringResource(R.string.settings_theme))
        Spacer(Modifier.height(6.dp))
        SegmentedOptions(
            options = THEMES,
            selected = theme,
            label = { themeOptionLabel(it) },
            onSelect = viewModel::setThemeMode,
        )
        Spacer(Modifier.height(12.dp))
        ControlLabel(stringResource(R.string.settings_accent))
        Spacer(Modifier.height(8.dp))
        AccentSwatches(selected = accent, onSelect = viewModel::setAccentColor)
        Spacer(Modifier.height(12.dp))
        AmoledCard(
            checked = amoled,
            onCheckedChange = { enabled ->
                viewModel.setAmoled(enabled)
                // AMOLED only paints a pure black background in dark mode,
                // so switching it on from Light moves the app to Dark.
                if (enabled && theme == NotePreferences.THEME_LIGHT) {
                    viewModel.setThemeMode(NotePreferences.THEME_DARK)
                }
            },
        )
        Spacer(Modifier.height(12.dp))
        ControlLabel(stringResource(R.string.settings_font))
        Spacer(Modifier.height(6.dp))
        SegmentedOptions(
            options = listOf(FONT_DEFAULT, FONT_MONO, FONT_SERIF),
            selected = font,
            label = { fontOptionLabel(it) },
            onSelect = viewModel::setFontFamily,
        )
        Spacer(Modifier.height(12.dp))
        ControlLabel(stringResource(R.string.settings_text_size))
        Spacer(Modifier.height(6.dp))
        SegmentedOptions(
            options = SIZES,
            selected = size,
            label = { sizeOptionLabel(it) },
            onSelect = viewModel::setTextSize,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun NotePreviewCard(style: OnboardingNoteStyle) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_note_preview),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.typography_preview),
            style = noteTextStyle(style),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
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
        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun PinnedPage(viewModel: SettingsViewModel, active: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()
    val lockscreenVisible by viewModel.lockscreenVisible.collectAsStateWithLifecycle()
    val style = rememberNoteStyle(viewModel)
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
    val allowed = permissionGranted && notificationsEnabled

    OnboardingPage {
        NotificationPreviewCard(style = style, allowed = allowed, active = active)
        Spacer(Modifier.height(18.dp))
        PageHeadline(stringResource(R.string.onboarding_pin_title), active)
        Spacer(Modifier.height(10.dp))
        MarkdownText(
            markdown = stringResource(R.string.onboarding_pin_body, stringResource(R.string.pin_note)),
            bodyStyle = MaterialTheme.typography.bodyMedium,
            bodyColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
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
        Spacer(Modifier.height(8.dp))
        OnboardingToggleCard(
            title = stringResource(R.string.onboarding_lockscreen_title),
            subtitle = stringResource(R.string.onboarding_lockscreen_summary),
            checked = lockscreenVisible,
            enabled = allowed,
            onCheckedChange = viewModel::setLockscreenVisible,
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun NotificationPreviewCard(
    style: OnboardingNoteStyle,
    allowed: Boolean,
    active: Boolean,
) {
    val shape = RoundedCornerShape(20.dp)
    val border by animateColorAsState(
        targetValue = if (allowed) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = motionColorSpec(AppMotion.SLOW_MS),
        label = "notificationBorder",
    )
    val pinColor by animateColorAsState(
        targetValue = if (allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = motionColorSpec(AppMotion.SLOW_MS),
        label = "notificationPin",
    )
    val scale by animateFloatAsState(
        targetValue = if (active) 1f else 0.96f,
        animationSpec = tween(AppMotion.SLOW_MS, easing = FastOutSlowInEasing),
        label = "notificationScale",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, border, shape)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notification_pinned_title),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = stringResource(R.string.archive_just_now),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.Outlined.PushPin,
                contentDescription = null,
                tint = pinColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.hint_write_one_thing),
            style = noteTextStyle(style),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
        )
    }
}

@Composable
private fun DonePage(viewModel: SettingsViewModel, active: Boolean) {
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val accent by viewModel.accentColor.collectAsStateWithLifecycle()
    val font by viewModel.fontFamily.collectAsStateWithLifecycle()
    val size by viewModel.textSize.collectAsStateWithLifecycle()

    OnboardingPage {
        ShowcaseNoteCard(viewModel, active, completed = true)
        Spacer(Modifier.height(18.dp))
        PageHeadline(stringResource(R.string.onboarding_done_title), active)
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.onboarding_done_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryTile(
                icon = Icons.Outlined.Palette,
                label = stringResource(R.string.settings_theme),
                value = themeOptionLabel(theme),
                modifier = Modifier.weight(1f),
            )
            SummaryTile(
                swatch = accentPreviewColor(accent),
                label = stringResource(R.string.settings_accent),
                value = accentOptionLabel(accent),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SummaryTile(
                icon = Icons.Outlined.FormatSize,
                label = stringResource(R.string.settings_font),
                value = fontOptionLabel(font),
                modifier = Modifier.weight(1f),
            )
            SummaryTile(
                icon = Icons.Outlined.TextFields,
                label = stringResource(R.string.settings_text_size),
                value = sizeOptionLabel(size),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SummaryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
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
