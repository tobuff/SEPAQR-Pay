# Merge request for fdroiddata

Ready-to-paste text for the merge request that adds `metadata/com.sepaqr.pay.yml` to
<https://gitlab.com/fdroid/fdroiddata>. The recipe itself is `com.sepaqr.pay.yml` in this
folder; the walkthrough is in `PUBLISHING.md`, section 2.

## Title

```
New app: SEPAQR Pay
```

## Description

```markdown
Adds SEPAQR Pay, a small offline helper that turns account details, a payment purpose and
an amount into a SEPA QR code (GiroCode, EPC 069-12) that banking apps can scan.

- Application ID: `com.sepaqr.pay`
- License: GPL-3.0-or-later
- Source code: https://github.com/tobuff/SEPAQR-Pay
- Version: `1.0` (versionCode `1`), tag `v1.0`
- Category: Money
- Recipe: `metadata/com.sepaqr.pay.yml`

### What it does

The user keeps a list of accounts (name, holder, IBAN), a list of payment purposes and a
list of amounts. Picking one entry from each list produces a full-screen QR code; the same
screen lists the encoded fields so they can be checked before the scan. All three lists can
be reordered with a long press and drag. Everything is stored locally in
SharedPreferences and never leaves the device.

### Anti-features

None. The app has no network permission, no ads, no trackers, no analytics and no account.
The only dependencies besides AndroidX are ZXing (Apache-2.0); rendering the QR code is
done locally.

### Build

The recipe relies on F-Droid's default `assembleRelease` and only sets `gradle: - yes`, so
no `prebuild` or `build` steps are needed. `versionCode` and `versionName` live in
`app/build.gradle.kts`, which is what `UpdateCheckData` parses; `UpdateCheckMode: Tags`
together with `AutoUpdateMode: Version` picks up future tags automatically.

The repository contains no binaries: no APK, no keystore, no `local.properties`. Release
signing is optional and only active when a local `keystore.properties` exists, which is
ignored by git.

### Signing

The APK attached to the GitHub release is signed with the project's own key, F-Droid builds
and signs its own. The two are not interchangeable, so Android will not install one over
the other; the release notes say so as well.

### Store metadata

Title, short and full description, changelog and two phone screenshots are in
`fastlane/metadata/android/en-US/`.
```

## Answers to the usual review questions

| Question | Answer |
|----------|--------|
| Why no reproducible builds? | Not set up yet. The app is listed with F-Droid's own signing key, so reproducible builds are not required for the first inclusion. |
| Where is data stored? | `SharedPreferences` only, no files and no database. `android:allowBackup="true"` lets device backups include the entries. |
| Why minSdk 26? | The app is Compose-only; it saves enough code and test surface to support Android 8.0 and newer. |
| Are there tracking or ad SDKs? | No. The manifest requests no permissions at all. |
| Do the screenshots match the release? | Yes, they were taken from the `1.0` build. |
