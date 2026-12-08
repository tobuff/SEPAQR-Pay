# Publishing SEPAQR Pay

This document describes how the app is published on GitHub and F-Droid. All store texts
are in English and live in `fastlane/metadata/android/en-US/`.

## Already in the repository

| Path | Purpose |
|------|---------|
| `LICENSE` | GPL-3.0-or-later, required for F-Droid |
| `README.md` | project description for GitHub |
| `fastlane/metadata/android/en-US/` | title, short and full description, changelog, 512×512 icon |
| `fdroid/com.sepaqr.pay.yml` | build recipe to copy into `fdroiddata` |
| `.github/workflows/build.yml` | CI: builds the debug APK on every push and pull request |
| `.github/workflows/release.yml` | builds and attaches a signed APK for every `v*` tag |
| `keystore.properties.example` | template for local release signing |

The repository root is the `SEPAQR Pay` folder itself, i.e. `gradlew` sits next to
`settings.gradle.kts`.

## 1. GitHub

### Create the repository

1. Create an empty repository named `SEPAQR-Pay` on GitHub. Do not add a README, licence
   or `.gitignore` there.
2. Replace `YOUR_GITHUB_USERNAME` in `fdroid/com.sepaqr.pay.yml` and the placeholders in
   the links you want to add (`README.md` has none yet).

### Push

```bash
cd "SEPAQR Pay"
git remote add origin https://github.com/YOUR_GITHUB_USERNAME/SEPAQR-Pay.git
git push -u origin main
```

### Release signing secrets

The release workflow signs the APK only if these repository secrets exist
(*Settings → Secrets and variables → Actions*):

| Secret | Content |
|--------|---------|
| `KEYSTORE_BASE64` | `base64 -w0 release.jks` |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias |
| `KEY_PASSWORD` | key password |

Create the key once and keep it safe; Android only accepts updates that are signed with
the same key:

```bash
keytool -genkeypair -v -keystore release.jks -alias sepaqr \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.jks        # -> KEYSTORE_BASE64
```

Without those secrets the workflow still builds, but the APK is unsigned.

### Tag a release

```bash
git tag -a v1.0 -m "SEPAQR Pay 1.0"
git push origin v1.0
```

The `Release` workflow builds `assembleRelease` and attaches the APK to the GitHub
release. Bump `versionCode` and `versionName` in `app/build.gradle.kts` before tagging a
new version.

## 2. F-Droid

F-Droid does not accept uploads. It builds every app from source using a recipe in the
`fdroiddata` repository, so the app must be buildable from a clean checkout, must not
contain proprietary dependencies and must not have tracking or ads. SEPAQR Pay meets
these requirements: the only dependency besides AndroidX is ZXing (Apache-2.0), and the
app has no network permission.

### Submit

1. Fork <https://gitlab.com/fdroid/fdroiddata> on GitLab and create a branch.
2. Copy `fdroid/com.sepaqr.pay.yml` to `metadata/com.sepaqr.pay.yml` in the fork.
3. Fill in `YOUR_GITHUB_USERNAME`, `AuthorName`, `AuthorEmail` and set `Builds.commit` to
   the commit hash of the release (the tag `v1.0` is used by default). Tags are required:
   `UpdateCheckMode: Tags` and `AutoUpdateMode: Version` make F-Droid pick up new versions
   automatically.
4. Run the checks if you have the tools installed:
   `fdroid lint com.sepaqr.pay.yml` and `fdroid build --verbose com.sepaqr.pay.yml`.
5. Commit, push to your fork and open a merge request against `fdroiddata` that adds the
   file. The title is usually `New app: SEPAQR Pay`.
6. Answer the reviewer questions. The first review takes a few weeks; after the merge the
   app appears in the F-Droid repository with the next index update.

The recipe assumes a standard Gradle build (`assembleRelease` is F-Droid's default) and
`versionCode`/`versionName` in `app/build.gradle.kts`, which `UpdateCheckData` parses.

### Screenshots (optional)

Store screenshots can be added later as
`fastlane/metadata/android/en-US/images/phoneScreenshots/1.png`, `2.png`, … (JPEG or PNG,
portrait, at least 320 px wide). They are optional; F-Droid shows the app without them.

### Signing

F-Droid signs the app with its own key, so the F-Droid build and the APK from the GitHub
release have different signatures. Android will not install one over the other: users have
to uninstall the other version first, and app data stored in SharedPreferences is lost when
uninstalling. If you distribute APKs yourself *and* want F-Droid updates to install
seamlessly, use the same key and enable reproducible builds (see
<https://f-droid.org/docs/Reproducible_Builds/>).

## 3. Checklist for every release

1. Bump `versionCode` (always) and `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` with English notes.
3. Update the `Builds` entry in `fdroid/com.sepaqr.pay.yml` (`versionName`, `versionCode`,
   `commit`) and, once the app is in F-Droid, send a merge request with the new build
   entry – or let the automatic update mode create it.
4. Build and smoke-test: `./gradlew assembleDebug`.
5. Commit, tag `v<versionName>`, push the tag; the release workflow publishes the APK.

## Notes

- The applicationId is `com.sepaqr.pay`. Changing it makes Android treat the app as a new
  one, so saved entries are not carried over.
- `android:allowBackup="true"` lets device backups include the saved accounts.
- The debug build and a release build signed with a different key cannot replace each
  other in place.
