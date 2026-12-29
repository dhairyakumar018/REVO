# Screenshots

Real Android device/emulator screenshots are not yet committed because this build environment has no attached device or emulator.

To capture screenshots after installing `app/build/outputs/apk/foss/debug/app-foss-debug.apk`:

```powershell
adb exec-out screencap -p > docs\screenshots\today.png
adb exec-out screencap -p > docs\screenshots\plan.png
adb exec-out screencap -p > docs\screenshots\workout.png
adb exec-out screencap -p > docs\screenshots\stats.png
adb exec-out screencap -p > docs\screenshots\exercises.png
```
