# Validation

Run `./gradlew :core:test :app:testFossDebugUnitTest :app:assembleFossDebug :app:assembleFossDebugAndroidTest :app:lintFossDebug`. Run the gallery workflow on its disposable API 35 emulator for offline navigation and in-memory database checks. Synthetic unit inputs are separate from physical validation.

On a test handset record model, OS, availability, permissions, time zone, battery mode, start and end readings. Keep logs private. Never clear existing data.

1. Deny Health Connect and location. Open Today, record timed cardio, pause, resume, finish and check history after restart. Deny activity recognition and verify missing readings.
2. Count 100 and 500 steps by hand. Repeat with phone in pocket, bag and hand, screen on and locked, live tracking on and off.
3. Time ten minutes walking and ten minutes stationary. Compare timeline endpoints. Ride as a vehicle passenger and check false positives.
4. Walk and run measured courses. Compare GPS and calibrated estimates separately. Pause mid-course and confirm paused travel is excluded.
5. Cross midnight, change time zone, reboot and check counters. Interrupt a disposable recording and verify paused recovery. Test an upgrade from v4 with sample history.
6. Import an overlapping exercise twice. Export twice and reimport. Verify stable totals and no duplicate sessions.

Report signed error as observed minus reference. For nonzero references divide by reference and multiply by 100 for percent. Use absolute false steps and seconds for stationary tests. Compare battery drain over equal-duration matched idle, live and GPS sessions. No physical accuracy or battery benchmark is claimed.
