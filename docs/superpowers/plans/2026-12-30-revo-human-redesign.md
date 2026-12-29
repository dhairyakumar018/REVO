# REVO Human — Redesign & Implementation Plan

> **For agentic workers:** Implementing inline per user request ("Implement the actual application. Do not stop at design suggestions...").

**Goal:** Transform REVO into **REVO Human**, a navy-and-ember (`#10151D` / `#1B2430` / `#FF7849`) offline-first Android human-performance app with 5-destination navigation (`Today`, `Plan`, `Train`, `Body`, `Insights`), interactive MIT MuscleMap Human Atlas, Focus Mode workout logging, dedicated Exercise Detail & media manifest architecture, local Smart Workout Builder, offline Tools suite, reorganized Settings, and preserved Health Connect & automatic step tracking.

**Architecture:** Keep the clean `:core` (pure Kotlin, JVM-tested) + `:app` (Jetpack Compose, Room v3 non-destructive, DataStore Preferences, WorkManager, Health Connect `1.1.0-alpha11`) split. Do not introduce destructive Room migrations, persistent notifications, manual step entry, fake data, or unverified/proprietary exercise media.

**Tech Stack:** Kotlin 2.1.21, Jetpack Compose (BOM 2025.04.01), Material 3, Room 2.7.1 (v3), DataStore 1.1.4, WorkManager 2.10.1, Health Connect `1.1.0-alpha11`, AGP 8.9.1, Gradle 8.13, `compileSdk = 35`, `minSdk = 26`.

## Global Constraints
- Dark palette: `#10151D` bg, `#1B2430` surface, `#24303D` elevated, `#202A36` secondary, `#FF7849` accent, `#E8683C` pressed, `#EDF1F5` text, `#8794A5` secondary text, `#303B49` border, `#394554` inactive.
- Semantic colors: movement/training `#FF7849`, heart `#F06A80`, sleep `#8C9CFF`, recovery `#59C7B0`, hydration `#55B8E8`, positive `#64C98A`, warning `#E9B65D`, error `#EF6666`.
- Light palette: `#F3F5F7` bg, `#FFFFFF` surface, `#E8EDF2` secondary, `#10151D` text, `#566575` secondary text, `#C64B24` accent, `#D9E0E7` border.
- Navigation: `Today`, `Plan`, `Train`, `Body`, `Insights` (no oversized center FAB; Settings in header).
- Preserve all existing local data (`gym_*`, `step_*`, `hc_*`), automatic hardware step counting, and Health Connect integration.
- No fake activity/demo workouts, no manual step entry, no persistent foreground notification, no proprietary Gym visual media, no medical diagnoses or readiness scores.
- License: `AGPL-3.0-or-later`; preserve MIT notice for MuscleMap (`Copyright (c) 2026 Melih Colpan`).

## Tasks
1. **Core domain (`:core`) with TDD**: `TrainingDistribution`, `SmartWorkoutBuilder`, `ExerciseSubstitution` (with aliases & comparison), `WarmUpCalculator` (warm-up sets, %1RM, duration estimator), `ExerciseMediaManifest`, `HomeLayoutConfig` REVO Human cards.
2. **Design System & Anatomy (`:app`)**: `Theme.kt`, `RevoComponents.kt` (`revo.` wordmark & reusable UI system), adaptive icon + `ic_launcher_vector.xml`, `themes.xml`, `AppLaunchSplash.kt`, `MuscleAtlasPaths.kt` (generated from MIT `body-paths.js`), `HumanAnatomyView.kt`, `NOTICE.md`.
3. **Navigation & Core Screens**: `OnboardingScreen.kt`, `MainActivity.kt` (5-tab nav), `TodayScreen.kt`, `PlanScreen.kt` (+ Smart Workout Builder), `TrainScreen.kt`, `BodyScreen.kt` (Human Atlas + MuscleDetailSheet + measurements), `InsightsScreen.kt` (heatmap, balance, progression, PRs, Health Connect, history).
4. **Focus Mode, Exercise Detail, Tools & Share Card**: `ActiveWorkoutScreen.kt` (Focus Mode + completion summary + local share card), `ExerciseDetailScreen.kt` + upgraded `ExercisesScreen.kt`, `ToolsScreen.kt`.
5. **Settings & Tracking Diagnostics**: Reorganized `SettingsScreen.kt`, `TrackingDiagnosticsScreen.kt`, `MediaPacksScreen.kt`, restyled `HealthConnectScreen.kt`, `BackupScreen.kt`, `AchievementsScreen.kt`.
6. **Verification & Docs**: `:core:test :app:testFossDebugUnitTest :app:assembleFossDebug`, `README.md`, `docs/revo-human-design.md`.
