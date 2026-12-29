# Launcher

A small Android home screen launcher for keypad phones.

## Features

- Home screen with clock/date and 4 quick-launch app slots (horizontal, bottom-centered)
- Press number keys on the home screen to open the dialer with the typed digit
- App menu (alphabetical grid) with keypad/DPAD navigation
- Hide/unhide apps from the menu
- Long-press an app to open system App info
- Configurable number-key shortcuts (menu screen)
- DPAD home quick-app shortcuts (menu screen)
- Status bar shortcut from the home screen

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

Latest GitHub release: [v1.0.3](https://github.com/tmdrkl/launcher.app/releases/tag/v1.0.3)

## Project

- Package: `app.launcher.prime`
- Version: 1.0.3 (versionCode 4)
- Min SDK: 19
- Target/Compile SDK: 35

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE).
