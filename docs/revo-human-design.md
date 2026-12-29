# REVO Human — Design System & Implementation Architecture

**Tagline:** *Understand your body. Build your potential.*  
**Secondary:** *Human performance, simplified.*  
**License:** `AGPL-3.0-or-later` (with MIT-licensed MuscleMap anatomical vector geometry; see [NOTICE.md](../NOTICE.md))

## 1. Visual System

### Dark Palette (Default)
| Token | Hex | Purpose |
|---|---|---|
| `bg` | `#10151D` | Deep navy canvas |
| `surface` | `#1B2430` | Primary cards & bottom bar |
| `surfaceSecondary` | `#202A36` | Segmented controls |
| `surfaceRaised` | `#24303D` | Elevated cards & dialogs |
| `accent` | `#FF7849` | Signature ember orange (pressed `#E8683C`) |
| `label` | `#EDF1F5` | Primary text |
| `labelSecondary` | `#8794A5` | Secondary text |
| `hairline` | `#303B49` | Subtle borders & dividers |
| `inactiveViz` | `#394554` | Inactive track & chart background |

### Semantic Data Colors
- Movement & Training: `#FF7849`
- Heart Metrics: `#F06A80`
- Sleep: `#8C9CFF`
- Recovery-related observations: `#59C7B0`
- Hydration: `#55B8E8`
- Positive: `#64C98A` · Warning: `#E9B65D` · Error: `#EF6666`

### Light Palette
- Canvas `#F3F5F7` · Surface `#FFFFFF` · Secondary `#E8EDF2` · Primary text `#10151D` · Secondary `#566575` · Accent `#C64B24` · Border `#D9E0E7`

## 2. Navigation (5 Destinations)
1. **Today** — `revo.` header, interactive 7-day strip, compact front/back muscle focus overview, segmented Daily Movement performance card, Today's Training card, optional Health Connect snapshot, weekly movement chart, streaks.
2. **Plan** — Empty fresh start, weekly schedule, custom routine builder, local rule-based **Smart Workout Builder** (review before saving), optional PPL / Upper-Lower templates.
3. **Train** — Immediate workout actions, unfinished draft recovery, saved routines, exercise catalogue (with `RDL`/`OHP` search aliases), recent PRs, recent workouts, offline **Tools** suite.
4. **Body** — **Human Atlas** (interactive front/back MuscleMap vector anatomy across 17 muscle regions, `Today / 7d / 30d`), accessible list-based muscle explorer, Muscle Detail bottom sheet, real body measurements.
5. **Insights** — Overview, Movement, Body/Health Connect, and Lifts/History analytics (real data only).

Settings is accessed from the header icon on `Today`, `Train`, and `Body`, organized into: **Appearance**, **Activity** (+ Tracking diagnostics), **Training** (+ Equipment profiles & haptics), **Health Connect**, **Exercise media**, **Data & privacy**, and **About REVO**.

## 3. Anatomy & Training Distribution Methodology
- Vector outlines in `MuscleAtlasPaths.kt` are derived from [**MuscleMap**](https://github.com/melihcolpan/MuscleMap) by Melih Colpan (**MIT License**).
- `TrainingDistribution.kt` scores completed working sets only (`done == true && phase == SetPhase.WORK`):
  - Primary muscle region: `+1.0` per set
  - Secondary muscle regions: `+0.5` per set
  - Normalized intensity: region score / max score in selected window (`1d`, `7d`, `30d`).
- Highlights represent **logged training distribution only** — never measured soreness, physiological activation, recovery, or injury risk.

## 4. Exercise Media Architecture & Exclusions
- `ExerciseMediaManifest.kt` tracks asset format, license, attribution, and verification status per exercise.
- **Excluded proprietary media:** `openGym`'s `catalogue/media/` illustrations/animations are © Aliaksandr Makatserchyk / Gym visual and are **strictly excluded**.
- Exercises without a separately verified open-license animation honestly report `TEXT_GUIDE_ONLY` alongside interactive MuscleMap anatomy highlights and optional user-attached local photo/video via SAF.

## 5. Offline-First & Privacy Guarantees
- Zero accounts, zero cloud backend, zero `INTERNET` permission in the `foss` build, zero persistent foreground notification, zero manual step editing, zero fake activity.
- Room database v3 migrations (`1 → 2 → 3`) preserve all local workout, step, and Health Connect records non-destructively.
- Health Connect remains optional in Settings with single-flight incremental sync and conservative hybrid step reconciliation.
