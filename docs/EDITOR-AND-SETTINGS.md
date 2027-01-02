# Editor, settings and widget behavior

## Note editor

The note card starts at the existing font-size-dependent minimum height and grows
with laid-out note content until it reaches the available screen space. Longer
content scrolls inside the card. Typing, pasting, moving the caret and keyboard /
font / viewport changes bring the active line into view with a small margin.
Manual scrolling remains available between edits; the viewport does not jump to
the end on every keystroke. Selection uses the legacy `BasicTextField` value
overload (`BasicTextField(TextFieldValue)`): double tap selects a word through
the field's public `SemanticsActions.SetSelection` action (native selection
handles and Copy/Paste toolbar); long press and handle drags select ranges;
dragging a cursor or selection handle near an edge scrolls smoothly; and
Gboard's glide-delete hides the drag handles. The caret-follow effect keeps a
collapsed caret in view but never moves the viewport on selection-range
changes, so dragging the start handle does not jump to the end of the
selection. The cursor/selection handles render in popups and are kept on top;
the framework itself recomputes `showCursorHandle`, which is not controllable
from app code. At the character limit insertions are rejected whole (typing in
the middle must not consume the last character); deletions and same-length
replacements still work. The character indicator appears after 500 characters;
it shows the remaining count at 20 or fewer, and gives visual and haptic
feedback at the limit.

The bottom action follows keyboard insets. Keyboard dismissal keeps the input
connection focused until the keyboard is fully closed and settled. A quick
reopen cancels pending focus clearing. Preserve the Done/Pinned fade timing when
changing layout; early focus clearing can change the keyboard layout mid-dismissal.
A keyboard that closes because the app was backgrounded must not end editing:
on return from Home or Recents, the closed-state observer waits through a resume
grace (ignoring stale pre-background open insets) until the keyboard has really
come back or the grace expires. The bottom bar stays on **Done** through that
same resume hold so returning never flashes the not-editing Pin Note/FAB bar;
Done and system Back still dismiss immediately.
The editor more menu shares its design with the archive menu (see Archive
below) and measures its width from the longest label in the current language
and font scale — 208dp minimum, capped at 280dp and three quarters of the
screen width — so slightly longer labels stay
on one line and only wrap past the maximum.

Pressing Enter on a list item continues the list on the next line:
`- item` inserts `- `, and `1. item` inserts the next number (`2. `).
Numbered continuation only triggers once the line has a number, dot, space
and some content after that space, so `1. ` on its own does not start an item
yet. Leading spaces are preserved for both bullets and numbers, letting a
numbered list nest inside a bullet list. The pure decision lives in
`listContinuationForNewline` in `util/Texts.kt`.

A selection-only change never schedules a save. The editor leaves the IME's
composing region alone (that cancels the composing region, and Gboard answers
it by dropping the word suggestions and falling back to a bare strip or its
number row); a rejected insertion re-asserts the previous value with its
composition intact. A paste from below the limit keeps only the fitting prefix.
An external change (the notification's inline reply, a restore, quick capture)
is written into the field without disturbing the keyboard: while the user is
typing, a note that only grew keeps the caret where they left it; a change that
lands while the app sits in the background moves the caret to the end of the
note instead, so the newest text is what they see when they come back to it.

## First launch

The first-launch intro is a four-page full screen, the navigation start
destination on a fresh install, not a dialog over the editor. Page 1 is the
brand intro: the splash logo settles into the accent-tinted brand mark, the
Singlenote wordmark, the “One note. Nothing else.” tagline and welcome body,
then the three highlights and a language card that opens a rounded, scrollable
language panel with the same choices as Settings; the choice is previewed
immediately and applied when the intro closes, so the first switch does not
restart it. Page 2 mirrors the appearance controls (theme, accent swatches,
AMOLED, note font and text size) with a live preview in the widget's own look
(accent brand title over the note text) at a 120dp minimum height that grows
with font size and line spacing so the sample text is never clipped; page 3 remakes the real
pinned notification (launcher icon, title, note text, Open/New note/Edit pill
actions, fixed type that ignores note font settings) and wires the notification
and lock-screen switches; page 4 shows the same widget-look card and summarizes
the chosen theme, accent, font, size and language. Every page opens with the same title block — large semibold, no
decoration, left-aligned on pages 2–4 and centered with the wordmark on
page 1 — followed by its preview, so the header order matches throughout.
Pages 2–4 pin that header block (title plus description) to the top of the
page area with each preview directly under it, and pin their option sections
(language card, customize controls, notification toggles under a
Notifications section label, done summary grid) to the bottom just above the
footer, so flipping between pages keeps header, preview and options in the
same places and adjacent pages keep a 24dp gap while swiping (page 1 keeps
its centered brand group, with the language card pinned at the bottom);
multi-sentence titles break at the sentence boundaries once they wrap. Only
the bottom dots indicate the step, with no top badge. Back, Next and Done sit
in a fixed footer (with Skip on the first page); the screen takes the tallest
page's height and a page scrolls vertically when it cannot fit. Every control
writes the same preferences as Settings, so the preview updates live.

The `onboarding_completed` flag lives in DataStore. The intro shows once on the
first plain launch after a fresh install, is skipped when the app was started from
a widget, tile, notification, share sheet or launcher shortcut, and is decided
with the first frame from the flag alone: an install that predates the intro and
already has notes sees it once, with Skip on the first page. There is no Settings
replay entry.

Portrait keeps the single 560 dp column. On a large screen in landscape the
intro widens and each page splits into two columns — brand and features on
the welcome page, header and preview beside the controls on the later pages —
with the dots and Skip/Next still pinned in the footer. Each column scrolls
when the height is short.

## Large screens

Windows 600 dp and wider keep the same screens and actions as phones. The
editor, settings forms, backup, about, legal and license pages sit in a
centered column no wider than 720 dp so lines stay readable. The archive
shows the list beside a preview of the selected note. From 840 dp, Settings
keeps the hub on the left and the open section on the right. Compact windows
keep the phone layouts. Dialogs stay at their Material width; bottom sheets
cap at 640 dp.

## Settings layout and scrolling

The hub is grouped into General (Appearance, Typography, Language, Notifications), Data & updates (Backup & restore, then Updates) and About (About app, last). Each
page uses a large top bar. A page whose complete content fits below the bar does
not scroll. Overflowing pages scroll under the pinned bar, which never collapses
or hides; increasing the viewport enough to fit the page leaves the bar unchanged.
This applies to the hub and all settings sub-screens, including About.

Groups use 2 dp gaps and segmented cards with 28 dp outer corners and 4 dp connecting corners, with surface container cards on a surface background. Main and archived note
cards use the same 28 dp radius as the 56 dp editor action buttons. Category headers use the primary color.
Switch cards toggle across their full row; disabled controls are dimmed and inert.

## Settings areas

| Page | Controls and behavior |
|---|---|
| Appearance | Existing theme/accent choices, wallpaper colors on Android 12+, pure-black dark background, and one **App icon & widget** section: the launcher icon (default or accent, plus the wallpaper color on Android 12+), a **Customize widget** row and an **Add widget to home screen** row (dashboard-customize icon). The customize screen, titled **Customize widget**, shows the widget preview, the same style rows and a save FAB only when the style is dirty. Changing the note or app font refreshes widgets immediately |
| Typography | App font (system, Google Sans Flex, Inter, Roboto Slab); font type (default/mono/serif/use app font), text size and line spacing in one Note section; then a separate Note preview section with its own card. The preview card has a 140dp minimum height and grows with the chosen text size and line spacing (and with wrapped sample text in longer languages), so the last line is never clipped. The chosen note font is used by the editor, archive and widget |
| Language | Translation contribution link; System plus English, then the rest alphabetically by their English name (Čeština, Nederlands, Français, Deutsch, Italiano, Polski, Português (Brasil), Русский, Slovenčina, Español, Türkçe) with Chinese (Simplified) last, each row with a round region badge, the English name on top of the native one and a check mark in a light accent tint in the badge of the selected row. The hub row names the language in use: "System (English)" while the app follows the device, the language name when one is picked explicitly. Picking "Your device language" always takes effect, even when the device already runs that language |
| Notifications | Pinned notification and lock-screen content; lock-screen switches are disabled when notifications are off. A **Note notification** section holds **Pinned notification** and **Notification title**, followed by a **Lock screen** section holding **Hide pinned notification** and **Hide note until unlocked**. **Pinned notification** describes that swiping the notification away unpins the note (it does not respawn), and the channel is silent. **Hide pinned notification** (off by default) hides the whole notification on the lock screen; **Hide note until unlocked** hides the content behind a placeholder and is disabled while **Hide pinned notification** is on, as well as when notifications are off. The notification carries **Open**, **New note** and **Edit** with an inline reply field. Both replies are handled by a background receiver without opening the app: **Edit** appends the typed text to the note on a new line, and **New note** starts a fresh note (archiving the note on screen when it has content, replacing an empty one) while a pinned note keeps its pin. Quick capture archives the note on screen (never deletes it) and opens an empty editor with the cursor in it. A pinned note stays pinned: the new note takes over the notification |
| Backup & restore | A Last backup card shows the newest run, whether it was manual or automatic, and warns when scheduled backups are overdue. Toggles for what to include (active note, archive, app settings, widget settings) and what to restore; create a timestamped `singlenote-manual-…` JSON file through the document picker (scheduled ones are `singlenote-scheduled-…`); the **Restore backup** row and its dialog, which share the title, restore with a Merge/Replace choice; notes-only JSON/text export (`singlenote-notes-…`, active note first) and import retained for compatibility. Each action's dialog carries a longer description than its one-line card. Scheduled backup stays off with a "choose a folder" hint until a destination folder is picked. Import files are size-capped and notes are deduplicated before writing. The Privacy screen carries the matching file-storage notice |
| About | Accent brand/version/update card, app description, legal links (Terms, Privacy, License) and project/support links (source, issue, email) |

The License screen lists Singlenote first, then Libraries, Icons and Fonts as
segmented cards. Each card names the version and license type and opens a detail
page with the full text bundled in the app, plus Project source and License
links. At the bottom, the full-license and third-party-notice links use short
labels like `github.com/…/LICENSE` and `github.com/…/THIRD_PARTY_LICENSES.md`
so they fit on one line, matching the Terms and Privacy screens. Apache texts
are rewrapped for the screen, and their Appendix copyright line shows the
component's own years and holder instead of the template placeholders. MIT and
the font licenses are shown as bundled.

Dynamic colors disable manual accent selection while active. Turning them off
preserves the saved accent. AMOLED affects dark mode. The accent picker contains
only preset colors, each with a round color preview next to its name (grayed
along with the app in monochrome mode); Dynamic colors is the single
wallpaper-color control. Legacy app Material You selections enable that toggle
unless an explicit choice was already saved. Launcher aliases can follow a preset accent or the Android 12+ wallpaper accent.
A changed alias closes the app; reopen it from the launcher. Launcher caching can
delay updates.
Themed monochrome icons are controlled by Android/the launcher.

## Archive

Archive cards show a compact preview; tapping one opens a read-only sheet with
the complete note, date and time. Swipe a card right to restore it or left to
delete it — see [ARCHIVE.md](ARCHIVE.md) for the gesture, completion and Undo
behavior. Archive and settings lists leave 32 dp after their final item. Restore conflicts offer **Cancel**,
**Swap**, then **Replace**, in that order; the actions wrap on narrow/large-text
screens. Replace and Swap return to main with an Undo snackbar. Undo restores the
previous active note and returns the incoming note to the archive, retaining any
edits made to it during the undo window. Replace recovery retains the old note's
ID and timestamps; a stale Undo cannot overwrite a newer active note.

Archive cards show relative archive or edit times and support persisted sort
choices. The search filters the cards as you type; clearing or closing it fades
the filtered-out cards back in instead of popping them onto the screen. The more
menu links to Backup & restore, where notes-only JSON/text import and export live;
the format is described in [ARCHIVE.md](ARCHIVE.md). The menu uses the same
design and label-measured width as the editor more menu: inset rounded rows,
bodyLarge labels and trailing icons that dim with disabled items, growing from
208dp up to a cap of 280dp and three quarters of the screen width, so labels
fit on one line in the current language while genuinely long ones wrap
between words in a normally sized menu.

App snackbars use rounded pill styling and a slightly lighter tonal action
button. Undo is offered for reversible note operations. The About update snackbar
uses the same styling and keeps its Download action. Snackbar placement counts
the bottom window inset exactly once (Scaffold's own placement): the editor
snackbar sits a small fixed gap above the 88dp bottom bar, and screens without
one sit a small gap above the navigation bar, in both gesture and button
navigation — the host modifiers must not add `navigationBarsPadding()` again.

## Widget

Widget appearance controls share the segmented card style. Each widget has its
own saved theme/accent, note/title sizes (note default 22, title default 16), title visibility, opacity and tap action.
The settings of the last widget are remembered as well, so removing a widget and
adding it again starts with the same settings instead of the defaults. A full
backup includes widget styles; restoring them writes the remembered settings to
the widgets currently on the home screen.

Long widget notes scroll inside the card with no visible scroll indicator; a
note that clearly fits is rendered without a scrollable list so the whole card
is one tap target. Widget size is resolved orientation-aware (portrait
MIN_WIDTH/MAX_HEIGHT, landscape MAX_WIDTH/MIN_HEIGHT, `OPTION_APPWIDGET_SIZES`
on Android 12+ — whose `android.util.SizeF` elements are already in dips — then
the provider minimum, then defaults); diagnostics log the resolved size,
viewport and chosen branch. Pixels are computed from
`context.resources.displayMetrics`. Short notes render as static TextViews
under a single clickable card root (with press feedback over the whole card);
long notes use a single-row ListView served by `SinglenoteWidgetService`, where
the note TextView and row root both carry a fill-in tap target (a drag scrolls
and a tap opens through the collection's pending-intent template). Tap anywhere
on the card, including blank space or over the note text, to run its selected
action. The customization screen opens with a **Widget preview** section that
renders the same RemoteViews look the home screen uses, so placeholder text is
visible without a widget host. The system widget configuration screen — shown
when adding a widget or editing one from the home screen — uses the same title,
top bar and preview section, but no back or add actions; its bottom button
finishes the system flow. Size, title-size and opacity sliders update the
preview live inside their dialog, whose only confirm button just closes it; no
choice is persisted until the screen's save FAB (or the configuration screen's
confirm button) runs. Cancelling the configuration screen therefore leaves the
remembered style untouched, and rotation keeps the edits in progress. Both
screens build their preview synchronously so the area is never blank. Legacy per-widget Material You choices now follow the app.
New widgets start at 3×2 cells; Android launchers still control final widget
dimensions, so resize the widget in the launcher to display more content at
once. A single press anywhere on the widget runs its action on the first tap.

The system widget picker is opened from two places: the Add widget row in
Settings → Appearance and the dashboard-customize button in the customize
screen's top bar. Both ask for confirmation first. When a widget is already on
the home screen, the dialog explains that the launcher must remove it first and
clears its saved style on confirm; cancelling leaves everything untouched.
Either way the shared public pin request runs, so a new widget inherits the
remembered style.

## UI verification checklist

Check short/long notes, middle/end typing, cursor movement, multiline paste,
keyboard resize/dismiss/reopen, and manual scrolling. Test settings on a tall
screen where the page fits and a smaller/large-text viewport where it overflows.
Resize/reopen after scrolling to confirm the bar stays pinned. Inspect each locale
you touched and light/dark/AMOLED colors. For locale changes, verify the current
note survives and the themed snapshot fades cleanly. For widget scrolling and
launcher icon switching, test on an actual launcher.

Build/install commands are in [BUILDING.md](BUILDING.md). Contributor review
requirements are in [CONTRIBUTING.md](../CONTRIBUTING.md).
