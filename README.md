# Loyalty Cards

A small, offline-first Android wallet for physical loyalty cards. This project is licensed under **GPL-2.0-or-later**.

## Current implementation

- First-launch language selection: Hungarian, Romanian, or English. Change it later in Settings.
- Add a card by scanning a physical barcode, importing one or more screenshots/photos, or entering its details manually.
- On-device barcode recognition for common linear and 2D formats.
- On-device OCR for screenshot imports. The app suggests a retailer name and can fall back to a number read from the image; review imported cards because OCR is not guaranteed to be correct.
- Retailer colour suggestions for a small built-in brand catalogue, custom card colours, and editable card/brand names.
- Local card storage, open-count tracking, sorting by name or usage, and ZIP backup/restore through Android's document picker.
- No account, cloud sync, advertising SDK, or app server.

## Klarna migration

Klarna does not currently offer a documented bulk export of loyalty cards. The practical migration flow is to open each card in Klarna, take a screenshot with the barcode visible, then use **Import screenshots** here and select multiple images. Directly reading Klarna's private application storage is not supported by Android's app sandbox and is not attempted.

## Privacy and backup

Card details and imported images are kept in this app's private storage. Barcode scanning and OCR use bundled ML Kit models and run on the device. Backups are ZIP files that you choose where to save; restore reads a previously created ZIP backup. Keep a copy somewhere safe before uninstalling or replacing your phone.

## Build

Open the project in Android Studio and run the `app` configuration, or use a recent Gradle installation:

```bash
gradle :app:assembleDebug
```

The GitHub Actions workflow builds the debug APK on pushes and pull requests.

## Technology

- Kotlin and Jetpack Compose
- CameraX
- ML Kit bundled Barcode Scanning and Text Recognition
- ZXing Core for rendering stored barcodes
- A small JSON store in app-private storage (no account/database service)

## License

SPDX-License-Identifier: GPL-2.0-or-later. See [LICENSE](LICENSE). Third-party libraries retain their own licenses; see their respective project pages and terms.
