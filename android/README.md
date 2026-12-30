# MuffinFlow Android v0.2.0 (preview / internal testing)

APK built in GitHub Actions: `.github/workflows/build-android-apk.yml`. GitHub build artifact contains **debug APK**, not production release.

## Android UI fix
- Uses the existing official MuffinFlow cupcake icon from `install/icon-512.png`.
- Branded app loading screen, system status/navigation bar contrast and safe-area padding.
- Uses the same Google Apps Script URL, roles, sessions and live spreadsheet.
- File upload support, back navigation, downloads and deep-link routing are retained.
- Does NOT replace or modify live Google Apps Script/Sheets.

## Important limitations
- Google's "This application was created by a Google Apps Script user" banner is rendered by the Google-hosted web app. A WebView APK does not remove it legitimately. To eliminate the banner permanently, serve the UI on an application-controlled HTTPS origin and connect to a correctly authenticated server API. This is a larger, security-sensitive redesign.
- Web screens themselves remain the existing MuffinFlow HTML. Responsive refinements of their controls must be made in MuffinFlow.html; this Android version improves system bars and launch experience.
- Firebase Cloud Messaging delivery is NOT enabled in live production. FCM requires per-account token registration after authenticated sign-in and secure server-side FCM HTTP v1 delivery. The Android permission is separate from Chrome. Deleting Chrome browsing data does not revoke Android's app notification permission, but clearing app data or uninstalling resets app state and tokens.
- Never embed a Firebase service-account private key in GitHub public code, an APK, or a client JS file.
- FCM delivery is usually prompt, but no guarantee of zero delay due to offline devices and battery restrictions.

## Trial
1. GitHub Actions `Build MuffinFlow Android APK` -> successful run -> download `MuffinFlow-Android-debug-APK`.
2. Install on one Android test phone and log in with a test account.
3. Check dashboards, mobile scrolling, login persistence, Excel and Word upload, chat, production update, confirmations and downloads.
4. Review keyboard open/close and navigation-bar spacing on gesture and 3-button modes.
5. Do not interpret "Allow notifications" as proof of FCM delivery until backend integration exists.
6. Before distributing to office, configure Firebase, security review token ownership, test pushes to two separate team accounts, verify notification deep links, and produce a separately signed release APK with a protected signing key.

This app is for an internal pilot, not production-ready push notifications.
