<div align="center">
  <img src="docs/assets/banner.svg" alt="REVO Human — Understand your body. Build your potential." width="100%" />

  <p>
    <a href="https://github.com/dhairyakumar018/REVO/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/dhairyakumar018/REVO/ci.yml?branch=main&style=flat-square&labelColor=10151D&label=CI" alt="CI status" /></a>
    <a href="https://github.com/dhairyakumar018/REVO/releases"><img src="https://img.shields.io/github/v/release/dhairyakumar018/REVO?include_prereleases&style=flat-square&labelColor=10151D" alt="Latest release" /></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-FF7849?style=flat-square&labelColor=10151D" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.1.21-8C9CFF?style=flat-square&labelColor=10151D" alt="Kotlin 2.1.21" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-59C7B0?style=flat-square&labelColor=10151D" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/tests-98%20passing-64C98A?style=flat-square&labelColor=10151D" alt="98 passing unit tests" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/license-AGPL--3.0--or--later-8794A5?style=flat-square&labelColor=10151D" alt="AGPL-3.0-or-later" /></a>
  </p>

  <p>
    <strong>REVO</strong> is an offline-first, privacy-focused Android fitness application designed to help you understand your body, track daily movement, plan workouts and monitor training progress without relying on mandatory cloud services.
  </p>
</div>

## Table of Contents

- [Overview](#overview)
- [Screenshots](#screenshots)
- [Features](#features)
- [REVO Human Design](#revo-human-design)
- [Health Connect Integration](#health-connect-integration)
- [Human Atlas & Exercise Media](#human-atlas--exercise-media)
- [Privacy & Offline Architecture](#privacy--offline-architecture)
- [Technology Stack & Architecture](#technology-stack--architecture)
- [Installation & Build from Source](#installation--build-from-source)
- [Permissions](#permissions)
- [Roadmap](#roadmap)
- [Contributing](#contributing)
- [Asset Attribution](#asset-attribution)
- [License & Developer](#license--developer)

---

## Overview

REVO combines automatic low-energy step counting, structured strength training, an interactive anatomical **Human Atlas**, offline fitness calculators, and optional **Android Health Connect** synchronization in a single native Android app.

It starts completely clean — **zero fabricated workouts, zero fake streaks, and an empty Plan** — with no account, no cloud database, no analytics, and no persistent tracking notification.

## Screenshots

> **Status:** No physical Android device or emulator is attached in the current CI/build environment, so captured device screenshots are not yet stored in `docs/screenshots/`. The graphic below is an **illustrated layout preview** (design schematic only, not a device screenshot).

<div align="center">
  <img src="docs/assets/app-preview.svg" alt="REVO illustrated UI layout preview — schematic only" width="100%" />
</div>

To contribute real screenshots using isolated synthetic data:

```powershell
adb exec-out screencap -p > docs\screenshots\today-dark.png
adb exec-out screencap -p > docs\screenshots\human-atlas.png
adb exec-out screencap -p > docs\screenshots\active-workout.png
adb exec-out screencap -p > docs\screenshots\health-connect.png
```

## Features

All items below are **implemented in source and covered by JVM unit tests** where applicable. Incomplete items are listed under [Roadmap](#roadmap).

### Movement and Activity
- Automatic hardware step counting (`TYPE_STEP_COUNTER`) with reboot-safe delta tracking and low-energy `WorkManager` sync (15-min minimum, no ongoing foreground notification).
- Daily step goals (presets + custom `0–100,000`), segmented progress track, and interactive 7-day week strip.
- **Reconciled Active Time** combining local timed workouts and Health Connect `ExerciseSessionRecord` / `EXERCISE_DURATION_TOTAL` aggregates with overlap deduplication and midnight-crossing splitting.
- Step-based distance and calorie estimates (explicitly labeled as estimates; resting BMR / total calories honestly marked unavailable unless imported).
- Historical daily/weekly/monthly reports with tappable charts distinguishing missing records from confirmed `0` steps.
- 20 cumulative step milestones (`10k` to `20M`) and personal step records in **Achievements**.

### Training
- Empty fresh-start **Plan** screen with custom routine builder/editor, optional `PPL` / `Upper-Lower` starter templates, and a local deterministic **Smart Workout Builder** (review before saving).
- Active workout logging with keep-screen-awake, adjustable auto-start rest timer (`15–600s`), barbell plate calculator, live PR indicators, and **unfinished session recovery** across app closures.
- Browsable workout history, workout detail view, one-tap **Repeat workout**, monthly workout calendar, and weekly streaks with freezes.
- **24-exercise original catalogue** with search aliases (`RDL`, `OHP`, `BP`, etc.), body part / equipment / favourite filters, custom exercise creation, and a dedicated **Exercise Detail** screen.
- Offline **Tools** suite: barbell plate calculator, warm-up set suggestions, `%1RM` table, stopwatch, and interval timer.

### Human Atlas
- Interactive front and back anatomical muscle map (`Body` screen) derived from **MuscleMap (MIT)** covering **17 muscle regions**.
- Logged training distribution across `Today`, `7 days`, and `30 days` (`1.0` primary, `0.5` secondary working sets — never claimed as medical recovery, soreness, or injury risk).
- Accessible list-based muscle explorer, Muscle Detail bottom sheet, and real body measurements (REVO weigh-ins + Health Connect).

### Health Connect
- Optional connection via **Settings → Health Connect** (REVO works fully without it).
- 7 modular data categories (sensitive categories default **OFF** with explicit opt-in).
- Paginated 30-day historical imports (`All available history` default, respecting `READ_HEALTH_DATA_HISTORY`).
- Automatic non-blocking foreground sync (15-min freshness, 30s debounce, single-flight mutex) with change-token incremental updates and expired-token recovery.
- Hybrid step reconciliation (`StepReconciliationEngine`) and pause-aware Active Time reconciliation (`ActiveTimeReconciler`) that prevent double-counting overlapping local and imported records.
- Two-option disconnect: keep imported records locally or delete all imported Health Connect data from REVO.

### Privacy & Customization
- Offline-first private Room v3 storage with non-destructive migrations (`1 → 2 → 3`).
- `Dark`, `Light`, and `System` theme modes, 4 accent presets, `Reduced motion`, `Haptic feedback`, and customizable Home dashboard cards (`Show / Collapsed / Hide` + reorder).
- Two-step JSON backup/restore preview, formula-safe CSV exports (workouts, bodyweight, steps), and optional scheduled local SAF folder auto-backup.

## REVO Human Design

| Role | Dark | Light |
|---|---|---|
| Canvas | `#10151D` | `#F3F5F7` |
| Surface | `#1B2430` | `#FFFFFF` |
| Elevated | `#24303D` | `#EFF3F7` |
| Signature Accent | `#FF7849` | `#C64B24` |
| Primary Text | `#EDF1F5` | `#10151D` |
| Secondary Text | `#8794A5` | `#566575` |
| Border | `#303B49` | `#D9E0E7` |

Semantic data colors distinguish movement/training (`#FF7849`), heart (`#F06A80`), sleep (`#8C9CFF`), recovery observations (`#59C7B0`), hydration (`#55B8E8`), positive (`#64C98A`), warning (`#E9B65D`), and error (`#EF6666`). See [docs/revo-human-design.md](docs/revo-human-design.md).

## Health Connect Integration

Full setup, reconciliation rules, supported record types, database tables, and limitations are documented in [docs/health-connect.md](docs/health-connect.md).

- Health Connect may not expose every metric shown in Samsung Health or Google Fit (for example, brief unlogged walking bouts are not written as `ExerciseSessionRecord` entries).
- `ActivityIntensityRecord` requires `connect-client 1.2.0-alpha+` and newer platform APIs; on `compileSdk = 35` / `connect-client:1.1.0-alpha11`, REVO uses `ExerciseSessionRecord` + `ExerciseSessionRecord.EXERCISE_DURATION_TOTAL`.

## Human Atlas & Exercise Media

- Front and back vector anatomy is derived from [**MuscleMap**](https://github.com/melihcolpan/MuscleMap) by Melih Colpan (**MIT License**; see [NOTICE.md](NOTICE.md)).
- Proprietary **Gym visual** illustrations/animations from `openGym` are **strictly excluded**. Exercises without a separately verified open-license animation honestly display MuscleMap highlights, text cues, and optional user-attached local photos/videos via Android SAF. See [docs/exercise-media.md](docs/exercise-media.md).

## Privacy & Offline Architecture

See [PRIVACY.md](PRIVACY.md) for the complete privacy policy. Key guarantees:
- No account, login, remote backend, analytics SDK, or ad SDK.
- Default `foss` flavor includes **zero `INTERNET` permission** and `android:allowBackup="false"`.
- REVO is a fitness and wellness app, not a medical diagnostic tool.

## Technology Stack & Architecture

- **Languages & UI:** Kotlin `2.1.21`, Jetpack Compose (BOM `2025.04.01`), Material 3
- **Persistence:** Room `2.7.1` (non-destructive v3 schema), DataStore Preferences `1.1.4`
- **Background & Sensors:** WorkManager `2.10.1`, Android `Sensor.TYPE_STEP_COUNTER`
- **Health Sync:** AndroidX Health Connect Client `1.1.0-alpha11`
- **Serialization & Testing:** `kotlinx.serialization`, Coroutines, JUnit 4 (`:core:test`, `:app:testFossDebugUnitTest`)
- **Build:** AGP `8.9.1`, Gradle `8.13`, JDK `21`, `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`

```mermaid
flowchart LR
    S["TYPE_STEP_COUNTER"] --> SM["StepSyncManager / Worker"]
    HC["Health Connect SDK"] --> HSC["HealthSyncCoordinator"]
    SM --> DB["Room v3 (step_*, gym_*, hc_*)"]
    HSC --> DB
    DS["DataStore Preferences"] --> VM["TrackerViewModel"]
    DB --> CORE[":core Reconciliation & Domain"]
    CORE --> VM
    VM --> UI["REVO Human Compose UI (5 Tabs)"]
```

## Installation & Build from Source

```powershell
# Prerequisites: JDK 21, Android SDK (platform 35, build-tools 35.0.0)
git clone https://github.com/dhairyakumar018/REVO.git
cd REVO

# Run all unit tests and build the FOSS debug APK
.\gradlew.bat :core:test :app:testFossDebugUnitTest :app:assembleFossDebug --no-daemon

# Optional: install on an attached Android device or emulator
adb install -r app\build\outputs\apk\foss\debug\app-foss-debug.apk
```

Latest verified suite: **`98/98` passing** (`0` failures, `0` errors across `26` JUnit XML suites).

## Permissions

- `ACTIVITY_RECOGNITION` — optional runtime permission (API 29+) for automatic hardware step counting.
- `RECEIVE_BOOT_COMPLETED` — resets step baseline and reschedules `WorkManager` after reboot.
- `android.permission.health.READ_*` — read-only Health Connect permissions requested **only** when you connect and enable categories (including opt-in `READ_HEALTH_DATA_HISTORY`).
- **Not requested in `foss`:** `INTERNET`, `ACCESS_NETWORK_STATE`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE_HEALTH`.

## Roadmap

### Available Now
- REVO Human design system (dark/light/system), 5-tab navigation, Human Atlas (17 regions), Exercise Detail, Smart Workout Builder, Tools suite, Health Connect integration, hybrid step & Active Time reconciliation, local backup/restore, home-screen step widgets.

### Planned / In Development
- Physical-device verification & real `docs/screenshots/` captures.
- Drop-sets, supersets, exercise drag-reorder, and local workout share-card image export in Active Workout.
- 16-week consistency heatmap directly integrated into `Insights` overview & workout-time breakdown enhancements.
- Downloadable, license-verified open-source animated exercise media packs (hosted externally).
- Signed release builds & F-Droid reproducible-build packaging.

### Research / Experimental
- Upgrading to `compileSdk = 36` + `connect-client 1.2.x` to evaluate `ActivityIntensityRecord`.
- Optional companion wearable integrations.

## Contributing

Contributions are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), and [SECURITY.md](SECURITY.md).

## Asset Attribution

- **MuscleMap** — Melih Colpan (`MIT License`, anatomical vector geometry; full text in [NOTICE.md](NOTICE.md)).
- **openGym** — Duarte Santos (`AGPL-3.0-or-later`, read-only architectural reference; Gym visual media strictly excluded).
- **Stepsy** — nvllz (`GPL-3.0-or-later`, read-only behavioral reference; forked from Motionmate by 0xf4b1).

## License & Developer

Licensed under **GNU AGPL-3.0-or-later** — see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).  
Developed by **Dhairya Kumar** — <https://github.com/dhairyakumar018/REVO>
