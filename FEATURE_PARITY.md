# Kotoba — Feature Parity Matrix (vs. Public Moji Functionality)

| Feature | Status | Notes |
| --- | --- | --- |
| Offline JLPT N5, N4, N3 kanji & vocabulary | Implemented and tested | 612 kanji & 3,526 words from KANJIDIC2/JMdict-derived open datasets |
| Native Kanji of the Moment widget | Implemented but not verified on device | RemoteViews + deep link + manual Next + 7 themes |
| Native Vocabulary of the Moment widget | Implemented but not verified on device | RemoteViews + deep link + manual Next |
| Interactive Flashcard widget (Reveal + 4 ratings) | Implemented but not verified on device | Updates shared SM-2 state with duplicate-tap guard |
| Daily Progress widget | Implemented but not verified on device | Streak, due reviews, goal progress, learned count |
| Daily Japanese Quote widget | Implemented but not verified on device | Reviewed Japanese proverbs with reading & English |
| Writing Practice Shortcut widget | Implemented but not verified on device | Deep links straight to handwriting practice |
| Widget Rotation Engine + WorkManager | Implemented and tested (unit) | Single coordinated periodic worker; clock-injectable |
| Native lock-screen widget metadata (`keyguard`) | Implemented but not verified on device | OEM/OS dependent; optional notification alternative provided |
| Widget Studio (7 themes, 9 intervals, 7 strategies) | Implemented but not verified on device | Includes live preview & `requestPinAppWidget` |
| SM-2 Spaced Repetition (4 ratings, min ease 1.3) | Implemented and tested (unit) | Undo, relearning steps, queue priority |
| 8 Flashcard Learning Modes + flip animation | Implemented but not verified on device | Kanji/Vocab/Kana/Mixed |
| KanjiVG Stroke-Order Animation & Handwriting | Implemented and tested (unit geometry) | Guided, Stroke-Order, Memory + 3 strictness levels |
| Radical Builder & Similar Kanji Drill | Implemented but not verified on device | Side-by-side pairs + component quizzes |
| Reading in Context, Vocab & Listening Quizzes | Implemented but not verified on device | 10/20/50 questions + native Japanese TTS |
| Kana Charts (Hiragana & Katakana) + tracing | Implemented but not verified on device | 46 hiragana + 46 katakana with KanjiVG strokes |
| Custom Decks + CSV Import/Export (SAF) | Implemented and tested (unit CSV) | Validation with line-level error reporting |
| Progress Dashboard + Heatmap + Study Plan | Implemented and tested (unit streaks) | 7-day bars, 28-day heatmap, exam planner |
| Backup & Restore (SAF JSON) + Reset Progress | Implemented and tested (unit codec) | Reset keeps curriculum & custom decks intact |
| Zero ads, zero subscriptions, zero sign-in, no INTERNET | Implemented and verified in manifest | Strictly offline-first |
