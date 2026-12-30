<div align="center">
  <img src="docs/branding/revo-banner.svg" alt="REVO Human — Understand your body. Build your potential." width="100%" />

  <p>
    <a href="https://github.com/dhairyakumar018/REVO/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/dhairyakumar018/REVO/ci.yml?branch=main&style=flat-square&labelColor=10151D&label=build" alt="Build status" /></a>
    <a href="https://github.com/dhairyakumar018/REVO/releases"><img src="https://img.shields.io/github/v/release/dhairyakumar018/REVO?include_prereleases&style=flat-square&labelColor=10151D&label=release" alt="Latest release" /></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-FF7849?style=flat-square&labelColor=10151D" alt="Android 8.0+ (API 26)" />
    <img src="https://img.shields.io/badge/Exercises-5%2C656%20offline-FF7849?style=flat-square&labelColor=10151D" alt="5,656 offline exercises" />
    <img src="https://img.shields.io/badge/Kotlin-2.1.21-8C9CFF?style=flat-square&labelColor=10151D" alt="Kotlin 2.1.21" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-59C7B0?style=flat-square&labelColor=10151D" alt="Jetpack Compose Material 3" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-AGPL--3.0-8794A5?style=flat-square&labelColor=10151D" alt="AGPL-3.0 license" /></a>
  </p>

  <p>
    <strong>REVO</strong> is an open-source, offline-first Android fitness and human-performance tracker that brings daily activity, strength training, anatomical exercise guidance and optional Health Connect synchronization into one privacy-focused experience.
  </p>

  <p><em>Your training. Your health. Your data.</em></p>

  <p>
    <a href="https://github.com/dhairyakumar018/REVO/releases/download/v0.3.0-alpha.1/REVO-0.3.0-alpha.apk">Download 0.3.0 alpha APK</a> ·
    <a href="#features">Features</a> ·
    <a href="#health-connect">Health Connect</a> ·
    <a href="#build-from-source">Build</a> ·
    <a href="PRIVACY.md">Privacy</a>
  </p>
</div>

---

## REVO Motion · 0.3 development build

REVO works offline without a fitness account or a companion app. In **Settings → Activity Tracking**, check your phone’s step sensors and optionally enter weight, height or calibrated step lengths.

- **Today → Timeline** shows when REVO detected walking or running and how those intervals overlap recorded workouts.
- **Record activity** starts a walk, run, ride, indoor cardio session or other timer. Outdoor modes offer GPS, moving time, speed and pace. Pause for breaks.
- **Insights** includes activity history and custom date ranges. Strength training, the Exercise Encyclopedia and Human Atlas work without sensor permissions.

Hardware and Android background limits affect coverage. Automatic detection uses step cadence. It cannot reliably classify every journey. Read the [tracking guide](docs/activity-tracking.md), [calculations](docs/motion-engine.md) and [validation procedure](docs/testing.md). If Android rejects an update, keep the installed app and its data. The [separate preview](https://github.com/dhairyakumar018/REVO/releases/download/v0.3.0-alpha.1/REVO-0.3.0-Preview.apk) uses independent storage and opens with a blank profile. Both APKs are debug builds.

## Explore REVO Human

### Screenshots

<p align="center">
<a href="docs/screenshots/today.png"><img src="docs/screenshots/today.png" width="19%" alt="Today"></a>
<a href="docs/screenshots/plan.png"><img src="docs/screenshots/plan.png" width="19%" alt="Plan"></a>
<a href="docs/screenshots/train.png"><img src="docs/screenshots/train.png" width="19%" alt="Train"></a>
<a href="docs/screenshots/body.png"><img src="docs/screenshots/body.png" width="19%" alt="Body"></a>
<a href="docs/screenshots/insights.png"><img src="docs/screenshots/insights.png" width="19%" alt="Insights"></a>
</p>

*Today · Plan · Train · Human Atlas · Insights*

Captured on an Android 15 emulator with an empty profile (0.3.0). Select a screen to see the full image.

![REVO Human Atlas with front and back muscle highlights and three widget layout previews](docs/assets/revo-atlas-widgets.svg)

*The atlas uses REVO’s [MuscleMap paths](NOTICE.md). The widget illustrations use sample data.*


| Today | Plan and Train | Insights |
| --- | --- | --- |
| Check steps, recorded active time, distance and active calories. Each value shows its source. | Choose from 5,656 exercises, build a routine and log sets with rest timers. | Compare weeks, review monthly activity and revisit workouts. |
| Tap recorded active time for the breakdown. | Explore primary and secondary muscles in Human Atlas. | See when a period includes step estimates. |

[Device verification](docs/device-verification.md) · [Screenshot guide](docs/screenshots/README.md) · [Catalogue sources](docs/catalogue-provenance.md)

## Why REVO?

Most fitness apps require accounts, upload health data to remote servers, clutter the screen with subscriptions, or run persistent background notifications to count steps.

REVO takes a quieter approach:
- **You own your data** — private local Room database, local JSON/CSV backups, zero accounts or cloud servers.
- **Offline-first** — the default `foss` build requests no `INTERNET` permission.
- **Low-energy tracking** — uses step hardware and deferred snapshots. Live background observation and workout recording use a foreground notification.
- **Honest metrics** — starts clean with zero fake history, labels estimates clearly, and distinguishes missing data from recorded `0`s.
- **Built for training** — combines strength logging, anatomical muscle exploration, and offline calculators in one focused app.

---

## Features

### Daily Activity
- Automatic step tracking with reboot-safe delta handling and daily goals (presets + custom `0–100,000`).
- **Recorded active time** combines timed workouts with available Health Connect exercise and intensity intervals. Overlap counts once and crossing midnight splits the time by day.
- Imported daily distance and active calories take priority. Missing measurements use labelled step estimates when available. Total energy stays separate.
- Interactive 7-day week strip, tappable daily/weekly/monthly charts, and 20 cumulative step milestones (`10k` to `20M`).

### Strength Training
- Empty fresh-start **Plan** screen with custom routine builder/editor and optional `PPL` / `Upper-Lower` starter templates.
- Active workout logging with keep-screen-awake, adjustable auto-start rest timer (`15–600s`), barbell plate calculator, live PR detection, and unfinished session recovery.
- Browsable workout history, workout calendar, one-tap **Repeat workout**, and weekly streaks with freezes.

### Exercise Encyclopedia & Detail
- **5,656 offline exercises** (`24` original REVO starter exercises + **`5,632` canonical openGym text exercises** imported at commit `1160bc003c7f568482331a089dcba18e6a472036`: `1,322` MIT ExerciseDB v1 + `4,310` AGPL-3.0-or-later openGym).
- Search with aliases (`RDL`, `OHP`, `BSS`, etc.), body part / category / equipment / kit-profile / saved / custom / media filters, sorting (`Relevance`, `A–Z`, `Recent`, `Most used`), and **2–3 exercise side-by-side comparison**.
- Dedicated **Exercise Detail** screen with **Overview · Technique · Muscles · Progress** tabs, **Technique journal** notes stored in Room, conservative **Progressive overload** suggestions, MuscleMap highlights, estimated 1RM trend, ranked alternatives, and optional user-attached local photo/video playback (lifecycle-paused).
- Media quality selector (`Standard 180px`, `Plus 240px`, `HD 360px`) & storage management without upscaling. Proprietary third-party animations are strictly excluded; see [docs/exercise-media.md](docs/exercise-media.md) and [docs/catalogue-provenance.md](docs/catalogue-provenance.md).

### Human Atlas
- Interactive front and back vector muscle maps (`Body` screen) derived from **MuscleMap (MIT)** covering **19 muscle regions** (including hip abductors and hip adductors, mapped from all openGym target labels).
- Logged training distribution across `Today`, `7 days`, and `30 days` (`1.0` primary, `0.5` secondary sets — never framed as medical recovery, soreness, or injury risk).
- Accessible list-based muscle explorer, Muscle Detail sheet, and real body measurements (local weigh-ins and Health Connect).

### Intelligent Training Tools
- **Smart Workout Builder** — deterministic local routine generator based on target muscles, equipment, and experience (reviewed before saving; no external AI API).
- **Equipment profiles** (`Full Gym`, `Home`, `Dumbbells Only`, `Bodyweight`).
- **Exercise substitution engine** ranking compatible alternatives by muscle overlap and movement mode.
- Offline **Tools** suite: barbell plate calculator, warm-up set suggestions, `%1RM` load table, stopwatch, and interval timer.

### Health Connect
- Optional connection via **Settings → Health Connect** (REVO works completely without it).
- 7 modular data categories (sensitive categories default **OFF** with explicit opt-in).
- Chunked 30-day historical imports (`All available history` default, respecting `READ_HEALTH_DATA_HISTORY`).
- Automatic non-blocking foreground sync (15-min freshness, 30s debounce, single-flight mutex) with change-token incremental updates.
- Hybrid step reconciliation and pause-aware Active Time reconciliation preventing double-counting.
- Two-option disconnect: keep imported local records or delete all imported Health Connect data from REVO.

### Privacy & Customization
- `Dark`, `Light`, and `System` theme modes, 4 accent presets, `Reduced motion`, `Haptic feedback`, and customizable Home dashboard cards (`Show / Collapsed / Hide` + reorder).
- Two-step JSON backup/restore preview, formula-safe CSV exports (workouts, bodyweight, steps), and optional local SAF folder auto-backup.
- **REVO · Steps**, **REVO · Step goal** and **REVO · Daily activity** widgets. The wide widget shows distance and active calories with estimated values marked.

### Add a widget

Long-press an empty area on the home screen, choose **Widgets**, search for **REVO** and drag a size into place. Tap a widget to open the app.

On devices that support third-party lock-screen widgets, edit the lock screen and look for REVO in the widget picker. Availability depends on the phone and launcher. Anyone who can see the lock screen may see the selected metrics. Widgets read local data and refresh on existing sync events.

---

## REVO Human

| Token | Dark | Light |
|---|---|---|
| Obsidian / Canvas | `#10151D` | `#F3F5F7` |
| Slate / Surface | `#1B2430` | `#FFFFFF` |
| Elevated | `#24303D` | `#EFF3F7` |
| Ember / Accent | `#FF7849` | `#C64B24` |
| Ice / Primary Text | `#EDF1F5` | `#10151D` |
| Steel / Secondary Text | `#8794A5` | `#566575` |
| Border | `#303B49` | `#D9E0E7` |

Primary navigation uses five destinations: **Today · Plan · Train · Body · Insights**, with Settings accessible from primary headers. See [docs/revo-human-design.md](docs/revo-human-design.md).

---

## Installation

### Pre-Release APK
A public pre-release is available on GitHub: **[REVO Releases](https://github.com/dhairyakumar018/REVO/releases)** (`v0.2.0-alpha.1` debug pre-release; newer builds are available as CI artifacts from the [GitHub Actions workflow](https://github.com/dhairyakumar018/REVO/actions/workflows/ci.yml)).

- **Minimum Android version:** Android 8.0 Oreo (API 26)
- **Target SDK:** Android 15 (API 35)
- **Health Connect:** Integrated on Android 14+; separate Google Play app on Android 9–13.
- **Note:** Current builds are **debug-signed APKs** intended for testing. REVO is not yet published on Google Play or F-Droid.

To install an APK: download `app-foss-debug.apk` on your Android device, allow installation from your browser or file manager when prompted, and open the file to install.

---

## Health Connect

REVO optionally connects to **Android Health Connect** (`connect-client:1.1.0-alpha11`) strictly on-device.

- All imported records stay in segregated local `hc_*` Room tables — never modifying original records in other apps.
- Overlapping steps and workouts from Samsung Health, Google Fit, or other sources are reconciled using interval timestamps and Health Connect aggregates so duplicates are not double-counted.
- Health Connect may not expose every metric shown in Samsung Health (for example, brief unlogged walking bouts are not written as `ExerciseSessionRecord` entries).
- Full details: [docs/health-connect.md](docs/health-connect.md) and [PRIVACY.md](PRIVACY.md).

---

## Privacy and Offline Functionality

- **No account, no login, no telemetry, no ads, no cloud database.**
- **Default `foss` flavor** declares **no `INTERNET` permission** and **no `ACCESS_NETWORK_STATE` permission**.
- **`android:allowBackup="false"`** prevents automatic Android cloud backups of private health data.
- REVO is a fitness and wellness application, **not** a medical diagnostic tool.

---

## Technology Stack

| Layer | Technology |
|---|---|
| Language | Kotlin `2.1.21` |
| UI Framework | Jetpack Compose (BOM `2025.04.01`), Material 3 |
| Local Database | Room `2.7.1` |
| Preferences | DataStore Preferences `1.1.4` |
| Background Sync | WorkManager `2.10.1` |
| Health Integration | AndroidX Health Connect Client `1.1.0-alpha11` |
| Step Sensor | Android `Sensor.TYPE_STEP_COUNTER` (hardware) |
| Serialization | `kotlinx.serialization` |
| Build System | Gradle `8.13`, Android Gradle Plugin `8.9.1`, JDK `21` |
| Testing | JUnit 4 (`:core:test`, `:app:testFossDebugUnitTest`) |

See [docs/architecture.md](docs/architecture.md) for the module diagram and data flow.

---

## Build from Source

```powershell
git clone https://github.com/dhairyakumar018/REVO.git
cd REVO

# Run all JVM unit tests and build the offline FOSS debug APK
.\gradlew.bat :core:test :app:testFossDebugUnitTest :app:assembleFossDebug --no-daemon

# Run Android lint
.\gradlew.bat :app:lintFossDebug --no-daemon

# Install on an attached Android device or emulator
adb install -r app\build\outputs\apk\foss\debug\app-foss-debug.apk
```

Requires **JDK 21** and the **Android SDK** (`platforms;android-35`, `build-tools;35.0.0`).

---

## Roadmap

### Completed
- [x] REVO Human design system (`Dark`, `Light`, and `System` modes)
- [x] 5-destination navigation (`Today`, `Plan`, `Train`, `Body`, `Insights`)
- [x] Hardware step tracking with low-energy `WorkManager` sync (no persistent notification)
- [x] Optional Android Health Connect integration with historical imports and change tokens
- [x] Hybrid step reconciliation and pause-aware Active Time reconciliation
- [x] Interactive front/back Human Atlas (MIT MuscleMap vector geometry)
- [x] Custom routine builder, local Smart Workout Builder, rest timer, draft recovery, and offline Tools suite
- [x] Local JSON/CSV backup and safe two-step restore
- [x] Full 5,656-exercise offline encyclopedia (`1,322` MIT + `4,310` AGPL-3.0 + `24` REVO) with Room v4 migration
- [x] Exercise comparison, technique journal, and conservative progressive overload suggestions

### In Progress / Pending Verification
- [x] Android emulator captures of all five main tabs
- [ ] Physical Android device verification
- [ ] Full-text SQLite FTS4 search indexing & custom collection creation UI

### Planned
- [ ] Drop-sets, supersets, and drag-reorder in Active Workout
- [ ] Local workout summary share-card export
- [ ] Downloadable, license-verified animated exercise media packs
- [ ] Release signing and F-Droid reproducible-build packaging
- [ ] Optional `compileSdk = 36` + `connect-client 1.2.x` evaluation for `ActivityIntensityRecord`

---

## Contributing

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), and [SECURITY.md](SECURITY.md) before opening a pull request. Please never include personal health data, credentials, or copyrighted exercise media in issues or PRs.

---

## Credits and Attribution

- **[MuscleMap](https://github.com/melihcolpan/MuscleMap)** — Melih Colpan (`MIT License`). Front and back anatomical outlines used in Human Atlas.
- **[openGym](https://github.com/DuarteSantos8/openGym)** — Duarte Santos (`AGPL-3.0-or-later`). Architectural and UX reference; proprietary Gym visual media (`catalogue/media/`) is strictly **excluded**.
- **[Stepsy](https://github.com/nvllz/stepsy)** — nvllz (`GPL-3.0-or-later`, forked from [Motionmate](https://github.com/0xf4b1/motionmate)). Behavioral reference for low-energy step counting.

See [NOTICE.md](NOTICE.md), [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md), and [docs/exercise-media.md](docs/exercise-media.md) for complete notices.

---

## License

REVO is licensed under the **GNU Affero General Public License v3.0 or later (`AGPL-3.0-or-later`)**. See [LICENSE](LICENSE).

Developed by **Dhairya Kumar** — [@dhairyakumar018](https://github.com/dhairyakumar018)
