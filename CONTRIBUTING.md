# Contributing to Destiny Now

Thanks for contributing to Destiny Now!

## Guidelines
- Keep the app **offline-first** and **zero-backend**. External network calls are only allowed for the optional BYO-key Gemini AI features.
- Follow existing Material 3 Expressive styling, Kotlin idioms, and Room migration rules (never break existing user data; bump DB version and add a `Migration`).
- Keep PRs focused and small.

## Local Setup
1. Clone the repository.
2. Ensure **JDK 21**, **Android SDK 35**, and **Gradle 9.0** are installed.
3. Run unit tests and build:
   ```powershell
   gradle testDebugUnitTest assembleDebug --no-daemon
   ```

## Pull Request Checklist
- [ ] Code compiles cleanly with zero new errors.
- [ ] `testDebugUnitTest` passes.
- [ ] Any Room schema change includes a `Migration` registered in `di/AppModule.kt`.
- [ ] Clear commit message and PR description.

## Reporting Bugs
Open an issue with device model, Android version, steps to reproduce, and relevant `adb logcat -s DestinyNow` output if applicable.
