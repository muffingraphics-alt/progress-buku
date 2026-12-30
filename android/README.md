# MuffinFlow Android APK — preview v0.1.0

Android WebView client for the existing MuffinFlow Google Apps Script application. The production website, PWA and Google Sheets are unchanged. APK build recipe: GitHub Actions > Build MuffinFlow Android APK > Run workflow > download the workflow artifact (debug APK).

## Included
- JavaScript/WebView and persistent cookies for existing MuffinFlow login.
- File chooser for Ammy Excel / Word import; downloads, Android back handling and FCM deep links.
- Android 13+ notification permission and optional Firebase Messaging SDK.

## IMPORTANT: FCM is not connected to the live backend yet
- Without a Firebase project configured, the app is a WebView APK without native push.
- Even with Firebase project configuration, receiving actual team notifications REQUIRES authenticated binding of Android FCM token to MuffinFlow account, then server-side FCM HTTP v1 dispatch for chat, production and confirmations. PWA Web Push subscriptions cannot be reused directly.
- Current code stores pending token locally but intentionally does NOT send it unauthenticated or expose it to arbitrary websites.
- Firebase Android config values in GitHub Actions secrets: MF_FIREBASE_API_KEY, MF_FIREBASE_APP_ID, MF_FIREBASE_SENDER_ID, MF_FIREBASE_PROJECT_ID. Keep service-account private keys solely on a trusted backend, NEVER in Android APK or public GitHub.
- An APK alone cannot promise truly instant delivery; Android power restrictions, network state and FCM delivery still apply.
- This is a **debug signed** APK for trial only, not a signed production release.
- Test Google Apps Script login, chat, upload, exports, all Redaksi/Promosi roles and notification routing on physical Android device before rollout.

The source ZIP distributed with this project includes a slightly more detailed WebView implementation and setup instructions.
