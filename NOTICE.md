# Third-Party Notices & Attribution

**REVO** (REVO Human, formerly Physical Tracker) is an original, clean-room native Android application
licensed under the **GNU Affero General Public License v3.0 or later (`AGPL-3.0-or-later`)**. See [LICENSE](LICENSE).

## Reference Projects (Architectural & Behavioral Reference Only)

No upstream application logic files were copied verbatim into this repository. The following
open-source projects were inspected read-only as behavioral, calculation, and UX references:

- **openGym** — Copyright (C) 2026 Duarte Santos
  - Repository: <https://github.com/DuarteSantos8/openGym>
  - License: GNU AGPL-3.0-or-later
  - Note: openGym's Section 7 App Store/Google Play distribution exception applies **only** to builds
    published by Duarte Santos and does **not** extend to forks or derivative applications.
- **Stepsy** — Copyright (C) nvllz (forked from Motionmate by 0xf4b1)
  - Repository: <https://github.com/nvllz/stepsy>
  - License: GNU GPL-3.0-or-later
  - Motionmate: <https://github.com/0xf4b1/motionmate>

## Body Anatomy Geometry — MuscleMap (MIT License)

The front and back anatomical vector outlines rendered in REVO's Human Atlas
(`app/src/main/java/com/physicaltracker/app/ui/components/MuscleAtlasPaths.kt`) are derived from
[**MuscleMap**](https://github.com/melihcolpan/MuscleMap) by Melih Colpan, converted from the MIT-licensed
SVG path list into Jetpack Compose `PathParser` data. Used under the **MIT License**:

```
MIT License

Copyright (c) 2026 Melih Colpan

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## Excluded Proprietary Assets

- **openGym Exercise Media (`catalogue/media/`)**: Copyright © Aliaksandr Makatserchyk,
  Gym visual (`gymvisual.com`). These stills and animations are **not** covered by AGPL-3.0 and are
  strictly **excluded** from REVO.
- **Google Play Services**: Not included in the default `foss` build flavor.

## Exercise Data

This project ships with an **original synthetic exercise catalogue** authored specifically for
REVO. No ExerciseDB text or Gym visual media assets are bundled.

## Libraries

All runtime libraries are fetched via Gradle from official Maven Central / Google Maven repositories
and retain their respective licenses (Apache 2.0 for AndroidX, Jetpack Compose, Material 3, Room,
DataStore, WorkManager, Health Connect Client, Coroutines, and Kotlin; Eclipse Public License / Apache 2.0
for JUnit test dependencies).
