# Destiny Now

Offline-first, FOSS, zero-backend Android task manager with ADHD-friendly focus tools, BYO-key Gemini AI (text + live voice + timetable scheduling), and customizable home screen widgets.

- **Package:** `com.destiny.now`
- **Author:** [himanshu07p](https://github.com/himanshu07p)
- **Support:** [Buy Me a Coffee](https://buymeacoffee.com/himanshu07p)
- **License:** [MIT](LICENSE)

## Features
- **Offline-first local storage:** Room DB (v4) with automatic migrations, JSON export/import backup, and `allowBackup="false"`.
- **ADHD Mode:** Energy level tags (`Low` / `Med` / `High`) & filters, gentle shame-free copy (`Still here`), wavy progress indicators, and auto-snooze reminders.
- **Time-blocked tasks:** Optional start & end times with live countdowns.
- **AI Assistant (BYO Gemini key):** Add/update/delete/break down tasks, auto-arrange tasks into a non-overlapping timetable (`apply_timetable`), and Undo every AI edit.
- **Live Voice Mode:** Hands-free voice loop with `SpeechRecognizer`, Gemini TTS (with offline Android TTS fallback), custom AI nickname (default `Destiny`), and `"bye"` exit phrase.
- **Widgets:** Resizable Tasks/Quote/Carousel widget (custom bg image, chip mode, optional mic button toggle) + compact Voice widget.
- **Customization:** Material 3 Expressive theming, dynamic colors, AMOLED black, 12 fonts, motion modes, and switchable launcher icons (`Mono Solid`, `Obsidian`, `Expressive`).

## Build Requirements
- JDK 21
- Android SDK (`compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`)
- Gradle 9.0 CLI

## Build & Install
```powershell
gradle testDebugUnitTest assembleDebug --no-daemon
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.destiny.now/.MainActivity
```

## Contributing
See [CONTRIBUTING.md](CONTRIBUTING.md).
