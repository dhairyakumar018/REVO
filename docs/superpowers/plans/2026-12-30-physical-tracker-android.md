# Physical Tracker (Unified Android App) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use `executing-plans` (inline) or `subagent-driven-development` to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build one offline-first native Android app combining openGym-style workout tracking and Stepsy-style step tracking with strictly separated local data stores, a clean-room Kotlin/Compose codebase, and an OLED dark + acid-lime Gen Z aesthetic.

**Architecture:** Two-module Gradle project: `:core` (pure Kotlin JVM — zero Android dependencies, 100% unit-testable with JUnit) holding all domain models, workout calculations, step aggregation, report computation, and JSON/CSV codecs; `:app` (Android Kotlin + Jetpack Compose + Material 3 + Room + DataStore + Foreground Health Service + AppWidgets + Quick Settings Tile). The default build flavor is `foss` (zero Google Play Services, no `INTERNET` permission).

**Tech Stack:** Kotlin 2.1+, AGP 8.7+, Gradle Wrapper 8.11+, Jetpack Compose (Material 3 BOM), Room (SQLite, distinct `gym_*` and `step_*` table groups), DataStore Preferences, WorkManager, Coroutines/StateFlow, JUnit 4/5 + Robolectric/fake sensor harnesses.

**Spec:** [source-audit-and-licenses.md](../../source-audit-and-licenses.md)

## Global Constraints

- **One Android app**, never a website or two separate apps.
- **Keep personal data local by default**: no `INTERNET` permission in the default `foss` flavor, no telemetry, no credentials, no remote services.
- **Strict data separation**: workout tables (`gym_*`) and step tables (`step_*`) stay independent, with separate CSV exports and clearly namespaced JSON backup sections.
- **Clean-room & license safe**: DO NOT copy openGym's `catalogue/media/` (Gym visual copyright). Preserve `NOTICE.md` attributions. Default `foss` flavor carries zero proprietary Google libraries.
- **No false parity or accuracy claims**: label distance/calorie estimates as heuristics; never treat fake-sensor tests as verified physical device step accuracy.
- **Missing sensor / denied permission safety**: `android.hardware.sensor.stepcounter` uses `android:required="false"`; app always degrades gracefully with an explanation card and manual entry fallback.
- **Prerequisite approval gate**: Android SDK (`platforms;android-35`, `build-tools;35.0.0`, `cmdline-tools`) and Gradle wrapper downloads require user approval before running builds/tests.

## Review Focus

- **Reboot / negative step sensor delta:** hardware `TYPE_STEP_COUNTER` resets to `0` on reboot; first sample or `newValue < lastValue` must yield delta `0` and never subtract or produce negative steps.
- **Formula injection & quoted commas in CSV import/export:** exercise names like `"Bench Press, Close Grip"` or `"=SUM(A1)"` must round-trip safely through RFC 4180 quoting and apostrophe neutralization.
- **Midnight rollover & custom day-start hour:** switching `dayStartHour` (e.g. `0` -> `2`) must not double-count, drop, or orphan steps around the boundary.
- **Assisted / timed / cardio exercises in 1RM & progression:** assisted lifts and non-reps sets must return `null` 1RM and never trigger upward weight progression as load increases.
- **Corrupted JSON backups / partial rows:** null entries, negative steps, NaN/infinite weights, or malformed dates must be dropped with a reported count rather than crashing import or wiping valid rows.

---

## File Structure

- `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `NOTICE.md`
- `core/` (pure Kotlin JVM module)
  - `src/main/kotlin/com/physicaltracker/core/gym/`
    - `GymModels.kt` — `Exercise`, `Routine`, `RoutineSlot`, `Workout`, `WorkoutEntry`, `SetRow`, `BodyweightEntry`, `WeightUnit`, `EffortScale`
    - `StarterCatalogue.kt` — original clean-room synthetic exercise dataset + starter plans (PPL, Upper/Lower, Full Body, 5×5, Bodyweight)
    - `OneRmCalculator.kt` — Epley, Brzycki, Lombardi, O'Conner, Mayhew, Wathan, Lander + weighted ensemble with RIR %1RM map, `REP_CAP=12`, `WEIGHTED_REP_CAP=15`, assisted exclusion
    - `ProgressionEngine.kt` — `off`, `linear`, `greyskull`, `double`, `steady`, `triple`, `time` + lexicographic Epley deload selector (`deloadFactor = 0.9`)
    - `PlateCalculator.kt` — exact quarter-unit integer solver (greedy + DP fallback) for kg/lb inventories
    - `BodyweightAnalytics.kt` — weekly mean, linear interpolation `bodyweightAt`, OLS weekly rate (`21d`, `≥6` weigh-ins, `≥10d` span), corridor status
    - `WorkoutStreak.kt` — weekly streak walk with freeze rules (`off`/`gentle`/`generous`), badges `[4, 12, 26, 52, 104]`
  - `src/main/kotlin/com/physicaltracker/core/steps/`
    - `StepModels.kt` — `StepDay`, `HourlySlot`, `StepAdjustment`, `ReportPeriod`, `ReportBucket`, `PeriodReport`, `Insight`, `DayPartStats`
    - `StepCounterEngine.kt` — `deltaFresh`, reboot reset handling, pause/resume gating, 24-slot hourly bucketing, custom day-start rule (`[22, 23, 0, 1, 2, 3, 4]`)
    - `StepMetrics.kt` — heuristic stride (`heightCm * 0.415f`), distance (km/mi), calories (`steps * weightKg * 0.0005`), milestones (`10k..20M`)
    - `StepReports.kt` — `DaySeries` prefix sums, period bar bucketing, pace-based delta, goal runs, streak calculator, day-part shares
    - `SensorGateway.kt` — interface + `FakeStepSensor` for deterministic JVM & instrumentation tests
  - `src/main/kotlin/com/physicaltracker/core/backup/`
    - `BackupModels.kt` — unified container with distinct `gym` and `steps` payloads + format version
    - `CsvCodec.kt` — RFC 4180 reader/writer, UTF-8 BOM handling, formula neutralization, separate workouts/bodyweight/steps CSV exporters & importers
    - `JsonBackupCodec.kt` — streaming validation, `dropBrokenRows` sanitizer, partial failure counts
- `app/` (native Android module)
  - `src/main/AndroidManifest.xml` (`stepcounter` `required="false"`, `foss` flavor removes `INTERNET`)
  - `src/main/java/com/physicaltracker/app/data/` — Room DB (`GymDao`, `StepDao`), `PreferencesRepository` (DataStore Flows, zero `runBlocking`), `SyntheticSeeder`
  - `src/main/java/com/physicaltracker/app/service/` — `StepCounterService` (foreground `health`), `MidnightRolloverReceiver`, `BootReceiver`, `ActivityFilter` (`foss` no-op / `full` stub), `QuickTileService`
  - `src/main/java/com/physicaltracker/app/widget/` — `CompactStepWidget`, `RingStepWidget` + update helper
  - `src/main/java/com/physicaltracker/app/ui/theme/` — OLED dark + `#A3E635` acid-lime theme, accent presets, tabular numeral styles, press-scale tokens
  - `src/main/java/com/physicaltracker/app/ui/navigation/` — 5-tab bottom bar (`Today`, `Plan`, raised center lime `Start` FAB, `Stats`, `Exercises`)
  - `src/main/java/com/physicaltracker/app/ui/screens/` — `TodayScreen`, `PlanScreen`, `ActiveWorkoutScreen` (with live rest timer), `StatsScreen` (Overview/Steps/Body/Lifts tabs), `ExercisesScreen`, `HistoryScreen`, `SettingsScreen` (with Backup/Import/Export & sensor diagnostics)

---

### Task 1: Project Scaffold & License Notices (Requires SDK/Gradle approval)

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/wrapper/*`, `NOTICE.md`
- Create: `core/build.gradle.kts`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`

**Interfaces:**
- Produces: Gradle modules `:core` (JVM Kotlin) and `:app` (`foss` default flavor + `full` flavor stub).

- [ ] **Step 1: Verify toolchain** — Run `java -version`, confirm `ANDROID_HOME` points to installed SDK 35.
- [ ] **Step 2: Write `NOTICE.md`** documenting openGym (AGPL-3.0), Stepsy (GPL-3.0), Motionmate, Gym visual exclusion, and MIT/OFL choices.
- [ ] **Step 3: Scaffold `:core` and `:app`** with `foss` flavor (no `INTERNET`, `stepcounter` `required="false"`).
- [ ] **Step 4: Run `./gradlew :core:tasks`** — Expected: BUILD SUCCESSFUL.

---

### Task 2: Gym Pure Calculations (`:core/gym`) — TDD

**Files:**
- Create: `core/src/main/kotlin/com/physicaltracker/core/gym/GymModels.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/gym/OneRmCalculator.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/gym/ProgressionEngine.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/gym/PlateCalculator.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/gym/BodyweightAnalytics.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/gym/WorkoutStreak.kt`
- Test: `core/src/test/kotlin/com/physicaltracker/core/gym/*Test.kt`

**Interfaces:**
- Produces:
  - `estimate1RM(weight: Double, reps: Double, formula: OneRmFormula = Epley, rir: Double? = null): Double?`
  - `nextPrescription(cfg: RoutineSlot, history: List<Workout>, policy: ProgPolicy, unit: WeightUnit): Prescription`
  - `plateStack(targetPerSide: Double, inventory: List<PlatePair>): PlateResult`
  - `bodyweightAt(log: List<BodyweightEntry>, epochMs: Long, maxGapDays: Int = 30): Double?`
  - `weightRate(log: List<BodyweightEntry>, nowMs: Long, days: Int = 21): RateResult`
  - `computeWorkoutStreak(workouts: List<Workout>, today: LocalDate, rule: FreezeRule): StreakInfo`

- [ ] **Step 1: Write failing unit tests** covering Epley/Brzycki/weighted formulas, `REP_CAP`, assisted exclusion, linear/double/greyskull progression & deload, plate DP fallback, bodyweight interpolation & OLS rate, streak freezes/badges.
- [ ] **Step 2: Run `./gradlew :core:test`** — Expected: FAIL (missing classes).
- [ ] **Step 3: Implement minimal pure Kotlin classes** matching the verified openGym math rules.
- [ ] **Step 4: Run `./gradlew :core:test`** — Expected: PASS with 0 failures.

---

### Task 3: Step Engine, Metrics & Reports (`:core/steps`) — TDD

**Files:**
- Create: `core/src/main/kotlin/com/physicaltracker/core/steps/StepModels.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/steps/StepCounterEngine.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/steps/StepMetrics.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/steps/StepReports.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/steps/SensorGateway.kt`
- Test: `core/src/test/kotlin/com/physicaltracker/core/steps/*Test.kt`

**Interfaces:**
- Produces:
  - `StepCounterEngine.onSensorReading(rawCounter: Int, eventTimestampMs: Long): StepDeltaResult`
  - `StepMetrics.distance(steps: Int, stepLengthCm: Float, unit: DistanceUnit): Float`
  - `StepMetrics.calories(steps: Int, weightKg: Float): Int`
  - `StepReports.build(series: DaySeries, period: ReportPeriod, today: LocalDate, goal: Int, firstDow: DayOfWeek): PeriodReport`

- [ ] **Step 1: Write failing unit tests** covering initial reading (`delta=0`), reboot reset (`newValue < lastValue -> delta=0`), paused reading, custom day-start hour shift (`0 -> 2`), hourly 24-slot bucketing, `distance`/`calories` heuristics, `DaySeries` prefix sums, period report deltas & streaks, and `FakeStepSensor` replay.
- [ ] **Step 2: Run `./gradlew :core:test`** — Expected: FAIL.
- [ ] **Step 3: Implement minimal step engine & report modules**.
- [ ] **Step 4: Run `./gradlew :core:test`** — Expected: PASS with 0 failures.

---

### Task 4: Backup, CSV & JSON Import/Export (`:core/backup`) — TDD

**Files:**
- Create: `core/src/main/kotlin/com/physicaltracker/core/backup/BackupModels.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/backup/CsvCodec.kt`
- Create: `core/src/main/kotlin/com/physicaltracker/core/backup/JsonBackupCodec.kt`
- Test: `core/src/test/kotlin/com/physicaltracker/core/backup/*Test.kt`

**Interfaces:**
- Produces:
  - `CsvCodec.exportWorkouts(workouts: List<Workout>, unit: WeightUnit): String`
  - `CsvCodec.exportBodyweight(entries: List<BodyweightEntry>, unit: WeightUnit): String`
  - `CsvCodec.exportSteps(days: List<StepDay>): String`
  - `CsvCodec.parseCsv(text: String): List<List<String>>`
  - `JsonBackupCodec.encode(snapshot: BackupSnapshot): String`
  - `JsonBackupCodec.decodeAndSanitize(json: String): DecodeResult`

- [ ] **Step 1: Write failing tests** for RFC 4180 commas/quotes/CRLF/BOM, formula-injection neutralization (`=`, `+`, `-`, `@`), workouts/bodyweight/steps CSV round-trips, Stepsy CSV/JSON format import, and corrupted JSON rows dropped with counts.
- [ ] **Step 2: Run `./gradlew :core:test`** — Expected: FAIL.
- [ ] **Step 3: Implement minimal codecs & sanitizer**.
- [ ] **Step 4: Run `./gradlew :core:test`** — Expected: PASS with 0 failures.

---

### Task 5: Local Persistence, Synthetic Seed & Service Layer (`:app/data`, `:app/service`)

**Files:**
- Create: Room database with distinct `gym_*` (`gym_exercises`, `gym_routines`, `gym_workouts`, `gym_bodyweight`) and `step_*` (`step_daily`, `step_hourly_slots`, `step_adjustments`) tables.
- Create: `PreferencesRepository.kt` (DataStore reactive Flows, zero `runBlocking`).
- Create: `StepCounterService.kt` (foreground `health`, `Sensor.TYPE_STEP_COUNTER`, throttled flushes, pause/timed-pause, fallback when sensor/permission unavailable).
- Create: `MidnightRolloverReceiver.kt`, `BootReceiver.kt`, `ActivityFilter.kt` (`foss` no-op, `full` stub), `QuickTileService.kt`.
- Test: `app/src/test/...` unit/Robolectric tests for permission states, missing sensor fallback, lifecycle pause/resume, and Room migration/separation.

- [ ] **Step 1: Write failing DAO/service tests** using in-memory DB and `FakeStepSensor`.
- [ ] **Step 2: Implement Room entities/DAOs, DataStore repository, `SyntheticSeeder`, and `StepCounterService`**.
- [ ] **Step 3: Run `./gradlew :app:testFossDebugUnitTest`** — Expected: PASS.

---

### Task 6: Gen Z OLED UI, Navigation & Accessibility (`:app/ui`)

**Files:**
- Create: `Theme.kt` (OLED `#000000`, card `#14161A`, raised `#1F2229`, acid-lime `#A3E635` primary with `#0C0E12` on-accent contrast, tabular numerals, optional accent switcher).
- Create: 5-tab `MainScaffold.kt` (`Today`, `Plan`, raised center acid-lime `Start` play FAB, `Stats`, `Exercises`).
- Create: `TodayScreen.kt` (giant step hero + progress bar + goal/kcal/km pills + today's workout card + recovery/streak cards + missing-sensor banner when applicable).
- Create: `ExercisesScreen.kt` (search, body-part/equipment chips, custom exercise creator).
- Create: `PlanScreen.kt` (Fixed Week / Rotation switcher, starter plans, routine editor).
- Create: `ActiveWorkoutScreen.kt` (cards/list view, weight/reps steppers, RIR/RPE chips, warm-up/drop/failure tags, live volume, PR badge, docked rest timer with `-15s / +15s / pause / skip`).
- Create: `StatsScreen.kt` (`Overview`, `Steps`, `Body`, `Lifts` sub-tabs with hourly/daily bar charts, period reports, bodyweight trend chart, e1RM curve).
- Create: `HistoryScreen.kt` (completed sessions, edit/delete) & `SettingsScreen.kt` (units, step goal/stride, day-start hour, rest timer, accent color, JSON/CSV import & export via SAF, sensor/permission diagnostics).
- Accessibility: ≥48dp touch targets, `contentDescription` on all icon buttons/bars, contrast ≥4.5:1 on text and ≥3:1 on large/button text, dynamic font scaling support.

- [ ] **Step 1: Build theme + navigation + core screens wired to real ViewModels & Room Flows**.
- [ ] **Step 2: Run `./gradlew :app:assembleFossDebug :app:lintFossDebug`** — Expected: BUILD SUCCESSFUL, no critical lint errors.

---

### Task 7: Widgets, Verification & Final Documentation

- [ ] **Step 1: Implement `CompactStepWidget` and `RingStepWidget`** + config/update helper reading local step totals without waking the network.
- [ ] **Step 2: Run full verification**: `./gradlew :core:test :app:testFossDebugUnitTest :app:assembleFossDebug`.
- [ ] **Step 3: Emulator / device smoke check** (if emulator/device attached): install APK via `adb`, verify UI flows, permission prompt, missing-sensor fallback, and capture screenshots to review visually.
- [ ] **Step 4: Run code review pass** (`requesting-code-review` principles) and update `README.md` with exact setup/test commands, verified test counts, limitations, and incomplete upstream features.
