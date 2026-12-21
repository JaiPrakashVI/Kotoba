# Kotoba — Build & Verification Status

## Current Milestone: Compiled & Unit-Tested (Real-Device Verification Pending)

- **Build & Unit Tests**: Passed — `compile_applet` succeeded and `./gradlew :app:testDebugUnitTest` passed cleanly (SM-2 transitions, min ease 1.3, queue prioritization, streaks, study plan, widget rotation stability/clock-backward/strategies, duplicate-tap guard, handwriting geometry, CSV codec, backup JSON round-trip, romaji).

- **Phase 1 (Foundation & Design System)**: Completed — unique `applicationId` (`com.aistudio.kotoba.jplrng`), wabi-sabi Material 3 theme, bundled offline `Inter` & `Noto Sans JP` fonts, custom adaptive hanko/book launcher icon.
- **Phase 2 (Dataset & Database)**: Completed — `tools/dataset/prepare_dataset.py` generated and checksummed **612 kanji** (N5: 79, N4: 166, N3: 367), **3,526 vocabulary** (N5: 718, N4: 668, N3: 2,140), and **704 KanjiVG stroke sets** (100% kanji + 92 kana). Room schema separates curriculum from user progress.
- **Phase 3 (Native Widget Suite & Rotation Engine)**: Completed — All 6 native `AppWidgetProvider`s (`RemoteViews`, `home_screen|keyguard`), `WidgetRotationEngine`, `WidgetActionReceiver` (Next/Reveal/Rate with duplicate-tap protection), single coordinated `WidgetRotationWorker`.
- **Phase 4 (Core Learning System)**: Completed — Onboarding (with `requestPinAppWidget`), Today dashboard, Flashcard session (8 modes, flip animation, undo, pause/resume, SM-2 previews), Library (search + filters), Kanji Detail (animated stroke order), Vocab Detail.
- **Phase 5 (Practice System)**: Completed — Handwriting Canvas (Guided, Stroke-Order, Memory + strictness), Hiragana & Katakana charts, Similar Kanji Drill, Radical Builder, Reading in Context, Vocabulary Quiz (10/20/50), Listening Quiz (TTS), Custom Decks + SAF CSV import/export.
- **Phase 6 (Progress, Widget Studio, Settings)**: Completed — Live analytics, 7-day bar chart, 28-day heatmap, JLPT study plan estimator, Widget Studio (7 themes, 9 intervals, 7 strategies), Lock Screen Setup (+ optional notification alternative), Settings (theme, TTS, reminders, SAF backup/restore, reset, privacy policy, licenses).
- **Real-Device / Emulator Verification**: Pending — This cloud build environment does not have ADB or a physical device attached to manually verify launcher widget placement, lock-screen hosting across OEMs, Doze delays, or device TTS voice packs.
