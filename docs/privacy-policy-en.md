# Privacy Policy — MKlist

**Last updated:** December 2026  
**Developer:** Alisson Junior (`AlissonJr98`)  
**Contact:** https://github.com/AlissonJr98/MKList/issues

## 1. Summary
**MKlist** is designed to work **100% locally on your device**. We **do not collect, store on external servers, sell, or share** any personal data or the contents of your shopping lists.

## 2. Data stored on your device
All shopping lists, items, estimated prices, notes, purchase history, reminders, and app preferences (theme and language) are stored **exclusively in your Android device's local storage** (Room and DataStore).

## 3. Backup & Restore
- **Manual JSON backup:** performed only when you request it using Android's native file picker (*Storage Access Framework*). The file is saved only where you choose.
- **Android Auto Backup:** the app allows Android's standard backup strictly for its local database and user preferences, controlled by your device's system backup settings.

## 4. Network usage & updates
- **Google Play edition:** does not declare the `INTERNET` permission and makes no network requests of its own. Updates are handled by Google Play.
- **GitHub Releases edition:** uses internet access solely to query the public endpoint `https://api.github.com/repos/AlissonJr98/MKList/releases/latest` and download the official APK and `.sha256` checksum when you choose to update. No personal data or user identifiers are sent.

## 5. Permissions
- **Notifications (`POST_NOTIFICATIONS` — optional):** requested only when you schedule a reminder for a shopping list.
- **Install packages (`REQUEST_INSTALL_PACKAGES` — GitHub edition only):** used only to launch Android's package installer after verifying the APK's SHA-256 hash. Completely absent from the Google Play edition.

## 6. Analytics, ads & third parties
MKlist contains **no** ads, trackers, analytics, or telemetry SDKs.

## 7. Children's privacy
Because the app collects no personal data, it is safe for users of all ages.

## 8. Changes to this policy
Any changes to this Privacy Policy will be published on this page with an updated revision date.
