<div align="center">
  <img src="docs/assets/logo.png" alt="Mind Anchor logo" width="118" height="118" />

  <h1>Mind Anchor</h1>

  <p><strong>Calm, offline-first flashcards with SM-2 spaced repetition — private, fast, and free.</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Release-v1.0.0-0F766E?style=flat-square" alt="Release v1.0.0" />
    <img src="https://img.shields.io/badge/Platform-Android%2011%2B-0D9468?style=flat-square&logo=android&logoColor=white" alt="Platform Android 11+" />
    <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.4" />
    <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%7C%20Material%203-2563EB?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3" />
    <img src="https://img.shields.io/badge/Storage-Offline%20%C2%B7%20Room-155E75?style=flat-square" alt="Offline Room" />
    <img src="https://img.shields.io/badge/License-MIT-059669?style=flat-square" alt="MIT License" />
  </p>

  <p>
    <a href="https://github.com/Yafesh-sh/Mind-Anchor/releases/latest"><strong>Download Latest APK →</strong></a>
    &nbsp;·&nbsp;
    <a href="https://github.com/Yafesh-sh/Mind-Anchor/issues/new?template=bug_report.yml">Report a Bug</a>
    &nbsp;·&nbsp;
    <a href="https://github.com/Yafesh-sh/Mind-Anchor/issues/new?template=feature_request.yml">Request a Feature</a>
  </p>
</div>

---

## Overview

**Mind Anchor** is an open-source native Android flashcard app built for students and lifelong learners who want focused active recall without clutter, subscriptions, or cloud tracking.

Built with **privacy-by-design**, everything stays on your device — **zero accounts, zero servers, zero ads, and zero analytics** — with optional PIN + Biometric lock, per-card reminders, and portable JSON backups.

---

## Key Features

- **100% Offline Core** — Decks, flashcards, review history, and settings stay strictly on-device in Room (SQLite).
- **Gradient Decks & Smart Categories** — Flat jewel-gradient deck cards with frosted-glass squircle badges, custom color palettes, and automatic or manual categorization (`General`, `Science`, `Commerce`, `Arts`, and more).
- **SM-2 Spaced Repetition** — Review full decks or play individual cards directly from a deck. Recall grades (`Forgot`, `Hard`, `Got it`, `Easy`) schedule optimal intervals and ease factors automatically.
- **Per-Card Local Reminders** — Optional `AlarmManager` alerts with date selection and **Daily** or **Once** scheduling, automatically restored after reboot or timezone changes.
- **Progress & Streaks** — Track current/best streaks, reviews today, 7 / 14 / 30-day activity charts, mastered cards, and recall accuracy distribution.
- **Privacy & App Lock** — Optional 4-digit PIN (salted SHA-256 hash, constant-time verification), Fingerprint or Face scan via `BiometricPrompt`, and `android:allowBackup="false"`.
- **Portable JSON Backups** — Export and merge-import versioned JSON backups via Android's Storage Access Framework without creating duplicates.
- **Optional In-App Updates** — Manual-only GitHub Releases checker in Settings with version comparison and `DownloadManager` APK installation.

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| Platform | Android 11+ (`minSdk 30`, `compileSdk 37`, `targetSdk 37`) |
| Language | Kotlin 2.4 |
| UI Framework | Jetpack Compose, Material 3, Dynamic Color (Android 12+), bundled `Google Sans Flex` |
| Architecture | MVVM + Repository Pattern (`StateFlow`, `collectAsStateWithLifecycle`, Coroutines, Flow) |
| Navigation | Navigation Compose with saved tab state & GPU-friendly transitions |
| Database | Room (SQLite) with explicit migrations & transactional writes |
| Preferences | Private `SharedPreferences` |
| Scheduling | SM-2 spaced repetition + local `AlarmManager` & `BroadcastReceiver` |
| Security | Salted SHA-256 PIN + Jetpack `BiometricPrompt` |
| Performance | R8 minification, resource shrinking, ART Baseline Profile (`baseline-prof.txt`), zero-relayout GPU dock |
| Testing | JUnit 4, Coroutines Test, Robolectric |

---

## Project Structure

```text
app/src/main/
├── baseline-prof.txt                  # ART Baseline Profile for fast cold start & scroll
├── java/com/example/
│   ├── MainActivity.kt                # Single-activity host, edge-to-edge, lock gate
│   ├── RecallApplication.kt           # App container (Room, Prefs, PinStore, Repository)
│   ├── data/                          # Entities, DAOs, migrations, SM-2, Transfer, Prefs, Photo helper
│   ├── notifications/                 # AlarmManager scheduler & reboot receiver
│   ├── security/                      # Salted SHA-256 PIN store & BiometricPrompt lock UI
│   ├── ui/
│   │   ├── AppNav.kt                  # Navigation Compose graph & adaptive NavigationRail
│   │   ├── AppViewModels.kt           # Decks, Detail, CardEdit, Study & Stats ViewModels
│   │   ├── components/                # FloatingPillNavBar, avatars, badges, reminder dialogs
│   │   ├── theme/                     # Material 3 color schemes, Google Sans Flex, card palettes
│   │   └── *Screen.kt                 # Home, Revise, Stats, Settings, Deck, Study, CardEdit, Welcome
│   └── update/                        # Manual GitHub Releases update checker
└── res/                               # Adaptive icons, bundled fonts, strings, XML rules
.github/
├── ISSUE_TEMPLATE/                    # Bug report & feature request forms
└── workflows/                         # CI unit tests & signed release APK publisher
docs/assets/logo.png                   # App icon used in repository docs
```

---

## Security & Privacy Model

- **Offline-first storage:** All user records live locally inside `mind_anchor.db` with `android:allowBackup="false"`.
- **Zero-plaintext PIN lock:** App Lock stores only a random 16-byte salt and SHA-256 hash, checked with `MessageDigest.isEqual`.
- **Zero-permission Photo Picker:** Profile avatars use Android's Photo Picker / Gallery picker — no broad storage permissions requested.
- **No committed secrets or debug APKs:** `.gitignore` blocks all `*.apk`, `*.aab`, `*.jks`, `*.keystore`, and `.build-outputs/` artifacts.

See [PRIVACY.md](PRIVACY.md) and [SECURITY.md](SECURITY.md) for full details.

---

## Prerequisites & Setup

### Prerequisites
- Android Studio (latest stable) with JDK 17+
- Android SDK 37 (`minSdk 30` — Android 11+)

### Setup
1. **Clone the repository**
   ```bash
   git clone https://github.com/Yafesh-sh/Mind-Anchor.git
   cd Mind-Anchor
   ```
2. **Run unit tests**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
3. **Build a signed release APK**
   ```bash
   export KEYSTORE_PATH=/path/to/your-upload-key.jks
   export STORE_PASSWORD=your_store_password
   export KEY_PASSWORD=your_key_password

   ./gradlew :app:assembleRelease
   ```
   Output: `app/build/outputs/apk/release/`

---

## Publishing a Release (GitHub Actions — Free)

No `-debug.apk` files are ever uploaded. Releases ship **signed release APKs only**:

1. Push your changes to GitHub.
2. Add these **Repository Secrets** under **Settings → Secrets and variables → Actions** (alias must be `upload`):
   - `RELEASE_KEYSTORE_BASE64` — base64-encoded contents of your `.jks` upload keystore
   - `KEYSTORE_PASSWORD` — keystore password
   - `KEY_PASSWORD` — key alias password
3. Go to the **Actions** tab → **Build & Publish APK Release** → **Run workflow** (enter tag e.g. `v1.0.0`) — **or** push a git tag starting with `v*`:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
4. The workflow automatically runs unit tests, builds the signed release APK (with `GITHUB_REPO` wired for in-app updates), computes its SHA-256 checksum, and publishes it to **Releases**.

---

## Roadmap

- [ ] Custom study reminders per deck
- [ ] Optional CSV deck import/export
- [ ] Home screen due-cards widget
- [ ] Further accessibility & tablet split-pane polish

## Contributing

Contributions, bug reports, and UI improvements are warmly welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for release history.

## Security

If you discover a security vulnerability, please review [SECURITY.md](SECURITY.md) instead of opening a public issue.

## License

This project is licensed under the **MIT License** — see [LICENSE](LICENSE) for details.

---

<p align="center">Built for focused, private learning.</p>
