# Contributing to Kintempo

Thanks for helping improve **Kintempo**! Contributions — bug reports, translations, accessibility improvements, tests, and pull requests — are welcome.

## Project Principles

Please keep these core rules in mind when proposing changes:

1. **Offline-first & privacy-respecting:** The default `foss` flavor must have **zero `INTERNET` permission**, no analytics, no accounts, no ads, and no Google Play Services.
2. **Low-energy & quiet:** Use platform hardware sensors (`TYPE_STEP_COUNTER`) and `WorkManager` periodic syncing. Do not add an always-running foreground service or persistent tracking notification.
3. **Truthful metrics:** Never fabricate activity, streaks, or placeholder workout history. Label step-based distance/calories as estimates and show unavailable metrics honestly.
4. **Clean-room licensing & assets:** All code is licensed under **AGPL-3.0-or-later**. Do **not** submit proprietary assets (such as Gym visual exercise media or ExerciseDB text).

## Local Development Setup

### Prerequisites
- JDK 21 (`JAVA_HOME` configured)
- Android SDK (`platforms;android-35`, `build-tools;35.0.0`, `platform-tools`)
- `local.properties` pointing to your local SDK (`sdk.dir=...`)

### Build & Test Commands

```bash
# Run pure Kotlin domain unit tests
./gradlew :core:test

# Run full verification (domain tests, Android unit tests, FOSS debug APK)
./gradlew :core:test :app:testFossDebugUnitTest :app:assembleFossDebug
```

On Windows, use `.\gradlew.bat` instead of `./gradlew`.

## Workflow

1. Fork the repository and create a topic branch (`git checkout -b fix/my-change`).
2. Write or update unit tests for domain logic in `:core` or `:app/src/test`.
3. Confirm both `:core:test`, `:app:testFossDebugUnitTest`, and `:app:assembleFossDebug` pass.
4. Keep pull requests focused and describe what was tested (specify whether you tested on a physical Android device, emulator, or JVM unit tests only).
5. By submitting a pull request, you agree that your contribution is licensed under **GNU AGPL-3.0-or-later**.

## Reporting Bugs & Ideas

Use the issue forms in `.github/ISSUE_TEMPLATE/` so we have the Android version, device/sensor info, and reproduction steps needed to help quickly.
