## 0.3.1

Prefer confirmed imported step totals, isolate a preferred activity exporter, compare phone and platform counts, refresh deleted aggregates and guard midnight gaps.

## 0.3.0 · Unreleased

Standalone REVO Motion, optional GPS recording, local timeline, calibration and opt-in workout export. Room v5 adds activity intervals without changing existing workout rows.

# Changelog

All notable changes to **REVO** (formerly Physical Tracker / FORMA / Kintempo) are documented here following [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased] — Candidate `0.2.0-alpha.1`

### Activity corrections

- Today and Insights use daily imported distance and active calories before step estimates.
- Recorded active time merges intensity, exercise and local workout intervals. Historical refreshes preserve complete calendar days at chunk boundaries.
- Catalogue repair counts imported exercises separately from custom and starter rows.

### Added
- **REVO Human design system**: deep navy/graphite dark palette (`#10151D` / `#1B2430` / `#24303D`), ember-orange signature accent (`#FF7849`), semantic data colors, designed light mode (`#F3F5F7` / `#FFFFFF` / `#C64B24`), `revo.` wordmark, adaptive/monochrome launcher icons, spacing/radius tokens, and `Reduced motion` setting.
- **5-destination navigation**: `Today · Plan · Train · Body · Insights` replacing the oversized center floating Play button, with Settings accessible from primary screen headers.
- **Human Atlas (`Body` screen)**: interactive front and back muscle map derived from **MuscleMap (MIT License, Copyright (c) 2026 Melih Colpan)** covering 17 muscle regions, `Today / 7d / 30d` logged training distribution, accessible list-based muscle selector, Muscle Detail bottom sheet, and real body measurements.
- **Optional Android Health Connect integration** (`connect-client:1.1.0-alpha11`): 7 modular data categories (sensitive categories default OFF), paginated 30-day historical imports, automatic non-blocking foreground sync (15-min freshness, 30s debounce, single-flight mutex), incremental change-token updates, and two-option disconnect (keep or delete imported records).
- **Hybrid step reconciliation (`StepReconciliationEngine`)**: interval-level deduplication with conservative daily-max fallback when timestamps are missing.
- **Active Time synchronization & reconciliation (`ActiveTimeReconciler`)**: aggregates `ExerciseSessionRecord.EXERCISE_DURATION_TOTAL` (pause-aware), clips midnight-crossing sessions across local calendar days, merges overlapping local and imported intervals via union (e.g. `30m walk + 45m REVO gym + 45m imported duplicate = 75m`), clears stale aggregates on deletion, and displays `—` honestly when no timed records exist.
- **Dedicated `ExerciseDetailScreen`** with MuscleMap primary/secondary highlights, lifecycle-aware user-attached local photo/video playback, execution cues, estimated 1RM trend, and exercise alternatives.
- **Local rule-based `SmartWorkoutBuilder`** inside `Plan`, search aliases (`RDL`, `OHP`, `BP`, etc.) via `ExerciseSearch`, **Onboarding** (auto-skipped for existing users), **Tools** suite (plate calc, warm-up sets, `%1RM` table, stopwatch, interval timer), **Tracking diagnostics**, **Exercise media & credits** screen, and `ExerciseMediaManifest`.
- Comprehensive documentation: `PRIVACY.md`, `docs/health-connect.md`, `docs/exercise-media.md`, `docs/revo-human-design.md`, and exercise issue templates.

### Changed
- `Today` dashboard replaces oversized heart rings with a compact **Daily Movement** performance card (step count hero + 20-segment goal track) plus a tappable Front/Back **Human Overview** and optional **Health Connect** snapshot.
- `Settings` reorganized into Appearance, Activity, Training, Health Connect, Exercise media, Data & privacy, and About REVO.
- Room database upgraded non-destructively to **v3** (`MIGRATION_2_3`) adding segregated `hc_*` tables (`hc_records`, `hc_workouts`, `hc_step_days`, `hc_step_intervals`, `hc_sync_checkpoints`).
- Unit test suite expanded from `59` to **`98` passing JVM tests** (`0` failures, `0` errors).

### Fixed
- **Active Time Health Connect sync**: previously counted only local `gym_workouts`, ignored `hc_workouts` and `EXERCISE_DURATION_TOTAL`, and did not split midnight-crossing sessions across days.
- Resolved `Today` card `Active time` provenance readout and added an inline methodology tooltip (`Active time ⓘ`).
- Fixed `ActivityHeartRings` stroke spacing using SDF level-set geometry.
- Updated `WeeklyActivityReport` to share reconciled `ActiveTimeDayResult` values with `Today`.

### Security
- Added `.env`, `*.pem`, `*.p12`, `*.log`, `*.bak`, and `*.db*` exclusions to `.gitignore`.
- Documented `PRIVACY.md`, `allowBackup="false"`, read-only Health Connect permissions, and excluded proprietary Gym visual assets.

## [0.1.0-alpha.1] - 2026-12-30

Initial public open-source alpha release (**debug build; not yet verified on physical Android hardware**).

### Added
- Unified offline-first Android app (Kotlin, Jetpack Compose, Material 3, Room v2, DataStore, WorkManager) combining strength workout tracking and daily step counting with strictly segregated `gym_*` and `step_*` tables.
- Triple nested heart-shaped activity rings (`Steps`, logged workout `Active time`, estimated `Act. cal`) with interactive week strip and tappable weekly/report/hourly step charts.
- Low-energy hardware `TYPE_STEP_COUNTER` tracking via `ON_RESUME..ON_PAUSE` observation and periodic `WorkManager` sync (15-min minimum) — no foreground service, persistent tracking notification, or manual step edit dialog.
- Clean fresh start (zero fake activity, streaks, or preset routines) with an original 24-exercise catalogue, animated offline vector form guides, and optional user-supplied local photo/video attachment.
- Starter plans (`PPL`, `Upper/Lower`) on demand, progression policies, 7-formula + weighted-ensemble 1RM estimation, in-workout barbell plate calculator, adjustable auto-start rest timer (`15s–600s`), and bodyweight analytics.
- Unified **Weekly Activity Report** with tappable 7-day chart distinguishing missing vs. recorded `0` days, workout count, volume, duration, locally calculated PRs, and locally generated insights.
- Full browsable workout history, workout detail dialog, **Repeat workout**, **Workout calendar**, previous performance hints, and **unfinished session recovery** across app closures.
- Selectable **Dark / Light / System** theme modes with 5 accent presets and contrast-adjusted light-mode colors.
- Full local JSON backup/restore with two-step preview confirmation, RFC 4180 formula-safe CSV exports (workouts, bodyweight, steps), and Home Screen widgets.
- Open-source governance & automation: `LICENSE` (AGPL-3.0-or-later), `NOTICE.md`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, issue/PR templates, and GitHub Actions CI.
- `59` JVM unit tests passing (`:core:test` and `:app:testFossDebugUnitTest`).

### Known Limitations
- Not yet runtime-tested on a physical Android device or emulator (`FakeStepSensor` tests verify math only, not hardware accuracy).
- `WorkManager` 15-min periodic sync is subject to Doze and OEM battery policies.
- `ActivityIntensityRecord` is unavailable on `compileSdk = 35` / `connect-client:1.1.0-alpha11`.
