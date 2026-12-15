# Loyalty Cards

An offline-first Android wallet for loyalty cards. Licensed under **GPL-2.0-or-later**.

## Features

- First-launch language selection: Hungarian, Romanian, or English; change it later in Settings.
- Add a card by scanning a physical barcode or entering the card code manually.
- No screenshot or OCR import flow. For Klarna, enter the loyalty-card number/code shown in Klarna; the app generates a barcode for checkout.
- Romanian retailer suggestions covering supermarkets, convenience stores, fuel, pharmacies, DIY, fashion, electronics, and food.
- Bundled retailer logos where available. Add a logo image from the phone for any other retailer.
- Card name only (no separate brand field), editable card colours, and horizontal colour picker.
- Light/dark mode, sorting by name or usage, card open-count tracking.
- Private local storage and ZIP backup/restore, including custom logos.

## Klarna card-code entry

Open a card in Klarna and use its displayed loyalty-card number/code. In this app choose **Add card → Enter card code**, enter the card name and code, then save. You do not need to take a screenshot or grant the app access to Klarna. For physical cards, use the barcode scanner instead.

Android's application sandbox prevents one app from reading another app's private data. This app does not attempt to access Klarna's internal storage and does not send card codes to any server.

## Logos

Common Romanian retailers are available as one-tap suggestions. Bundled logos are used for Lidl, Kaufland, Carrefour, Auchan, PENNY, METRO, dm, IKEA, CCC, Starbucks, McDonald's, and KFC. Other retailer suggestions use their card colour and centred name until a custom logo is selected from the phone.

The logo catalogue and card recognition are fully local. User-selected logos are stored in the app's private directory and included in ZIP backups.

## Upgrading without losing cards

The application ID remains `com.muzsielod.loyaltycards`, and the 0.2 data model reads the original 0.1 JSON file. A normal in-place Android app update preserves the existing private files, preferences, card IDs, codes, colours, and usage counts. The app does not clear or recreate the card store on startup.

**Important signing rule:** Android only accepts an in-place update when the new APK is signed with the same signing certificate as the installed APK. Keep using the same keystore for every build. Android Studio's local debug keystore is stable on the same development PC. GitHub-hosted debug builds use a temporary runner keystore unless a persistent signing key is configured; do not assume artifacts from separate CI runs can update each other. Keep a ZIP backup before switching signing keys or uninstalling.

To make GitHub Actions produce upgrade-compatible APKs, create a private keystore once and add these repository Actions secrets: `LOYALTY_DEBUG_KEYSTORE_BASE64`, `LOYALTY_DEBUG_KEYSTORE_PASSWORD`, `LOYALTY_DEBUG_KEY_ALIAS`, and `LOYALTY_DEBUG_KEY_PASSWORD`. The workflow uses that same key whenever those secrets are configured. Never commit the keystore or its passwords to the repository. Generate a key with Android Studio's keytool, then base64-encode the keystore for the first secret. Store a secure offline copy of the keystore and passwords.

If you installed an earlier CI debug APK without a persistent key, a later APK signed with your new key cannot update it in place. Export a ZIP backup, uninstall the earlier build, install the first persistently signed build, then restore the ZIP backup once.

## Privacy and backup

Card codes, card details, and custom logos stay in app-private storage. There is no account, cloud sync, advertising SDK, app server, or network-based logo lookup. Android system backup is disabled; use the in-app ZIP backup and store the file somewhere safe.

## Build

Open the project in Android Studio and run the `app` configuration, or use a recent Gradle installation:

```bash
gradle :app:assembleDebug
```

GitHub Actions builds a debug APK on pushes and pull requests.

## Technology

- Kotlin and Jetpack Compose
- CameraX and bundled ML Kit barcode scanning
- ZXing Core for rendering barcodes
- AndroidSVG for local logo SVG rendering
- JSON card store in app-private storage

## License

SPDX-License-Identifier: GPL-2.0-or-later. See [LICENSE](LICENSE). Third-party libraries and artwork retain their own licences; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
