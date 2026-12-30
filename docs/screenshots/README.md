# REVO screenshot gallery

The [capture manifest](manifest.json) contains only genuine device captures. An empty list means no captures have been verified yet.

Use the [dedicated emulator](../device-verification.md) with synthetic data and ADB on PATH. Hide notifications, the keyboard and diagnostic views. Open each desired screen manually, wait for animations to settle and run one command per screen from the repository root.

```powershell
python scripts/capture_screen.py today-dark --synthetic
python scripts/capture_screen.py today-light --synthetic
python scripts/capture_screen.py workout-plan --synthetic
python scripts/capture_screen.py exercise-library --synthetic
python scripts/capture_screen.py human-atlas-front --synthetic
python scripts/capture_screen.py insights --synthetic
```

The script checks emulator status and foreground package, saves the original PNG and records the installed version, API level, display configuration and date. Review every image locally for personal information and third-party media rights before linking it from the README. Never publish real health records or diagnostic screens.
