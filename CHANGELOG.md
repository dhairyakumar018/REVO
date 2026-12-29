# Changelog

All notable changes to **REVO** (formerly Physical Tracker / FORMA / Kintempo) are documented here following [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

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
- `TrackerViewModel` caches `todayIso` once per ViewModel instance creation.
