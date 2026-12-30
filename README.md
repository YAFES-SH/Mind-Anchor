# Mind Anchor

A private, offline-first Android flashcard app built with Kotlin, Jetpack Compose, Material 3, and Room. Combines **active recall** with the **SM-2 spaced repetition algorithm** for focused, distraction-free study.

## Requirements
- **Android 11 (API 30) or later** through the latest Android release (compiled & targeted at API 37).

## Key Features
- **100% Offline Core**: No accounts, no servers, no ads, no tracking, and no internet required.
- **Decks & Smart Categories**: Create flat gradient flashcard decks with frosted-glass badges and automatic or manual categorization (`General`, `Science`, `Commerce`, `Arts`, and more).
- **SM-2 Spaced Repetition**: Review whole decks or play individual cards, grading recall (`Forgot`, `Hard`, `Got it`, `Easy`) with optimal interval scheduling.
- **Per-Card Reminders**: Optional local `AlarmManager` alerts with date selection and `Daily` or `Once` scheduling, plus automatic reboot restoration.
- **Privacy & Security**: Optional 4-digit PIN lock (salted SHA-256 hash, constant-time check) and Fingerprint or Face scan unlock via `BiometricPrompt`, with `allowBackup="false"`.
- **Progress & Local Backups**: Track streaks, 7/14/30-day activity charts, accuracy breakdown, and export/import versioned JSON backups via Android's Storage Access Framework.
- **Performance**: Release builds ship with R8 minification, resource shrinking, a custom ART Baseline Profile (`baseline-prof.txt`), and zero-relayout GPU-animated navigation.
- **Optional GitHub Release Updater**: Manual-only release check in Settings comparing version tags and downloading `.apk` assets via `DownloadManager`.

## Building a Release APK
No debug APKs or signing keys are tracked in this repository. To build a signed release APK or bundle:

```bash
export KEYSTORE_PATH=/path/to/your-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password

./gradlew :app:assembleRelease
```

To run local JVM unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

## Privacy
See [PRIVACY.md](PRIVACY.md) for full details.
