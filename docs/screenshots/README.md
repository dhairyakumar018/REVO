# Screenshots

Real Android device/emulator screenshots are not yet committed because this build environment has no attached device or emulator.

To capture screenshots using **isolated synthetic data** after installing `app/build/outputs/apk/foss/debug/app-foss-debug.apk`:

```powershell
adb exec-out screencap -p > docs\screenshots\today-dark.png
adb exec-out screencap -p > docs\screenshots\today-light.png
adb exec-out screencap -p > docs\screenshots\workout-planner.png
adb exec-out screencap -p > docs\screenshots\active-workout.png
adb exec-out screencap -p > docs\screenshots\human-atlas.png
adb exec-out screencap -p > docs\screenshots\exercise-library.png
adb exec-out screencap -p > docs\screenshots\exercise-detail.png
adb exec-out screencap -p > docs\screenshots\training-insights.png
adb exec-out screencap -p > docs\screenshots\health-connect.png
```
