# SmartisanX K70E

A non-root, Smartisan-inspired Android launcher and UI experience for Xiaomi Redmi K70E / HyperOS 3.

> This is an independent community project, not affiliated with Smartisan, Xiaomi, or the rights holders of Smartisan OS. It uses original UI code and does not bundle proprietary Smartisan APK assets.

## What this project can do

- Standalone home-screen launcher with app drawer and live app search
- Smartisan-inspired red/white visual language, typography, cards and spacing
- Launch installed apps and set this app as the default Home app
- Multi-page app grid, live app search, drag-to-reorder and app folders
- Dock with up to five pinned apps and configurable ordering
- Folder naming, member ordering, launch and dissolve controls
- Big Bang text splitting, per-item copy and Android PROCESS_TEXT entry point
- Flash Capsule local notes with idea / todo / reminder categories and filtering
- Scheduled capsule notifications using Android alarms and notification permission (inexact delivery may be delayed by Android battery policies)
- Local preferences for appearance and grid density
- GitHub Actions workflow to build a debug APK automatically

## Important system limitation

Without root, a system signature, or vendor integration, a normal app cannot replace HyperOS Settings, notification shade, lock screen, recents, or system dialogs. This project provides a user-installable launcher and app-level UI, not a custom ROM or system overlay.

## Build

Open the project in Android Studio (JDK 17), or run:

```bash
gradle --no-daemon assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions builds the APK on pushes to `main` and manual workflow dispatches. Download it from the workflow run's Artifacts section.

## Install / activate

1. Download `app-debug.apk` from the latest successful Actions run.
2. Install it on the phone (allow installation from the browser/file manager if Android asks).
3. Open **SmartisanX**.
4. Choose it as the default Home app in HyperOS' default-app settings when prompted, or select it under Settings → Apps → Default apps → Home app (wording may vary).

## Device target

- Redmi K70E is the intended test device.
- minSdk 26; compile/target SDK 35.
- HyperOS 3 compatibility still requires a real-device test. The app does not need root.

## Project status

Feature-rich non-root launcher build. A successful CI build proves compilation only; notification permission, alarm delivery under HyperOS battery management, gesture behavior, icon rendering and default-launcher behavior must still be checked on the actual device.
