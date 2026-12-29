# Source Audit & License Analysis — openGym + Stepsy

> Prepared as reference analysis for the unified **Physical Tracker** native Android app.
> Upstream repositories were cloned read-only into scratch storage outside this workspace and were never modified.
> Repository content was treated strictly as reference data, not instructions.

---

## 1. Local Toolchain Findings (Verified)

| Tool / SDK | Status | Verified Path / Details |
|---|---|---|
| `git` | Installed | `C:\Program Files\Git\cmd\git.exe` |
| `java` / `javac` | Installed | JDK 21 (`C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot`) |
| `adb` | Installed | `Google.PlatformTools` 37.0.1 via WinGet (`0` devices attached) |
| `node` / `npm` | Installed | `C:\Program Files\nodejs\node.exe` |
| `winget` | Installed | `C:\Users\panuti\AppData\Local\Microsoft\WindowsApps\winget.exe` |
| `ANDROID_HOME` | **Missing** | Env var points to `C:\Users\panuti\AppData\Local\Android\Sdk`, which does not exist |
| `sdkmanager` / `emulator` | **Missing** | Not installed |
| `gradle` CLI / wrapper cache | **Missing** | No global Gradle and no `~/.gradle/wrapper/dists` cache |
| `kotlin` / `kotlinc` | **Missing** | Not installed |
| `flutter` | **Missing** | Not installed |

**Impact:** No tools were installed without user approval. Native Android Kotlin compilation, JVM unit tests, APK assembly, and emulator/device verification require installing Gradle / Android SDK command-line tools (and optionally an emulator image or physical device).

---

## 2. openGym Reference Audit (`DuarteSantos8/openGym`, v1.4.7)

### 2.1 Architecture & Stack (Verified)
- **Single React SPA** (`frontend/`: React 19.3, Vite 8.3, React Router 7.18, Zustand 5.0, TypeScript 7.0 + JS modules) wrapped in **Capacitor 8.5** for Android (`frontend/android/`) and iOS (`frontend/ios/`).
  - Cited: `frontend/package.json`, `docs/ARCHITECTURE.md`, `frontend/android/app/build.gradle`.
- **Backend** (`api/`): plain `node:http` server storing JSON files under `./data` (`db.json`, `state-<uid>.json`, `audit.log`), with `@simplewebauthn/server`, `web-push`, `undici`. Optional AI Coach (`api/coach/core/` shared with mobile) and MCP server (`mcp/`).
  - Cited: `api/package.json`, `docs/ARCHITECTURE.md`, `README.md`.
- **Android Native Shell** (`frontend/android/app/src/main/java/ch/duartesantos/opengym/`): Java Capacitor plugins for rest timer service/alerts (`RestTimerService.java`, `RestAlert.java`), Health Connect (`HealthConnectPlugin.java`, `HealthRead.java`, `HealthWrite.java`), widgets (`OpenGymWidgetProvider.java`, `WidgetBridgePlugin.java`, `WidgetActionReceiver.java`), reminders (`GymReminder.java`, `GymScanService.java`), backup folder SAF (`BackupFolderPlugin.java`), print/share/orientation/accent.
- **Android Product Flavors** (`frontend/android/app/build.gradle`): `sideload` (GitHub APK with self-updater), `play` (Google Play, no self-updater), `fdroid` (no Play Services, no ML Kit, no Garmin, 180 px animations), `offline` (F-Droid + `INTERNET` permission removed, separate `applicationIdSuffix ".offline"`).

### 2.2 Verified Features & User Flows
- **Exercise Discovery** (`catalogue/README.md`, `catalogue/exercises/`):
  - **Discrepancy noted:** `README.md` cites "over 5,600" / "5,632" exercises, while `catalogue/exercises/` at the cloned HEAD contains **6,554 `.json` files**.
  - Each JSON entry defines `id`, `name`, `bodyPart`, `equipment`, `target`, `secondaryMuscles`, `category`, `description`, `instructions`, optional `hold`, `side`, `assisted`, `track: "distance"`, `needs`, `machineKind`, `muscleMap`.
  - Searchable, browsable by muscle/body map, equipment filters, favourites, aliases, custom exercises.
- **Routines & Planning** (`api/coach/core/starter-plans.js`, `frontend/src/lib/starter.js`):
  - Fixed weekday schedule (`week`) or rotating queue (`rotation` A/B/C...).
  - Starter plans: `ppl` (Push/Pull/Legs), `upper-lower`, `full-body`, `5x5`, plus away-from-gym plans `home-bw`, `dumbbells`, `bands`, `hotel`.
  - Supersets (`sg`), warm-up/work phases, drop sets (`drops`), rest-pause/cluster sets (`clusters`, `cluster`), timed holds (`sec`), cardio (`min`, `speed`, `km`), carries (`m`), per-side unilateral sets (`sides: { L, R }`), planned deloads, backup/swap exercises.
- **Live Workout Logging** (`frontend/src/types/model.ts`, `assets/screenshots/workout.png`):
  - Modes: `cards` (one exercise with Prev/Next), `list`, `compact`.
  - Pre-filled weights from last session, live session volume, optional RIR/RPE column, swipe left to delete (undo) / right to copy, PR detection while logging, docked bottom rest countdown timer with `-15s / +15s / pause / skip`, keep-screen-awake.
- **Core Training Calculations** (pure modules under `frontend/src/lib/`):
  - **1RM** (`onerm.ts`): 7 formulas (`epley`, `brzycki`, `lombardi`, `oconner`, `mayhew`, `wathan`, `lander`) + `weighted` ensemble blending all 7 + RTS RIR %1RM map (`[100, 95.5, ..., 63.6]`). `REP_CAP = 12` for single formulas, `WEIGHTED_REP_CAP = 15` for ensemble. Excludes assisted lifts (`isAssisted`). Rest-pause rows count activation set reps (before clusters), cluster sets count largest mini-set.
  - **Progression** (`progression.ts`): 12 policies (`off`, `linear`, `greyskull`, `double`, `steady`, `triple`, `undulating`, `density`, `ladder`, `time`, `wendler`, `accumulation`). Pure derived from history (nothing written back into finished workouts). Deload factor default `0.9` (range `0.5–0.95`), `DELOAD_AFTER = { linear: 3, greyskull: 1, double: 3, steady: 3, triple: 3, density: 3, time: 3 }`. Lexicographic Epley-based deload selector (`selectDeloadCandidate`).
  - **Plate Math** (`plates.ts`): quarter-unit integer arithmetic (`Q = 4`) so `1.25` and `2.5` stay exact. Standard kg `[25, 20, 15, 10, 5, 2.5, 1.25]`, lb `[45, 35, 25, 10, 5, 2.5]`. Greedy heaviest-first with exact-fit DP fallback.
  - **Bodyweight & Weekly Rate** (`bodyweight.js`): weekly mean grouped by `weekStart`, linear interpolation `bodyweightAt(log, t, maxGapDays=30)`, OLS weekly rate (`RATE_WINDOW_DAYS = 21`, `RATE_MIN_WEIGHINS = 6`, `RATE_MIN_SPAN_DAYS = 10`), rate corridor (`lose`/`gain`/`hold`, status `in`/`fast`/`slow`/`off`).
  - **Recovery / Fatigue** (`recovery.ts`): effective hard sets (not tonnage), `FATIGUE_SETS_PER_UNIT = 8`, `FATIGUE_MAX_SETS_PER_SESSION = 12`, exponential half-life decay (`0.5 ** (age/hl)` with 24h small/core, 30h upper, 48h lower/glutes/hamstrings/calves/lower-back), buckets `<0.25 ready`, `0.25–0.5 recovering`, `>0.5 fatigued`.
  - **Week Streak** (`streak.ts`, `api/coach/core/streak.js`): weeks with ≥1 workout, freeze earned every 4 trained weeks (rule `off`: max 0, `gentle`: max 1, `generous`: max 2), badges `[4, 12, 26, 52, 104]`, excused sick/travel/injured day notes.
- **Data Persistence, Import & Export**:
  - Single profile state object `S` (`store/useStore.js` `DEF`), saved to `localStorage` and mirrored to `opengym-state.json` on mobile via Capacitor Filesystem (`docs/MOBILE.md`).
  - Optimistic concurrency sync with revision (`baseRev` / 409) and field-level `_ts` merge (`docs/ARCHITECTURE.md`).
  - JSON backup sanitization (`lib/backup-sane.js` `dropBrokenRows`).
  - CSV export (`lib/export-csv.js`): UTF-8 BOM, RFC 4180 quoting, spreadsheet formula injection neutralization (`'` prefix for `=+-@\t\r`), separate workouts CSV (one row per completed set with `exercise_id` for lossless round-trip) and body CSV (one row per day/weigh-in).
  - CSV import (`lib/import-csv.js`): header-mapped parser supporting FitNotes (Android/iOS), Strong, Hevy, openGym CSV, GymMane, loose header fallback, and Apple Health XML bodyweight extraction. Supports `,` and `;` delimiters.
- **Design System** (`frontend/src/index.css`, `assets/screenshots/*.png`):
  - OLED black `#000000` canvas, neutral charcoal cards `#1c1c1e`, raised `#2c2c2e` with subtle hairline `rgba(255,255,255,.09)`, brand acid-lime `#a3e635` with `#0c0e12` ink on filled buttons.
  - Bottom 5-item bar (`Home`, `Plan`, raised center acid-lime `Start` play FAB, `Stats`, `Exercises`).
  - Clean weight hierarchy (600 titles, 400 body), sub-pixel hairlines, 140–220ms ease-out press feedback.
- **Tests** (`frontend/package.json`, `api/package.json`):
  - Extensive Vitest suite (`frontend/src/lib/*.test.*`, `frontend/src/views/*.test.*`), `fast-check`, `happy-dom`, plus Node `node --test` suite in `api/test/*.test.js`. (Tests not executed here because we did not install npm dependencies.)

### 2.3 openGym Gaps / Out-of-Scope for Initial Unified Android Release
- Self-hosted Node/Docker backend, passkeys, OIDC, multi-device server sync, admin dashboard.
- Optional AI Coach, MCP server, webhooks, Strava, WebDAV.
- Apple Watch / Wear OS / Garmin companion apps.
- Proprietary Gym visual exercise animations/stills (excluded for licensing — see §4).
- Gym check-in QR/barcode camera scanning, progress photo camera/compare, NFC tags, spoken TTS cues.
- 27-language translations (start with English + structured string resources ready for i18n).

---

## 3. Stepsy Reference Audit (`nvllz/stepsy`, v2.0.0)

### 3.1 Architecture & Stack (Verified)
- **Native Android app**: Kotlin 2.2.20, AGP 8.9.1, Jetpack Compose + Material 3 (`compose-bom:2025.12.00`), `compileSdk 36`, `minSdk 26`, `targetSdk 35`, custom Chivo font (`res/font/chivo_*.ttf`), Tabler vector icons.
  - Cited: `build.gradle`, `app/build.gradle`, `app/src/main/java/com/nvllz/stepsy/ui/theme/Theme.kt`.
- **Single-purpose offline app**: no `INTERNET` permission in any flavor; explicitly removes `ACCESS_NETWORK_STATE` (`tools:node="remove"` in `AndroidManifest.xml`).
- **Build Flavors** (`app/build.gradle`, `README.md`, `app/src/foss/`, `app/src/full/`):
  - `foss`: `HAS_PROPRIETARY_LIBRARIES = false`. Zero Google Play Services dependencies. `ActivityRecognitionManager.kt` is a no-op (`isInVehicle = false`); `PlayServicesCheck.kt` returns `false`. Suitable for F-Droid/IzzyOnDroid.
  - `full`: `HAS_PROPRIETARY_LIBRARIES = true`. Adds `play-services-base:18.11.1` and `play-services-location:21.4.0` solely for optional Google Activity Recognition API (`IN_VEHICLE` / `ON_BICYCLE` false-step filtering with 60% confidence threshold and 12s stability window).
  - Switching between `foss` and `full` keeps data because they share `applicationId` and SQLite/DataStore schemas.

### 3.2 Verified Features, Sensors, Lifecycle & Battery Behavior
- **Hardware Sensor Counting** (`MotionService.kt`, `AndroidManifest.xml`):
  - Requires `android.hardware.sensor.stepcounter` (`Sensor.TYPE_STEP_COUNTER`), cumulative steps since boot.
  - Delta calculation (`deltaFresh`): returns `0` on first reading (`mLastSteps == -1`) or after reboot/counter reset (`value < mLastSteps`), otherwise `value - mLastSteps`.
  - Runs as a foreground service (`foregroundServiceType="health"`, `START_STICKY`) on a dedicated `HandlerThread`.
  - Sensor batching: `SensorManager.registerListener(listener, sensor, SENSOR_DELAY_UI, 1_000_000 /* 1s maxReportLatencyUs */, handler)`.
  - Throttled writes to protect battery/flash:
    - Normal / PowerSave: DataStore `7.5s / 15s`, SQLite `30s / 60s`, widgets `7.5s / 15s`, notification `2.5s / 5s`.
  - **Hourly breakdown** (`Slots` table): 24 × 60-minute slots (`SLOT_MINUTES = 60`, `SLOT_COUNT = 24`), dirty bitmask flush (`mSlotDirty`), event age guard (`MAX_EVENT_AGE_MS = 12h`), manual adjustments stored separately in `Adjust(date, minute, delta)`.
  - **Custom Day-Start Hour** (`Util.kt`, `AppPreferences.kt`): presets `[22, 23, 0, 1, 2, 3, 4]`, deferred switch rule (`prevHour`, `hour`, `switchMs`) so changing day-start never double-counts or loses steps. `MidnightResetReceiver` schedules `AlarmManager.setWindow(..., 10min)` on day boundary, timezone change, and clock change.
  - **Pause / Timed Pause**: manual pause/resume, `AlarmManager` exact (or inexact fallback without `canScheduleExactAlarms()`) auto-resume, Quick Settings tile (`StepsyTileService.kt`), broadcast intents `PAUSE`/`RESUME`.
  - **Important edge case verified in `MotionService.kt`:** When `mStepSensor == null` or `ACTIVITY_RECOGNITION` permission is missing, Stepsy shows a toast and calls `stopSelf()` — AND `AndroidManifest.xml` marks `<uses-feature android:name="android.hardware.sensor.stepcounter" android:required="true" />`, which prevents installation on devices without hardware step counters. In our unified Physical Tracker, we MUST set `android:required="false"` so gym-only users on tablets/phones without step sensors can still install and use the full workout tracker with an explicit fallback UI.
- **Permissions** (`AndroidManifest.xml`, `TrackingAccess.kt`):
  - `ACTIVITY_RECOGNITION` (runtime on Android 10 / API 29+)
  - `POST_NOTIFICATIONS` (runtime on Android 13 / API 33+)
  - `POST_PROMOTED_NOTIFICATIONS` (Android 16 / API 36 live update notification)
  - `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_HEALTH` (Android 14 / API 34+)
  - `RECEIVE_BOOT_COMPLETED` (`OnBootReceiver.kt` restarts service on boot)
  - `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (optional exemption prompt)
  - `HIGH_SAMPLING_RATE_SENSORS` (declared though `SENSOR_DELAY_UI` is used — gap/note: not strictly needed for standard step counter delay).
- **Persistence** (`Database.kt`, `AppPreferences.kt`):
  - Raw `SQLiteOpenHelper` database `"Stepsy"` v2 with 3 tables:
    - `History(date TEXT PRIMARY KEY, stepsy INT NOT NULL)`
    - `Slots(date TEXT NOT NULL, slot INTEGER NOT NULL, steps INTEGER NOT NULL, PRIMARY KEY(date, slot)) WITHOUT ROWID`
    - `Adjust(date TEXT NOT NULL, minute INTEGER NOT NULL, delta INTEGER NOT NULL)` + index `Adjust_date`
  - Preferences in `androidx.datastore:datastore-preferences` (`"app_preferences"`). Note: `AppPreferences` frequently calls `runBlocking` on getters/setters — an anti-pattern we will avoid in our unified app by using reactive `Flow` / suspend functions.
- **Calculations** (`Util.kt`, `ReportCompute.kt`, `StreakCalculator.kt`):
  - Estimated step length: `heightCm * 0.415f`
  - Distance: `(steps * stepLengthCm) / 100_000` km (× `0.621371f` for miles)
  - Calories: `(steps * weightKg * 0.0005).toInt()` kcal (simple heuristic — **must NOT be claimed as medically accurate**; verified heuristic only)
  - Milestones: 20 thresholds from `10_000` to `20_000_000`.
  - Goal presets: `[0, 5_000, 7_000, 10_000]` (plus custom).
  - Reports (`ReportCompute.kt`): `DaySeries` prefix sums for O(1) range totals/logged days, `WEEK` (day bars), `MONTH` (week bars), `YEAR` (month bars), `CUSTOM` (≤14d day, ≤120d week, >120d month), pace-based period delta, goal runs & records, most active weekday, goal-after-gap, day-part stats (morning/afternoon/evening/night where hourly sum ≥80% of daily total).
- **Backups & Import/Export** (`BackupExport.kt`, `BackupImport.kt`, `BackupScheduler.kt`):
  - Full JSON backup (`format: "stepsy-backup"`, `version: 1`) containing `history`, `hourly` (`slotMinutes`, `slots`, `adjust`), and typed `settings` (excluding transient keys in `EXPORT_EXCLUDED_KEYS`).
  - CSV export: headerless `YYYY-MM-DD,steps\r\n`.
  - Import format auto-detection: Stepsy full JSON, CSV, Path JSON (`step_history_list`), Paseo SQLite DB (`hours` table).
  - WorkManager periodic auto-backup to a SAF document tree URI with retention cleanup.
- **Widgets** (`WidgetManager.kt` + 4 providers): `Compact`, `Icon` (Steps/Distance), `Plain`, `Ring`, each with its own configure activity and palette prefs.
- **Tests (Verified Gap):**
  - Stepsy contains **zero** unit tests (`src/test/`) or instrumented tests (`src/androidTest/`). Its GitHub workflow (`.github/workflows/android.yml`) only runs `./gradlew assembleDebug` (and still labels the artifact `motionmate.apk`).

### 3.3 Stepsy Assumptions / Unverified Behavior
- Step-counting accuracy and battery impact on real OEM devices (Samsung/Pixel/Xiaomi aggressive Doze) are **unverified** here — no device or emulator is attached.
- Live-update promoted notifications (`Build.VERSION_CODES.BAKLAVA` / API 36) and Samsung ongoing-activity extras cannot be verified without Android 16 hardware.
- `full` flavor Activity Recognition filtering cannot be tested without Google Play Services on a real device.

---

## 4. License Compatibility & Asset Obligations

> **Disclaimer:** This is an engineering review of upstream license texts, not formal legal advice. Consult a qualified attorney before public/commercial distribution.

| Upstream Component | License | Key Obligations & Compatibility |
|---|---|---|
| **openGym code** | **GNU AGPL-3.0-or-later** (`LICENSE`, `NOTICE.md`) | Strong network-copyleft. Any modified version conveyed or served over a network must provide Corresponding Source under AGPL-3.0. **Section 7 App Store exception** applies *only* to builds published by Duarte Santos — it does **not** extend to forks or third parties. |
| **openGym exercise media** (`catalogue/media/`) | **Proprietary — Gym visual** (`NOTICE.md`, `catalogue/media/NOTICE.md`) | **NOT AGPL.** Strictly forbidden to extract, copy, reuse, or feed to AI systems outside openGym without a commercial license from gymvisual.com. **Decision: DO NOT COPY OR INCLUDE.** Use clean vector icons/geometric glyphs instead. |
| **openGym exercise text** (`catalogue/exercises/`) | Mixed: **MIT** (1,324 `textSource: "exercisedb"` entries, Hasan Emir Yıldırım) + **AGPL-3.0** (newer entries & descriptions) | Keep separate attribution if any text is reused. For our initial build, use a clean original synthetic starter exercise catalogue (or clearly attributed MIT subset only after explicit user decision). |
| **openGym body diagram geometry** (`body-paths.js`) | **MIT** (MuscleMap, Melih Colpan) | Permissive; reusable with MIT copyright & permission notice preserved. |
| **Stepsy code** | **GNU GPL-3.0-or-later** (standard FSF notice in `LICENSE` lines 632–646) | Strong copyleft. No separate App Store exception. Note: `Stepsy` began as a fork of `Motionmate` (`0xf4b1/motionmate`). |
| **Stepsy bundled font (`Chivo`)** | **SIL OFL 1.1** | Reusable if SIL OFL license text & reserved font name rules are preserved (we can alternatively use system sans / Inter / Space Grotesk / bundled OFL font with notice). |
| **Stepsy icons (`Tabler Icons`)** | **MIT** | Permissive; preserve MIT notice if reused. |
| **Google Play Services** (Stepsy `full` flavor only) | **Proprietary Google ToS** | Incompatible with pure GPL/AGPL distribution without a Section 7 linking exception and unacceptable for F-Droid. **Decision: Default build is `foss` (zero Play Services).** Optional `full` flavor seam is documented only as a separate compile-time flavor. |

### Combining AGPL-3.0 + GPL-3.0
- Under **GPL-3.0 §13** and **AGPL-3.0 §13**, a combined work incorporating GPL-3.0 code and AGPL-3.0 code is permitted: the combined work as a whole triggers AGPL-3.0's remote-network interaction requirement while GPL-3.0 terms continue to cover the GPL-3.0 parts.
- **Recommended posture for this workspace:**
  1. Write **original clean-room Kotlin/Compose code** using openGym and Stepsy strictly as architectural/behavioral references — do not copy upstream source files verbatim.
  2. Never bundle `catalogue/media/` (Gym visual) or proprietary Google libraries in the default `foss` build.
  3. Include a `NOTICE.md` crediting openGym (Duarte Santos), Stepsy (nvllz), Motionmate (0xf4b1), and any permissively licensed font/icon/data sets if adopted later.
  4. Choose and apply a single project license (e.g., `AGPL-3.0-or-later` if any openGym AGPL code/data is later incorporated, or confirm with the user before public release/Play Store publishing because of openGym's copyright-holder-only §7 exception).

---

## 5. Architecture Decision & Departures

| Decision | Chosen Approach | Rationale / Departure from Upstream |
|---|---|---|
| **Platform** | **Native Android (Kotlin + Jetpack Compose + Material 3)** | Rejects browser-only / Capacitor WebView wrapper (openGym's approach) because continuous low-power `Sensor.TYPE_STEP_COUNTER` foreground health tracking, native AppWidgets, Quick Settings tile, battery optimization control, and zero-lag OLED UI work best natively (matching Stepsy). |
| **Module Split** | `:core` (pure Kotlin JVM, zero Android deps) + `:app` (Android Compose + Room/SQLite + DataStore + Service + Widgets) | Fixes Stepsy's lack of automated tests and decouples domain logic (like openGym's `frontend/src/lib/`) so every calculation, aggregation, parser, and policy runs fast in JUnit 5/4 on the JVM. |
| **Data Separation** | Separate Room/SQLite databases or clearly segregated table prefixes (`gym_*` vs `step_*`) within one local-first Room DB | Keeps workout and step data strictly distinct as requested, supports independent JSON/CSV import/export, and avoids cross-domain corruption. |
| **Coroutines & State** | Reactive `Flow` + `ViewModel` + `StateFlow` (no `runBlocking` in UI/prefs) | Fixes Stepsy's `runBlocking` anti-pattern in `AppPreferences.kt`. |
| **Missing Step Sensor** | `<uses-feature android:name="android.hardware.sensor.stepcounter" android:required="false" />` + explicit in-app status banner & manual step log fallback | Departing from Stepsy (`required="true"` + `stopSelf()`) so the unified app installs and works cleanly on devices/emulators without step counters. |
| **Build Flavors** | `foss` (default, zero Play Services, offline-only, no `INTERNET` permission) + documented optional `full` flavor seam | Matches Stepsy's privacy-first offline model while keeping Activity Recognition cleanly isolated. |
| **Visual Design** | **OLED Dark + Acid-Lime Gen Z finish** | Anchored in openGym's matte black `#000000` / charcoal `#14161A` / `#1D2026` cards, acid-lime `#A3E635` primary accent, raised center `Start` FAB, and Stepsy's oversized tabular step hero numeral, pill toggles, and clean bar charts. Adds optional accent switcher and crisp 140–220ms eased press micro-motion. |

---

## 6. Feature Mapping Matrix (Unified Physical Tracker)

| Domain | Feature | Source Reference | Phase |
|---|---|---|---|
| **Unified Shell** | 5-tab nav (`Today`, `Plan`, center lime `Start` FAB, `Stats`, `Exercises`) | openGym `home.png`/`plan.png` + Stepsy `1.png` | Phase 2 |
| **Unified Shell** | Unified `Today` view combining live step hero card + today's scheduled workout card + streak chips | Both (data kept distinct) | Phase 2 |
| **Workout** | Exercise discovery (search, body part, equipment filter, custom exercises, synthetic seed data) | openGym `catalogue/README.md`, `library.png` | Phase 1–2 |
| **Workout** | Starter plans (PPL, Upper/Lower, Full Body, 5×5, Bodyweight) & weekday/rotation planning | openGym `starter-plans.js`, `plan.png` | Phase 1–2 |
| **Workout** | Active session logging (sets, reps, load, warm-up/work/drop/failure, RIR/RPE, timed holds, rest timer, undo/copy, PR detection) | openGym `workout.png`, `model.ts` | Phase 1–3 |
| **Workout** | Pure calculations (7+weighted 1RM, progression engine, plate math, bodyweight interpolation & OLS rate, week streak + freezes) | openGym `onerm.ts`, `progression.ts`, `plates.ts`, `bodyweight.js`, `streak.ts` | Phase 1 |
| **Workout** | Workout history (view, edit, delete) & body-weight log/chart | openGym `Stats.jsx`, `bodyweight.js` | Phase 3 |
| **Steps** | Hardware `TYPE_STEP_COUNTER` foreground health service, delta/reboot safety, batching, midnight rollover | Stepsy `MotionService.kt`, `MidnightResetReceiver.kt` | Phase 4 |
| **Steps** | Permission & missing-sensor fallback UI, manual step entry/adjustment, pause/resume (incl. timed pause) | Stepsy `TrackingAccess.kt` (improved with `required="false"`) | Phase 4 |
| **Steps** | Daily goal, streaks, hourly 24-slot breakdown, period reports (`Week/Month/Year/Custom`), distance/calorie estimates, milestones | Stepsy `ReportCompute.kt`, `StreakCalculator.kt`, `Util.kt` | Phase 1, 4 |
| **Steps** | Home Screen Widgets (`Compact`, `Ring`) + Quick Settings Tile (pause/resume) | Stepsy `WidgetManager.kt`, `StepsyTileService.kt` | Phase 5 |
| **Data & Settings** | Local JSON full backup + separate CSV exports (workouts CSV, bodyweight CSV, steps CSV) & safe imports (BOM, formula-safe, schema validation) | openGym `export-csv.js`, `import-csv.js`, `backup-sane.js` + Stepsy `BackupExport.kt`, `BackupImport.kt` | Phase 1, 5 |
| **Data & Settings** | Settings (units kg/lb, km/mi, height, weight, step length, day-start hour, daily step goal, rest timer, accent color, theme, FOSS/sensor diagnostics) | Both | Phase 5 |
