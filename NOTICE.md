# Third-Party Notices & Attribution

**Kintempo** (formerly Physical Tracker) is an original, clean-room native Android application licensed under the
**GNU Affero General Public License v3.0 or later (`AGPL-3.0-or-later`)**. See [LICENSE](LICENSE).

## Reference Projects (Architectural & Behavioral Reference Only)

No upstream source code files were copied verbatim into this repository. The following open-source
projects were inspected read-only as behavioral, calculation, and UX references:

- **openGym** — Copyright (C) 2026 Duarte Santos
  - Repository: <https://github.com/DuarteSantos8/openGym>
  - License: GNU AGPL-3.0-or-later
  - Note: openGym's Section 7 App Store/Google Play distribution exception applies **only** to builds
    published by Duarte Santos and does **not** extend to forks or derivative applications.
- **Stepsy** — Copyright (C) nvllz (forked from Motionmate by 0xf4b1)
  - Repository: <https://github.com/nvllz/stepsy>
  - License: GNU GPL-3.0-or-later
  - Motionmate: <https://github.com/0xf4b1/motionmate>

## Excluded Proprietary Assets

- **openGym Exercise Media (`catalogue/media/`)**: Copyright © Aliaksandr Makatserchyk,
  Gym visual (`gymvisual.com`). These stills and animations are **not** covered by AGPL-3.0 and are
  strictly **excluded** from Physical Tracker.
- **Google Play Services**: Not included in the default `foss` build flavor.

## Exercise Data

This project ships with an **original synthetic exercise catalogue** authored specifically for
Physical Tracker. No ExerciseDB text or Gym visual media assets are bundled.

## Libraries

All runtime libraries are fetched via Gradle from official Maven Central / Google Maven repositories
and retain their respective licenses (Apache 2.0 for AndroidX, Jetpack Compose, Material 3, Room,
DataStore, Coroutines, and Kotlin; Eclipse Public License / Apache 2.0 for JUnit test dependencies).
