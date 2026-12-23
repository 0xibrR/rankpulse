# RankPulse Android

A Kotlin Android app for accessing RankPulse through a mobile-friendly native shell. The RankPulse website remains hosted remotely and provides the page content.

## Features

- Branded Android launch screen and app icon using the RankPulse pulse mark.
- Native app bar with RankPulse branding and connection status.
- Bottom navigation for Home, Overview, Monitors, History, and Alerts.
- A loading skeleton while pages and dashboard data load.
- An offline notice with a retry action when internet access is unavailable.
- RankPulse links open in the app; external links open in the device browser.

## Requirements

- Android Studio with Android SDK 37.
- The Gradle Wrapper included in this project (Gradle 9.6.0).
- Minimum supported Android version: Android 8.0 (API 26).
- Application ID: `com.rankpulse.mobile`.

## Open and run the project

1. Open the `RankPulse` project folder in Android Studio.
2. Allow Gradle sync to finish.
3. Run the `app` configuration on an Android emulator or device.

An internet connection is required to load the website content:

- Home: https://rankpulse-api.whitebush-33c646e4.francecentral.azurecontainerapps.io/
- Dashboard: https://rankpulse-api.whitebush-33c646e4.francecentral.azurecontainerapps.io/dashboard

## Build a Debug APK

From PowerShell in the project folder, run:

```powershell
.\gradlew.bat :app:assembleDebug
```

The APK is generated at:

```text
app\build\outputs\apk\debug\app-debug.apk
```

This is a Debug build for development and review. Before publishing or delivering a Release build, configure signing with a key owned by the app owner. Do not commit signing keys or credentials.

## Key files

- `app/src/main/java/com/rankpulse/mobile/MainActivity.kt` — WebView, navigation, loading, and connectivity handling.
- `app/src/main/res/layout/activity_main.xml` — app bar, WebView, loading skeleton, offline panel, and bottom navigation.
- `app/src/main/res/menu/bottom_navigation.xml` — bottom navigation destinations.
- `app/src/main/res/values/themes.xml` — app theme and splash screen.

## Content and connectivity

The app's outer shell and navigation are native Android UI. RankPulse pages are loaded from the website inside a WebView. When internet access is unavailable, the app displays an offline state instead of website content and lets the user retry after connectivity returns.
