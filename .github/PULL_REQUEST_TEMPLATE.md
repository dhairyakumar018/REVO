## Summary

Describe the change and the problem it solves.

## Changes

- 

## Checklist

- [ ] Keeps the default `foss` flavor offline-only (no `INTERNET` permission, no Play Services)
- [ ] Keeps step tracking low-energy (no always-running foreground service or persistent tracking notice)
- [ ] No fake/placeholder activity, streaks, or preset routines added
- [ ] Privacy preserved (no sensitive health values logged or exposed; `PRIVACY.md` accurate)
- [ ] Asset licensing verified (no proprietary Gym visual media bundled; `NOTICE.md` updated if needed)
- [ ] Unit tests added/updated for logic changes
- [ ] Verified with `./gradlew :core:test :app:testFossDebugUnitTest :app:assembleFossDebug`

## Testing & Screenshots

Specify what was tested (JVM unit tests, emulator, or physical device + Android version) and attach synthetic-data screenshots for UI changes.
