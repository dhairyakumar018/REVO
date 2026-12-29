# REVO Exercise Catalogue Provenance

- **Upstream repository:** <https://github.com/DuarteSantos8/openGym>
- **Upstream commit:** `1160bc003c7f568482331a089dcba18e6a472036` (`1.4.7`)
- **Catalogue version:** `1.4.7-revo.1`
- **Importer script:** [scripts/import_opengym_catalogue.py](../scripts/import_opengym_catalogue.py)
- **Validation script:** [scripts/validate_exercise_catalogue.py](../scripts/validate_exercise_catalogue.py)
- **License verifier:** [scripts/verify_asset_licenses.py](../scripts/verify_asset_licenses.py)

## Exact Counts

| Metric | Count |
|---|---:|
| Upstream JSON files in `catalogue/exercises/` | `6,554` |
| **Canonical imported exercises** (`og-*`) | **`5,632`** |
| — MIT (`textSource: "exercisedb"`) | `1,322` |
| — AGPL-3.0-or-later (`textSource: "opengym"`) | `4,310` |
| Skipped `variantOf` visual-variant pointer files | `922` |
| Preserved original REVO starter exercises (`pt-*`) | `24` |
| **Total offline exercises in REVO** | **`5,656`** |
| Canonical exercises with step-by-step instructions | `5,632` |
| Excluded proprietary Gym visual media files (`still/` + `clip/`) | `13,108` (`199,160,433` bytes) |

## Regeneration

```powershell
python scripts\import_opengym_catalogue.py --source <path-to-opengym-checkout>
python scripts\validate_exercise_catalogue.py
python scripts\verify_asset_licenses.py
```

The importer is deterministic and idempotent. On app startup, `SyntheticSeeder.seedFullCatalogueIfNeeded` inserts `og-*` records with `OnConflictStrategy.IGNORE` so existing REVO exercises (`pt-*`), custom exercises, attached local media URIs, personal technique notes, saved routines, and workout history are never overwritten.
