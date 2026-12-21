# Kotoba — Architecture

## Overview
Single-module native Android project (`namespace = "com.example"`, `applicationId = "com.aistudio.kotoba.jplrng"`) cleanly organized into feature and core packages:

- `core/designsystem` — Wabi-sabi Material 3 theme, colors, bundled `Inter` & `Noto Sans JP` typography, spacing tokens, shared components.
- `core/model` — Pure Kotlin immutable domain models, enums (JLPT levels, learning modes, ratings, widget themes/types/intervals/strategies).
- `core/common` — Injectable `TimeProvider`, `DateUtils`, romaji/kana helpers, CSV parser/serializer, backup JSON serializer.
- `core/database` — Room database (`KotobaDatabase`), entities separating replaceable curriculum content from user progress, DAOs, migrations.
- `core/preferences` — Jetpack DataStore preferences for onboarding, theme, daily goal, study plan, audio speed, reminders, and lock-screen notification option.
- `core/audio` — `JapaneseTtsManager` wrapping Android `TextToSpeech` with Japanese locale validation and graceful missing-voice handling.
- `data/importer` — Bundled curriculum seed loader (reads pre-validated JSON assets derived from `tools/dataset/`) preserving user progress on content updates.
- `data/repository` — `KotobaRepository` coordinating Room DAOs, DataStore, and transactional SM-2 reviews.
- `domain/review` — Pure Kotlin `Sm2Scheduler`, review queue prioritization, interval formatting, streak & accuracy calculators.
- `domain/handwriting` — SVG path parser, stroke sampler, geometric stroke validator (direction, start/end, Hausdorff-like proximity, sequence).
- `domain/widget` — `WidgetRotationEngine` (pure, clock-injectable eligibility & card selection engine) and `WidgetThemePalette`.
- `widget` — 6 native `AppWidgetProvider`s (`RemoteViews`), responsive size layout builders, action receiver for Next/Reveal/Rate with duplicate-tap protection.
- `workers` — `WidgetRotationWorker` (single coordinated WorkManager periodic worker), `StudyReminderWorker`, and `LockScreenNotificationHelper`.
- `feature/*` — Compose screens + ViewModels for Onboarding, Today, Library, Kanji Detail, Vocabulary Detail, Flashcards, Practice, Quiz/Drills/Kana, Custom Decks, Progress, Study Plan, Widget Studio, Lock Screen Setup, Settings, Privacy & Licenses.
- `core/navigation` — Navigation Compose host with 5 bottom destinations (`Today`, `Library`, `Practice`, `Progress`, `Settings`), preserved tab state, and widget deep links.

## Dependency Injection
Lightweight constructor injection via `AppContainer` attached to `KotobaApplication` (avoids heavy DI plugin version mismatches with AGP 9.1.1 / Kotlin 2.4.21 while keeping every domain engine, repository, and ViewModel cleanly testable with fakes).

## Storage Separation
Curriculum tables (`kanji`, `vocabulary`, `strokes`, `examples`, `quotes`, `kana`, `similar_kanji`) are seeded idempotently from assets without deleting or overwriting user tables (`decks`, `deck_cards`, `review_states`, `review_history`, `daily_progress`, `favorites`, `writing_progress`, `widget_configs`, `study_goals`).
