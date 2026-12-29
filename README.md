<div align="center">
  <img src="docs/assets/banner.svg" alt="REVO banner — Become your next self." width="100%" />

  <p>
    <a href="https://github.com/dhairyakumar018/REVO/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/dhairyakumar018/REVO/ci.yml?branch=main&style=flat-square&labelColor=0B0D11&label=CI" alt="CI status" /></a>
    <a href="https://github.com/dhairyakumar018/REVO/releases"><img src="https://img.shields.io/github/v/release/dhairyakumar018/REVO?include_prereleases&style=flat-square&labelColor=0B0D11" alt="Latest release" /></a>
    <img src="https://img.shields.io/badge/platform-Android%208.0%2B%20(API%2026--35)-A3E635?style=flat-square&labelColor=0B0D11" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/stack-Kotlin%20%2B%20Jetpack%20Compose-38BDF8?style=flat-square&labelColor=0B0D11" alt="Kotlin and Jetpack Compose" />
    <img src="https://img.shields.io/badge/network-Offline--Only%20(FOSS)-2EE67D?style=flat-square&labelColor=0B0D11" alt="Offline-Only FOSS" />
    <img src="https://img.shields.io/badge/tests-76%20passing-2EE67D?style=flat-square&labelColor=0B0D11" alt="76 passing unit tests" />
    <img src="https://img.shields.io/badge/license-AGPL--3.0--or--later-FF4D8D?style=flat-square&labelColor=0B0D11" alt="AGPL-3.0-or-later" />
  </p>

  <p>
    <strong>REVO — Become your next self.</strong> A single, offline-first native Android app combining daily step tracking and strength workout logging — no accounts, no cloud sync, no ads, no ongoing tracking notification.
  </p>
</div>

---

## Highlights

- **Dark, Light & System Theme Modes + Launch Animation** — Defaults to matte OLED `#000000` with acid-lime `#A3E635` (plus 4 extra accent presets), selectable **Light** and **System** modes with contrast-adjusted accent text/icons, a skippable heart-ring app-open animation, proper system Back navigation, and a workout close confirmation dialog (`Save draft` / `Discard` / `Keep going`).
- **Triple Nested Heart-Shaped Activity Rings** — Inspired by modern minimalist health dashboards:
  - **Outer ring (Emerald `#2EE67D`):** Steps from the hardware `TYPE_STEP_COUNTER` vs. your daily step goal.
  - **Middle ring (Sky Cyan `#38BDF8`):** Active time from **real logged workout durations only** vs. your active-minute goal.
  - **Inner ring (Coral Pink `#FF4D8D`):** Estimated activity calories (heuristic) vs. your calorie goal.
- **Weekly Activity Report, Calendar & Full Workout History** — Tappable 7-day bar chart clearly distinguishing missing/unrecorded days from recorded `0` steps, partial-week/missing-sensor chips, real workout count, volume, duration, locally calculated personal records (PRs), a concise locally generated insight (vs. last week / most active day), a monthly workout calendar, full browsable workout history with set/rep/duration details, and one-tap **Repeat workout**.
- **Unfinished Session Recovery** — In-progress workout drafts are saved locally in DataStore so accidental closure never loses checked sets (`Resume` / `Discard` banner on `Today`).
- **Interactive Week Strip & Tappable Step Bars** — Jump across days/weeks or tap any bar in the **Weekly steps**, **Week/Month report**, or **Hourly breakdown** charts to inspect that exact day or hour's real recorded count.
- **Quiet, Low-Energy Automatic Step Tracking** — No always-running foreground service, no persistent tracking notice, and no manual step-edit dialog.
  - Live listener attaches **only** while the app is visible (`ON_RESUME..ON_PAUSE`).
  - Periodic background sync runs via `WorkManager` (15-min platform minimum) using the hardware cumulative counter and reboot-safe delta tracking (`elapsedRealtime()` + counter-decrease detection).
- **Clean Fresh Start** — Ships with **0 workouts, 0 bodyweight logs, 0 steps, 0 streaks, and an empty Plan** — only the original 24-exercise catalogue is preloaded so you start with your own real data.
- **Custom Routine Builder & Gym-Floor Controls** — Create, edit, and delete custom routines (per-exercise sets, reps/seconds, starting weight, progression policy), optional `PPL`/`Upper-Lower` starter templates on demand, keep-screen-awake during active workouts, remove exercises mid-session, live PR indicator above prior bests, 7-formula + weighted-ensemble 1RM estimation, quarter-unit integer plate solver, bodyweight interpolation & 21-day OLS weekly rate, and weekly streaks with freezes.
- **Customize · Home & Streak Calendar Sheet** — Reorder Home cards or set each to **Show / Collapsed / Hide**; tap the **Gym streak** card to open a monthly streak calendar with freeze snowflake indicators and flame markers on active weeks.
- **Achievements, Time-of-Day Donut & Local Auto-Backup** — Dedicated **Achievements** screen (records + 20 step milestones from `10k` to `20M`), `Week / Month / Year` step reports with **Best day / Goal reached / Longest goal run**, `Hourly / Daily` toggle reading real historical per-day slots with floating tooltip pills, **Time of day** donut (`Morning / Afternoon / Evening / Night`), and a dedicated **Backup** screen with scheduled local SAF folder auto-backup (`Off / Daily / Weekly`, keep `All / 1–5`), two-step restore preview, and safe **Reset step history**.
- **Exercise Favourites & Equipment Filters** — Filter the exercise catalogue by body part, equipment, or locally saved favourites (`★ Saved`), plus original 2-phase animated geometric form diagrams and optional **user-supplied local photo/video attachment** via Android's Storage Access Framework (`ACTION_OPEN_DOCUMENT`).
- **Strictly Separated Local Data & Safe Backups** — Separate Room table groups (`gym_*` vs. `step_*`), custom daily step goal (`0–100,000` steps), full JSON backup/restore with **two-step preview & overwrite confirmation dialog** (no automatic cloud upload), and RFC 4180 formula-safe CSV exports for **workouts, bodyweight, and steps**.
- **Optional Health Connect Integration** — Connect Android Health Connect (`connect-client:1.1.0-alpha11`) via **Settings → Health Connect** to import all available authorized history (`Activity`, `Workouts`, `Body`, plus opt-in sensitive `Heart & Recovery`, `Sleep`, `Nutrition & Hydration`, and `Other Vitals`) in 30-day paginated batches, with foreground auto-sync (15-min freshness, zero polling), change-token incremental updates, and safe hybrid step reconciliation that never double-counts overlapping local + external steps. See [docs/health-connect.md](docs/health-connect.md).
- **FOSS Offline-by-Design** — Default `foss` flavor includes **no `INTERNET` permission**, **no `ACCESS_NETWORK_STATE`**, **no `POST_NOTIFICATIONS`**, **no `FOREGROUND_SERVICE_HEALTH`**, and zero Google Play Services.

---

## Architecture

<div align="center">
  <img src="docs/assets/architecture.svg" alt="REVO two-module architecture diagram" width="100%" />
</div>

| Module | Responsibility |
|---|---|
| **`:core`** (pure Kotlin JVM, zero Android deps) | `gym/` (`OneRmCalculator`, `PersonalRecords`, `MuscleRecovery`, `ProgressionEngine`, `PlateCalculator`, `ActiveWorkoutDraft`, `BodyweightAnalytics`, `WorkoutStreak`, `StarterCatalogue`), `steps/` (`StepCounterEngine`, `StepBaselineReducer`, `StepAchievements`, `DailyActivityCalculator`, `StepMetrics`, `StepReports`, `FakeStepSensor`), `health/` (`HealthModels`, `StepReconciliationEngine`, `HealthSyncPolicy`), `report/` (`WeeklyActivityReport`), `backup/` (`CsvCodec`, `JsonBackupCodec`, `BackupPreview`), `ui/` (`HomeLayoutConfig`). |
| **`:app`** (Kotlin, Jetpack Compose, Material 3, Room v3, DataStore, WorkManager, Health Connect) | Compose screens (`Today`, `Plan`, `ActiveWorkout`, `Stats`, `Exercises`, `Achievements`, `Settings`, `HealthConnect`, `Backup`), animated `ActivityHeartRings` (SDF level sets) & `ExerciseFormGuide` canvases, `health/` (`HealthConnectManager`, `HealthRecordAdapters`, `HealthSyncCoordinator`), `StepSyncManager` + `StepSyncWorker`, `AutoBackupManager`, `BootReceiver`, `MidnightRolloverReceiver`, and Home Screen widgets (`CompactStepWidgetProvider`, `RingStepWidgetProvider`). |

See [docs/source-audit-and-licenses.md](docs/source-audit-and-licenses.md) for the full upstream reference audit (`openGym` and `Stepsy`) and architecture notes, and [docs/superpowers/plans/2026-12-30-physical-tracker-android.md](docs/superpowers/plans/2026-12-30-physical-tracker-android.md) for the phased build plan.

---

## App Preview & Screenshots

<div align="center">
  <img src="docs/assets/app-preview.svg" alt="REVO illustrated UI layout preview showing Today, Plan, Stats, and Achievements screens" width="100%" />
</div>

> **Honest status:** The graphic above is an **illustrated layout preview** built from the app's design tokens and screen layouts — **not** a captured Android screenshot. This build environment has no attached physical device or Android emulator (`adb devices -l` returned empty).

Once installed on a phone or emulator, capture real screenshots into `docs/screenshots/`:

```powershell
adb exec-out screencap -p > docs\screenshots\today.png
adb exec-out screencap -p > docs\screenshots\plan.png
adb exec-out screencap -p > docs\screenshots\workout.png
adb exec-out screencap -p > docs\screenshots\stats.png
adb exec-out screencap -p > docs\screenshots\exercises.png
```

---

## Permissions & Privacy (Verified from Merged FOSS Manifest)

| Permission / Feature | Present? | Purpose |
|---|---|---|
| `ACTIVITY_RECOGNITION` | Yes | Runtime permission (API 29+) to read the hardware step counter |
| `RECEIVE_BOOT_COMPLETED` | Yes | Clears saved counter baseline after reboot and reschedules `WorkManager` sync |
| `android.hardware.sensor.stepcounter` | **`required="false"`** | Optional so devices without a step sensor still install and run workouts |
| `INTERNET` / `ACCESS_NETWORK_STATE` | **No** | Offline-by-design |
| `POST_NOTIFICATIONS` | **No** | No ongoing tracking notification or notification prompt |
| `FOREGROUND_SERVICE_HEALTH` | **No** | No app foreground service |
| `WAKE_LOCK` / `FOREGROUND_SERVICE` | Transitive (`androidx.work`) | Pulled in by AndroidX `WorkManager` (`SystemForegroundService`); REVO never starts a foreground service or posts a notification |

---

## Build & Test

### Prerequisites
- JDK 21 (`JAVA_HOME` configured)
- Android SDK (`cmdline-tools`, `platforms;android-35`, `build-tools;35.0.0`, `platform-tools`) referenced in `local.properties` (git-ignored)
- Included Gradle Wrapper 8.13 (`./gradlew.bat` / `./gradlew`)

### Commands

```powershell
# Pure Kotlin domain tests (:core)
.\gradlew.bat :core:test --no-daemon

# Full verification: core tests, Android unit tests, and FOSS debug APK
.\gradlew.bat :core:test :app:testFossDebugUnitTest :app:assembleFossDebug --no-daemon

# Install debug APK on an attached device/emulator
adb install -r app\build\outputs\apk\foss\debug\app-foss-debug.apk
```

### Verified Test Suite (`76` tests, `0` failures, `0` errors)

| Test Suite | Tests | Status |
|---|---:|---|
| `core: OneRmCalculatorTest` | 7 | PASS |
| `core: ProgressionEngineTest` | 6 | PASS |
| `core: StepBaselineReducerTest` | 6 | PASS |
| `core: StepCounterEngineTest` | 5 | PASS |
| `core: BackupCodecTest` | 5 | PASS |
| `core: StepReconciliationEngineTest` | 5 | PASS |
| `core: PersonalRecordsTest` | 4 | PASS |
| `core: PlateCalculatorTest` | 4 | PASS |
| `core: StepMetricsAndReportsTest` | 4 | PASS |
| `core: HealthSyncPolicyTest` | 3 | PASS |
| `core: MuscleRecoveryTest` | 3 | PASS |
| `core: WeeklyActivityReportTest` | 3 | PASS |
| `core: BodyweightAnalyticsTest` | 3 | PASS |
| `core: DailyActivityCalculatorTest` | 3 | PASS |
| `core: HealthBackupRoundTripTest` | 2 | PASS |
| `core: StepAchievementsTest` | 2 | PASS |
| `core: WorkoutStreakTest` | 2 | PASS |
| `core: BackupPreviewTest` | 2 | PASS |
| `core: ActiveWorkoutDraftTest` | 1 | PASS |
| `core: HomeLayoutCodecTest` | 1 | PASS |
| `app: AppDomainIntegrationTest` | 3 | PASS |
| `app: ActivityHeartRingsGeometryTest` | 1 | PASS |
| `app: ThemeModeTest` | 1 | PASS |

---

## Honest Limitations & Truthful Metrics

- **No device/emulator runtime test yet:** Real-world `TYPE_STEP_COUNTER` accuracy, `WorkManager` timing under Doze/OEM battery savers, widgets, SAF pickers, and Compose layout rendering have not yet been verified on physical hardware or an emulator.
- **No synthetic step claims:** `FakeStepSensor` tests verify delta/reboot/aggregation math only — not physical step-counting accuracy.
- **Estimates & unavailable metrics:**
  - **Active time** counts **logged workout session durations only**; passive walking duration is not measured.
  - **Activity calories** (`steps * weightKg * 0.0005`) and **distance** (`steps * heightCm * 0.415 / 100_000`) are approximate step-based heuristics, explicitly labeled `est.`.
  - **Total calories** (including resting/BMR energy) is shown honestly as `Unavailable` — no BMR or heart-rate sensor data is tracked.
- **Low-energy background sync trade-offs (without a foreground service):**
  - `WorkManager` enforces a 15-minute minimum period and may be delayed by Doze or aggressive OEM task killers (opening the app catches up immediately from the hardware counter).
  - Because `TYPE_STEP_COUNTER` exposes only cumulative steps since boot, background deltas are credited to the sync hour rather than exact walk timestamps.
  - Steps walked across midnight are credited to the day when the sync runs.
  - Steps walked between the last sync and a device reboot are lost when the hardware counter resets.
  - On some devices, `TYPE_STEP_COUNTER` emits only on the next step; `StepSyncWorker` times out after 4 s to preserve battery.
- **Upgrading from the earliest prototype APK:** That early build seeded synthetic sample history. Upgrades automatically purge tagged sample workouts/bodyweight/unused default routines, and clearing app data once removes any legacy sample step rows.
- **Exercise photo/video media:** `openGym`'s photographic stills/animations are **not** bundled because they are proprietary Gym visual assets excluded from AGPL-3.0. REVO ships original offline vector form diagrams and lets you attach your own local photos/videos.
- **Known minor item:** `TrackerViewModel` initializes `todayIso` once per instance creation.

---

## Contributing & Open Source

Contributions are welcome! Please read:
- [CONTRIBUTING.md](CONTRIBUTING.md) — setup, FOSS rules, and pull request workflow
- [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) — community guidelines
- [SECURITY.md](SECURITY.md) — privacy model and private vulnerability reporting
- [CHANGELOG.md](CHANGELOG.md) — release history and known limitations

### F-Droid Readiness Notes
- `dependenciesInfo { includeInApk = false; includeInBundle = false }` is already configured in [app/build.gradle.kts](app/build.gradle.kts).
- The default `foss` flavor contains zero Google Play Services, zero `INTERNET` permission, and only clean-room AGPL-3.0-or-later code/assets.
- Release signing and reproducible-build verification are not yet configured for a formal F-Droid submission (currently alpha debug builds only).

---

## License & Attribution

REVO is original clean-room code licensed under **GNU AGPL-3.0-or-later** — see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).

Referenced read-only for architecture, calculation, and UX inspiration (no upstream source files copied verbatim):
- **[openGym](https://github.com/DuarteSantos8/openGym)** — Duarte Santos (`AGPL-3.0-or-later`). Note: openGym's Section 7 App Store/Play Store exception does **not** apply to forks or derivative apps. Exercise media (`catalogue/media/`) is © Aliaksandr Makatserchyk / Gym visual and is strictly **excluded**.
- **[Stepsy](https://github.com/nvllz/stepsy)** — nvllz (`GPL-3.0-or-later`), forked from **[Motionmate](https://github.com/0xf4b1/motionmate)** by 0xf4b1.
- **Play Services:** Not bundled in the default `foss` build (`app/src/full/` holds only a no-op seam).
