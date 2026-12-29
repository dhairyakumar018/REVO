# Third-Party Notices

**REVO** (REVO Human) is licensed under the **GNU Affero General Public License v3.0 or later (`AGPL-3.0-or-later`)**. See [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).

## 1. openGym Exercise Catalogue Text (`4,310` entries)

- **Source:** <https://github.com/DuarteSantos8/openGym>
- **Upstream Commit:** `1160bc003c7f568482331a089dcba18e6a472036` (`1.4.7`)
- **Author:** Duarte Santos and openGym contributors
- **License:** GNU AGPL-3.0-or-later
- **Scope:** Canonical English exercise text entries where `"textSource": "opengym"` imported via `scripts/import_opengym_catalogue.py` into `app/src/main/assets/catalogue/revo_exercises.json`.
- **Note:** openGym's Section 7 App Store / Google Play exception applies **only** to builds published by Duarte Santos and does **not** extend to REVO.

## 2. ExerciseDB v1 Text via `hasaneyldrm/exercises-dataset` (`1,322` entries)

- **Source:** <https://exercisedb.dev/> via <https://github.com/hasaneyldrm/exercises-dataset>
- **License:** MIT License (reproduced below)
- **Scope:** Canonical English exercise entries where `"textSource": "exercisedb"`.

```
MIT License

Copyright (c) 2026 Hasan Emir Yıldırım

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation and data files (the "Software"),
to deal in the Software without restriction, including without limitation the
rights to use, copy, modify, merge, publish, distribute, sublicense, and/or
sell copies of the Software, and to permit persons to whom the Software is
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

## 3. MuscleMap Anatomical Vector Geometry

- **Source:** <https://github.com/melihcolpan/MuscleMap>
- **Author:** Melih Colpan
- **License:** MIT License (reproduced below)
- **Scope:** Front and back anatomical outlines in `app/src/main/java/com/physicaltracker/app/ui/components/MuscleAtlasPaths.kt`.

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

## 4. Excluded Proprietary Assets

- **openGym `catalogue/media/`** (`6,554` WebP stills + `6,554` MP4 clips, ~199 MB): © Aliaksandr Makatserchyk / Gym visual (`gymvisual.com`). **Strictly excluded** from REVO because Gym visual's license prohibits extraction or redistribution inside independent apps.
- **Google Play Services:** Not bundled in the default `foss` build flavor.

## 5. Behavioral References

- **Stepsy** (<https://github.com/nvllz/stepsy>, `GPL-3.0-or-later`, forked from Motionmate by 0xf4b1): read-only behavioral reference.
