# Exercise Media & Asset Attribution

REVO separates its **application source code license** (`AGPL-3.0-or-later`) from **third-party assets** so contributors and downstream distributors can verify every bundled file's rights.

## Summary Table

| Asset Category | Status | Source / Author | License | Notes |
|---|---|---|---|---|
| **Human Atlas muscle paths** (`MuscleAtlasPaths.kt`) | Bundled | [MuscleMap](https://github.com/melihcolpan/MuscleMap) by Melih Colpan | **MIT License** | Front/back anatomical SVG path data converted to Jetpack Compose `PathParser` format. Full MIT license text reproduced in [NOTICE.md](../NOTICE.md). |
| **Exercise catalogue text & cues** (`StarterCatalogue.kt`) | Bundled | Original REVO authors | **AGPL-3.0-or-later** | 24 original synthetic exercises; zero ExerciseDB text copied. |
| **REVO Human branding & icons** (`ic_launcher_*.xml`, `docs/assets/*.svg`) | Bundled | Original REVO assets | **AGPL-3.0-or-later** | Editable vector assets. |
| **User-attached local exercise media** | User-supplied | Device owner via Android SAF | User's own media | Stored only as a read-only local URI; never uploaded or bundled in the repo. |
| **openGym Gym visual animations** (`catalogue/media/`) | **EXCLUDED** | © Aliaksandr Makatserchyk / Gym visual | Proprietary | Not covered by AGPL-3.0. Explicitly excluded from REVO. |
| **Downloadable animated exercise packs** | Pending / Not hosted | — | — | Architecture ready (`ExerciseMediaManifest.kt`), awaiting openly licensed redistribution-verified packs. |

## Manifest Tracking

`core/src/main/kotlin/com/physicaltracker/core/media/ExerciseMediaManifest.kt` models each exercise's media entry (`assetId`, `format`, `sourceUrl`, `author`, `license`, `attribution`, `bundledLicenseVerified`, `status`). Exercises without a verified bundled animation honestly report `TEXT_GUIDE_ONLY` alongside interactive MuscleMap anatomy highlights and text cues.

## Contributing Exercise Media

Before submitting a pull request adding images, GIFs, or videos, verify that the asset grants:
1. Redistribution rights in open-source software.
2. Modification rights (if cropped, recolored, or transcoded).
3. Offline bundling rights inside Android APKs.
4. Compatibility with `AGPL-3.0-or-later` and clear attribution metadata.

Do **not** submit copyrighted Gym visual assets, scraped media, or AI-generated copies of copyrighted illustrations.
