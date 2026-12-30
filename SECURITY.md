# Security Policy

## Reporting a Vulnerability

If you discover a security issue in **Mind Anchor**, please report it privately instead of opening a public issue:

- **Email:** mdyafes09@gmail.com
- **Subject:** `[Mind Anchor Security] <short summary>`

Please include steps to reproduce and the affected Android version / app version so the issue can be investigated quickly.

## Security Design Highlights

- **Offline-first storage:** All decks, cards, and review logs remain strictly on-device with `android:allowBackup="false"`.
- **PIN protection:** App Lock stores only a 16-byte random salt and SHA-256 hash, compared in constant time via `MessageDigest.isEqual`.
- **Zero-permission photo selection:** Profile images use the Android Photo Picker without requesting broad storage permissions.
- **No committed signing keys or debug APKs:** Signing credentials are provided solely through environment variables or GitHub Actions secrets.
