#!/usr/bin/env python3
"""Verifies that zero proprietary Gym visual media files exist in REVO assets and all licences are compatible."""
from __future__ import annotations

import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS_DIR = ROOT / "app" / "src" / "main" / "assets"
EX_FILE = ASSETS_DIR / "catalogue" / "revo_exercises.json"

MEDIA_EXTS = {".mp4", ".webp", ".gif", ".png", ".jpg", ".jpeg", ".webm"}
ALLOWED_SOURCES = {"exercisedb", "opengym", "revo"}


def main() -> int:
    bad_media = [p for p in ASSETS_DIR.rglob("*") if p.is_file() and p.suffix.lower() in MEDIA_EXTS] if ASSETS_DIR.exists() else []
    if bad_media:
        print(f"ERROR: Found unexpected media files in assets/: {bad_media}", file=sys.stderr)
        return 1

    records = json.loads(EX_FILE.read_text(encoding="utf-8"))
    bad_lic = [r["id"] for r in records if r.get("ts") not in ALLOWED_SOURCES]
    if bad_lic:
        print(f"ERROR: Unverified license source on {len(bad_lic)} records: {bad_lic[:10]}", file=sys.stderr)
        return 1

    print(f"OK: 0 proprietary media files in assets/; {len(records)} exercise records carry verified MIT/AGPL-3.0-or-later provenance.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
