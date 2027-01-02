# Archive and backups

The archive holds notes moved out of the main editor. Open it from the editor's
archive button. Each card is a compact preview — a strong first line, up to
three lines of body, and its time — with no buttons of its own: swiping a card
right restores it or left deletes it. Travel is capped with a rubber-band
resistance, with haptic ticks while sliding and a heavier buzz the moment
the card crosses a side's commit point, which latches that side for the rest
of the gesture. Before that point the swipe is free: reversing across the
centre follows the finger smoothly into the opposite side, with the Restore
and Delete colors fading with the offset, instead of snapping back to
neutral; after the latch, swiping back past the threshold or through the
centre cancels for that gesture and can never arm the opposite action.
Releasing past the point (or flicking on that side) switches the label to
**Deleted**/**Restored** and finishes sliding the card off the row while
the full action-colored card holds its centered icon and label briefly;
then the row height collapses and fades away (the notes below close the gap
following the shrink) before restore or delete actually happens and the
Undo snackbar shows. Releasing short of the point springs the card back.
The action row is centred in the strip the swipe reveals, clipped to the card
shape, with the commit point measured to fit both its present and past-tense
labels so nothing clips at the threshold in any locale. As the card slides
away, the row moves into the centre of the full action-colored card for the
completion state. With system animations off, the completion exit snaps
directly instead of sliding and holding; once the Deleted/Restored state is
shown, the action still commits if the row leaves the screen mid-exit.
Undoing a delete brings the card back at its original place with a clean
fade and height expansion, without overlapping or ghosting the next note.
TalkBack users get the same two actions on the card itself, disabled while
the card is exiting.
Tapping a card opens a
read-only preview sheet with the full note, its date and time at the end of
the text, and pill Restore/Delete buttons in the primary and vibrant error
fills. With at least two archived notes a persistent pill
search bar sits under the title: it filters live (case- and
diacritic-insensitive, with matches highlighted), clearing it with the clear
button keeps focus and the keyboard open, closing the keyboard clears the
field's focus, and Back with the keyboard closed leaves the archive in one
press (clearing the query on the way out). The bar
stays while a query is typed or the field is focused even if the archive
drops to one note, and when it does leave it shrinks and fades out smoothly
(after a swipe's exit has finished) instead of shifting the list. The more
menu contains sorting, a link to Backup & restore, and Clear archive.
Notes-only import and export moved to Settings → Backup & restore.

## Timestamps and sorting

A note's first archive records its archive time and shows **Archived**. Editing
it after restoring it records an edit time; subsequent restores and archives do
not change that edit time unless the content changes. Cards normally show
**Edited** when an edit time exists and **Archived** otherwise. Relative labels
are refreshed when the screen resumes; older entries show a date.

**Sort notes** saves both the selected sort and order:

- **Last changed** (default) uses the edit time if present, otherwise the archive time.
- **Date archived** uses the archive time and always displays **Archived**.
- **Title** sorts the note text alphabetically; its header still uses the normal time.

Date sorts offer newest or oldest first; title offers A to Z or Z to A. Date
sorts group notes under **Today**, **Yesterday**, **This week** (the rest of
the last seven calendar days), and **Earlier**; title sort stays flat.
Section headers fade and slide smoothly as sections appear or lose their
last note, and the empty-archive message crossfades in once the list
settles. Opening
the archive or changing sort/order returns the list to the top. Phones stay in
portrait. On windows 600 dp and wider the archive is a list beside a read-only
preview of the selected note; phones keep the preview sheet.

Existing archived notes migrated from the previous database use their old
`updatedAt` as the best available archive time and have no recorded edit time.
An edit timestamp already present in a development-version database is retained;
the app cannot reliably reconstruct the note's earlier history.

## Restore and delete

If the main note is empty, Restore moves the selected note to the editor. When
there is an active note, choose **Cancel**, **Swap** (archive the current note),
or **Replace** (remove the current note); the dialog snippets both the current
and the archived note so the choice is made on content, not guesses. Replace
and Swap show an Undo snackbar on the main screen. Undo brings back the previous
main note and returns the incoming note to the archive, including edits made
during the Undo window.

Deleting a single note needs no confirmation: the card plays its Deleted
completion state, animates off screen and collapses away, the Undo snackbar
is the safety net (Clear archive still asks first). Delete
and Clear archive also offer a short Undo window. Pending archive deletions
are hidden while the app waits and the latest deletion can be undone; confirming
another deletion does not cancel an earlier one. Undoing brings the card back
at its original position with a clean re-entry fade/expansion. Undo is
temporary and in memory; it is not a backup or durable history.

## Export and import

Open Settings → Backup & restore and choose **Export notes only**:

- **JSON** exports the active note first, then the archived notes, in
  Singlenote's versioned format. Each entry includes the full content, first
  line as `title`, an explicit `active` flag on the note in the main view,
  creation/update times, and nullable edit/archive timestamps. Legacy files
  without the flag fall back to the first entry with no archive time. Use this
  format to import notes back into Singlenote.
- **Plain text** exports the active note first, then the archived notes, as
  contents separated by `---`. It does not contain timestamps or structured
  title metadata; on import those notes get the current time as their
  creation, update and archive time.

Use Android's document picker to choose where to save the file. **Import notes
only** accepts both Singlenote formats — JSON and plain text — and adds the notes
to the archive with new database IDs. It does not replace the current archive. A
JSON import also puts the active note back in the main view when it is empty; it
never overwrites the note already there. A plain-text import has no way to tell
the active note apart, so every block goes to the archive. Save a copy of any
important notes before testing import or delete behavior.

Both formats live in `util/ArchiveFile.kt` (`buildArchiveJson` /
`buildArchiveText` / `parseArchive`) and are covered by `ArchiveFileTest`. The
JSON format carries a `format` marker and a `version` number: a file from
another app, a malformed file or a newer archive version is rejected with the
"import failed" message instead of importing half the notes. Plain text has no
markers, so any non-JSON text file becomes one or more archived notes.

Before an import is written, notes already in the archive are skipped: JSON
notes match on content **and** creation time, text notes on content alone
(because a text backup has no timestamps). Duplicates within the imported file
are skipped too. The snackbar reports how many notes were added and how many
were skipped, so importing the same backup twice is now a no-op the second time.
An import that only brings the active note back says so instead of reporting
zero notes.

These notes-only exports hold notes only: the active note and the archive. They
do not include app settings, widgets, or notification preferences. For all of
those, use **Backup & restore** in Settings: it writes a versioned
`singlenote-manual-…` JSON file (scheduled runs write `singlenote-scheduled-…`)
with the categories you select (active note, archive, app settings, widget
styles, language) and **Restore backup** can restore them with a merge or replace choice. The file
picker also accepts the older notes-only archives described here. Export files
are readable, unencrypted files; keep them in a location you trust. The app does
not upload them for you.

See [BUILDING.md](BUILDING.md) for preview builds and device verification, and
[TODO.md](TODO.md) for open work.
