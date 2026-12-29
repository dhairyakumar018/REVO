#!/usr/bin/env python3
"""Validates REVO's bundled exercise catalogue JSON & manifest."""
from __future__ import annotations

import hashlib
import json
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
EX_FILE = ROOT / "app" / "src" / "main" / "assets" / "catalogue" / "revo_exercises.json"
MANIFEST_FILE = ROOT / "app" / "src" / "main" / "assets" / "catalogue" / "catalogue_manifest.json"


def main() -> int:
    if not EX_FILE.exists() or not MANIFEST_FILE.exists():
        print("ERROR: Catalogue files missing. Run scripts/import_opengym_catalogue.py first.", file=sys.stderr)
        return 1

    raw = EX_FILE.read_bytes()
    manifest = json.loads(MANIFEST_FILE.read_text(encoding="utf-8"))
    actual_sha = hashlib.sha256(raw).hexdigest()
    if actual_sha != manifest["sha256"]:
        print(f"ERROR: SHA-256 mismatch! expected={manifest['sha256']} actual={actual_sha}", file=sys.stderr)
        return 1

    records = json.loads(raw.decode("utf-8"))
    if len(records) != manifest["importedCanonicalExercises"]:
        print(f"ERROR: Count mismatch! manifest={manifest['importedCanonicalExercises']} actual={len(records)}", file=sys.stderr)
        return 1

    ids = set()
    missing_fields = 0
    for r in records:
        if r["id"] in ids:
            print(f"ERROR: Duplicate ID {r['id']}", file=sys.stderr)
            return 1
        ids.add(r["id"])
        for req in ("id", "u", "n", "bp", "eq", "pm", "cat", "m", "ts", "lic"):
            if not str(r.get(req, "")).strip():
                missing_fields += 1

    if missing_fields > 0:
        print(f"ERROR: Found {missing_fields} empty required fields.", file=sys.stderr)
        return 1

    print(f"OK: {len(records)} unique canonical exercises verified (SHA-256 match, 0 missing required fields).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
