<div align="center">

<img src="docs/assets/kotoba-logo.png" alt="Kotoba Logo" width="220" />

**Offline-first native Android companion for JLPT N5–N3 Kanji, Vocabulary, Kana & Stroke Order.**

[![Android](https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20M3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Offline First](https://img.shields.io/badge/Privacy-100%25%20Offline%20%7C%20No%20Tracking-1F2937)](#privacy--offline-guarantee)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Latest Release](https://img.shields.io/github/v/release/JaiPrakashVI/Kotoba---JLPT-companion-?label=Download%20APK&color=B84436)](https://github.com/JaiPrakashVI/Kotoba---JLPT-companion-/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/JaiPrakashVI/Kotoba---JLPT-companion-/total?label=Downloads&color=56735B)](https://github.com/JaiPrakashVI/Kotoba---JLPT-companion-/releases)

<br />

<a href="https://github.com/JaiPrakashVI/Kotoba---JLPT-companion-/releases/latest">
  <img src="https://img.shields.io/badge/Download%20APK-GitHub%20Releases-B84436?style=for-the-badge&logo=android&logoColor=white" alt="Download APK from GitHub Releases" />
</a>
&nbsp;
<a href="https://buymeacoffee.com/jaiprakashc">
  <img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-Support%20Kotoba-FFDD00?style=for-the-badge&logo=buy-me-a-coffee&logoColor=000000" alt="Buy Me a Coffee" />
</a>

</div>

---

## Overview

**Kotoba** (言葉 — *"words"*) is a permanently free, open-source, **100% offline** native Android application built with Kotlin, Jetpack Compose, and Material 3. It combines passive daily exposure through native Android home-screen widgets with active **SM-2 spaced repetition**, authentic **KanjiVG stroke-order handwriting practice**, and native Japanese text-to-speech pronunciation.

- **No accounts or sign-in required** — download, install, and start studying immediately.
- **No subscriptions, paywalls, or ads** — everything is unlocked forever.
- **No internet permission, analytics, or telemetry** — your study history stays strictly on your device.
- **Crisp white-themed launch** — clean, distraction-free Material 3 light theme out of the box (with optional Dark & System modes in Settings).

### App Icon on Your Home Screen

Kotoba uses an adaptive icon (`#F6EBE0` warm washi cream background with the vermilion sun, tilted **あ** flashcard, and matcha card backing) designed to look crisp and centered on every Android launcher shape — rounded square, squircle, or circle:

<div align="center">
  <img src="docs/assets/kotoba-icon-preview.png" alt="Kotoba Home Screen Icon Preview (Rounded Square and Circle)" width="360" />
</div>

---

## Direct APK Download

1. Go to [**Releases → Latest**](https://github.com/JaiPrakashVI/Kotoba---JLPT-companion-/releases/latest).
2. Download **`Kotoba.apk`** (requires Android 7.0 / API 24 or newer).
3. Open the downloaded file on your phone and allow **Install unknown apps** for your browser or file manager if prompted.
4. Launch **Kotoba** and complete the quick onboarding (optional widget pinning included).

> **Note:** Every push to `main` also builds a fresh installable APK artifact in the [**Actions**](https://github.com/JaiPrakashVI/Kotoba---JLPT-companion-/actions) tab.

---

## Bundled Offline Dataset

All curriculum data is pre-validated, checksummed, and bundled directly inside the APK (~1.4 MB raw assets) via [`tools/dataset/prepare_dataset.py`](tools/dataset/prepare_dataset.py):

| Category | Total | N5 | N4 | N3 | Notes |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **Kanji** | **612** | 79 | 166 | 367 | Meanings, on'yomi/kun'yomi, stroke counts, metadata |
| **Vocabulary** | **3,526** | 718 | 668 | 2,140 | Readings, romaji, English glosses, study tags |
| **Stroke-Order Sets** | **704** | — | — | — | 612/612 kanji (**100%**) + 92 Hiragana & Katakana (KanjiVG 109×109) |
| **Offline Fonts** | **2** | — | — | — | `Inter` & `Noto Sans JP` bundled under SIL OFL 1.1 |

> *Disclaimer: The JLPT does not publish official exhaustive kanji or vocabulary lists for the modern exam. JLPT level labels in Kotoba are commonly accepted study classifications.*

---

## Key Features

### Active Learning
- **SM-2 Spaced Repetition Engine** — 4-rating scheduler (`Again`, `Hard`, `Good`, `Easy`) with minimum ease floor (`1.3`), relearning steps, undo, pause/resume, and transactional Room persistence.
- **8 Flashcard Modes** — Kanji, Vocabulary, Kana, and mixed recognition/recall drills with smooth flip animations and interval previews.
- **Kanji Detail & Stroke Animation** — Interactive stroke-order playback using authentic KanjiVG vector paths.
- **Handwriting Practice Canvas** — Three modes (*Guided*, *Stroke-Order*, *Memory*) with geometric stroke validation (order, start/end position, direction) and 3 strictness levels.
- **Practice Hub** — Hiragana & Katakana charts + tracing, Radical Builder, Similar Kanji Drill, Reading in Context, Vocabulary Quiz (10/20/50), and Listening Quiz via Android TTS.
- **Custom Decks & CSV Codec** — Create your own decks and import/export via Android Storage Access Framework (SAF) with line-level validation.

### Native Android Widget Suite (`RemoteViews`)
Six native `AppWidgetProvider`s with `home_screen|keyguard` compatibility metadata and **Widget Studio** customization (7 themes, 9 rotation intervals from 15 min to Daily/Manual, 7 rotation strategies):

| Widget | Purpose |
| :--- | :--- |
| **Kanji of the Moment** | Passive daily kanji exposure with deep link and manual **Next** control |
| **Vocabulary of the Moment** | Rotating JLPT vocabulary word with reading and meaning |
| **Interactive Flashcard** | Reveal answer and rate (`Again`/`Hard`/`Good`/`Easy`) right from the home screen |
| **Daily Progress** | Streak counter, due reviews, daily goal bar, and learned count |
| **Daily Japanese Quote** | Reviewed Japanese proverbs with reading and English translation |
| **Writing Practice Shortcut** | One-tap jump directly into the handwriting practice canvas |

### Progress, Study Plan & Portability
- **Progress Dashboard** — Live review analytics, 7-day bar chart, 28-day study heatmap, and JLPT target-date estimator.
- **Backup & Restore** — Export/import your complete learning history as JSON via SAF.
- **Reset Progress** — Safely clear review stats and streaks without touching curriculum data or custom decks.

---

## Privacy & Offline Guarantee

| Guarantee | Details |
| :--- | :--- |
| **Zero Accounts** | No registration, login, OAuth, or cloud profile required. |
| **Zero Network Permission** | Kotoba does **not** declare `android.permission.INTERNET` in its manifest. |
| **Zero Trackers / Ads** | No analytics SDKs, crash reporters, ad networks, or Firebase runtime services. |
| **Minimal Permissions** | Only `POST_NOTIFICATIONS` (optional, requested only if you enable study reminders). |
| **Local Data Ownership** | Your progress lives in a local Room SQLite database and DataStore on your phone. |

---

## Architecture

Single-module native Android app (`applicationId = "com.kotoba.jlpt"`, `minSdk = 24`, `targetSdk = 36`) using clean package separation and lightweight constructor DI (`AppContainer`):

```text
app/src/main/java/com/kotoba/jlpt/
├── core/
│   ├── audio/          # JapaneseTtsManager (Android TTS + locale validation)
│   ├── common/         # TimeProvider, DateUtils, romaji helpers, CSV & JSON codecs
│   ├── database/       # Room DB separating curriculum tables from user progress
│   ├── designsystem/   # Material 3 components, badges, Buy Me a Coffee support card
│   ├── model/          # Immutable domain models & enums
│   ├── navigation/     # Compose Navigation host (5 bottom tabs + widget deep links)
│   └── preferences/    # Jetpack DataStore (defaults to Light/White theme on launch)
├── data/               # SeedImporter, CuratedContent, KotobaRepository
├── domain/             # Sm2Scheduler, StrokeGeometry, WidgetRotationEngine
├── feature/            # Onboarding, Today, Library, Kanji/Vocab Detail, Flashcards,
│                       # Practice, Quizzes, Decks, Progress, Widget Studio, Settings
├── ui/theme/           # White/Wabi-sabi & Evening Ink palettes, bundled typography
├── widget/             # 6 AppWidgetProviders + WidgetActionReceiver
└── workers/            # Coordinated WidgetRotationWorker & StudyReminderWorker
```

See [`ARCHITECTURE.md`](ARCHITECTURE.md), [`PRODUCT_SPEC.md`](PRODUCT_SPEC.md), and [`FEATURE_PARITY.md`](FEATURE_PARITY.md) for deeper technical notes.

---

## Building from Source

### Prerequisites
- **JDK 21**
- **Android SDK** (`compileSdk 36`, `build-tools 36.0.0`)
- Android Studio Meerkat or newer (optional — CLI works out of the box)

### Build & Test Commands
```bash
# Clone the repository
git clone https://github.com/JaiPrakashVI/Kotoba---JLPT-companion-.git
cd Kotoba---JLPT-companion-

# Run JVM unit tests
./gradlew :app:testDebugUnitTest

# Build a debug APK
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk

# Build a signed release APK (never commit keystores or passwords)
export KEYSTORE_PATH=/path/to/kotoba-release.jks
export STORE_PASSWORD=your_store_password
export KEY_ALIAS=kotoba
export KEY_PASSWORD=your_key_password
./gradlew :app:assembleRelease
# Output: app/build/outputs/apk/release/app-release.apk
```

### Regenerating the Offline Dataset
```bash
python3 tools/dataset/prepare_dataset.py --out app/src/main/assets/data
```

---

## Automated GitHub Releases (Maintainers)

This repository includes [`.github/workflows/release-apk.yml`](.github/workflows/release-apk.yml):

1. *(Optional, recommended for consistent update signatures)* Add these **Repository Secrets** under *Settings → Secrets and variables → Actions*:
   - `KEYSTORE_BASE64` — base64-encoded contents of your `.jks` keystore (`base64 -w 0 kotoba-release.jks`)
   - `STORE_PASSWORD` — keystore password
   - `KEY_ALIAS` — key alias (e.g., `kotoba`)
   - `KEY_PASSWORD` — key password
2. Tag and push a release version:
   ```bash
   git tag v1.0.0
   git push origin main --tags
   ```
3. GitHub Actions automatically builds **`Kotoba.apk`** and publishes it on the **Releases** page for anyone to download directly.

---

## Known Limitations

- Periodic background widget refreshes via `WorkManager` are best-effort and may be delayed by Android Doze or OEM battery optimizations.
- Native lock-screen widget hosting depends on Android OS version and OEM launcher support; unsupported devices can enable the optional notification alternative in Settings.
- Handwriting validation is geometric (stroke order, start/end position, direction), not an ML handwriting recognition model.
- Spoken Japanese pronunciation requires a Japanese voice pack installed in your device's Text-to-Speech settings.

---

## Contributing

Contributions, bug reports, dataset corrections, and UI polish PRs are welcome!

1. Fork the repository and create a feature branch (`git checkout -b feat/your-feature`).
2. Keep the app strictly **offline-first** — do not add analytics, ads, trackers, or required network permissions.
3. Run `./gradlew :app:testDebugUnitTest` and verify your build passes.
4. Open a Pull Request describing your change.

---

## Support the Project

Kotoba is free, open-source, and built with care for Japanese learners everywhere. If it helps you prepare for your JLPT exam, consider supporting development:

<a href="https://buymeacoffee.com/jaiprakashc">
  <img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-buymeacoffee.com%2Fjaiprakashc-FFDD00?style=for-the-badge&logo=buy-me-a-coffee&logoColor=000000" alt="Buy Me a Coffee" />
</a>

---

## Data Sources & Licenses

- **Application source code:** Licensed under the [**MIT License**](LICENSE).
- **Third-party bundled datasets & fonts** (retained under their respective licenses; see [`DATA_SOURCES.md`](DATA_SOURCES.md) for SHA-256 checksums):
  - **KANJIDIC2** (EDRDG) via `davidluzgouveia/kanji-data` — CC BY-SA 4.0 / MIT
  - **JMdict** (EDRDG) via `jamsinclair/open-anki-jlpt-decks` — CC BY-SA 4.0
  - **KanjiVG** (Ulrich Apel, `r20250816`) — CC BY-SA 3.0
  - **Inter** & **Noto Sans JP** — SIL Open Font License 1.1
