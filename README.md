# Launcher

A small Android home screen launcher for keypad phones.

## Features

- Home screen with clock/date and 4 quick-launch app slots (horizontal, bottom-centered)
- Press number keys on the home screen to open the dialer with the typed digit
- App menu (alphabetical grid) with keypad/DPAD navigation
- Hide/unhide apps from the menu
- Uninstall apps from the menu options
- Long-press an app to open system App info
- Configurable number-key shortcuts (menu screen)
- Set wallpaper from launcher options
- Status bar shortcut from the home screen

## Build

```bash
gradle assembleDebug
```

APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Install

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Project

- Package: `app.launcher.prime`
- Min SDK: 19
- Target/Compile SDK: 35

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE).
