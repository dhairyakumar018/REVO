# Device verification

CI checks the catalogue and its licence metadata, runs the core and app JVM suites, runs Android lint and assembles the FOSS debug app and smoke-test APK. The device checks below require Android. Use a dedicated emulator without accounts or personal data.

## Windows emulator

Use JDK 21, Android SDK command-line tools and a virtualisation-capable x64 Windows host. Accept the relevant Android SDK licences in SDK Manager. Run from the repository root in PowerShell.

```powershell
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$tools = "$sdk\cmdline-tools\latest\bin"
& "$tools\sdkmanager.bat" "platform-tools" "platforms;android-35" "build-tools;35.0.0" "emulator" "system-images;android-36;google_apis;x86_64"
& "$sdk\emulator\emulator.exe" -accel-check
& "$tools\avdmanager.bat" create avd -n REVO_API36 -k "system-images;android-36;google_apis;x86_64" -d pixel_6
& "$sdk\emulator\emulator.exe" -avd REVO_API36 -no-snapshot
```

After boot, open another terminal. Confirm that only the dedicated emulator is connected. The test creates an in-memory Room database, checks repeated replacement and removal, then opens the real launch activity.

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb devices -l
.\gradlew.bat :app:installFossDebug :app:installFossDebugAndroidTest
& $adb -e shell am instrument -w com.physicaltracker.app.debug.test/com.physicaltracker.app.RevoSmokeRunner
```

Expect `REVO smoke passed`. A compilation or install alone does not verify startup.

## Manual regression checks

- Start without permissions. Check Today, the date selector and unavailable readings. Toggle light and dark themes and increase system font size.
- Create a plan, start a workout, enter a set, use the rest timer, background the app, reopen and finish once. Verify history and personal records.
- In airplane mode, search by exercise name, filter by equipment and inspect primary and secondary muscles. Switch Human Atlas sides. Verify the missing-media guide. Attach a synthetic local clip and check pause and resume.
- Export a synthetic backup and restore on a separate disposable profile. Check notes, workouts, totals and duplicate prevention. Never run destructive restore checks on a personal profile.
- For Health Connect, separately grant steps, distance, active energy, exercise and intensity where supported. Include a midnight crossing, a duplicate workout and a recorded zero. Check Today, weekly and monthly Insights before and after two syncs, deleting an imported record and revoking access.
- On the Samsung device compare the same date, timezone, permissions and origins in both apps. Inspect the debug breakdown privately. Do not share that report or use personal records for the [gallery](screenshots/README.md).

A debug APK signed by another debug key cannot update an existing installation. Preserve the original installation and its data. Use the same signing key or a separate test device.
