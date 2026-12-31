<div align="center">
  <img src="docs/assets/banner.png" alt="Mind Anchor — private, offline-first Android flashcards" width="100%" />

  <br /><br />

  <p>
    <a href="https://github.com/Yafesh-sh/Mind-Anchor/releases/latest"><img src="https://img.shields.io/badge/Release-v1.0.0-0F766E?style=for-the-badge" alt="Release v1.0.0" /></a>
    <img src="https://img.shields.io/badge/Android-11%2B%20(API%2030--37)-0D9468?style=for-the-badge&logo=android&logoColor=white" alt="Android 11+" />
    <img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/License-MIT-1E293B?style=for-the-badge" alt="MIT License" />
  </p>

  <p>
    <a href="https://github.com/Yafesh-sh/Mind-Anchor/releases/latest"><strong>Download Latest APK</strong></a>
    &nbsp;&nbsp;•&nbsp;&nbsp;
    <a href="CHANGELOG.md">Changelog</a>
    &nbsp;&nbsp;•&nbsp;&nbsp;
    <a href="https://github.com/Yafesh-sh/Mind-Anchor/issues/new?template=bug_report.yml">Report Bug</a>
    &nbsp;&nbsp;•&nbsp;&nbsp;
    <a href="https://github.com/Yafesh-sh/Mind-Anchor/issues/new?template=feature_request.yml">Request Feature</a>
  </p>
</div>

---

## Overview

**Mind Anchor** is a native, offline-first Android flashcard app built with **Kotlin, Jetpack Compose, Material 3, and Room** for **Android 11+ (API 30–37)**. It combines active recall and the **SM-2 spaced repetition algorithm** with per-card reminders, streaks, PIN & biometric lock, and portable JSON backups — shipped strictly as signed release APKs.

---

## What is Mind Anchor?

**Mind Anchor** is a calm, private study companion designed around one idea: *remembering what you learn should feel simple, fast, and entirely yours.*

Instead of burying flashcards behind accounts, ads, subscriptions, or noisy cloud feeds, Mind Anchor keeps every deck, card, schedule, and review log **100% on your device**:

- **Create subject decks** across `General`, `Science`, `Commerce`, `Arts`, and more with flat diagonal-gradient cards and auto-categorization.
- **Anchor tough concepts** by practicing full decks or tapping play on a single question without spoiling its answer.
- **Never forget an older chapter** — SM-2 schedules reviews right before you forget, backed by optional local **Daily** or **Once** card reminders.
- **Own your data forever** with optional PIN + Fingerprint/Face lock and duplicate-safe JSON backup/restore.

---

## Why Mind Anchor?

| | Mind Anchor | Typical Flashcard Apps |
| :--- | :--- | :--- |
| **Account required** | No — open and study | Usually required |
| **Offline-first database** | Yes — 100% local Room SQLite | Often cloud-gated |
| **Ads, trackers, telemetry** | None | Common on free tiers |
| **Per-card reminders** | Date + Daily or Once, local alarms | Global-only or paid |
| **Single-card play mode** | Built into every deck | Full session only |
| **App lock** | Salted SHA-256 PIN + Fingerprint / Face | Rare or paid |
| **Backup ownership** | Open versioned JSON via file picker | Locked to proprietary cloud |
| **Distribution** | Signed release APK only | Often bloated or ad-supported |

---

## What's Inside

### Study & Recall
- **SM-2 scheduling engine** — Grade recall (`Forgot`, `Hard`, `Got it`, `Easy`) to compute optimal next intervals and ease factors automatically.
- **Play a whole deck or a single card** — Launch a focused session from the deck button, or tap play on any individual question without spoiling its answer in the list.
- **Smart categories & search** — Organize decks across `General`, `Science`, `Commerce`, `Arts`, and more with auto-detection plus background-threaded search across decks and cards.
- **Progress tracking** — Current and best streaks, reviews today, switchable 7 / 14 / 30-day activity charts, mastered cards, and accuracy breakdown.

### Design & Motion
- **Flat diagonal-gradient decks** — Crisp, high-contrast palettes in both light and dark themes with frosted-glass squircle badges and isolated play ripples.
- **Zero-relayout floating dock** — Tab switching animates strictly in the GPU layer (`graphicsLayer`) without triggering layout or font re-shaping passes.
- **Custom typography & adaptive UI** — Bundled static `Google Sans Flex` weights (`400–800`), Material 3 Dynamic Color on Android 12+, and a `NavigationRail` on tablets/foldables.

### Privacy & Security
- **Offline by default** — All decks, cards, logs, and profile photos stay strictly inside private app storage (`android:allowBackup="false"`).
- **Salted SHA-256 PIN lock** — 4-digit PINs are never stored in plaintext; verified in constant time via `MessageDigest.isEqual`.
- **Choice of biometrics** — First-time setup lets you pick **Fingerprint** or **Face scan** via Jetpack `BiometricPrompt`.
- **Zero-permission Photo Picker** — Avatar selection uses Android's Photo Picker / Gallery directly with no broad storage permissions.

### Reminders & Portability
- **Per-card local alarms** — Optional `AlarmManager` alerts with date picker and **Daily** or **Once** repeat modes, restored automatically after reboot or timezone changes.
- **Safe JSON backups** — Export your entire library to a JSON file and merge-import later without creating duplicates.
- **Optional manual updater** — Check GitHub Releases directly from Settings only when you ask; downloads run through Android's `DownloadManager`.

---

## Under the Hood

| Layer | Implementation |
| :--- | :--- |
| **Platform** | Android 11+ (`minSdk 30`, `compileSdk 37`, `targetSdk 37`) |
| **Language** | Kotlin 2.4 |
| **UI** | Jetpack Compose, Material 3, Dynamic Color (Android 12+) |
| **State & Concurrency** | ViewModel, `StateFlow`, `collectAsStateWithLifecycle`, Coroutines |
| **Database** | Room (SQLite) with explicit migrations & atomic `withTransaction` writes |
| **Performance** | R8 minification, resource shrinking, ART Baseline Profile (`baseline-prof.txt`), profileable release builds |
| **CI / Delivery** | GitHub Actions unit-test CI + tag/manual signed release APK publisher |
| **Testing** | JUnit 4, Coroutines Test, Robolectric |

```text
app/src/main/
├── baseline-prof.txt            # ART Baseline Profile (startup, Compose, scroll, Room)
├── java/com/example/
│   ├── MainActivity.kt          # Single-activity host, edge-to-edge, lock gate
│   ├── RecallApplication.kt     # Lightweight app container
│   ├── data/                    # Room DB, DAOs, migrations, SM-2, JSON Transfer, Prefs
│   ├── notifications/           # AlarmManager scheduler & boot receiver
│   ├── security/                # Salted SHA-256 PIN store & BiometricPrompt UI
│   ├── ui/                      # Home, Revise, Stats, Settings, Deck, Study, CardEdit, Welcome
│   │   ├── components/          # Floating dock, avatars, badges, reminder dialogs
│   │   └── theme/               # Material 3 schemes, Google Sans Flex, cached palettes
│   └── update/                  # Manual GitHub Releases checker
└── res/                         # Adaptive icons, bundled fonts, strings, XML rules
```

---

## Requirements & Permissions

| Item | Detail |
| :--- | :--- |
| **Minimum OS** | Android 11 (API 30) |
| **Target OS** | Android 17 (API 37) |
| **Network** | Not required for core study features |
| `POST_NOTIFICATIONS` | Optional (Android 13+) — only for reminders you turn on |
| `RECEIVE_BOOT_COMPLETED` | Restores local reminder alarms after reboot |
| `INTERNET` | Only when you manually tap **Check for updates** or **Release notes** |
| `REQUEST_INSTALL_PACKAGES` | Only when you tap **Download & install** on a new release |

---

## Install

> **Official builds only:** Download Mind Anchor exclusively from the [**GitHub Releases**](https://github.com/Yafesh-sh/Mind-Anchor/releases/latest) page. Every release ships a **signed release APK** (never a `-debug.apk`) along with its **SHA-256 checksum**.

1. Open [**Releases**](https://github.com/Yafesh-sh/Mind-Anchor/releases/latest) on your Android 11+ phone.
2. Download `MindAnchor-*.apk` (plus optional `SHA256SUMS-*.txt` to verify).
3. Tap the downloaded file and allow installation when prompted.
4. *(Optional)* Verify the file hash against the SHA-256 printed in the release notes.

---

## Build from Source

```bash
# 1. Clone
git clone https://github.com/Yafesh-sh/Mind-Anchor.git
cd Mind-Anchor

# 2. Run local unit tests
./gradlew :app:testDebugUnitTest

# 3. Build a debug APK (works from a fresh clone; uses the standard auto-created debug key)
./gradlew :app:assembleDebug

# 4. Build a signed release APK
export KEYSTORE_PATH=/path/to/your-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
# Optional: only needed if your keystore holds more than one key.
# export KEY_ALIAS=your_key_alias
./gradlew :app:assembleRelease
```

Signed APKs are written to `app/build/outputs/apk/release/`. Without the signing
variables above, `:app:assembleRelease` still succeeds but produces an **unsigned**
APK (`app-release-unsigned.apk`) for local testing.

### Automated Releases (GitHub Actions)

Add these three repository secrets under **Settings → Secrets and variables → Actions**
(the key alias is auto-detected when the keystore holds exactly one key — no need
for it to be named `upload`):

- `RELEASE_KEYSTORE_BASE64` — base64-encoded `.jks` upload keystore
- `KEYSTORE_PASSWORD` — keystore password
- `KEY_PASSWORD` — key alias password
- `KEY_ALIAS` *(optional)* — key alias, only if the keystore holds multiple keys

Then publish a release either from **Actions → Build & Publish APK Release → Run workflow**, or by pushing a tag:

```bash
git tag v1.0.0
git push origin v1.0.0
```

---

## FAQ

<details>
<summary><strong>Why Android 11+ only?</strong></summary>
Focusing on Android 11 (API 30) and newer removes legacy compatibility workarounds and keeps the APK smaller, cleaner, and faster to maintain across modern Android APIs and ART profiles.
</details>

<details>
<summary><strong>Why are there no debug APKs in Releases or the repo?</strong></summary>
Debug builds disable R8/compiler optimizations and add Compose runtime overhead that makes animations lag. Shipping only signed release APKs guarantees real-world performance and security.
</details>

<details>
<summary><strong>Do reminders still fire after restarting my phone?</strong></summary>
Yes. A local <code>BroadcastReceiver</code> listens for <code>BOOT_COMPLETED</code>, package updates, and timezone changes to reschedule every enabled card reminder automatically.
</details>

<details>
<summary><strong>What happens to my cards if I switch phones?</strong></summary>
Open <strong>Settings → Export backup file</strong> to save a portable JSON copy of all decks, cards, colors, schedules, and reminders, then import it on your new device via <strong>Import backup file</strong>.
</details>

---

## Roadmap

- [ ] Per-deck reminder presets
- [ ] CSV import and export alongside JSON backups
- [ ] Home screen due-cards widget
- [ ] Expanded tablet split-pane layout

---

<div align="center">
  <a href="CONTRIBUTING.md">Contributing</a>
  &nbsp;·&nbsp;
  <a href="PRIVACY.md">Privacy</a>
  &nbsp;·&nbsp;
  <a href="SECURITY.md">Security</a>
  &nbsp;·&nbsp;
  <a href="LICENSE">MIT License</a>
  <br /><br />
  <sub>Mind Anchor — Built for focused, private learning.</sub>
</div>
