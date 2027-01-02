# Changelog

All notable changes to Singlenote are documented in this file. The format is
inspired by [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the
project follows [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- **Large-screen layouts.** Tablets, unfolded foldables and other windows 600 dp and wider now use layouts meant for that space: the editor keeps a readable column, the archive shows the list beside a note preview, and Settings opens as a hub plus detail on expanded widths. Phones stay portrait-locked; large screens may rotate, and fold, unfold and freeform resize keep the note being edited.
- **Landscape onboarding.** On a large screen in landscape the first-launch intro uses two columns instead of a narrow centered strip, so the brand, features and controls stay reachable and each column scrolls if the height is short.

### Changed

- **Archive swipes follow your finger.** Restore and Delete colors and labels now fade and centre with the revealed strip, and reversing across the centre before the commit point follows smoothly into the opposite side instead of snapping back. A side locks only after crossing its commit point, and releasing past it plays a brief full-card **Deleted** / **Restored** completion state before the row collapses and the action with its Undo snackbar runs. With system animations off, the completion exit snaps directly to the action.
- **Archive actions fit every language.** The commit distance measures both the present and past-tense labels, so longer **Deleted** / **Restored** translations no longer clip at the threshold, and the Czech delete completion now reads **Odstraněno** to match **Odstranit**.

### Fixed

- **Archive swipe releases always act.** A latched swipe no longer springs back on release, and a committed delete or restore still runs if the row leaves the screen mid-exit. Undo brings the card back at its original place with a clean height expansion and no overlap, ghosting or layout jump, and a restore stopped at the conflict dialog no longer flashes an action-color bar while it returns.
- **Archive swipe accessibility.** TalkBack custom actions are disabled while the card is exiting, preventing a double action during the completion animation.

## [1.4.0] - 2027-01-01

### Added

- **Czech translation.** Čeština is now available in Settings → Language and in Android's per-app language picker, covering the editor, archive, settings, widget setup, onboarding, About, legal text and diagnostics.

### Changed

- **Widget customization saves once.** The widget note size, widget name size and opacity sliders now update the preview live inside their dialog, whose only button is a secondary-colored **Close** instead of a Save. Nothing is applied to the home-screen widget or the remembered style until you press the in-app Save button or confirm the system widget screen; cancelling a widget edit leaves the remembered style untouched, edits survive rotation, and a failed save reports an error instead of confirming.

### Fixed

- **Pin Note no longer crashes after granting notifications.** On a fresh install, allowing the notification permission could race a refresh that still saw the note as unpinned with the activity resume that started the pinned foreground service, so Android brought the service down before it reached the foreground. Pinned refreshes are now serialized, the service starts only after the note is actually posted, and a stop that arrives during an in-flight start is deferred until the service has called `startForeground()`, so the note pins and its notification appears.
- **Archive search Back returns in one press.** Closing the search keyboard now clears the field's focus too, so once the keyboard is closed Back leaves the archive immediately and clears the query instead of spending a press only unfocusing the search field.
- **Editing survives Home and Recents.** Coming back to a note you were editing no longer clears focus in the gap before the keyboard returns, so Gboard keeps its word suggestions instead of flipping to a number row or bare strip, or closing and ending editing. The bottom bar also stays on **Done** through the return instead of flashing the Pin Note and archive/delete bar before the keyboard comes back.
- **Full backups keep the lock-screen toggle.** **Hide pinned notification** is now included in app-settings backups and restored with them.
- **Notes-only JSON exports keep the active note active.** Restoring an archived note into the main view keeps its old archive date, so a JSON export could later import it back as archived. Current exports now mark the active note explicitly, and importing into an empty main view puts it back in the main view; older exports without the marker still import.
- **Failed update checks retry next launch.** A launch update check now starts its 24-hour cooldown only after GitHub answers, so an offline or failed start tries again next time; a successful manual **Check for updates** also starts that cooldown instead of repeating on the next launch.
- **Undo after archive or delete keeps your latest text.** Pressing Undo while a pending save was still writing could race the write and restore the wrong content; Undo now waits for the save to finish.
- **Clear archive keeps its pending state.** Replacing or cancelling a clear cleanup no longer lets the older job wipe a newer pending clear or leave notes stuck hidden.
- **Oversized backup imports show the size limit.** Imported files are now capped by their actual UTF-8 byte size instead of character count, so a file beyond the limit reports the size-limit message rather than being read further first.
- **Background widget and notification refreshes finish reliably.** Edits made from the notification, widget or quick-settings tile now share one supervised refresh scope instead of untracked background work.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.4.0) · [Changes since v1.3.3](https://github.com/yungsamd17/singlenote/compare/v1.3.3...v1.4.0)

## [1.3.3] - 2026-12-25

### Changed

- **Widgets rebuilt on RemoteViews.** The home-screen widget now renders directly from the app instead of Glance, so it updates immediately instead of sticking on the loading layout, long scrolling notes no longer swallow taps, and resizing uses the widget's real size. Tap anywhere on the card — including over the note text — to run its action, while dragging still scrolls; appearance, per-widget settings, previews and backups are unchanged.
- **StrictMode in debug builds.** Debug builds now install a StrictMode harness at startup that logs main-thread disk and network work, slow calls and leaked resources, so jank and leaks surface in logcat while developing. Release builds are unchanged.
- **Instrumented archive tests.** The archive flow (write → archive → restore → delete → Undo) is now exercised end to end on an emulator in CI, so archive regressions surface before a release.
- **Faster first launch after install or update.** The app now ships a Baseline Profile, so ART precompiles the startup paths (editor, archive, settings) ahead of time instead of JIT-compiling them on the first run.
- **Repository cleanup.** Removed code comments that only restated the code or no longer matched it, merged duplicate test cases, and reconciled the documentation with the current app. No behavior change.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.3.3) · [Changes since v1.3.2](https://github.com/yungsamd17/singlenote/compare/v1.3.2...v1.3.3)

## [1.3.2] - 2026-12-18

### Fixed

- **Diagnostics buttons no longer break up in longer translations.** The hidden diagnostics dialog measures its two actions: **Update widgets** and **Test update** sit side by side only when both fit on one line, and stack full-width otherwise, so longer labels (such as Slovak at large text size) wrap between words instead of breaking mid-word into tall oval buttons.
- **Typography preview no longer clips its last line.** The Note preview card in Settings → Typography (and the onboarding widget preview) now has a minimum height that grows with the chosen text size and line spacing, instead of a fixed height that cut the sample text off.
- **Menus fit their language without taking over the screen.** The editor and archive more-menu widths follow the longest label in the current language and font scale (208dp minimum, capped at 280dp and three quarters of the screen width), so labels that are slightly longer — such as Slovak **Kopírovať poznámku** — stay on a single line instead of wrapping. Genuinely long labels wrap between words inside a normally sized menu instead of ballooning it across most of the screen, and the Russian backup label was shortened accordingly.
- **Archive menu matches the editor menu.** The archive overflow menu now uses the same design as the editor's: inset rounded rows with a 48dp minimum height, bodyLarge labels, trailing icons that dim with disabled items, and the same label-measured width.
- **Swiping the pinned notification away unpins it everywhere.** The pinned post is no longer marked ongoing, which on ROMs that honour the flag in the shade (such as ColorOS) made the swipe spring straight back and the unpin never fire. Lock-screen visibility and notification content are unchanged.
- **Snackbar spacing is the same in gesture and button navigation.** The navigation-bar inset was counted twice for the snackbar host — once by Scaffold and once by its own padding — so with button navigation the snackbar floated a navigation-bar height above the bottom buttons. The duplicate inset is gone, leaving the same small gap in both navigation modes.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.3.2) · [Changes since v1.3.1](https://github.com/yungsamd17/singlenote/compare/v1.3.1...v1.3.2)

## [1.3.1] - 2026-12-16

### Changed

- **Restore backup.** The full-backup restore row and its dialog are now titled **Restore backup** instead of **Restore from file**, and the row uses the same import icon as the dialog and the notes-only import. The Export notes only dialog likewise uses the upload icon from its row instead of the import icon.
- **Archive swipe exit.** Releasing a swiped archived card past its commit point now animates the card fully off screen and collapses its height — the notes below slide up following the shrink — before restore or delete actually happens and the Undo snackbar shows. Releasing short of the point still springs the card back. The Delete icon also moved to after the **Delete** label, so it is the first thing seen when swiping a card left.

### Fixed

- **Archive layout no longer jumps.** Deleting or restoring down to one note shrinks and fades the search bar out smoothly after the card exit finishes instead of shifting the whole screen (the bar stays while a query is typed or the field is focused), date section headers animate as sections appear or lose their last note, and the empty-archive message crossfades in once the list settles.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.3.1) · [Changes since v1.3.0](https://github.com/yungsamd17/singlenote/compare/v1.3.0...v1.3.1)

## [1.3.0] - 2026-12-15

### Added

- **Encrypted note storage.** The note database is now encrypted at rest with SQLCipher, and its random key is wrapped by a key held in Android Keystore, so a copied database file cannot be read. Existing notes migrate in place on the first launch after updating. Exported backups stay unencrypted files in the location you choose.
- **Last backup status on Backup & restore.** The screen now opens with a card showing when the last backup ran, whether it was manual or automatic, and a warning when scheduled backups are overdue.
- **Open link in the editor.** Selecting a link shows an **Open link** action in the system text-selection menu, next to Copy, Paste, Cut and Select all.
- **Skip the intro.** The first onboarding page has a **Skip** button left of Next; it closes the intro without the Back button's border.
- **Loading spinner for the changelog.** The changelog sheet shows a Material 3 spinner while the release notes fetch.
- **Archive search and preview.** With at least two archived notes, a pill search bar under the Archive title filters notes live as you type — case- and diacritic-insensitive, with matches highlighted — and date sorts group notes under **Today**, **Yesterday**, **This week** and **Earlier**. Cards are now compact previews with no buttons; tapping one opens a read-only sheet with the full note, its date at the end of the text, and Restore/Delete actions.
- **Swipe archived notes.** Swiping a card right restores it and left deletes it (with the usual Undo snackbar, no confirmation dialog). Travel is capped with a rubber-band resistance and a springy settle: light haptic ticks while sliding, and a heavier buzz the moment the card crosses the point where releasing acts. TalkBack users get the same two actions on the card itself.
- **Numbered lists in the editor.** Typing a number, dot and space followed by text and pressing Enter continues with the next number (`1. ` → `2. `, `9. ` → `10. `), keeping any leading spaces so numbered lists can nest inside bullet lists. Numbering waits until there is text after the marker, and bullet continuation also preserves leading indentation.

### Changed

- **Status bar icons in system theme.** Following the system theme could leave the status-bar icons white on a light background; they now follow the background the app actually paints, so they stay dark on light (and light on dark) in every theme mode.
- **The intro opens with the brand.** The splash logo now settles onto the first onboarding page as a large app mark above the Singlenote wordmark, the “One note. Nothing else.” tagline and a short welcome line, replacing the preview note card — over a fading splash backdrop, so the splash becomes the page in one motion; the feature rows and language card stay below. Later launches keep the fast path, with the logo only on the brief splash.
- **The splash fades into the editor.** On a normal launch the splash now fades out over the editor — the logo swelling very slightly as it goes — instead of cutting away. The first-launch onboarding handover, launches from the widget, tile, shortcuts, share sheet and notifications, and reduced-motion launches still switch instantly, with no extra wait.
- **Onboarding previews match the real thing.** All four pages now share one title style and order, the customize and done previews use the actual widget look (accent app name over the note text) instead of tilted mock cards — the customize preview stays one fixed size whatever font or text size is picked — and the pinned preview is remade exactly like the real notification, launcher icon, title and Open/New note/Edit pills included, in fixed type that ignores your note font. Pages keep a gap while swiping, option sections pin to the bottom, and the done page ends with a check in its title over the same preview card as the customize page.
- **Much faster launch.** The database key is unwrapped off the main thread, the first note query is warmed before the editor asks for it, the settings file is read once, and the active-note and archive queries use a new index. Getting to a ready editor now takes a fraction of the previous time.
- **Less work on every launch.** WorkManager starts only when the widget or backup schedule actually needs it, the launch update check runs at most once a day, and launcher shortcuts are republished only when their labels change.
- **Onboarding is a full screen.** The first-launch intro now opens as its own screen instead of a dialog over the editor, so the editor is never visible or tappable before it, and the intro appears with the first frame.
- **Onboarding uses the full screen.** The intro fills the screen with even spacing between its sections and the buttons pinned at the bottom, instead of leaving empty bands or stretching the gaps.
- **Onboarding previews share one settings read.** The four simultaneously composed intro pages no longer subscribe to the same preferences four times.
- **Backup and export filenames carry the date and time.** Manual backups are `singlenote-manual-…`, scheduled ones `singlenote-scheduled-…`, and notes exports `singlenote-notes-…`, so saving again no longer overwrites the previous file.
- **Notes-only exports include the active note.** JSON and plain-text exports start with the note on the main screen, then the archive. Importing a JSON export puts it back in the main view when it is empty; it never overwrites the note already there.
- **Clearer backup and restore messages.** Every action now reports what actually happened: a notes export no longer claims a backup was saved, and an import that only brings the active note back says so.
- **Launcher options in one place.** Appearance now groups the app icon with **Customize widget** and **Add widget to home screen** under one **App icon & widget** section, and the Settings hub summaries describe what each screen actually holds.
- **Line-spacing glyph.** The line-spacing row in Typography uses its own line-spacing icon instead of the text-size one.
- **General, not Personalization.** The first settings hub section is now called **General**.
- **Accent color on the row.** The Accent row in Appearance shows the selected accent as a color circle the size of a toggle, centered above the toggles below, with a ring in the off-toggle grey.
- **The changelog's Full Changelog link is one short label.** The long compare URL no longer sprawls across the changelog sheet or the update prompt; the label opens the same page.
- **Terms and Privacy screens.** Both now read as one card with accent-colored section headings and selectable, copyable text, and their links show just the domain and file name (`github.com/…/TERMS.md`) so each fits on one line.
- **Editor more menu.** The menu is a tad smaller than before, with inset rounded press states that stop short of its edges and a divider between the note actions and Settings; the Share, Copy and Settings icons stay on the right.
- **Notifications grouped by purpose.** A new **Lock screen** section holds **Hide pinned notification** (renamed from **Hide note on lock screen**) and **Hide note until unlocked**, which is disabled while the whole notification is hidden on the lock screen, as well as when notifications are off. The **Note notification** section keeps the pinned-notification and title options.
- **Shorter license links.** The links at the bottom of the License screen now show `github.com/…/LICENSE` and `github.com/…/THIRD_PARTY_LICENSES.md`, matching the compact labels on the Terms and Privacy screens.

### Fixed

- **Long settings descriptions wrap.** The Settings → Language **Translate this app** description now shows its full text over multiple lines instead of truncating with an ellipsis.
- **The note preview ends with … when it overflows.** On the customization page, the sample note now shows an ellipsis when Large text makes it longer than the preview fits, instead of cutting off mid-word.
- **A note could be lost when editing before it loaded.** If you typed, archived or deleted in the window before the stored note appeared, the empty editor could overwrite it. The editor now waits for the stored note before it becomes editable.
- **Plain-text notes export no longer gains a `.json` extension.** Text exports now use a plain-text save picker instead of the JSON one.
- **The toolbar follows the theme instantly.** Switching the theme no longer leaves the top bar on the old colors for a moment: every top bar now repaints in the same frame as the rest of the screen.
- **Widget customization opens in your theme.** The system widget configuration screen waits for the stored theme before it draws, so it no longer flashes the system theme (for example a dark toolbar over a light app) and then switches.
- **Crash when reopening the app from Recents after an update.** A task restored from Recents can hand over a splash view with no logo view, which crashed the splash fade-out. The exit is now best-effort: the fade runs without the logo swell, and a missing fade removes the splash straight away instead of stranding it.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.3.0) · [Changes since v1.2.0](https://github.com/yungsamd17/singlenote/compare/v1.2.0...v1.3.0)

## [1.2.0] - 2026-12-06

### Added

- **Report translation fixes.** Settings → Language has a toolbar button that opens a prefilled GitHub issue for the language in use, using its own translation issue template with fields for the current text and the suggested replacement.
- **In-app license browser.** About → License now lists Singlenote and every bundled library, icon set and font as tappable cards showing the version and license type. Each card opens the full license text bundled in the app — no browser or connection needed — with links to the project and its license. Apache texts are rewrapped for the screen and show each component's copyright years and holder instead of the template placeholders.
- **First-launch onboarding.** A four-page intro over the editor welcomes new users, previews the note look with live theme, accent, font and size controls, sets up pinned notifications and ends with a summary. It appears once after a fresh install; updates with an existing note or archive are skipped.
- **Edit from the notification.** Settings → Notifications has an **Edit action behavior** chooser: New note (the default), Add to note or Off. The pinned notification gains an **Edit** button with an inline reply field: type the text there and it edits the note in the background, without bringing the app to the foreground. New note archives the current note first (an empty note is replaced instead of archived); Add to note appends on a new line. It works from a cold start, not only when the app is open.
- **Hide note on lock screen.** A separate Notifications toggle hides the pinned notification completely while the lock screen is up, including its placeholder. It is off by default and independent of **Hide note until unlocked**.
- **Release dates in the changelog.** The changelog sheet now shows when the installed version was published, under its version heading.
- **Add widget from the app.** Settings → Appearance and the toolbar of the customize screen can open the system widget picker. Both ask for confirmation first; if a widget is already on the home screen, the dialog explains that the launcher must remove it first and clears its saved style so the next widget starts from the remembered look.
- **Word selection with a double tap.** Double-tapping a word in the editor selects the whole word. The cursor follows the top and bottom edges of the text box smoothly while its handle is dragged, and handles disappear as soon as glide-delete starts removing text.

### Changed

- **Onboarding language picker.** The first page now has a language card that opens a rounded, scrollable panel with the same choices as Settings → Language. The choice previews live but is applied only when the intro closes, so the first switch no longer restarts the onboarding; the final summary lists the chosen language. The summary's Font type tile uses the same glyph as the Typography screen, multi-sentence titles break at sentence boundaries when they wrap, and the headline underline now follows the rendered title width.
- **New update prompt.** A newer GitHub release now opens a card with the installed and available versions, the release date and the release notes in a scrollable panel. **Download update** opens the APK that matches this install (release or debug), **Release page** opens the release, and **Later** plus the renamed **Don’t show again** option work as before.
- **Swiping the pinned notification away unpins the note.** The notification no longer respawns after dismissal; its description now says so. The pinned channel is silent by default, so re-posting it makes no sound.
- **Share sheet choices.** Sharing text into Singlenote now opens a bottom sheet with **Replace my note**, **Add to the end** and **Cancel**, instead of silently creating a new note. Sharing text *from* Singlenote no longer offers our own **Save as note** target in the chooser.
- **Widget size and taps.** New widgets start at 3×2 cells instead of 2×1. A single press anywhere on the widget now performs the chosen action on the first tap, without a highlight step on the note text.
- **Archive timestamp placement.** "Edited/Archived X minutes ago" moved below the note and uses a font smaller than the smallest note text option.
- **Shorter backup card descriptions.** Create backup and Restore from file now say what the dialogs do in one line. The dialogs themselves have their own, more detailed two-line descriptions. Scheduled backup now says that a folder must be chosen before it can be turned on.
- **Widget customization screens match.** The system configuration screen — used when adding a widget or editing one from the home screen — now has the same **Customize widget** top bar and **Widget preview** section as the in-app screen, with no extra buttons. Both previews show a first-frame placeholder instead of a blank box while Glance renders the live one.
- **Clearer widget labels.** The Appearance section is now just **Widget**, and the customization screen title matches its **Customize widget** row. The old Add widget card was removed from the body of that screen; the toolbar button replaces it.
- **Reordered Notifications cards.** **Hide note on lock screen** now sits directly under **Show notifications**, ahead of **Hide note until unlocked**, so the two lock-screen switches are next to each other.

### Fixed

- **Typing at the character limit no longer steals the last character.** Inserting text in the middle of a full note is now rejected outright; only deletions and same-length replacements are allowed at the cap.
- **Text selection and double-tap word selection work again.** The selection hand-off no longer races the text field's own tap handling, and Gboard's glide-delete hides the handles on the first deletion.
- **A note edited from the notification now shows up in the app.** With **Add to note**, the reply was written to the note but the editor kept showing the old text when the app was sitting in the background; reopening it from recents brought back the stale version. The editor now follows the stored note, and keystrokes that were not saved yet are kept and carried along with the outside edit.
- **The keyboard keeps its word suggestions while typing.** The editor no longer cancels Gboard's composing region while you type, so the suggestion strip stays useful instead of turning into a number row or a bare word strip. A note edited from the notification while the app is open no longer disturbs the keyboard either: the caret stays where you left it and a half-typed word survives.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.2.0) · [Changes since v1.1.0](https://github.com/yungsamd17/singlenote/compare/v1.1.0...v1.2.0)

## [1.1.0] - 2026-11-27

### Added

- **Launcher shortcuts.** Long-press the app icon for **New note**, **Archive** and **Settings**. New note archives the note on screen (never deletes it) and puts the cursor in an empty editor, so the Undo bar still offers it back.
- **Plain-text archive import.** The archive already exports a readable `.txt` backup; it can now be imported back. Text notes get the current time as their archive time; JSON still keeps the original timestamps.
- **Duplicate imports are skipped.** Importing the same backup again no longer appends the notes twice: existing notes are matched by content and creation time (by content alone for text backups), and the snackbar tells you how many were added and how many were skipped.
- **Full app backup and restore.** Settings → Backup & restore can save the active note, archive, app settings, widget styles and language to a versioned JSON file, and restore them with a Merge or Replace choice. Notes-only JSON/text export and import moved here from the archive menu, and the Privacy screen explains where backup files live.
- **Save as note from the share sheet.** Select text or a link anywhere and share it to Singlenote; it becomes a new note, with the current note archived first just like New note from the tile or notification.
- **Richer typography.** The app font now includes bundled Inter and Roboto Slab. Font type offers Default, Mono, Serif and **Use app font**, alongside three line spacings and a live **Note preview** card. Font changes refresh the widget right away, and the note font is used by the editor and archive too.
- **Widget customization in Settings.** Appearance now links to an in-app customization screen with a live widget preview, the same style options, an add-to-home-screen card and a save FAB that appears only after a change.
- **Diagnostics log clearing.** The hidden diagnostics dialog has a manual **Clear log** action and a tidier layout.

### Fixed

- **Archive launcher shortcut cold start.** Opening the archive no longer flashes "Nothing archived yet" while the notes load: a brief spinner takes its place until the first Room snapshot and the saved sort order are ready.

### Changed

- **Updates is grouped into two sections.** The launch check and manual check sit under **Update checks**; the Changelog row gets its own **Version history** section with an accent-colored heading.
- **Import and export moved out of the archive.** The archive more menu now links to Backup & restore, where all note and settings files are managed.
- **Settings and typography sections.** The settings hub is grouped into Personalization, Data & updates and About; Typography has App and Note sections around a live preview. The wordmark uses the system font so "Single" stays bold with every app font.
- **Privacy copy updated.** File backups and share-sheet imports are described as optional actions, separate from app permissions.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.1.0) · [Changes since v1.0.2](https://github.com/yungsamd17/singlenote/compare/v1.0.2...v1.1.0)

## [1.0.2] - 2026-11-25

### Fixed

- **The in-app privacy policy matches the app.** It now documents the foreground service and boot receiver that keep a pinned note accurate, and states that update checks can contact GitHub once at launch — on by default, switchable off in Settings → Updates — instead of only when release notes are opened. The correction ships in all 12 languages.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.0.2) · [Changes since v1.0.1](https://github.com/yungsamd17/singlenote/compare/v1.0.1...v1.0.2)

## [1.0.1] - 2026-11-25

A small stable update: better lock-screen privacy for the pinned note and
optional new-version prompts. The note core is unchanged.

### Added

- **New-version prompts.** With "Check for updates on launch" on (the default), Singlenote makes one quiet GitHub request at launch and, when a newer release exists, offers a dialog with **Later** and **Download** plus a "Don't show this dialog again" checkbox. The download button opens the release page, never a bare APK.
- **An Updates settings page.** Settings → Updates holds the launch-check toggle, a manual "Check for updates" action, and the release notes for the installed version. The changelog moved here from About, so About stays focused on app identity and legal links.

### Changed

- **"Hide note until unlocked" is now a lock-screen privacy switch.** The old "Show note on lock screen" row is inverted: with the new switch on, the pinned notification shows only "Unlock to read your note" while the device is locked, and your note appears after an explicit unlock. The default keeps the current behaviour — the note is visible on the lock screen until you turn the switch on.
- **The pinned notification follows the lock screen reliably.** Screen-off and unlock events re-post it right away, a generic public version prevents the note text from flashing onto the lock screen before concealment, and a foreground service keeps the live receiver working on ROMs that drop broadcasts. Opening the notification always lands on the note with a clean back stack.
- **"System" theme widgets follow day/night changes**, and widget text now picks light or dark ink by contrast against the effective background, so it stays readable over wallpapers and translucent cards.
- **The Settings hub is regrouped** around five sections in one card — appearance, typography, language, notifications and the new Updates page — with About in its own card. Rapid taps no longer stack duplicate screens.

### Fixed

- A locked or screen-off device no longer briefly shows the pinned note's content on the lock screen, including on HyperOS.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.0.1) · [Changes since v1.0.0](https://github.com/yungsamd17/singlenote/compare/v1.0.0...v1.0.1)

## [1.0.0] - 2026-11-13

The first stable release of Singlenote: one active note, an archive, a widget,
a quick-settings tile and an optional pinned notification — all offline.

### Added

- **Quick capture from the notification shade.** The pinned notification gained a "New note" action: tap it and Singlenote opens with an empty note and the cursor in it. A note that is already on screen is **archived**, never deleted, so nothing you wrote is thrown away — and the Undo bar still offers it back.
- **Archive search.** A search button in the archive opens a field that filters archived notes as you type, ignoring case and surrounding spaces, and tells you when nothing matches. Back closes the search before it leaves the archive. Exporting and clearing still apply to the whole archive, never only to the matches.
- **Four new languages.** Italiano, Nederlands, Português (Brasil) and Türkçe, each fully translated across the editor, settings, archive, widget setup, About, legal text and diagnostics. The Android 13+ per-app language picker lists them too.

### Changed

- **Built for Android 16.** The app now targets SDK 36, so it follows the current back-gesture and 16 KB page-size requirements on Android 16 while keeping the same behaviour on older versions.
- **The accent picker shows the colours.** Every accent option carries a round colour preview next to its name, so the palette can be picked by sight instead of by name. In monochrome mode the previews turn gray along with the rest of the app.
- **The language list is alphabetical.** The picker shows the device-language row first, then English, then the remaining languages in alphabetical order by their English name, so a language is easy to find.
- **The language rows read like a language list.** Each row now leads with the English name ("German"), shows the native name underneath ("Deutsch") and carries a round badge with the region code, the way other apps present their language pickers.
- **The selected language is marked in its badge.** The picked row swaps the region code for a check mark on a light accent tint, and the radio buttons on the right are gone.
- **Cleaner language names.** English is just "English" (the badge already carries the region), Brazilian Portuguese reads "Portuguese (Brazil)" and the Chinese translation reads "Chinese (Simplified)" — and Chinese moved to the end of the list, next to the other regional variants.
- **The Settings hub names the language you are reading.** With "Your device language" selected, the Language row reads "System (English)" — the language the phone actually uses, even one the app does not ship.
- **The quick actions keep your note pinned.** A pinned note stays pinned when you start a new one from the notification, the quick-settings tile or the widget: the new note takes over the notification instead of leaving you without one.
- **The archive search fades the notes back in.** Clearing or closing the search brings the notes back with an animation instead of popping them onto the screen.
- **The archive search button appears only when it helps.** With no archived note or just one, the search action is left out of the app bar; from two notes on, it shows up on its own.
- **The archive always starts at the top.** Opening the archive returns to the first note, and changing the sort, opening the search or clearing it jumps back to the first row instead of keeping an offset that belonged to the old list.
- **Clearing the archive search closes the keyboard.** The clear button in the search field empties the query and puts the keyboard away, so the list gets the screen back right away.

### Fixed

- Picking "Your device language" now sticks: switching from the device language to the same language in the app and back leaves the app following the device, instead of getting stuck on the old choice until you picked a third language.
- The archive no longer flashes in the wrong order when it opens: it paints the list once, already sorted by the order you chose, instead of showing the default order for a frame and animating every card into place.
- TalkBack improvements: status messages such as "Note archived" are announced, screen headings and the pinned-note button are described correctly, and small controls meet the 48 dp touch target.
- Widget settings are remembered: removing a widget and adding it again starts with the same theme, accent, sizes and tap action instead of the defaults.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v1.0.0) · [Changes since v0.5.1](https://github.com/yungsamd17/singlenote/compare/v0.5.1...v1.0.0)

## [0.5.1] - 2026-11-09

### Fixed

- The settings and About toolbars stay put while the page scrolls: they no longer collapse away, and the scroll no longer stutters or jumps.
- The "Your device language" row in the language picker is as tall as the other language rows.
- Language rows name the language instead of the country: "Polski — Polish", "Deutsch — German", and so on.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.5.1) · [Changes since v0.5.0](https://github.com/yungsamd17/singlenote/compare/v0.5.0...v0.5.1)

## [0.5.0] - 2026-11-07

### Added

- Six new languages — German, Spanish, French, Polish, Russian and Simplified Chinese — with a standard Android language picker and a per-app language entry.
- Monochrome mode turns every color into a shade of gray, overriding the accent and wallpaper colors while destructive actions and the character limit still read as warnings.
- Optional first line of the note as the pinned notification title; the body then starts at the second line instead of repeating it.
- Tooltips on every icon-only button, including the editor, archive, About and legal screens.
- The character-limit indicator now fades and scales in instead of popping over the text.
- The app-icon picker warns that changing the icon closes Singlenote.

### Changed

- Settings and About toolbar titles are centred like the note and archive screens, with content scrolling under an opaque bar.
- Motion is unified through shared durations: navigation, the Done/Pin swap, archive timestamps and the editor entrance.
- The archive now opens from the left and leaves the same way, matching its place beside the note.

### Fixed

- The editor's archive and delete buttons no longer sit on top of each other, so archiving is reachable again.
- The character-limit shake is drawn without re-laying out the screen, and its colors no longer snap.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.5.0) · [Changes since v0.4.6](https://github.com/yungsamd17/singlenote/compare/v0.4.6...v0.5.0)

## [0.4.6] - 2026-11-05

### Fixed

- Home-screen widget no longer stays stuck on the loading spinner. The widget is now rendered by the app itself instead of a background job that some phones never ran, so it fills in as soon as you add it — no app start needed.
- Widget style changes (theme, accent, size, opacity) now apply right away when you press "Update widget", instead of waiting for the next app start.
- Fixed a crash when adding a widget to the home screen, and when changing the app language.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.4.6) · [Changes since v0.4.5](https://github.com/yungsamd17/singlenote/compare/v0.4.5...v0.4.6)

## [0.4.5] - 2026-11-04

### Fixed

- Home-screen widget no longer stays stuck on the loading spinner. On some phones the app process was reclaimed before the widget could render, which left the widget loading forever; the widget session is now re-established when the app is opened (and after a reboot or app update), so a stuck widget recovers on its own.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.4.5) · [Changes since v0.4.4](https://github.com/yungsamd17/singlenote/compare/v0.4.4...v0.4.5)

## [0.4.4] - 2026-11-04

### Added

- Hidden diagnostics screen: tap the version line five times in About to copy build, device, widget and crash details, so a broken release install can be reported without a debugger.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.4.4) · [Changes since v0.4.3](https://github.com/yungsamd17/singlenote/compare/v0.4.3...v0.4.4)

## [0.4.3] - 2026-11-03

### Bug Fixes

- Stop the home screen widget from getting stuck on the loading spinner after the v0.4.2 widget rewrite.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.4.3) · [Changes since v0.4.2](https://github.com/yungsamd17/singlenote/compare/v0.4.2...v0.4.3)

## [0.4.2] - 2026-11-01

### Added

- Settings hub with Appearance, Typography, Language, Notifications, and About screens.
- Dynamic wallpaper colors on Android 12+, AMOLED dark mode, and preset or wallpaper-colored launcher icons.
- Bundled Google Sans Flex app font and a System, English, or Slovenčina language picker.
- Archive sorting by last change, archive date, or title, with saved sort order and relative timestamps.
- Archive JSON import and export, plus plain-text export; JSON preserves note content and timestamps.
- Undo for archive restore conflicts, returning both notes to their previous locations after Replace or Swap.
- A character-limit indicator after 500 characters, with feedback at the limit.
- A separate release workflow, contributor and translation guides, and local preview build instructions.

### Enhancements

- Long notes expand the editor to the available space and scroll inside the card; the caret is kept in view while editing.
- Settings, widget configuration, dialogs, archive cards, and snackbars use updated Material 3 styling.
- The widget supports scrolling long notes, configurable appearance and tap actions, and a placeholder in its configuration preview.
- The quick-settings tile opens the editor for a new note, archiving the current note first when present.
- The About changelog sheet opens fully, and the notification permission flow can direct users to Android settings.

### Bug Fixes

- Keep consecutive pending archive deletions hidden until the database confirms each deletion; Undo affects the latest deletion.
- Show a newly archived note as archived until it is edited after a restore; preserve its edit time across later restores and archives.
- Prevent settings pages that fit on screen from scrolling or collapsing their top bar.
- Align the editor and archive card margins and prevent archive text from being truncated.

### Miscellaneous

- Added schema migration, repository and ViewModel regression tests, and guidance for preview builds and release signing.

## [0.4.1] - 2026-09-23

### Enhancements

- Temporarily lock portrait orientation while landscape layout is being fixed.
- Polish About subtitles and disabled overflow-menu icons.

### Bug Fixes

- Copy notes as normal plain text instead of masked password text.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.4.1) · [Changes since v0.4.0](https://github.com/yungsamd17/singlenote/compare/v0.4.0...v0.4.1)

## [0.4.0] - 2026-09-20

### Added

- Material You wallpaper accent on Android 12+.
- Lock-screen notification content enabled by default, with a visibility setting.

### Bug Fixes

- Smooth keyboard dismissal and reopening, and retain Undo across screen switches.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.4.0)

## [0.3.4] - 2026-09-18

### Enhancements

- Introduced the sticky-note app icon, refreshed About header, release notes, legal pages, and copy confirmation.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.3.4)

## [0.3.3] - 2026-09-18

### Added

- About page, legal and project links, update checks, and in-app changelog.

### Enhancements

- Improved pinned notification behavior and launch theme handling.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.3.3)

## [0.3.2] - 2026-09-16

### Enhancements

- Updated pinned-notification title and actions, archive action contrast, and top-bar icons.
- Signed release builds with a dedicated release key.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.3.2)

## [0.3.1] - 2026-09-14

### Enhancements

- Added preset accent colors and improved editor keyboard transitions and archive actions.

### Bug Fixes

- Preserve notes saved with the small font when reopening the app.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.3.1)

## [0.3.0] - 2026-09-10

### Enhancements

- Reworked the editor and archive, adding restore conflict actions and bottom note controls.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.3.0)

## [0.2.6] - 2026-09-02

### Enhancements

- Redesigned the overflow menu and navigation transitions.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.2.6)

## [0.2.5] - 2026-08-24

### Miscellaneous

- Corrected the CI debug-keystore location.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.2.5)

## [0.2.4] - 2026-08-24

### Miscellaneous

- Configured a persistent CI debug keystore.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.2.4)

## [0.2.3] - 2026-08-24

### Miscellaneous

- Updated repository agent and commit conventions.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.2.3)

## [0.2.2] - 2026-08-24

### Miscellaneous

- Persisted the CI debug keystore for stable debug signatures.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.2.2)

## [0.2.1] - 2026-08-24

### Bug Fixes

- Centered the launcher icon glyph.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.2.1)

## [0.2.0] - 2026-08-24

[Release notes and comparison](https://github.com/yungsamd17/singlenote/releases/tag/v0.2.0)

## [0.1.0] - 2026-08-23

### Added

- First release: one active note, archive, widget, pinned notification, quick-settings tile, and appearance settings.

[Release notes](https://github.com/yungsamd17/singlenote/releases/tag/v0.1.0)
