# Mind Anchor — Privacy Policy

**Mind Anchor** is designed to work completely offline with zero servers, zero accounts, zero ads, and zero analytics.

## Data stored on your device
- Flashcard decks, cards, SM-2 scheduling fields, and review history logs are stored locally in an on-device Room SQLite database (`mind_anchor.db`).
- Reminder preferences (enabled toggle and time), screenshot blocking preference, and biometric unlock toggle are stored in private `SharedPreferences`.
- If you enable App Lock, your 4-digit PIN is never stored or logged in plaintext. Only a random 16-byte salt and SHA-256 hash are stored locally and verified in constant time.

## Offline local notifications
- Daily study reminders use Android's local `AlarmManager` and `BroadcastReceiver`.
- No push notification server (like FCM) or internet connection is used.
- Alarms are automatically restored after device reboot or time-zone changes.

## Permissions
- `POST_NOTIFICATIONS` — optional, used to display daily study reminders and test notifications.
- `RECEIVE_BOOT_COMPLETED` — restores local reminder alarms after device restart.
- `INTERNET` — used **only** when you manually tap **Settings → Check for updates**.
- `REQUEST_INSTALL_PACKAGES` — used **only** if you tap **Download & install** after a newer GitHub Release is found.

## Backups
- `android:allowBackup="false"` disables automatic Android cloud backup of the app database.
- Backups are created only when you explicitly choose **Export backup (JSON)** using Android's file picker (Storage Access Framework). Mind Anchor never uploads backup files anywhere.
