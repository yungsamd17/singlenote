# Privacy Policy

Singlenote is offline-first and collects nothing.

## Data collected

None. No accounts, no analytics, no ads, no tracking identifiers.

## On your device

Your note, archive and settings stay in the app's private storage on your device. The note database is encrypted with a key held by Android Keystore, so a copied database file cannot be read; app settings remain unencrypted. Anyone using your unlocked device can still open the app and read the note. Android's automatic app backup remains disabled. Uninstalling the app removes its private data. Files you explicitly export are stored wherever you choose and remain there until you delete them. This includes full backups (notes, app settings, widget settings and language) created from Settings → Backup & restore.

If you enable **automatic backups** there, a full backup is written on your chosen schedule (daily, weekly or monthly) to a folder you pick with the system folder picker. The app keeps access to that folder through a persisted URI permission until you turn backups off, choose another folder or clear the app's data. Only the seven newest automatic backups are kept; manual exports are never removed. Scheduling uses WorkManager, a local job scheduler; no Google service is contacted. These files are unencrypted JSON and stay on your device or in the document provider you chose. No copy is sent anywhere.

## Copy and share

Copy puts plain text on the system clipboard; the system may show a preview, and it may linger in keyboard history. Share sends plain text to the app you choose. The system share sheet also offers **Save as note**: sharing text into Singlenote opens the app with a sheet where you can **Make new note** (your current note is archived first, never deleted, and you can Undo) or add the text to its end. The pinned notification always shows **New note** and **Edit** actions with an inline reply field. **Edit** adds the text you type to the note in the background without opening the app; **New note** opens the same inline input but starts a new note (your current note is archived first, never deleted, and a pinned note keeps its pin). There is no setting to turn these off. Nothing is uploaded. Backup and notes-only export write unencrypted JSON or plain-text files to the location you select through the Android document picker; no storage permission is requested. A document provider may store or synchronize those files according to its own settings. Importing a backup reads the file you pick and can replace the selected data on this device. See [ARCHIVE.md](ARCHIVE.md).

## Permissions

- **Notifications (optional):** only to pin your note so it stays visible and to deliver the optional inline Edit reply to a background receiver. Swiping the pinned notification away unpins the note; the app does not re-post it.
- **Foreground service (only while a note is pinned):** keeps the pinned notification and its lock/unlock updates alive on devices that stop background work. It only shows the pinned-note notification.
- **Boot receiver:** re-posts the pinned note after a restart.
- **Document picker (on demand):** backup and import use the system file picker, which grants access to the single file you choose. No storage permission is requested or held.
- **Folder picker (only for automatic backups):** choosing a folder grants a persisted URI permission so scheduled backups can write there without asking again. Turning backups off or picking another folder ends the app's use of the old one; no broad storage permission is requested.

The app never asks for location, camera or microphone access.

## File and share access

These are optional actions, not app permissions. Manual backups use the Android document picker, which opens only the file you choose. Automatic backups write to the folder you choose once, with the permission the system grants for that folder. Sharing text into Singlenote through the system share sheet needs no access to your files; the sheet lets you make the text a new note (your current note is archived first, never deleted, and you can Undo) or add the text to its end on this device.

## Network

Checking for updates contacts GitHub once at launch when **Check for updates on launch** is on (the default in Settings → Updates), and whenever you open the changelog or tap **Check for updates**. Turn launch checks off in Settings → Updates to stop the automatic request. No accounts, no analytics, no tracking; your note and settings are never sent anywhere.

## Contact

Questions: yungsamd@proton.me.

Full Privacy Policy: [github.com/yungsamd17/singlenote/blob/main/docs/PRIVACY.md](https://github.com/yungsamd17/singlenote/blob/main/docs/PRIVACY.md)
