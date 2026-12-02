# SmartisanX K70E — Launcher integration plan

## Target

Deliver one installable, non-root launcher for Redmi K70E / HyperOS 3 with a Smartisan-inspired home-screen experience. The app must remain an ordinary user-installed Android application.

## Upstream evaluation

The strongest functional reference found is [RANH-F/Smartisan-original-launcher](https://github.com/RANH-F/Smartisan-original-launcher). It contains a maintained port of the original Smartisan launcher with substantially more complete desktop behavior than this starter app: 12/20-cell layouts, dock, folders, page transitions, themes, icon packs, badges, search and a quick desktop.

It is **not safe to vendor or redistribute its full source tree or APK in this repository yet**. Its [NOTICE](https://github.com/RANH-F/Smartisan-original-launcher/blob/main/NOTICE.md) says there is no repository-wide license, the original Smartisan code/assets remain with their respective rights holders, and the maintainer's non-commercial license draft does not grant new rights. Public visibility is not a redistribution license.

## Integration decision

1. Keep this repository's independently authored app and original UI implementation.
2. Do not copy upstream smali, decompiled resources, original APKs, themes, icons or binaries into this repository.
3. Treat the upstream launcher as the functional benchmark and optional separately installed reference until the maintainers/rightsholders provide an explicit license or written permission covering the exact files and redistribution scope.
4. Reimplement desired behavior in original Kotlin/Compose code where practical; use only assets with clear licenses or newly created assets.
5. Keep system-level HyperOS modifications out of the non-root APK. A normal app cannot replace the system Settings app, notification shade, lock screen or system dialogs.

## Current implementation

- Standalone Home launcher declaration and app listing.
- Search by installed app label.
- User-selectable 3/4/5-column app grid.
- Light/dark appearance preference.
- Installed applications' actual launcher icons are now rendered in the grid instead of placeholder initials.
- GitHub Actions debug APK workflow.

## Next implementation order

1. Verify CI build and fix any compilation failures.
2. Add home-screen workspace model: pages, persistent icon placement and dock.
3. Add drag-and-drop placement, folders and page indicators.
4. Add wallpaper-aware surfaces and a consistent Smartisan-inspired red/white visual system.
5. Add icon shape/size controls and user-provided icon packs with clear asset licensing.
6. Test Home role selection, app visibility, process recreation and gesture navigation on Redmi K70E / HyperOS 3.

## Acceptance boundary

A green CI build confirms compilation only. It does not confirm HyperOS compatibility. Each release must record the workflow result and, when available, real-device checks for launcher selection, app launch, search, rotation, dark mode, gesture navigation and process restart.
