<div align="center">

<img src="docs/icon.png" width="128" alt="Singlenote app icon">

# **Single**note

**Focus on one note at a time.**

A minimalist, offline-first Android note app: write a single active note and keep it
visible everywhere — home screen widget, pinned notification, and quick settings tile.

[![Build](https://img.shields.io/github/actions/workflow/status/yungsamd17/singlenote/build.yml?style=for-the-badge&label=Build&color=11131A)](https://github.com/yungsamd17/singlenote/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/yungsamd17/singlenote?style=for-the-badge&logo=github&color=11131A)](https://github.com/yungsamd17/singlenote/releases/latest)
[![License](https://img.shields.io/badge/License-MIT-11131A?style=for-the-badge)](LICENSE)
[![Android](https://img.shields.io/badge/Android-10+-11131A?style=for-the-badge&logo=android&logoColor=3DDC84)](https://www.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-11131A?style=for-the-badge&logo=kotlin&logoColor=7F52FF)](https://kotlinlang.org)

[Download](https://github.com/yungsamd17/singlenote/releases/latest) · [Docs](docs/README.md) · [Report a bug](https://github.com/yungsamd17/singlenote/issues) · [Request a feature](https://github.com/yungsamd17/singlenote/issues)

</div>

## Features

See the [changelog](CHANGELOGS.md) for release history and pending changes.

- **Notes & archive** — one autosaved note, plus an archive to restore, delete and sort older ones
- **Quick access** — widget (3×2 by default), pinned notification with an optional inline Edit reply (edits the note without opening the app), quick-settings tile and launcher shortcuts for a new note, the archive and settings
- **Backup & restore** — full local backups and notes-only export/import, with optional scheduled copies to a folder you pick
- **Share & copy** — copy or share from the top bar; shared text or links open a sheet to replace your note or add to its end
- **Personalization** — themes, accents, dynamic colors, AMOLED/monochrome, app and note fonts, spacing and text sizes
- **First-launch intro** — a short four-page tour with a live note preview, theme, accent, font and size controls, and pinned-notification setup; it appears once after a fresh install
- **Widgets** — live preview and adjustable style, size, text and tap action when adding or long-pressing a widget
- **Updates & languages** — release notes, update checks and 12 languages that follow the system; pick one in Settings → Language
- **Privacy first** — offline, no accounts, analytics or tracking. Notes are encrypted on your device; backups you export stay unencrypted where you save them. Notifications and a foreground service keep the pinned note accurate, and the only network use is update checks. No storage permission.

## Screenshots

<p align="center">
  <img src="docs/showcase/hero.png" alt="Singlenote: one note in the editor, on the home screen and on the lock screen" width="100%">
</p>

<p align="center">
  <img src="docs/showcase/features.png" alt="Singlenote archive, appearance, language and privacy screens" width="100%">
</p>

<p align="center">
  <img src="docs/showcase/notification.png" alt="The pinned note on the lock screen and in the notification shade" width="100%">
</p>

## Download

Grab the latest APK from [Releases](https://github.com/yungsamd17/singlenote/releases/latest):

| Requirement | Detail |
|---|---|
| **OS** | Android 10 (API 29) or newer |
| **APK** | `singlenote-vX.Y.Z-release.apk` recommended — debug build also available |

## Roadmap

The current stable release is `v1.3.3`, recorded in [`CHANGELOGS.md`](CHANGELOGS.md). All open work — outside-scrutiny follow-ups, device QA and tablet/foldable layouts — lives in one place: [`docs/TODO.md`](docs/TODO.md). Portrait stays locked on phones; Android 16 ignores the lock on screens 600 dp and wider, so large-screen layouts are tracked there. Full backup/restore, including scheduled copies to a folder you choose, is in Settings → Backup & restore.

## Build

Requires JDK 17 and the Android SDK (API 36). Open the project in Android Studio, or:

```sh
./gradlew assembleDebug
```

To install a separate debug preview alongside the release, build with
`./gradlew -PpreviewBuild=true assembleDebug`. It uses the package
`com.yungsamd17.singlenote.preview` and the launcher name **Singlenote Preview**.
For a release-like preview that is much faster but still unshrunk (no R8), use
`./gradlew -PpreviewBuild=true assemblePreview`.

CI builds and tests every push to `main`; tagged releases (`v*`) automatically publish
installable APKs to [Releases](https://github.com/yungsamd17/singlenote/releases).

## Tech

| Area | Stack |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose (Material 3) |
| Storage | Room (active note + archive) |
| Settings | DataStore Preferences; app language via Android per-app locales (13+) or SharedPreferences (10–12) |
| Widget | RemoteViews (AppWidget) |
| Navigation | Navigation Compose |
| Async | Kotlin Coroutines |
| SDK / JVM | minSdk 29 · target/compile SDK 36 · JVM 17 |

## Settings and behavior

Settings is grouped into General (Appearance, Typography, Language,
Notifications), Data & updates (Backup & restore, Updates) and About. Google Sans Flex is bundled for offline use under the SIL OFL 1.1.
Dynamic colors require Android 12 or later. Launcher icons can use the default,
the selected preset accent, or a wallpaper-derived color on Android 12+. Changing
the selected icon closes the app; reopen it from the launcher. Icon refresh timing
depends on the launcher, which also controls themed monochrome icons.

Long notes expand the editor within the available screen and scroll inside it.
The widget scrolls long notes and a tap anywhere on the card runs its selected
action; its outer size is controlled by the launcher and can be resized
manually.

See [translation instructions](docs/TRANSLATE-APP.md) and the
[release workflow](docs/RELEASES.md).

## Documentation

Find setup, contribution, translation, archive, release, and project guides in
the [documentation index](docs/README.md). README imagery, the social preview,
and the Play Store assets live in [`docs/showcase`](docs/showcase/README.md).

## Credits

Inspired by [Mononote](https://www.digitalminimalist.com/apps/mononote), rebuilt from
scratch for Android by [yungsamd17](https://github.com/yungsamd17).

- Launcher glyph: [Bootstrap Icons](https://icons.getbootstrap.com) (`sticky-fill`, MIT),
  composed with [s17 Labs Icon Maker](https://s17labs.github.io/tools/icon-maker)
- Settings and action glyphs, including `license` and `format_paint`: [Material Symbols](https://fonts.google.com/icons)
  by Google (Apache License 2.0)

## License

[MIT License](LICENSE) · [Third-party notices](THIRD_PARTY_LICENSES)

Every bundled library, icon set and font is listed in the app under
**About → License**, with its full license text available offline.
