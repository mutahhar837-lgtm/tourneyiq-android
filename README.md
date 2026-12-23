# TourneyIQ for Android

This is a native Android launcher for the original **unchanged** `app.html`.

## What it preserves
- Original user interface, JavaScript, CSS, functions and wording are untouched.
- The app's existing `localStorage` and `IndexedDB` are enabled and retained by Android WebView across app restarts. No accounts or server required.
- JSON import uses Android's file picker; JSON export uses Android's Save As picker.
- Original Google Fonts links are retained, so custom fonts need an Internet connection the first time or where not cached. Core app data remains on the device.

## Build/install APK
1. Install Android Studio with Android SDK Platform 35 and a compatible JDK (17).
2. Extract this ZIP and open the `TourneyIQ_Android` folder in Android Studio.
3. Allow Gradle to sync; the project needs Google Maven and Gradle Plugin downloads if not already installed.
4. Select **Build > Generate Bundle(s) / APK(s) > Generate APK(s)** (or **Build > Build APK(s)** in older versions).
5. Locate `app/build/outputs/apk/debug/app-debug.apk`; copy it to your Android phone and install.

Android 8.0+ is supported. This package is **source**, not a prebuilt APK: Android SDK build tools were not available in the creation environment.

## Storage and backups
- App data is stored privately on the Android device in WebView localStorage/IndexedDB and stays after app closes/restarts.
- Use the existing **Export JSON** icon to save a portable backup and **Import JSON** to restore it.
- Uninstalling the app or clearing its storage deletes stored entries; export a backup first.
- Web browser data created before installation won't automatically transfer to this standalone app. Export from the old app and import into this one.

## Original HTML integrity
`app/src/main/assets/app.html` is an exact copy of the provided file.
