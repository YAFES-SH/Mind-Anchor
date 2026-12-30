<div align="center">
  <img src="docs/logo.png" alt="Mind Anchor logo" width="112" height="112" />

  <h1>Mind Anchor</h1>

  <p>
    <strong>A private, offline-first Android flashcard app built with Kotlin, Jetpack Compose, Material 3, and Room.</strong><br />
    Combine active recall with SM-2 spaced repetition—zero accounts, zero ads, zero tracking.
  </p>

  <p>
    <img src="https://img.shields.io/badge/Android-11%2B%20(API%2030--37)-0F766E?style=flat-square&logo=android&logoColor=white" alt="Android 11+" />
    <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-0D9468?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Room-SQLite-155E75?style=flat-square" alt="Room" />
    <img src="https://img.shields.io/badge/Privacy-Offline%20First-065F46?style=flat-square" alt="Offline First" />
  </p>
</div>

---

## Features

- **100% Offline Core** — Decks, cards, review history, and preferences stay on your device with no accounts, servers, ads, or analytics.
- **Gradient Decks & Smart Categories** — Flat jewel-gradient deck cards with frosted-glass badges, custom color palettes, and automatic or manual categorization (`General`, `Science`, `Commerce`, `Arts`, and more).
- **SM-2 Spaced Repetition** — Review full decks or play individual cards directly from the deck list. Recall ratings (`Forgot`, `Hard`, `Got it`, `Easy`) compute optimal review intervals and ease factors automatically.
- **Per-Card Reminders** — Optional local `AlarmManager` notifications with date picker and **Daily** or **Once** scheduling, automatically restored after reboot or timezone changes.
- **Progress & Streaks** — Track current and best streaks, daily totals, 7 / 14 / 30-day activity charts, mastered cards, and recall accuracy distribution.
- **Privacy & App Lock** — Optional 4-digit PIN (salted SHA-256 hash with constant-time verification), Fingerprint or Face scan via `BiometricPrompt`, and `android:allowBackup="false"`.
- **Portable JSON Backups** — Export and merge-import versioned JSON backups using Android's Storage Access Framework without duplicates.
- **Optional In-App Updates** — Manual-only GitHub Releases checker in Settings with version comparison and `DownloadManager` APK installation.

## Performance & Polish

Mind Anchor is engineered for smooth frame pacing across Android 11 through Android 17:

- **Zero-relayout Floating Dock** — Tab indicators, icon centering, and label transitions run strictly on the GPU layer (`graphicsLayer`) without triggering measure/layout passes.
- **Release Optimization** — Release builds enable R8 minification, resource shrinking, and `profileable` support for Perfetto / Android Studio tracing.
- **ART Baseline Profile** — Ships an explicit `baseline-prof.txt` covering startup, Compose runtime, rendering, navigation, Room, and screen hot paths.
- **Efficient Data Layer** — Room transactions for review logging and backup imports, `Dispatchers.Default` search filtering, lifecycle-aware `StateFlow` collection, and pre-cached gradient brushes.
- **Adaptive Layout & Typography** — Responsive `WindowSizeClass`-friendly layouts (navigation rail on wide screens) paired with bundled static `Google Sans Flex` weights (`400–800`).

## Architecture & Tech Stack

| Layer | Technology |
| --- | --- |
| Language | Kotlin (`minSdk 30`, `compileSdk 37`, `targetSdk 37`) |
| UI | Jetpack Compose, Material 3, Dynamic Color (Android 12+) |
| Navigation | Navigation Compose with state saving & smooth transitions |
| State & Async | ViewModel, `StateFlow`, `collectAsStateWithLifecycle`, Coroutines |
| Persistence | Room (SQLite) with explicit migrations + `SharedPreferences` |
| Scheduling | SM-2 algorithm + local `AlarmManager` & `BroadcastReceiver` |
| Security | Salted SHA-256 PIN + Jetpack `BiometricPrompt` |
| Packaging | Gradle (Kotlin DSL), KSP, R8, ART Baseline Profile |
| Testing | JUnit 4, Coroutines Test, Robolectric |

## Project Structure

```text
app/src/main/
├── baseline-prof.txt             # ART Baseline Profile for fast cold start & scroll
├── java/com/example/
│   ├── MainActivity.kt           # Single-activity host, edge-to-edge, lock gate
│   ├── RecallApplication.kt      # App container (Room, Prefs, PinStore, Repository)
│   ├── data/                     # Entities, DAOs, migrations, SM-2, JSON Transfer, Prefs
│   ├── notifications/            # AlarmManager scheduler & boot receiver
│   ├── security/                 # Salted SHA-256 PIN store & BiometricPrompt lock UI
│   ├── ui/                       # Home, Revise, Stats, Settings, Deck, Study, CardEdit, Welcome
│   │   ├── components/           # Floating dock, avatars, badges, reminder dialogs
│   │   └── theme/                # Material 3 theme, typography, pre-cached card palettes
│   └── update/                   # Manual GitHub Releases update checker
└── res/                          # Adaptive icons, bundled fonts, strings, XML rules
```

## Getting Started

### Prerequisites
- Android Studio (latest stable) or JDK 17+
- Android SDK 37

### Run Unit Tests
```bash
./gradlew :app:testDebugUnitTest
```

### Build a Signed Release APK
No debug APKs or signing keys are stored in this repository. To build a signed release APK locally:

```bash
export KEYSTORE_PATH=/path/to/your-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password

./gradlew :app:assembleRelease
```

The signed release APK is output to `app/build/outputs/apk/release/`.

### Automated Releases (GitHub Actions)
- **CI** (`.github/workflows/ci.yml`) runs unit tests on every push and pull request.
- **Release** (`.github/workflows/release.yml`) builds and publishes a signed release APK to GitHub Releases whenever you push a version tag (e.g. `git tag v1.0.0 && git push origin v1.0.0`).

Add these repository secrets under **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64` — base64-encoded contents of your `.jks` upload keystore
- `STORE_PASSWORD` — keystore password
- `KEY_PASSWORD` — key alias password

## Privacy & Security
- See [PRIVACY.md](PRIVACY.md) for full details on local storage, permissions, and backups.
- See [SECURITY.md](SECURITY.md) for reporting security issues.

## Feedback & Contact
Found a bug or have a feature idea? Open a GitHub Issue or email **mdyafes09@gmail.com**.
