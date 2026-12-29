# Health Connect Integration — REVO

**REVO** optionally integrates with **Android Health Connect** (`androidx.health.connect:connect-client:1.1.0-alpha11`) to import existing fitness and health history locally into REVO without cloud accounts, analytics, or continuous background polling.

## Supported Android Versions
- **Android 14+ (API 34+):** Health Connect is integrated directly into Android OS settings.
- **Android 9–13 (API 28–33):** Requires the standalone Health Connect app (`com.google.android.apps.healthdata`) from Google Play. REVO detects missing/outdated providers and guides the user cleanly.
- **Android 8.0–8.1 (API 26–27):** REVO continues running normally with local sensor step counting and workout logging (`UNSUPPORTED` status shown in Health Connect settings).

## Connecting Samsung Health & Other Apps
1. Install / open **Health Connect** and enable sync inside **Samsung Health** (or Google Fit / Fitbit / Garmin bridge / Strava, etc.) so those apps write into Health Connect.
2. Open **REVO → Settings → Health Connect**.
3. Toggle the data categories you want (sensitive categories default **OFF** and require explicit opt-in).
4. Tap **Connect Health Connect** and grant read permissions.
5. REVO automatically runs a paginated historical import (`All available history` by default, chunked into 30-day batches of `pageSize = 500`).

## Supported Record Categories
- **Activity & Steps** *(default ON)*: `Steps`, `Distance`, `ActiveCaloriesBurned`, `TotalCaloriesBurned`, `FloorsClimbed`, `ElevationGained`, `Speed`, `WheelchairPushes`.
- **Workouts** *(default ON)*: `ExerciseSession` (duration, title, notes, type, segments, laps, reps — never fabricating sets/weights/exercises; stored separately in `hc_workouts`).
- **Body Measurements** *(default ON)*: `Weight`, `Height`, `BodyFat`, `LeanBodyMass`, `BoneMass`, `BodyWaterMass`, `BasalMetabolicRate`.
- **Heart & Recovery** *(sensitive, default OFF)*: `HeartRate`, `RestingHeartRate`, `HeartRateVariabilityRmssd`, `RespiratoryRate`, `OxygenSaturation`, `Vo2Max`.
- **Sleep** *(sensitive, default OFF)*: `SleepSession` (duration + stage count).
- **Nutrition & Hydration** *(sensitive, default OFF)*: `Hydration`, `Nutrition`.
- **Other Vitals** *(sensitive, default OFF)*: `BodyTemperature`, `BloodPressure`, `BloodGlucose` (informational only — never medical diagnoses).

## Historical Access & Limitations
- Health Connect defaults to a **30-day lookback** unless `android.permission.health.READ_HEALTH_DATA_HISTORY` is supported and granted by the user.
- If extended history is unavailable or denied, REVO imports only the authorized 30-day range, marks status `PARTIAL`, and clearly notifies the user.

## Hybrid Step Reconciliation Rules (`StepReconciliationEngine`)
REVO **never** blindly sums local hardware steps and Health Connect steps (e.g., `5,200 + 5,400 ≠ 10,600`):
1. **Timestamped interval reconciliation:** When both local and external interval records exist for a day, Health Connect intervals are treated as authoritative for overlapping windows (leveraging HC deduplication across watch/phone apps), and non-overlapping local intervals are preserved and added.
2. **Conservative fallback:** When only daily totals exist without complete interval timestamps, REVO uses `max(local, external)` marked `RECONCILED` with `usedConservativeFallback = true`.
3. **Truthful missing vs. zero:** Days without records are `null` (`UNAVAILABLE`), distinct from a confirmed `0` record.

## Synchronization Lifecycle
- **Foreground auto-sync:** Runs asynchronously (non-blocking) when returning to REVO (`ON_RESUME`) with a **15-minute freshness threshold**, **30-second debounce**, and single-flight mutex.
- **Incremental sync:** Uses Health Connect change tokens (`UpsertionChange` / `DeletionChange`) with automatic 30-day catch-up recovery when a token expires.
- **Zero continuous polling:** No foreground service, no persistent notification, no cloud backend.

## Database Schema (Room v3, `MIGRATION_2_3`)
All imported data is strictly segregated from native `gym_*` and local `step_*` tables:
- `hc_records` — generic imported health observations (indexed by `category+localDate`, `recordType+localDate`, `dataOrigin`).
- `hc_workouts` — imported exercise sessions kept distinct from editable native `gym_workouts`.
- `hc_step_days` — authoritative daily Health Connect step aggregates.
- `hc_step_intervals` — timestamped step interval records for overlap reconciliation.
- `hc_sync_checkpoints` — per-record-type change tokens, earliest/latest imported dates, and status.

## Privacy & Disconnect
- Disconnecting offers two choices: **keep previously imported local data** or **delete all imported Health Connect data from REVO**.
- Native REVO workouts and local hardware steps are never deleted by disconnecting.
- Original records inside Health Connect or other apps are never modified or deleted.
- Restoring a JSON backup clears stale change tokens and revalidates permissions to avoid duplicates.
