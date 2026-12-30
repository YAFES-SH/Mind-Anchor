# Mind Anchor — Privacy Policy

**Mind Anchor** is designed to work completely offline with zero servers, zero accounts, zero ads, and zero analytics.

## Data stored on your device
- Flashcard decks, cards, SM-2 scheduling fields, reminder settings, and review history logs are stored locally in an on-device Room SQLite database (`mind_anchor.db`).
- Profile details (display name, study focus, theme preference), onboarding state, and biometric unlock preferences are stored in private `SharedPreferences`.
- If you pick a profile photo, it is selected via the zero-permission Android Photo Picker (or Gallery fallback), downsampled locally, and stored inside Mind Anchor's private app storage.
- If you enable App Lock, your 4-digit PIN is never stored or logged in plaintext. Only a random 16-byte salt and SHA-256 hash are stored locally and verified in constant time.

## Offline local notifications
- Per-card reminders (**Daily** or **Once**) use Android's local `AlarmManager` and `BroadcastReceiver`.
- No push notification server (such as FCM) or internet connection is used.
- Alarms are automatically restored after device reboot or time-zone changes.

## Permissions
- `POST_NOTIFICATIONS` — optional (Android 13+), used only to display your scheduled card reminders.
- `RECEIVE_BOOT_COMPLETED` — restores local reminder alarms after a device restart.
- `INTERNET` — used **only** when you manually tap **Settings → Check for updates** or open **Release notes**.
- `REQUEST_INSTALL_PACKAGES` — used **only** if you tap **Download & install** after a newer GitHub Release is found.

## Backups
- `android:allowBackup="false"` disables automatic Android cloud backup of app data.
- Backups are created only when you explicitly choose **Settings → Export backup file** using Android's Storage Access Framework. Mind Anchor never uploads backup files anywhere.

## Contact
Questions about privacy can be sent to **mdyafes09@gmail.com**.
