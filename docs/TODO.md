# Singlenote TODO

This is the single backlog for open work: outside-scrutiny follow-ups, device QA
and post-stable features. Other docs link here instead of restating pending
items, so they never need an edit when a new version ships. The first-stable
checklist is kept as history in [`V1.0.0-PLAN.md`](V1.0.0-PLAN.md).

## Device QA

- [ ] **Store assets** — screenshots are already in hand (some are outdated and
  will be refreshed separately). Still needed: the 1024×500 feature graphic,
  Play short (≤80 chars) and full descriptions, and F-Droid `fastlane/`
  metadata. Upload to the stores, then link from the README; never commit the
  assets.
- [ ] **Manual QA matrix** — Android 10, 15 and 16, small phone and large system
  text, TalkBack, type → background → foreground, archive → undo, archive export
  → clear → import, and theme/language/accent surviving restart and process
  death. Large-screen device checks: tablet and foldable portrait/landscape,
  fold/unfold while editing, and freeform resize.
- [ ] **Accessibility** — manual TalkBack pass on Android 16. The automated
  fixes (disabled empty-note FABs, 48 dp radio rows with `Role.RadioButton`,
  editor hint semantics, tooltips) have landed; only the device pass is left.
- [ ] **Predictive back** — verify the NavHost back stack, the archive pair
  transition and dialogs on Android 16. Opt out only if the gesture breaks.
- [ ] **Performance** — cold start under 700 ms on a mid-range device, no
  StrictMode violations, no notify `SecurityException`, and bounded widget
  repaint while typing. The debug-only StrictMode harness now exists
  (`util/StrictModeHarness.kt`, installed from `SinglenoteApplication`), so
  debug builds log thread and VM violations. A first preview-build run on a
  Xiaomi Android 16 device (2026-12-19) measured 550 ms to first draw and
  421–459 ms to a ready editor on repeat launches; the first launch after
  install took 1494 ms to a ready editor, 897 ms of it preferences. Those are
  unminified preview numbers from one device: the release-build QA matrix run,
  StrictMode triage, and the notify and widget checks remain open.
- [ ] **Widget regression watch** — re-test on MIUI/One UI after any widget
  renderer change; direct RemoteViews rendering avoids the launcher-worker
  failure modes that previously left widgets on the loading layout.

## Dependency policy

- [ ] **Keep the tested set** — bump dependencies only for security fixes until
  the next planned upgrade; Dependabot stays security-only. The exact versions
  live in `gradle/libs.versions.toml`, not here, so this item survives releases.

## Post-stable features

- [x] **Landscape / tablets / foldables** — layouts for 600 dp and wider
  (constrained editor, archive list-detail, two-pane settings on expanded
  widths). Portrait stays locked on phones; large screens may rotate.
  Remaining: real-device QA on a tablet, a foldable (folded, unfolded and
  fold/unfold while editing) and a freeform/multi-window resize. Emulator
  coverage is recorded in the implementing PR.

## Decisions to keep

These were flagged in the original review and resolved by an explicit product
decision, not by deleting the code. Don't “fix” them again without revisiting the
trade-off:

- **Clipboard stays plain text** — `EXTRA_IS_SENSITIVE` makes Gboard mask the
  note as a password in suggestions/history (`ui/NoteScreen.kt`); the privacy
  policy discloses the clipboard caveat.
- **Pinned channel stays `IMPORTANCE_DEFAULT`** — the old `LOW` channel never
  surfaced on the lock screen and was replaced with `VISIBILITY_PRIVATE` plus a
  user toggle (`notify/PinNotification.kt`).
- **`allowBackup="false"` stays** — the encrypted DB must never go to Drive
  without its Keystore key, and backups are explicit user exports anyway.
- **Backups stay unencrypted** — full backups and note exports are plain
  JSON/text written through SAF, because they must stay restorable on a new
  install where the old Keystore key no longer exists. Encryption at rest
  covers the app's own database instead.
- **Portrait lock stays on phones** — a deliberate scope decision. Screens
  whose smallest width is 600 dp or more may rotate into the large-screen
  layouts; phones stay portrait.

## Closed (historical)

- **Instrumented archive flow** — `app/src/androidTest/ArchiveFlowTest` drives
  the real UI end to end (write → archive → restore → delete → Undo, plus
  swipe-delete with Undo) and the Instrumented tests workflow runs it on an
  emulator for PRs that touch the app or test sources.
- **Baseline profile** — the `:baselineprofile` generator covers cold launch,
  archive and settings; the generated profile ships in the app (installed by
  `profileinstaller`), and the Baseline Profile workflow regenerates it on an
  emulator.
- **Review pass** — offline-first headline with the GitHub fetch disclosed,
  `allowBackup=false`, private notification with a lock-screen toggle, release
  asset matching, and every shipped dependency listed in `THIRD_PARTY_LICENSES`.
- **Crash and data-loss hardening** — async theme gate, scrollable editor,
  restore-conflict dialogs, `@Transaction` + write mutex + unique `activeSlot`
  index with duplicate collapse, exported Room schema plus `MigrationTest` and
  `NoteDaoTest` against real SQLite.
- **Build and release** — target/compile SDK 36, portrait limit documented,
  lint in both workflows, one-day debug APK artifact, fork signing guard,
  pinned actions, wrapper validation, attestation and SHA-256 logging,
  16 KB page-size alignment verified on published APKs.
- **Data and architecture** — one DataStore singleton, ordered `flushSave()`,
  broadcast coalescing, `goAsync` + IO + logged failures in
  `NoteChangedReceiver`, repository/swap/parse tests, toolchain upgrades.
- **Accessibility and UX** — real `clickable`/`toggleable` roles, editor hint
  semantics, Undo for archive/delete/clear, inset-aware snackbar, changelog
  Retry, labelled loading states, widget preview/localized fallback, tile
  TalkBack description, shared motion tokens and tooltips everywhere.
- **Archive swipe actions** — capped, springy card swipes (right restores,
  left deletes) with progress-faded, centred actions, free cross-centre
  reversal before the commit point, a latched direction only after it,
  step haptics, a heavier buzz at the latch and a brief full-card
  Deleted/Restored completion state before the row collapses and the action
  with its Undo snackbar runs. Undo re-entry expands cleanly without overlap
  or ghosting, alongside the live diacritic-insensitive archive search, date
  grouping and the read-only preview sheet. The card buttons they replaced
  are gone; TalkBack keeps both actions on the card.
- **Features shipped** — archive search with debounced filtering, full
  backup/restore with selectable categories and deduplication, notes-only
  import/export, and scheduled full backups to a user-picked folder with a
  custom interval and seven-copy retention.
- **Docs** — README, AGENTS.md, architecture, building, archive, translation,
  release and editor/settings guides reconciled with the stable release.
