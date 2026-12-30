# Contributing to Mind Anchor

Thank you for helping make **Mind Anchor** better! Contributions, bug reports, UI polish, and documentation improvements are warmly welcome.

## Getting Started

1. Fork the repository and create a branch from `main`:
   ```bash
   git checkout -b feat/short-description
   ```
2. Open the project in Android Studio (JDK 17+, Android SDK 37).
3. Make sure your changes support **Android 11 (API 30)** and newer without breaking offline-first privacy.

## Guidelines

- Keep all user data strictly on-device unless a feature explicitly asks for a manual user action.
- Do **not** commit APKs, AABs, keystores, `local.properties`, or secrets.
- Follow Kotlin + Jetpack Compose + Material 3 conventions and keep screen composables modular and smooth.
- Include `Modifier.testTag(...)` and proper `contentDescription` values for new interactive controls.
- Use **Conventional Commits** (for example: `feat(ui): ...`, `fix(reminders): ...`, `perf(dock): ...`, `docs: ...`).

## Before Opening a Pull Request

Run unit tests locally and make sure everything passes:

```bash
./gradlew :app:testDebugUnitTest
```

When opening a PR, describe:
- What changed and why
- Which Android version / device you tested on (if applicable)
- Screenshots for any UI changes

## Reporting Bugs & Suggesting Ideas

- **Bug report:** Use the **Bug Report** issue template (include device model, Android version, and steps to reproduce).
- **Feature request:** Use the **Feature Request** issue template.
- **Security issue:** Please follow [SECURITY.md](SECURITY.md) instead of opening a public issue.
