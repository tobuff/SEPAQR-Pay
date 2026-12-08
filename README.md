# SEPAQR Pay

**Create SEPA payment QR codes – quickly, easily and offline.**

SEPAQR Pay lets you create QR codes for bank transfers that can be scanned with a banking app. Enter your payment details, display the QR code on your phone, and let someone scan it to make the transfer.

No typing out long IBANs. No mistakes when copying payment details. Just scan and pay.

## Features

- **Create payment QR codes** – Generate QR codes for SEPA bank transfers (GiroCode).
- **Save your bank accounts** – Store multiple accounts and switch between them whenever you need.
- **Save payment details** – Keep frequently used payment descriptions and amounts for quick access.
- **Flexible payments** – Use saved details or enter a custom amount and payment description for each transfer.
- **Easy to check** – The QR code displays a summary of the payment details, so you can verify them before someone scans it.
- **Full-screen display** – Show your QR code clearly on your phone, with maximum screen brightness and the screen kept awake.
- **Light and dark themes** – Choose the appearance that suits you.

| Accounts | QR code |
|:---:|:---:|
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="280" alt="List of saved accounts"> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="280" alt="Full-screen QR code with the payment summary"> |

## Simple to use

1. Add your bank account and enter your IBAN and account holder name.
2. Select an account and enter the payment amount and description.
3. Display the generated QR code.
4. The other person scans it with their banking app and confirms the transfer.

The QR code contains the payment details. The actual transfer is completed through the other person's banking app.

## Private by design

SEPAQR Pay works entirely offline.

- No registration or user account required.
- No login, API keys or access to banking services required.
- No internet connection required.
- No permissions required.
- Your saved accounts and payment details stay on your device.

SEPAQR Pay does not initiate bank transfers. It simply creates a QR code containing the payment information.

## Download

- **F-Droid:** Coming soon
- **GitHub:** [View the project and source code](https://github.com/tobuff/SEPAQR-Pay)

## Building from source

Requirements:
- JDK 17
- Android SDK

Clone the repository and build the app:

```bash
git clone https://github.com/tobuff/SEPAQR-Pay.git
cd SEPAQR-Pay
./gradlew assembleDebug
```

The APK can be found in:

```text
app/build/outputs/apk/debug/
```

## Technical details

- Language: Kotlin
- UI: Jetpack Compose
- Minimum Android version: Android 8.0 (API 26)
- QR code generation: ZXing
- Payment format: EPC069-12 (SEPA Credit Transfer)

## License

See [LICENSE](LICENSE) for license information.

## Disclaimer

SEPAQR Pay is an independent project and is not affiliated with any bank or payment service provider. Always check the displayed payment details before confirming a transfer.
