# Privacy Policy — REVO

**Last updated:** 2026-12-30  
**Developer:** Dhairya Kumar  
**Repository:** <https://github.com/dhairyakumar018/REVO>  
**License:** `AGPL-3.0-or-later`

REVO is built around **offline-first, privacy-by-design** principles. You own your data. No account, login, email address, cloud backend, analytics SDK, or advertising SDK is used.

---

## 1. Data REVO Accesses and Stores Locally

By default, activity data is kept inside REVO's private Android app storage (Room database `physical_tracker.db` and DataStore preferences):

- **Activity & Steps (`step_*` tables):** Step counts and hourly slot deltas read from your device's hardware `TYPE_STEP_COUNTER` sensor (when `ACTIVITY_RECOGNITION` permission is granted).
- **Workouts & Body Logs (`gym_*` tables):** Routines, schedules, logged workouts, sets, reps, loads, notes, bodyweight entries, custom exercises, and preferences.
- **Health Connect Imports (`hc_*` tables, optional):** Only read if you explicitly connect Health Connect and opt into specific categories in **Settings → Health Connect**. Strictly segregated from local REVO tables.
- **User-Attached Exercise Media (optional):** Persistent read-only SAF document URIs pointing to local photos or videos you choose on your device.

REVO Motion stores timestamped movement intervals, optional calibration and session checkpoints locally. Precise location is requested for GPS workouts only. Accepted route coordinates remain in the private database. Live tracking uses a foreground service. A widget can expose daily totals to anyone able to view its screen. Existing backup files do not include Motion routes or intervals.

## 2. Android Health Connect Permissions

**Export workouts** separately requests WRITE_EXERCISE. This action shares completed workout types and times with Health Connect, excluding route coordinates. Other apps you authorize may read those sessions. Disconnecting does not delete exported copies.

Activity can read distance, active calories and, where supported and granted, moderate and vigorous activity intervals. Debug builds can display a private, on-demand breakdown with timestamps and data origins. This view is never sent to analytics or written to diagnostic logs. Keep it out of public screenshots.


- Connection is **completely optional**. REVO works without Health Connect.
- For imports REVO requests read permissions only for the categories you enable:
  - *Default ON:* Activity & Steps, Workouts (`ExerciseSessionRecord`), Body Measurements.
  - *Sensitive (default OFF, explicit opt-in required):* Heart & Recovery, Sleep, Nutrition & Hydration, Other Vitals (body temperature, blood pressure, blood glucose).
- Historical access beyond 30 days is requested only when supported and granted (`READ_HEALTH_DATA_HISTORY`).
- REVO **never** modifies, uploads, or deletes records belonging to Health Connect or other apps.
- Sensitive values are never written to logs or sent to third-party services.

## 3. Network Usage

- The default **`foss`** build declares **no `INTERNET` permission** and **no `ACCESS_NETWORK_STATE` permission**.
- All core features (step tracking, workout logging, Human Atlas, Active Time reconciliation, Health Connect on-device sync, analytics, tools, backup/restore) operate completely offline.
- Optional future downloadable exercise media packs are not yet implemented; if added, downloads will be explicitly user-initiated and clearly documented.

## 4. Backup, Restore & Android System Backup

- `android:allowBackup="false"` is configured in `AndroidManifest.xml`, so Android does **not** automatically upload REVO's database to Google Drive cloud backup.
- Local JSON/CSV backups are exported strictly when **you** trigger them (or configure a local SAF folder for scheduled auto-backup).
- Restoring a JSON backup uses a two-step preview confirmation before replacing local data and clears stale Health Connect change tokens.
- Including imported Health Connect records in a JSON export is opt-in.

## 5. Data Deletion & Permission Revocation

- **Revoke permissions:** You can revoke `ACTIVITY_RECOGNITION` or Health Connect permissions at any time in Android Settings. REVO handles revocation gracefully without crashing or erasing existing local data.
- **Disconnect Health Connect:** Choose between:
  1. Disconnect and **keep** previously imported local records in REVO.
  2. Disconnect and **delete** all imported Health Connect records from REVO (native workouts and local steps remain untouched).
- **Reset local step history:** Available in **Settings → Data & privacy → Backup**.
- **Delete all app data:** Uninstall REVO or clear its app storage in Android Settings.

## 6. Medical & Accuracy Disclaimer

REVO is a **fitness and wellness application**, not a medical device or diagnostic tool. Estimated values (distance from stride length, step-based activity calories, estimated 1RM, and muscle training distribution) are practical approximations and should never be used to diagnose, treat, or prevent any medical condition.
