# Release workflow

1. Merge reviewed changes through a pull request and wait for the latest main
   build to pass. Set `versionName` and increase `versionCode` in that PR.
   Move the applicable [unreleased changelog](../CHANGELOGS.md) entries to a dated
   version section and leave a new Unreleased heading for later work. Update the
   README roadmap line and the `docs/V1.0.0-PLAN.md` header to the version being
   shipped in the same PR, so version references never rot.
2. Tag the tested main commit with `vX.Y.Z` and push the tag. The separate
   **Release** workflow validates that the tag matches `versionName` and belongs
   to main, then builds, tests, lints, signs, and publishes both APKs.
3. Curate the generated release notes into user-facing sections and bullets.
   Include only changes to the app itself — what a user gets in the installed
   APK: features, fixes, UI and copy, translations, behavior, and device-facing
   compatibility. Drop repo-only work (docs, tests, refactors, CI, tooling,
   build chores), even when GitHub's generated list includes those PRs. The only
   exception is work that affects installs or running on a device, such as
   signing, target SDK, or minimum OS. Keep the APK attachments and a Full
   Changelog comparison link. Omit PR numbers and AI attribution.

To retry an existing tag, run **Release** manually and enter that tag. This does
not move tags or bump versions. Signing uses the existing `RELEASE_KEYSTORE_*`
and `RELEASE_KEY_*` repository secrets; missing signing fails the release.

The **Build** workflow still validates pushes to main and pull requests and
uploads `singlenote-debug-apk`. Release signing never falls back to the debug key.

The in-app update prompt links to the asset that matches the installed build:
release builds open `singlenote-vX.Y.Z-release.apk`, debug builds open
`singlenote-vX.Y.Z-debug.apk`. The browser performs the download; the release
page remains one tap away for provenance and the published hashes.

## Updating an installed release

The release APK uses the repository's release keystore and application ID
`com.yungsamd17.singlenote`. To update an existing installation, the new APK
must use the same signing certificate and a higher `versionCode`. The v0.4.1
workflow used the same release-secret names, but matching names alone do not prove
the secret values or certificates match. Compare the old and new release APKs
with `apksigner verify --print-certs` before publication if the key is uncertain.
Do not replace a lost release key with the debug key. The separate `.preview`
package uses a debug key and cannot update the regular release.
