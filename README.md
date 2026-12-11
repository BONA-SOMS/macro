# BONA Macro Recorder

A native Android macro recorder for visible, user-controlled automation.

## Features
- Records accessibility-visible click events from the active app.
- Replays recorded clicks through Android AccessibilityService.
- Repeat count: **0 = repeat forever**.
- Adjustable playback speed.
- Floating controls over other apps.
- Status notifications.
- Optional pause when a phone call is ringing or active.

## Setup
1. Open this repository in Android Studio and sync Gradle.
2. Install the app on your Android device.
3. Enable **BONA Macro Accessibility Service** in Android Accessibility settings.
4. Grant **Display over other apps** for floating controls.
5. Grant notification permission on Android 13+.
6. Grant phone-state permission only if you want call-aware pause.

## Limitations
Android does not let ordinary apps silently capture every raw touch in every app. This app records accessibility click events exposed by Android. Some games, custom canvases, secure screens, and apps that block accessibility events may not be recordable. Playback is visible and user-controlled; this project is not an injector, anti-cheat bypass, or hidden input tool.

## Build
Open the project in Android Studio and build the **app** module.

Package: `com.bonasoms.macro`
