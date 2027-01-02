# Build, test and preview

## Requirements

Use JDK 17, Android SDK Platform 36, and the repository's Gradle wrapper. Build
Tools are selected by the Android Gradle Plugin (the current setup requests
Build Tools 36). Install missing packages and accept their licenses through
Android Studio's SDK Manager. Dependency downloads require network access on a
fresh checkout; installed app fonts and note storage work offline.

Set the SDK location with `ANDROID_HOME`, or put your own path in the ignored
root `local.properties` file:

```properties
sdk.dir=/absolute/path/to/Android/Sdk
```

Do not copy someone else's JDK/SDK path into the repository's Gradle settings.
The version catalog is `gradle/libs.versions.toml`; app IDs, SDK levels and version
numbers live in `app/build.gradle.kts`.

## Build and check

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew lintRelease
./gradlew koverVerifyDebug
```

On Windows use `gradlew.bat` for the equivalent tasks. The APK is
`app/build/outputs/apk/debug/app-debug.apk`. JVM tests cover ViewModels, repository
mutations, text/release helpers and scrolling calculations. The Room tests
(`MigrationTest`, `NoteDaoTest`) run on Robolectric, which needs a native SQLite
runtime: Linux arm64 hosts require Robolectric 4.18 or newer (the pinned
`4.18-beta-1` ships the aarch64 library). Lint reports are under
`app/build/reports/`. These checks complement device testing; they do not
prove the rendered UI or launcher behavior.

### Coverage

`koverVerifyDebug` measures the line coverage of the app's logic and fails
below **70 %**. The scope is set in `app/build.gradle.kts` and covers what a
JVM test can reach:

| Scope | Contents |
|---|---|
| `com.yungsamd17.singlenote.data.*` | Room entity/DAO, the repository, DataStore preferences |
| `com.yungsamd17.singlenote.util.*` | archive file I/O, language override, launcher icon, diagnostics, link/markdown parsing |
| `com.yungsamd17.singlenote.notify.*` | the pinned-notification rules |
| `ui.NoteViewModel`, `ui.ArchiveViewModel`, `ui.SettingsViewModel`, `ui.BackupViewModel` | the ViewModels |

Outside the scope, and therefore not measured: Compose UI and Android
components (activity, quick-settings tile, receivers, widget RemoteViews) —
those need a device or a rendering tree. Room's generated `_Impl`
classes are out too: the DAO tests already exercise them, so counting their
lines line by line would only measure generated code.

`:app:koverHtmlReport` writes the same numbers as a browsable report to
`app/build/reports/kover/html/`, `:app:koverXmlReport` as XML.

Room writes the exported schema to `app/schemas/` on every build. Commit the
changed JSON with the entity or migration that produced it — the file is the
baseline the migration tests and the next schema bump compare against.

### Build time

A cold CI build of the current tree spends about 200 s inside Gradle. The
breakdown is worth knowing before adding work to the pipeline:

| Step | Approx. time | Notes |
|---|---|---|
| Lint (release variant) | ~55 s | ~27 % of the build; the single most expensive step |
| KSP (Room) | ~26 s | `kspDebugKotlin`; the release variant runs its own KSP too |
| Unit tests | ~20 s | the whole JVM suite, see below |
| R8 / resource shrinking | ~10 s | release only |
| Everything else | ~90 s | resource merge, dexing, packaging, Kover |

What keeps it that way:

- **Lint runs once**, on the release variant. `lintDebug` analyses the same
  sources and misses the release-only Proguard checks, so it is not run in CI;
  `assembleRelease` still runs `lintVitalRelease` on top of `lintRelease`.
  Locally, `./gradlew lintDebug` is fine for a quicker loop.
- **The Gradle build cache is on** (`org.gradle.caching=true`) and the CI
  Gradle action keeps `~/.gradle/caches` between runs, so unchanged KSP,
  compilation, dexing and lint-analysis work is restored instead of repeated.
- **Configuration cache** is on; the wrapper, JDK and SDK steps take ~15 s.

The test count is not the cost driver: the JVM suite executes in ~20 s on
CI (about 0.1 s per test method). What costs time is compiling the test sources once and
starting a Robolectric sandbox per Android SDK level. The suite therefore keeps
two levels only: SDK 34 for everything that is not version-specific and SDK 30
for the pre-Android-13 language-override path. Every extra level means another
~150 MB `android-all` jar and another sandbox. Adding a focused test to an
existing class is nearly free; adding a new Robolectric class costs a few
seconds of sandbox setup.

A normal debug build uses `com.yungsamd17.singlenote`, the same application ID as
the release. Its debug signature may differ from an installed release signature.
Use a preview to test alongside your regular app.

## Run the CI checks locally

`scripts/ci-local-build.sh` runs the same task list as the Build workflow
(`clean assembleDebug assembleRelease testDebugUnitTest koverVerifyDebug lintRelease`):

```bash
scripts/ci-local-build.sh
```

It installs the missing SDK packages, creates the debug keystore the way the
workflow creates it, and signs the release build with a local test key. A
locally built release APK has a different signature than the published one, so
Android refuses to install it over the released app: uninstall the released app
first, which clears its data, or build a preview instead.

Single tasks work as well:

```bash
scripts/ci-local-build.sh assembleDebug
```

| Variable | Purpose |
|---|---|
| `ANDROID_HOME` | SDK location (default `~/.android-sdk`) |
| `GRADLE_HEAP` / `GRADLE_HEAP_SMALL` | Gradle daemon heap per stage |
| `CI_LOCAL_STAGED` | Run every task in its own Gradle invocation, so the heap is released between them (default on machines with less than 4 GB of RAM) |
| `CI_LOCAL_CPUS` | Pin the build to a few CPUs, for example `0,1` |
| `CI_LOCAL_CLEAN` | Run `clean` before the other tasks |
| `CI_LOCAL_LOG_DIR` | Where the per-stage logs are written |

On an ARM64 Linux host the script runs the x86-64-only build tools through
qemu-user with a small amd64 sysroot, and points AGP at the wrapped aapt2 with
`android.aapt2FromMavenOverride`.

## Build a separate preview

```bash
./gradlew -PpreviewBuild=true assembleDebug
```

| Property | Preview value |
|---|---|
| Application ID | `com.yungsamd17.singlenote.preview` |
| Launcher label | Singlenote Preview |
| Signing | Local debug key |
| APK path | `app/build/outputs/apk/debug/app-debug.apk` |
| Version | Current `versionName` / `versionCode`; no automatic bump |

The preview has separate notes, settings, permissions and widgets. It starts as a
fresh installation and does not import the release app's data. Each rebuild
writes to the same APK path, so copy/rename an APK before switching variants if
you need to keep both artifacts. Preview mode is a Gradle property; keep passing
it for every preview build or install command.

For judging real performance, build the release-like preview instead:

```bash
./gradlew -PpreviewBuild=true assemblePreview
```

It uses the same application ID and launcher label and is signed with the same
local debug key, but it is **not debuggable** and does not run R8: Compose runs
close to shipping speed while the code stays unshrunk. Its APK is written to
`app/build/outputs/apk/preview/app-preview.apk`.

With a compatible device/emulator and USB or wireless debugging:

```bash
./gradlew -PpreviewBuild=true installDebug
# or, for the release-like preview:
./gradlew -PpreviewBuild=true installPreview
```

Or copy the APK to the device's Downloads folder and tap it in Files. Android
may ask you to allow installation from that file manager. Builds from a
different local signing key may not update an existing preview. Keep your debug
key consistent; uninstalling a preview deletes its own notes and settings.

## Baseline Profile

The app ships a Baseline Profile so ART precompiles the startup paths on
install instead of JIT-compiling them on the first run. The committed profile
is `app/src/release/generated/baselineProfiles/baseline-prof.txt`;
`androidx.profileinstaller` installs it on the first launch after an install or
update. The generator is the `:baselineprofile` module
(`BaselineProfileGenerator`): it walks a cold launch into the editor, the
archive and settings.

Regenerate it on a device or emulator (it needs a running Android target, so it
does not run on the build machine), then commit the rewritten profile with the
change that affects startup:

```bash
./gradlew :app:generateBaselineProfile
```

The **Baseline Profile** workflow does the same in CI: dispatch it manually
(Actions → Baseline Profile → Run workflow) or open a PR that touches the
generator module, the app build files, the version catalog or the workflow.
Download the `baseline-profile` artifact and commit its `baseline-prof.txt`.
The generator builds the release-signed, non-minified variant, so the workflow
needs the release keystore secrets; fork PRs skip the emulator when those are
unavailable.

## Instrumented tests

The end-to-end Compose UI tests in `app/src/androidTest` drive the archive
flow (write → archive → restore → delete → Undo) and swipe-delete with Undo on
the real screens:

```bash
./gradlew connectedDebugAndroidTest
```

It needs a running device or emulator, so it does not run on the build machine.
The **Instrumented tests** workflow runs it in CI on an API 34 emulator for PRs
that touch the app or test sources, or when dispatched manually.

## Verify on a device

Check the editor with short and long notes, cursor movement, multiline paste,
keyboard resizing and quick keyboard reopen. Check archive restore/delete/undo, rapid consecutive deletions, full backup and notes-only JSON/text import/export, sorting,
the settings hub and every sub-screen, the locales you touched, large system text,
light/dark/AMOLED themes, dynamic colors on Android 12+, notification permission,
lock-screen privacy, tile behavior, and widget resizing/scrolling, including
tapping directly over long scrolling note text. Add a widget from the preview
app when verifying preview widget behavior.

A settings page that fits beneath the expanded top bar should stay still when
swiped. On a smaller viewport or with larger text, overflowing pages scroll under
the pinned bar — the bar never collapses. See [UI behavior](EDITOR-AND-SETTINGS.md).

## Troubleshooting

- **SDK location not found:** set a valid `ANDROID_HOME` or `sdk.dir`.
- **Missing platform/build tools or unaccepted licenses:** use SDK Manager to
  install the requested versions and accept licenses. Do not lower compileSdk to
  work around an incomplete local installation.
- **Wrong Java version:** point `JAVA_HOME` or Android Studio's Gradle JDK setting
  to JDK 17, then restart the Gradle daemon.
- **D8 Java heap exhaustion:** merging the full debug dependency set may exceed
  a small heap. This project defaults to 2 GB. Keep machine-only overrides in
  `~/.gradle/gradle.properties` or pass them on the command line. For a constrained
  machine, reducing worker concurrency can lower simultaneous memory use:

  ```bash
  ./gradlew -PpreviewBuild=true --max-workers=1 assembleDebug
  ```

- **ARM Linux build host:** official SDK executables may be x86-64. Use a
  supported local toolchain or an appropriate emulator/wrapper for those tools;
  an `android.aapt2FromMavenOverride` must point to an executable named `aapt2`.
  Keep host-specific wrappers and paths outside git. Do not distribute a
  manually assembled APK as if it had passed the normal Gradle build.
- **Signature/install conflict:** verify the application ID and signing key;
  use the preview package for side-by-side testing.
- **Launcher icon refresh:** aliases use packaged preset accents or the Android 12+ wallpaper accent.
  Changing the icon closes the app; reopen it from the launcher. Launcher cache
  refresh timing varies.

CI validates PRs and main with [Build](../.github/workflows/build.yml) and uploads
`singlenote-debug-apk` artifacts. Tag-based signing/publication is handled by
[Release](../.github/workflows/release.yml); see [RELEASES.md](RELEASES.md).
