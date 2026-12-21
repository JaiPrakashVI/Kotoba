# Kotoba — Offline Japanese Learning & JLPT Flashcards

**Kotoba** (言葉) is a permanently free, offline-first native Android application for studying JLPT N5, N4, and N3 kanji, vocabulary, kana, and stroke order — paired with native Android home-screen widgets.

## Highlights
- **612 Kanji** (N5: 79, N4: 166, N3: 367), **3,526 Vocabulary** entries (N5: 718, N4: 668, N3: 2,140), and **704 authentic KanjiVG stroke-order sets** bundled offline (~1.4 MB raw assets).
- **6 Native Home-Screen Widgets** with lock-screen `keyguard` compatibility metadata: Kanji of the Moment, Vocabulary of the Moment, Interactive Flashcard (Reveal + Again/Hard/Good/Easy), Daily Progress, Daily Japanese Quote, and Writing Practice Shortcut.
- **Widget Rotation Engine** powered by a single coordinated `WorkManager` job, respecting your chosen interval (15 min to Daily, or Manual) without losing card stability on lock/unlock.
- **Interactive Handwriting Practice** with KanjiVG paths in Guided, Stroke-Order, and Memory modes.
- **Privacy First**: No accounts, ads, subscriptions, analytics, AI runtime APIs, or `INTERNET` permission.

## Building & Installing Locally
1. Open the project in Android Studio (Meerkat or newer) or run:
   ```bash
   ./gradlew :app:assembleDebug
   ```
2. Install the generated debug APK (`app/build/outputs/apk/debug/app-debug.apk`) directly onto an Android phone:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. To run local JVM unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

## Regenerating the Offline Dataset
```bash
python3 tools/dataset/prepare_dataset.py --out app/src/main/assets/data
```
See `DATA_SOURCES.md` for SHA-256 checksums, source URLs, licenses, and the JLPT classification disclaimer.

## Release Signing (App Bundle / APK)
Never commit private keystores or passwords. Supply them via environment variables:
```bash
export KEYSTORE_PATH=/path/to/upload-key.jks
export STORE_PASSWORD=...
export KEY_PASSWORD=...
./gradlew :app:bundleRelease
```

## Known Limitations
- Automatic periodic widget refreshes via `WorkManager` are best-effort and may be delayed by Android Doze or manufacturer battery savers.
- Native lock-screen widget hosting depends on the Android OS version and OEM launcher; unsupported devices can opt into the clearly labeled ordinary notification alternative in Settings.
- Handwriting validation is geometric (order, position, direction), not a certified handwriting recognition ML model.
- Japanese pronunciation requires a Japanese voice pack installed in Android Text-to-Speech settings.
