## Summary

Describe the change and the problem it solves.

## Checklist

- [ ] Keeps the default `foss` flavor offline-only (no `INTERNET` permission, no Play Services)
- [ ] Keeps step tracking low-energy (no always-running foreground service or persistent tracking notice)
- [ ] No fake/placeholder activity, streaks, or preset routines added
- [ ] No proprietary assets bundled (AGPL-3.0-or-later clean-room compliance)
- [ ] Unit tests added/updated for logic changes
- [ ] Verified with `./gradlew :core:test :app:testFossDebugUnitTest :app:assembleFossDebug`

## Testing Notes

Specify what was tested (e.g. JVM unit tests only, emulator, or physical device + Android version).
