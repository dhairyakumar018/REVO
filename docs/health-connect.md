# Health Connect Integration — REVO

**REVO** optionally integrates with **Android Health Connect** (`androidx.health.connect:connect-client:1.1.0-alpha11`) to import existing fitness and health history locally into REVO without cloud accounts, analytics, or continuous background polling.

## Standalone use and sharing

Skip connection to use REVO Motion. Importing uses separate read grants. Health Connect distance can cover different activities than Samsung’s active distance. Only active energy is used for activity calories. Exercise intervals and supported intensity records may omit everyday movement. Imported totals and local estimates never stack.

**Activity Tracking → Export workouts** sends completed timed segments and strength workouts on demand with stable client IDs. Pauses separate segments. Automatic detections, routes and imported records are excluded. The importer ignores its own package and omits mixed exercise aggregates containing its exports, keeping external intervals for reconciliation. This is a one-way snapshot. Local edits and deletions do not propagate.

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
2. **Daily priority.** Without complete interval timestamps, REVO uses the confirmed Health Connect daily total when available and otherwise uses the local count.
3. **Truthful missing vs. zero:** Days without records are `null` (`UNAVAILABLE`), distinct from a confirmed `0` record.

## Recorded active time

Enable Activity and Workouts and request permissions again after updating. Exercise sessions use `READ_EXERCISE`. On Android 36 or Android 14 extension 16 and newer, Activity also requests `READ_ACTIVITY_INTENSITY`. The compile SDK 35 build resolves the [public Android record class](https://developer.android.com/reference/android/health/connect/datatypes/ActivityIntensityRecord) at runtime and reads it through the platform Health Connect manager.

REVO splits intervals at local midnight and merges overlaps. Vigorous activity counts once. The exercise aggregate can reduce session time for pauses but cannot remove independently recorded movement. When only a duration is known, the larger duration is a conservative lower bound. Missing movement stays unavailable. Steps never imply minutes.

## Distance and energy

Health Connect daily aggregates use `DistanceRecord.DISTANCE_TOTAL` in metres and `ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL` in kcal. A measured zero is valid. Total energy includes resting energy and is never substituted. For older caches without daily totals REVO uses complete, non-overlapping raw intervals. It skips ambiguous partial overlaps, which may undercount. The local workout model stores time but has no measured distance or energy field. Step estimates apply independently to missing metrics. Weekly and monthly totals sum available days.

Health Connect distance can include more than walking. Samsung's [Activity Summary](https://developer.samsung.com/health/data/api-reference/-shd/com.samsung.android.sdk.health.data.request/-data-type/-activity-summary-type/index.html) exposes separate daily totals. REVO does not use the Samsung SDK or assume identical definitions.

The first foreground sync after upgrade backfills enabled metrics within the selected range and history access. Use All available history to refresh older changes. The existing maximum is ten years, or 30 days without extended history access. In a debug build, select a day and tap Recorded active time to inspect the private, in-memory report. Never attach that report to a public issue.

## Synchronization Lifecycle
- **Foreground auto-sync:** Runs asynchronously (non-blocking) when returning to REVO (`ON_RESUME`) with a **15-minute freshness threshold**, **30-second debounce**, and single-flight mutex.
- **Incremental sync:** Uses Health Connect change tokens (`UpsertionChange` / `DeletionChange`) with automatic 30-day catch-up recovery when a token expires.
- **Zero continuous polling:** No foreground service, no persistent notification, no cloud backend.

## Database Schema (Room v4, `MIGRATION_2_3`)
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

## Activity source selection in 0.3.1

When connected, open Settings → Activity Tracking and choose a preferred exporter. REVO asks Health Connect for the selected app’s daily steps, distance and active energy separately. A missing day or metric falls back to the platform aggregate. The default follows Health Connect priority. A confirmed daily aggregate wins over the phone counter even when smaller. The separate phone count is available by tapping Recorded active time. During a sync delay the imported figure can lag live steps.

Changing preference refreshes the configured authorized history. Deleted platform step totals are removed after successful range reads. Failed reads leave the previous cache intact. REVO keeps phone observations separately. A counter delta straddling a date boundary is excluded because it has no per-step timestamps. This may undercount movement during observation gaps.

Exercise and intensity intervals are reconciled independently. No historical minutes are inferred from a daily step count.
