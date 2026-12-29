# REVO Architecture

REVO uses a strict two-module Gradle architecture separating pure JVM domain logic from Android platform APIs and Jetpack Compose UI.

```mermaid
flowchart LR
    S["TYPE_STEP_COUNTER"] --> SM["StepSyncManager / WorkManager"]
    HC["Android Health Connect"] --> HSC["HealthSyncCoordinator"]
    SM --> DB["Room Database (step_*, gym_*, hc_*)"]
    HSC --> DB
    DS["DataStore Preferences"] --> VM["TrackerViewModel"]
    DB --> CORE[":core Pure Kotlin Domain"]
    CORE --> VM
    VM --> UI["REVO Human Compose UI (5 Tabs)"]
```

## Module Breakdown

### `:core` (Pure Kotlin JVM — zero Android dependencies)
- `gym/` — `OneRmCalculator` (7 formulas + weighted ensemble), `PersonalRecords`, `ProgressionEngine`, `PlateCalculator`, `WarmUpCalculator`, `SmartWorkoutBuilder`, `ExerciseSubstitution`, `TrainingDistribution`, `MuscleRecovery`, `BodyweightAnalytics`, `WorkoutStreak`, `ActiveWorkoutDraft`, `StarterCatalogue`.
- `steps/` — `StepCounterEngine`, `StepBaselineReducer`, `DailyActivityCalculator`, `StepMetrics`, `StepReports`, `StepAchievements`.
- `health/` — `HealthModels`, `StepReconciliationEngine`, `ActiveTimeReconciler`, `HealthSyncPolicy`.
- `report/` — `WeeklyActivityReport`.
- `backup/` — `BackupModels`, `BackupPreview`, `JsonBackupCodec`, `CsvCodec`.
- `media/` — `ExerciseMediaManifest`.
- `ui/` — `HomeLayoutConfig`.

### `:app` (Android — Kotlin, Jetpack Compose, Material 3)
- **Navigation (5 destinations):** `Today`, `Plan`, `Train`, `Body`, `Insights` (with `Settings`, `HealthConnect`, `Backup`, `Achievements`, `ExerciseDetail`, `Exercises`, `Tools`, `TrackingDiagnostics`, `MediaPacks`, and optional `Onboarding`).
- **Database (Room v4 on `main`):** Strictly segregated tables for native workouts & 5,656-exercise catalogue (`gym_*`, `exercise_collections`), local hardware steps (`step_*`), and optional Health Connect imports (`hc_*`), connected via non-destructive migrations (`1 → 2 → 3 → 4`).
- **Background & sensors:** Foreground `ON_RESUME..ON_PAUSE` observation of `TYPE_STEP_COUNTER` plus periodic `WorkManager` sync (15-min platform minimum). Zero persistent tracking notifications and zero foreground service.
- **Health Connect:** `HealthConnectManager`, `HealthRecordAdapters`, and single-flight `HealthSyncCoordinator` using change-token incremental updates and 30-day chunked historical imports.
- **Home screen widgets:** `CompactStepWidgetProvider` and `RingStepWidgetProvider` reading cached local data.

## Build Flavors
- **`foss` (default):** Zero `INTERNET` permission, zero `ACCESS_NETWORK_STATE`, zero `POST_NOTIFICATIONS`, zero Google Play Services.
- **`full`:** Reserved seam with no proprietary libraries bundled.
