# SEPAQR Pay

An Android app that turns your saved accounts, payment purposes and amounts into a
**SEPA QR code (GiroCode, EPC 069-12)** shown full screen, ready to be scanned by a
banking app.

Everything runs offline: no network access, no permissions. Accounts, purposes and
amounts are stored locally in the app's SharedPreferences.

## Features

- Saved accounts (account name, recipient name, IBAN), purposes per account and amounts
  per account, all stored on the device.
- IBAN validation with the Modulo-97 check digit; the field shows the IBAN in groups of
  four while the stored value stays unformatted.
- Long-press and drag to reorder accounts, purposes and amounts. The new order is saved
  immediately.
- Full-screen QR code at 100 % screen brightness, with the screen kept on.
- A summary of the encoded data (recipient, IBAN, purpose, amount) under the QR code.
- Info button on the accounts screen: short about text, the app version and links to the
  F-Droid and GitHub pages.
- Optional release signing through a local `keystore.properties` file.

## How it works

1. **Accounts** – list of saved accounts (account name on top, recipient and IBAN in
   grey), `Edit` and `Delete` per entry, `+` at the top. On first start it shows the grey
   hint “Add a new account to get started.”
2. **New/Edit account** – three fields: account name, recipient name, IBAN;
   `Cancel` / `Save`.
3. **Purposes** – payment purposes of the account, `Edit` / `Delete` per entry, `+` at the
   top. At the bottom the wide button `Enter custom purpose`.
4. **Purpose / Custom purpose** – multi-line text field with `Cancel`/`Save` or
   `Back`/`Next`. A custom purpose is not saved.
5. **Amounts** – saved amounts of the account, `Edit` / `Delete`, `+` at the top, at the
   bottom `Enter custom amount` (a custom amount is not saved).
6. **QR code** – GiroCode filling the screen on a white background, window brightness at
   100 %, screen stays on. Below it a summary of the encoded data and the button `Done`.

In all three lists the order can be changed: press and hold an entry, then drag it up or
down. The new order is saved immediately.

## Validation

- **IBAN**: structure and Modulo-97 check digit; spaces and lower case are normalised.
- **Recipient name**: required, max. 70 characters, no line breaks.
- **Account name**: required, max. 40 characters (display only, not part of the code).
- **Purpose**: required, max. 140 characters, single line (line breaks become spaces), no
  control characters or emoji. The EPC 069-12 character set is respected; umlauts and
  common punctuation such as `&` are allowed as well, because the payload is UTF-8.
- **Amount**: `12`, `12,50` or `12.50`, 0.01–999,999.99 EUR, at most two decimals.

## Building

Requirements: JDK 17 and the Android SDK (Android Studio or `ANDROID_HOME` set).

```bash
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew installDebug         # to a connected device or emulator
```

Or open the folder in Android Studio, run the Gradle sync and press **Run**.

Stack: Kotlin 2.0.21, AGP 8.7.2, Gradle 8.9, Compose BOM 2024.10.01, minSdk 26,
targetSdk/compileSdk 35, QR generation via `com.google.zxing:core`.

### Signed release build

`assembleRelease` builds an unsigned APK unless a `keystore.properties` file exists in the
project root:

```properties
storeFile=release.jks
storePassword=changeit
keyAlias=sepaqr
keyPassword=changeit
```

Copy `keystore.properties.example` and adjust the values. The keystore and the properties
file are ignored by git and must never be committed.

```bash
./gradlew assembleRelease      # app/build/outputs/apk/release/
```

Bump `versionCode` (and `versionName`) in `app/build.gradle.kts` for every release.

## Project layout

```
app/src/main/java/com/sepaqr/pay/
  MainActivity.kt            Activity + theme
  data/Models.kt             Account, Purpose, Amount
  data/AccountStore.kt       JSON persistence in SharedPreferences
  sepa/SepaQr.kt             EPC 069-12 payload, IBAN/amount/text validation
  qr/QrEncoder.kt            ZXing -> Bitmap
  ui/App.kt                  Navigation (accounts -> purposes -> amounts -> QR)
  ui/AccountsScreen.kt       account list
  ui/AccountFormScreen.kt    create/edit an account
  ui/PurposesScreen.kt       purpose list, purpose form, custom purpose
  ui/AmountsScreen.kt        amount list, amount form, custom amount
  ui/QrScreen.kt             full-screen QR at 100 % brightness, data summary
  ui/Common.kt               screen/form scaffolds, cards, dialogs, IBAN field
  ui/Info.kt                 about dialog with version and store links
  ui/Reorder.kt              reorder by long press (all lists)
  ui/Theme.kt                Material 3 colour scheme
fastlane/metadata/android/   store metadata used by F-Droid
logo.png                    source artwork for the launcher icon
fdroid/com.sepaqr.pay.yml    build recipe for the fdroiddata repository
```

## Publishing

GitHub and F-Droid setup, tagging and the store metadata are described in
[PUBLISHING.md](PUBLISHING.md).

## QR payload (EPC 069-12)

The QR content consists of LF-separated lines:

| # | Field | Content |
|---|-------|---------|
| 1 | Service tag | `BCD` |
| 2 | Version | `002` |
| 3 | Character set | `1` (UTF-8) |
| 4 | Function | `SCT` |
| 5 | BIC | empty – optional since 2016, banks resolve it from the IBAN |
| 6 | Recipient | max. 70 |
| 7 | IBAN | without spaces |
| 8 | Amount | `EUR12.50`, max. 12 characters |
| 9 | Purpose code | empty |
| 10 | Structured reference | empty |
| 11 | Remittance information | max. 140 |

Trailing empty fields are omitted, empty fields in between remain as an empty line. There
is no LF after the last filled field.

## License

GNU General Public License v3.0 or later – see [LICENSE](LICENSE).

## Disclaimer

The app only creates the code. Whether a bank accepts it and which data it takes over is
decided by the respective banking app. Always check amount and recipient in the banking
app before sending.
