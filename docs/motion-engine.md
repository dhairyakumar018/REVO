# REVO Motion

The old counter stored daily totals without movement intervals. Workout-only timing missed everyday activity. Step estimates also depended on default body measurements. Existing daily totals survive the Room 4 → 5 migration. Earlier minutes cannot be reconstructed from counts alone.

## Evidence

The hardware counter supplies cumulative steps. The detector supplies event timing when available and can count when the counter is absent. Cadence implements MotionProvider so a future timestamped provider can be tested independently. A bout needs four additional steps over at least three seconds at 60 or more steps/min. At 150 steps/min the label changes to running. Gaps over four seconds and implausible rates break continuity. A stable start ID replaces the developing bout. Daily totals union intervals after local midnight splitting.

Manual non-GPS timers measure declared exercise including unpaused breaks. GPS movement uses accepted legs only. Fixes require accuracy within 25 m, 1–30 seconds apart, displacement at least the larger of 3 m and reported uncertainty, and 0.5 m/s minimum. Walk, run and ride caps are 3.3, 10 and 22 m/s. Speed above 22 m/s flags possible vehicle travel during GPS recording. This cannot exclude all vehicles or GPS drift.

## Energy and distance

Daily distance prefers imported measurements, then accepted GPS distance, then calibrated step estimates. A partial GPS day can understate total travel. Active energy prioritizes imported active kcal. For timed intervals net kcal = (MET − 1) × 3.5 × kg × minutes / 200. Walking and strength use 3.5 MET, running 8, cycling 4 and cardio 5. Faster GPS paces use higher bands. Overlaps prefer GPS, timed, strength then detection. These are coarse estimates inspired by the [Compendium](https://pacompendium.com/), unsuitable for clinical decisions. Resting and total expenditure are separate concepts and are not inferred here.
