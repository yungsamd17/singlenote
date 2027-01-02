# AGENTS.md

Guidance for AI coding agents (OpenCode, Claude Code, etc.) working in this repository.

## Project Overview

Singlenote is a minimal, fully offline Android note app: one active note, an archive,
home-screen widget, quick-settings tile, and an optional pinned notification.
Kotlin + Jetpack Compose (Material 3), Room, DataStore Preferences, RemoteViews widget.

- Package: `com.yungsamd17.singlenote`
- minSdk 29, target/compile SDK 36, JVM 17
- Author/maintainer: yungsamd17 (https://github.com/yungsamd17)

## Build & Verify

```bash
./gradlew assembleDebug          # build debug APK
./gradlew testDebugUnitTest      # unit tests
./gradlew lintDebug              # Android lint
./gradlew koverVerifyDebug       # coverage gate (≥70% of the app logic)
```

- CI (`.github/workflows/build.yml`) runs `clean assembleDebug assembleRelease testDebugUnitTest koverVerifyDebug lintRelease` on every push/PR. The separate `.github/workflows/release.yml` validates `v*` tags against main and the app version, then builds and publishes APKs.
- Lint runs once, on the release variant: `lintRelease` covers the shipping source set and the Proguard checks, while `lintDebug` would re-analyse the same code (it cost ~28 s of a ~200 s build). `assembleRelease` additionally runs `lintVitalRelease`. The Gradle build cache is enabled, so unchanged task outputs are restored instead of re-executed.
- Coverage is gated by Kover at ≥70% line coverage of the app logic — the `data`, `util` and `notify` packages plus the ViewModels. The scope lives in `app/build.gradle.kts`; Compose UI and Android components (activity, tile, receivers, widget) stay outside it because they need a device or a rendering tree, and Room's generated `_Impl` classes stay outside it because the DAO tests already exercise them. New logic ships with tests, or the gate goes red.
- Keep the test suite lean: prefer new cases in an existing suite over a new class, and don't lock in implementation details. A JVM test method costs ~0.1 s; a new Robolectric class costs seconds of sandbox startup and another `android-all` jar. Robolectric tests use SDK 34 unless the test is specifically about pre-Android-13 behavior (`AppLanguageTest` uses SDK 30 for that path).
- Batch merges are cheap by design: rapid merges to `main` cancel the superseded in-flight main builds (concurrency cancel), so only the last build of the batch runs to completion and covers everything. Per-PR builds still gate every PR — never merge on a stale green.
- Every non-tag build also uploads the `singlenote-debug-apk` artifact — fetch it with `gh run download <run-id> -n singlenote-debug-apk` to verify on-device when no ADB connection exists.
- Local sandboxes often lack the Android SDK/JDK — if Gradle can't run, rely on careful code review and let CI verify. Never skip updating tests when changing shared interfaces.

## Architecture

```
app/src/main/java/com/yungsamd17/singlenote/
  MainActivity.kt      # Compose NavHost: onboarding / note / archive / settings / settings/* / terms / privacy / license, theme from DataStore
  data/
    Note.kt            # Room entity
    NoteDao.kt         # queries (active note + archive)
    NotesDatabase.kt   # Room DB, NoteStore/ArchiveStore interfaces, NoteRepository impl
    NotePreferences.kt # DataStore prefs + preference keys/constants
  ui/
    NoteScreen.kt / NoteViewModel.kt       # editor + top bar (archive, pin, menu)
    OnboardingScreen.kt                    # four-page first-launch intro with live note visuals, as the first screen
    ArchiveScreen.kt / ArchiveViewModel.kt # restore/delete archived notes
    ArchiveSwipe.kt       # pure archive swipe gesture state machine
    SettingsScreen.kt / SettingsViewModel.kt
    AboutScreen.kt     # about card, changelog sheet
    LegalScreen.kt     # Terms/Privacy: selectable card with accent headings
    LicenseScreen.kt   # license list + full bundled license texts
    BrandText.kt       # bold-Single brand mark
  util/
    GithubReleases.kt  # on-demand release-notes fetch + update check (no tracking)
    NoteJson.kt        # shared note JSON fields for exports and backups
    LinkedText.kt      # linkified text + minimal markdown renderer
    LegalText.kt       # Terms/Privacy paragraph + heading parser
    Texts.kt           # note text helpers
  backup/              # AutoBackupManager/Scheduler/Worker: scheduled full backups to a SAF folder; Android-only, outside Kover scope
  widget/              # RemoteViews home-screen widget + NoteChangedReceiver
  tile/                # quick-settings tile service
  notify/              # pinned-note notification
```

Key patterns:

- `NoteStore` / `ArchiveStore` are interfaces; ViewModels depend on them, `NoteRepository` implements both. Any interface change must be applied to the repository AND to test fakes (see `NoteViewModelTest.FakeNoteStore`).
- All user-visible text lives in `app/src/main/res/values/strings.xml` — never hardcode strings in composables. Keep every shipped translation (`values-*/strings.xml`) complete, with matching resource keys and formatting placeholders, enforced by `TranslationCompletenessTest` in `testDebugUnitTest`. **Any text change — adding, renaming, rewording, or changing a label/description — must update `values/` and every translated `values-*/strings.xml` in the same change. Never leave translations for a follow-up.** Each language row shows the English name on the first line and the native name underneath (German / Deutsch), with a round region-code badge in front of it; the selected row swaps the code for a check mark on a light accent tint (`primary` at low alpha) with the check in the accent color, and carries no radio button. Every row carries both lines so the rows keep one height. The picker lists the device row first, then English, then the remaining languages alphabetically by their English name, with the Chinese variant last.
- Legal copy is part of every behavior change: when a change adds or alters an Android permission, foreground service/receiver, data flow or network access, dependency or bundled asset, or anything the privacy/terms/license text describes, update `docs/PRIVACY.md`, `docs/TERMS.md`, `THIRD_PARTY_LICENSES` (and bundled asset licenses), the matching `values/strings.xml` and every `values-*/strings.xml` entry, plus any README claims, in the same PR. Tick the legal checkbox in the PR template — CI cannot infer this from the diff.
- `AppLanguage` manages Android per-app locales on Android 13+ and a SharedPreferences/context override on Android 10–12. The activity handles `locale|layoutDirection` changes in place; preserve the themed background and snapshot crossfade when modifying this flow. It also handles orientation, fold and resize in place so a large-screen rotation does not drop the note being edited. Our own stored choice is the source of truth for the picker: the platform keeps an explicit locale after the app asked to follow the device, and it dispatches no configuration change when that locale matches the device language — so the stored choice decides what the picker shows.
- Links and light markdown live in those strings as `[label](url)` and render via `LinkedText` / `MarkdownText` (`util/LinkedText.kt`): accent-colored, shown without the `https://` prefix. Bare URLs, emails, `#1234` issue refs, `@mentions` and `**bold**` linkify/style automatically; `#` / `##` / `###` become headings.
- Settings other than app language persist via `NotePreferences` (DataStore). Expose flows as `StateFlow` with `SharingStarted.WhileSubscribed(5000)` in ViewModels.
- The first-launch intro lives in `ui/OnboardingScreen.kt`: four pages as a full screen, the NavHost start destination on a fresh install, driven by the `onboarding_completed` DataStore flag. Show it only on a plain first launch, skip external starts, and keep every page string translated. The start destination is decided synchronously with the first composition from the flag (which rides along with the gated startup appearance), never from a Room check: an install that predates the intro and already has notes sees it once, with Skip on the first page. Page 2 writes the same theme, accent, font and size preferences as Settings, so the preview updates live. Page 1's language card previews through `AppLanguage.localizedContext` and applies the choice only when the intro closes, so the first language switch never restarts the screen; keep the activity's `ActivityResultRegistryOwner` provided for page 3's notification-permission launcher. The splash (`Theme.Singlenote.Starting`, installed before `super.onCreate`) carries the logo on every launch, visible from the first instant; a plain non-onboarding launch fades the splash view out over the editor at the first frame (~190ms decelerate, logo swelling to ~1.03×, provider removed when the fade ends or is cancelled, no Compose overlay and no extra hold — the fade verdict is `FirstLaunchSplash.shouldFadeOnExit`), while the onboarding handover, external launches and reduced-motion launches remove it instantly (fading the handover would double-fade/ghost the Compose logo). Only a plain onboarding-bound first launch holds it (`util/FirstLaunchSplash.kt`, process-wide so a recreation neither restarts the hold nor replays a finished reveal): held until onboarding is ready and ≥900ms pass, then the Compose logo (cropped `ic_logo_glyph`, splash-sized at window center) settles over 500ms into its permanent brand position on page 1 — an ~84dp glyph in a 128dp accent-tinted rounded square above the `BrandText` wordmark, the “One note. Nothing else.” tagline (`onboarding_page1_title`) and `onboarding_welcome_body` — while the remaining elements stagger in (transform/alpha only, background unchanged, screen untappable until it lands). Reduced-motion first launches skip the Compose reveal. All pages share one title style/order (title block first, then preview, then controls; pages 2–4 pin the header block to the top with the preview directly under it and their option sections (language, customize controls, notification toggles under a Notifications label, done summary grid) pinned to the bottom above the footer, with a 24dp gap kept between pages while swiping, page 1's centered wordmark/tagline are the same semibold family; only the current ±1 pager pages compose, the look snapshot is remembered, and preview cards never scale on page activation, to keep paging/reveal smooth): previews use the real surfaces — the widget-customization look (16dp card, accent brand title, note text) on pages 2/4 via `WidgetPreviewCard` (120dp minimum height, growing with font size/line spacing so the sample text is never clipped), and a remake of the real pinned notification on page 3 (launcher icon, title, note, pill actions; fixed type, never the note font) — never tilted/invented cards.
- The home-screen widget renders directly with Android `RemoteViews` (`widget/WidgetRenderer.kt`), not Glance. Short notes use a static layout under one clickable root; long notes use a single-row `ListView` served by `SinglenoteWidgetService`, with fill-in intents on both the row root and note TextView so taps open and drags scroll. `OPTION_APPWIDGET_SIZES` values are already in dips, not pixels. Keep the ListView adapter URI revision in sync with every baked extra, including row minimum height. Both customization previews call the same renderer synchronously. Widget customization edits a saveable draft with live slider previews and persists the remembered/per-widget style only on the screen's explicit Save/confirm; cancelling the system configuration keeps the remembered style and rotation keeps the draft.
- Note edits debounce-save (500ms) and flush on ON_STOP; repository broadcasts `ACTION_NOTE_UPDATED` so widget/tile/notification refresh. The launch update check stamps its 24-hour cooldown only after a successful fetch; successful manual checks in Updates share it.
- Room schema export is on (`exportSchema = true`): every version bump writes `app/schemas/<database>/<version>.json` and that file is committed. Ship the migration and a test with it — `MigrationTest` rebuilds the legacy schemas and diffs them against a fresh database, `NoteDaoTest` runs the DAO against real SQLite (Robolectric). Keep the destructive-migration fallback absent.
- Archive import/export lives in `util/ArchiveFile.kt` (`buildArchiveJson` / `buildArchiveText` / `parseArchive` / `filterDuplicateNotes`), not in the screen. Keep the `format`/`version` markers, reject foreign or newer files with a clear error, and cover every change with `ArchiveFileTest`. Notes-only JSON marks the active note with an explicit `active` flag (legacy files fall back to the first entry with no archive time); archive and full-backup notes share the helpers in `util/NoteJson.kt`. Plain-text import has no markers: it splits on `ARCHIVE_TEXT_SEPARATOR`, stamps imported notes with the current time, and must never turn malformed JSON into a single text note. Imports are deduplicated before writing — content + creation time for JSON, content only for text — and the UI reports added/skipped counts from `ArchiveViewModel.importArchived`. `BackupFile.readBackupText` reads at most `BACKUP_MAX_BYTES` UTF-8 bytes; any boolean preference added to backups must be listed in `BOOLEAN_SETTINGS`.
- The pinned-notification rules live in `notify/PinnedNotificationContent.kt` (`pinnedNotificationContent`), not in `PinNotification.refresh`. Keep the "nothing to show" cases (no note, blank note, notifications off, not pinned) and the title/visibility rules there, covered by tests.
- `PinNotification.refresh` is serialized and is the single owner of the pinned service lifecycle: it starts `PinnedNoteService` only after posting a notification while the app is foreground and unlocked, and stops it when nothing is shown. `PinnedServiceGate` (`notify/PinnedServiceGate.kt`) defers a stop requested between `startForegroundService()` and the service's `startForeground()` call until `onStartCommand()` has promoted it — bringing down a pending foreground service crashes the app with `ForegroundServiceDidNotStartInTimeException`, so never call `PinnedNoteService.start`/`stop` outside this flow.
- Actions that arrive from outside the app (the widget, the quick-settings tile, the notification's "New note" action, launcher shortcuts) go through `util/ActionSecurity.kt`: the activity behind them is exported, so the intent must carry the app's token or the action is ignored. Launcher shortcuts live in `util/AppShortcuts.kt` and are published at runtime rather than declared in `shortcuts.xml`, because the per-install token cannot be baked into a static resource; republish them when their labels or the locale change so their labels follow the app locale. The quick capture archives the note on screen — it never deletes it. A quick action that replaces a pinned note keeps the pin: the new note takes over the notification, so the pin is only dropped when the note itself is emptied, archived or deleted from inside the app.
- The archive list stays composed while the search filters it (the empty message is a list item), so the notes fade back in when the search is cleared instead of popping onto the screen. Closing the search keyboard clears the field's focus; Back with the keyboard open closes the IME normally, and Back with the keyboard closed leaves the archive in one press (clearing the query), never a blur-only intermediate press. `ArchiveViewModel.loaded` gates that empty message: until Room's first snapshot and the stored sort order arrive, show a spinner instead, especially on a cold start through the Archive launcher shortcut. The empty message crossfades in (delayed past a dying section header), section headers carry `animateItem` fade/placement specs so appearing/disappearing sections slide instead of jumping, and the search bar is an `AnimatedVisibility` (shrink + fade) that only exists with at least two notes unless a query is typed or the field is focused — it must not vanish the frame a swipe's exit starts.
- Archived-note swipes are hand-rolled in `ArchivedNoteRow` (not `SwipeToDismissBox`, which has no travel cap): the card tracks the finger 1:1 up to the commit point, rubber-banded past it and hard-capped past it, with a minimum 64dp commit distance that expands to fit the widest translated Restore/Delete label on that side (present and past tense, plus margins) so the action is fully readable at the buzz; the background, icon and label fade in with the offset fraction and the action row is centred in the revealed strip, clipped to the card shape. Drag frames update only layout/draw layers, not row composition. Below the threshold the swipe stays free: reversing across the centre follows the finger smoothly into the opposite side, cross-fading Restore/Delete with the signed offset instead of snapping back to neutral. Haptic ticks every 24dp (signed by side) plus a heavier buzz once on crossing a side's commit point; only hitting a commit point latches a direction in the Idle → Swiping → ThresholdHit(direction) → Cancelled state machine (`ui/ArchiveSwipe.kt`, covered by `ArchiveSwipeTest`), and dragging back past that threshold or through the centre then cancels into a neutral spring-back and can never arm the opposite action or buzz for it (only a new touch can), directions mirrored in RTL and mirrored as TalkBack custom actions on the card. Releasing past the commit point (or a same-side flick from Swiping) runs the completion state before anything fires: the label switches at the trigger (Delete → Deleted, Restore → Restored), the card finishes sliding off the row while the full action-colored surface holds its icon and action row sliding into the centre (tunable ~450ms total), then the row height collapses/fades to zero (notes below slide up following the shrink) and only then delete/restore runs and the Undo snackbar shows; releasing below the threshold springs back seeded with the fling velocity. If the row is still composed after the action (restore stopped at the conflict dialog), it returns and slides back. Undo re-entry gives the row a fresh state generation, expands its clipped height from zero (so the full card cannot draw over the next row), and snaps lazy placement while the returning row's height grows, keeping the stable `note.id` key and avoiding stale-offset overlap or ghosting. The swipe background must use `matchParentSize()` — `fillMaxSize()` collapses to a floating pill inside a `LazyColumn` item's unbounded height.

## UI Conventions

- Windows 600 dp and wider use the large-screen layouts in `ui/WindowLayout.kt`: a readable column for the editor and long-form pages, archive list-detail, and two-pane settings from 840 dp. Compact windows keep the phone layouts. Phones stay portrait-locked; a smallest width of 600 dp or more may rotate. Landscape onboarding on a large screen uses two columns (`useOnboardingLandscapeLayout`); portrait onboarding keeps the existing single column.
- The edge-to-edge editor uses `adjustResize` and `imePadding` to follow keyboard movement. Keep the input connection focused while dismissing the keyboard; clear focus only after it is fully closed and settled. Clearing it earlier can flash a different keyboard layout/number row and shift Done upward. A quick reopen must cancel pending focus clearing. A keyboard closed because the app was backgrounded must not end editing: on resume, hold the closed-state observer through a grace period, ignore stale pre-background open insets, and keep the bottom bar on Done through the resume gap so the not-editing Pin Note/FAB bar never flashes on return. Done and system Back still dismiss immediately. The Done-to-Pinned visual transition starts during the final 64dp of dismissal, independently of focus clearing (240ms fade in / 200ms fade out).

- Material 3 only. Settings use shared `SettingsGroup` segmented cards with 28dp outer corners, 4dp connecting corners and 2dp gaps, with 16dp between headerless groups. Category headers use `SettingsSectionHeader` in `colorScheme.primary`; switches use `thumbContent` check/close icons. Settings and About use a centered top app bar (like the note and archive screens): the title sits in the middle and the bar stays opaque so content scrolls under it. The bar is pinned — it never collapses or hides while the page scrolls, and the scroll state must not depend on the bar offset (a collapsing bar steals the first pixels of every gesture and jumps the content). Pages that fit beneath the toolbar must not scroll.
- Top bars go through `AppTopBar` (`ui/TopBar.kt`), never `CenterAlignedTopAppBar` directly: Material3 animates the bar's container color with a ~300ms spring, so a theme switch leaves the toolbar on the old theme while the rest of the screen repaints. `AppTopBar` paints the container itself and gives the M3 bar a transparent color. Standalone Compose activities (the widget configuration) likewise wait for the stored theme before their first frame instead of seeding state with the system fallback.
- The note card grows with content up to the available viewport. Keep the active caret line visible while typing and when the keyboard resizes the viewport, without overriding manual scrolling between edits. Preserve selection/composition and existing save/limit behavior.
- Every icon-only button gets a tooltip: wrap it in `TooltipIconButton` (or `TooltipBubble` for non-`IconButton` shapes such as the editor FABs). The helpers and the shared bubble style live in `ui/Tooltips.kt`. Material 3 nests the tooltip anchor two layouts deep, so a `BoxScope.align` modifier must sit on a plain box *around* the tooltip wrapper, never on the wrapper itself.
- Motion comes from the shared tokens in `ui/Motion.kt` (`AppMotion.FAST_MS` / `MEDIUM_MS` / `SLOW_MS` plus `motionSpec` helpers) so every transition shares one curve and duration scale. Animate transforms and alpha, not layout: use `Modifier.graphicsLayer` for visual nudges (the limit shake) and `Modifier.offset { }` for layout offsets.
- The archive is the one screen that opens from the left: the note slides right while the archive slides in, and closing it reverses the pair. Every other page keeps the NavHost's right-side transitions. Per-destination transitions live on the `composable(...)` blocks in `MainActivity.kt`; the exiting screen reads `targetState.destination.route` and the returning one reads `initialState.destination.route`.
- Monochrome mode (`ColorScheme.toMonochrome()` in `ui/Theme.kt`) turns every color role into a shade of gray and overrides both the accent and the wallpaper colors; the error family keeps its hue so destructive actions and the character limit still read as warnings. The accent and dynamic-color rows stay disabled while it is on. Widgets only follow it when they follow the app accent.
- Overflow menu: text `DropdownMenuItem`s with trailing icons (`onSurfaceVariant`, dimmed when disabled), 28dp sheet shape. Both the editor and archive menus use the shared `AppOverflowMenuItem`/`appOverflowMenuWidthModifier` in `ui/TopBar.kt`: rows are inset (8dp horizontal / 1dp vertical padding, 20dp clip) so press states stop short of the menu edges, rows keep a 48dp min height, and the menu width is measured from the longest label in the current language/font scale (208dp floor, capped at 280dp and three quarters of the screen width) so labels stay on one line and only wrap past the cap — a very long label wraps between words inside a normally sized menu instead of ballooning it across the screen. The editor menu separates Settings from the note actions with a divider.
- Snackbar hosts never add `navigationBarsPadding()`: Material3's Scaffold already places the host above the bottom window inset once (its default systemBars `contentWindowInsets`), which is also the single inset the editor bottom bar gets from `innerPadding`. Adding the inset again double-counts it — near-zero under gesture navigation, a whole navigation bar under button navigation — and floats the snackbar far above the bottom buttons on 3-button-nav devices. The shared `AppSnackbarHostModifier` (`ui/AppComponents.kt`) and the editor host keep only `imePadding()` plus their fixed bottom lift (16dp, or 88dp over the editor bar).
- Dialogs always provide a Cancel/close `TextButton` in `confirmButton`. Every dialog must be composed **inside** the app's `MaterialTheme(...)` (theme mode, accent, monochrome/AMOLED, app font) — never before it in `setContent`, or it falls back to the default Material colors/typography. `UpdateDialog` had this bug; keep it inside the `MaterialTheme` content of `MainActivity.setContent`. The same applies to dialogs in the widget configuration activity.

## Commit Messages

Format: `type(scope): short imperative summary` — lowercase after type, no trailing period.
Keep commits atomic — one logical change per commit.

| Type | Use for |
|---|---|
| `feat` | new user-facing feature |
| `fix` | bug fix |
| `refactor` | code change that neither fixes nor adds behavior |
| `style` | formatting/UI polish without logic change |
| `test` | adding or fixing tests |
| `docs` | documentation only |
| `chore` | build, deps, CI, tooling |
| `release` | version bump / release tagging |

Scope is a short area name for this repo: `app`, `widget`, `tile`, `notify`, `data`, `ci`, `docs`.
Finer area scopes (`editor`, `about`, `settings`, `legal`, `readme`, …) are fine for small, focused changes.
Use plain `type:` only when a change genuinely spans everything (rare).

Examples:

```
feat(app): add archive screen with restore and delete
fix(editor): keep keyboard open while typing
refactor(data): extract NoteStore interface from NoteRepository
style(settings): card-per-row layout with switch thumb icons
test(app): cover debounced save behavior in NoteViewModelTest
docs(agents): document commit message types in AGENTS.md
chore(ci): bump compileSdk to 35
release: v0.1.0
```

- Never add a `Co-authored-by` / `Signed-off-by` trailer for the same identity
  that authors the commit — a self co-author is a redundant duplicate. Only
  credit a genuinely different human co-author, and only when asked. No AI
  co-author trailers in commits either; AI attribution stays only in the PR body.
- Keep the body free of trailers entirely unless explicitly asked for one.
  When squash-merging via `gh pr merge --squash`, pass an explicit
  `--subject` and an empty `--body ""` so GitHub doesn't re-inject branch
  trailers or auto-credit the branch author as a co-author.

## Agent Guardrails

- Never commit or push directly to `main`; all changes land through pull requests.
- Never open a PR unless the developer explicitly asks for it.
- One concern per change. If the description says "also", split it into another branch/PR.
- Do not commit secrets, keystores, or local-only files (e.g. `.and-code/`).
- When watching CI/bot feedback on your PRs: poll checks and comments newer than the last push,
  verify each bot finding against the source before "fixing" it, dismiss false positives with a
  written reason, and stop when checks are green on the latest commit.

## Pull Requests

All changes land on `main` through pull requests.

1. Create a branch off `main`: `<type>/<short-description>` (e.g. `feat/archive-screen`, `fix/editor-keyboard`).
2. Commit there using the format from **Commit Messages**; keep commits atomic.
3. Push the branch and open a PR against `main`.

PR rules:

- One feature/fix per PR — small and focused beats large and thorough.
- Title follows the commit message format: `type(scope): short imperative summary`
  (e.g. `feat(app): add archive screen with restore and delete`) — it becomes the squash-merge commit message.
- Body stays concise, following the PR template: what changed and why, bullet list of touched areas,
  evidence if applicable, testing checklist (tick before merge).
- UI changes must include clear before/after screenshots; motion/timing changes need a short video.
  Upload evidence directly to GitHub — never commit PR-only screenshots or asset files.
- End the body with an AI attribution line stating exactly which model and agent made the changes,
  in this exact format:

  ```
  Built with {model} in the {agent} harness.
  ```

  Example: `Built with ox-alpha in the OpenCode harness.`

- Do **not** put AI attribution in GitHub Release notes — releases stay clean.
- CI must pass before merging.

## Releases

1. Ensure `versionName`/`versionCode` in `app/build.gradle.kts` are correct.
2. Tag on `main`: `git tag vX.Y.Z && git push origin vX.Y.Z`.
3. The workflow builds APKs and creates the GitHub Release (`generate_release_notes: true`); curate the notes afterwards with `gh release edit vX.Y.Z` (keep the attached APKs).

Refresh the showcase assets before tagging a minor or major bump (the middle
number +1, e.g. `v1.0.0` → `v1.1.0`, or a new major version): drop the new
screenshots into `docs/showcase/source/` and run `python3 docs/showcase/build.py`
— see `docs/showcase/README.md`. Patch releases between them keep the current
set, unless more than two of the screens shown there changed materially.

### Release notes format

Replace the auto-generated PR list with grouped, user-facing bullets:

```markdown
### Area one
- Bolded feature, plain one-line explanation.

### Area two
- Another change, same style.

**Full Changelog**: https://github.com/yungsamd17/singlenote/compare/vA.B.C...vX.Y.Z
```

Rules:

- Only changes to the app itself — what a user gets in the installed APK:
  features, fixes, UI and copy, translations, behavior, and device-facing
  compatibility. Ignore repo-only work such as docs, tests, refactors, CI,
  tooling, and build chores, even when GitHub's generated list includes those
  PRs. The only exception is work that affects installs or running on a device
  (e.g. signing, target SDK, minimum OS) even if no screen changes.
- No PR numbers/links, no AI attribution — releases stay clean.
- Never remove the attached APKs.

## Gotchas

- `docs/TODO.md` is the single backlog for open work. Other docs link to it instead of restating pending items, so a new version never requires editing their mentions; move finished items into its closed section.

- Showcase and store artwork lives in `docs/showcase/`. Read
  `docs/showcase/AGENTS.md` before adding, replacing or reviewing an image.
- Do not commit secrets, keystores, or local-only files (e.g. `.and-code/`).
- `BuildConfig.VERSION_NAME` is used in the About screen (header + changelog matching) — keep `buildConfig = true`.
- Release builds sign with `signingConfigs.release`, backed by the `RELEASE_KEYSTORE_*` repo secrets (key backup lives outside git); the debug keystore must never sign releases.
