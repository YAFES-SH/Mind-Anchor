# Changelog

All notable changes to **Mind Anchor** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-30

### Added
- **Offline-first flashcard decks** stored locally with Room (SQLite) — no accounts, servers, ads, or analytics.
- **SM-2 spaced repetition** engine with recall grades (`Forgot`, `Hard`, `Got it`, `Easy`), full-deck review, and single-card play mode.
- **Flat diagonal-gradient deck cards** with frosted-glass squircle badges, category chips (`General`, `Science`, `Commerce`, `Arts`, and auto-categorization), and custom color palettes.
- **Per-card local reminders** powered by `AlarmManager` with date picker, **Daily** / **Once** scheduling, and automatic restore after reboot or timezone change.
- **Progress & analytics** screen with current/best streaks, 7 / 14 / 30-day activity charts, mastered card count, and recall accuracy distribution.
- **Privacy & app lock** featuring a salted SHA-256 4-digit PIN (constant-time comparison), Fingerprint / Face scan via `BiometricPrompt`, and `allowBackup="false"`.
- **Portable JSON backups** via Android's Storage Access Framework with duplicate-safe merge import.
- **Zero-permission Photo Picker** for local profile avatars.
- **Optional GitHub Releases updater** in Settings (manual check, version comparison, in-app `DownloadManager` install).
- **Performance optimizations**: R8 minification & resource shrinking, explicit ART Baseline Profile (`baseline-prof.txt`), profileable release builds, zero-relayout GPU-animated floating dock, and `Google Sans Flex` static typography.
- **GitHub Actions CI & Release workflows** for automated unit tests and signed release APK publishing.

### Changed
- Set minimum supported OS to **Android 11 (API 30)** through **Android 17 (API 37)** and removed legacy Android 7–10 fallback code.
