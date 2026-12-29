# Launcher

A small Android home screen launcher for keypad phones.

## Features

- Home screen with wallpaper-backed clock/date and optional info (battery, RAM, storage)
- Home screen settings: show/hide clock/date independently (date-only supported), text color (auto/light/dark), position, clock size, time format, date format
- Home quick-launch shortcuts (DPAD Left/Right/Up and left softkey)
- Press number keys on the home screen to open the dialer with the typed digit
- Center DPAD/Enter: open app menu (short press), open recent apps (long press)
- DPAD Down: open status bar (short press), open quick settings (long press)
- App menu (alphabetical grid) with keypad/DPAD navigation
- Long-press an app in the menu to open system App info
- Hide apps from the menu and manage hidden apps (left softkey: open, center: unhide)
- Launcher settings: wallpaper picker (folder filter, auto-crop), home screen settings, shortcuts, hidden apps, backup/restore, and about

## Build

Debug:

```bash
gradle assembleDebug
```

Optimized release (R8 + resource shrinking):

```bash
gradle assembleRelease
```

APK outputs:

```text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

## Install

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Release

Latest GitHub release: [v1.0.4](https://github.com/tmdrkl/launcher.app/releases/tag/v1.0.4)

## Project

- Package: `app.launcher.prime`
- Version: 1.0.4 (versionCode 5)
- Min SDK: 19
- Target/Compile SDK: 35

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE).
