#!/usr/bin/env python3
"""
Deterministic, idempotent openGym exercise catalogue importer for REVO.

Imports ALL canonical text-only exercise records (MIT ExerciseDB v1 + AGPL-3.0-or-later openGym)
from a local openGym checkout while STRICTLY EXCLUDING proprietary Gym visual media files
(`catalogue/media/`).

Usage:
    python scripts/import_opengym_catalogue.py --source <path-to-opengym-repo>
"""
from __future__ import annotations

import argparse
import collections
import hashlib
import json
import pathlib
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "app" / "src" / "main" / "assets" / "catalogue"
OUT_EXERCISES = OUT_DIR / "revo_exercises.json"
OUT_MANIFEST = OUT_DIR / "catalogue_manifest.json"
REPORT_PATH = ROOT / "docs" / "catalogue-validation-report.json"

BODY_PART_MAP = {
    "upper legs": "Legs",
    "lower legs": "Legs",
    "waist": "Core",
    "back": "Back",
    "shoulders": "Shoulders",
    "upper arms": "Arms",
    "lower arms": "Arms",
    "chest": "Chest",
    "full body": "Full Body",
    "cardio": "Cardio",
    "neck": "Neck",
}

EQUIPMENT_MAP = {
    "body weight": "Bodyweight",
    "dumbbell": "Dumbbell",
    "cable": "Cable",
    "barbell": "Barbell",
    "leverage machine": "Machine",
    "smith machine": "Smith Machine",
    "sled machine": "Machine",
    "assisted": "Machine",
    "band": "Resistance Band",
    "resistance band": "Resistance Band",
    "kettlebell": "Kettlebell",
    "ez barbell": "Barbell",
    "trap bar": "Barbell",
    "olympic barbell": "Barbell",
    "suspension trainer": "Suspension",
    "weighted": "Weighted",
    "stability ball": "Stability Ball",
    "medicine ball": "Medicine Ball",
    "weight plate": "Plate",
    "roller": "Roller",
    "massage ball": "Recovery Tool",
    "rope": "Cable",
    "landmine": "Barbell",
    "bosu ball": "Balance",
    "sandbag": "Sandbag",
    "stationary bike": "Cardio Machine",
    "elliptical machine": "Cardio Machine",
    "wheel roller": "Ab Wheel",
    "macebell": "Specialty",
    "tire": "Specialty",
    "hammer": "Specialty",
    "upper body ergometer": "Cardio Machine",
    "skierg machine": "Cardio Machine",
    "stepmill machine": "Cardio Machine",
}

LICENSE_BY_SOURCE = {
    "exercisedb": "MIT (ExerciseDB v1 / hasaneyldrm)",
    "opengym": "AGPL-3.0-or-later (openGym community)",
}


def title_case_name(raw: str) -> str:
    tokens = raw.strip().split()
    out = []
    for tok in tokens:
        low = tok.lower()
        if low in {"rdl", "ohp", "hiit", "trx", "ez", "db", "bb", "kb", "it"}:
            out.append(low.upper())
        elif "-" in tok:
            out.append("-".join(p.capitalize() for p in tok.split("-")))
        elif "/" in tok:
            out.append("/".join(p.capitalize() if not p.isdigit() else p for p in tok.split("/")))
        else:
            out.append(tok.capitalize())
    return " ".join(out)


def detect_commit(source_dir: pathlib.Path) -> str:
    try:
        return subprocess.check_output(
            ["git", "-C", str(source_dir), "rev-parse", "HEAD"],
            text=True,
            stderr=subprocess.DEVNULL,
        ).strip()
    except Exception:
        return "unknown"


def main() -> int:
    parser = argparse.ArgumentParser(description="Import legally reusable openGym exercise text into REVO.")
    parser.add_argument("--source", required=True, help="Path to local openGym repository checkout")
    parser.add_argument("--version", default="1.4.7-revo.1", help="Catalogue version tag")
    args = parser.parse_args()

    source_dir = pathlib.Path(args.source).resolve()
    ex_dir = source_dir / "catalogue" / "exercises"
    if not ex_dir.is_dir():
        print(f"ERROR: Missing directory {ex_dir}", file=sys.stderr)
        return 1

    commit = detect_commit(source_dir)
    files = sorted(ex_dir.glob("*.json"))
    records = []
    seen_ids = set()
    variant_pointers = 0
    excluded_media_count = 0
    license_counts = collections.Counter()
    category_counts = collections.Counter()
    mode_counts = collections.Counter()
    with_instructions = 0

    for f in files:
        raw = json.loads(f.read_text(encoding="utf-8"))
        upstream_id = str(raw.get("id", f.stem)).strip()
        if "variantOf" in raw and not raw.get("bodyPart"):
            variant_pointers += 1
            continue

        stable_id = f"og-{upstream_id}"
        if stable_id in seen_ids:
            continue
        seen_ids.add(stable_id)

        raw_bp = str(raw.get("bodyPart", "")).strip().lower()
        raw_eq = str(raw.get("equipment", "")).strip().lower()
        raw_target = str(raw.get("target", raw_bp)).strip().lower()
        raw_cat = str(raw.get("category", "strength")).strip().lower()
        raw_name = str(raw.get("name", upstream_id)).strip()
        text_source = str(raw.get("textSource", "opengym")).strip().lower()
        if text_source not in LICENSE_BY_SOURCE:
            text_source = "opengym"

        is_hold = bool(raw.get("hold", False))
        is_cardio = raw_cat == "cardio" or raw_target == "cardiovascular system"
        if is_hold:
            mode = "TIME"
        elif is_cardio:
            mode = "CARDIO"
        else:
            mode = "REPS"

        track_type = "DISTANCE" if raw.get("track") == "distance" else mode
        assisted = bool(raw.get("assisted", False)) or (raw_eq == "assisted" or "assisted " in raw_name.lower())

        instructions = [str(step).strip() for step in raw.get("instructions", []) if str(step).strip()]
        if instructions:
            with_instructions += 1

        secondary = [title_case_name(str(s)) for s in raw.get("secondaryMuscles", []) if str(s).strip()]

        license_label = LICENSE_BY_SOURCE[text_source]
        license_counts[text_source] += 1
        category_counts[raw_cat] += 1
        mode_counts[mode] += 1

        records.append({
            "id": stable_id,
            "u": upstream_id,
            "n": title_case_name(raw_name),
            "bp": BODY_PART_MAP.get(raw_bp, title_case_name(raw_bp or "Full Body")),
            "eq": EQUIPMENT_MAP.get(raw_eq, title_case_name(raw_eq or "Other")),
            "pm": title_case_name(raw_target or raw_bp or "Full Body"),
            "sm": secondary,
            "cat": raw_cat or "strength",
            "m": mode,
            "tr": track_type,
            "a": assisted,
            "d": str(raw.get("description", "")).strip(),
            "c": instructions,
            "ts": text_source,
            "lic": license_label,
        })

    # Count excluded proprietary media files strictly for reporting (never copied!)
    media_dir = source_dir / "catalogue" / "media"
    if media_dir.exists():
        excluded_media_count = sum(1 for p in media_dir.rglob("*") if p.is_file() and p.suffix.lower() in {".webp", ".mp4", ".gif", ".png", ".jpg"})

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    payload_bytes = json.dumps(records, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
    OUT_EXERCISES.write_bytes(payload_bytes)
    sha256 = hashlib.sha256(payload_bytes).hexdigest()

    manifest = {
        "catalogueVersion": args.version,
        "upstreamRepo": "https://github.com/DuarteSantos8/openGym",
        "upstreamCommit": commit,
        "totalUpstreamFiles": len(files),
        "importedCanonicalExercises": len(records),
        "skippedVariantPointers": variant_pointers,
        "withInstructions": with_instructions,
        "licenseBreakdown": dict(license_counts),
        "categoryBreakdown": dict(sorted(category_counts.items())),
        "modeBreakdown": dict(mode_counts),
        "excludedProprietaryMediaFiles": excluded_media_count,
        "mediaExclusionReason": "openGym catalogue/media/ is proprietary Gym visual artwork excluded from AGPL-3.0.",
        "sha256": sha256,
        "bytes": len(payload_bytes),
    }
    OUT_MANIFEST.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    REPORT_PATH.parent.mkdir(parents=True, exist_ok=True)
    REPORT_PATH.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    print(f"Imported {len(records)} canonical exercises ({len(payload_bytes):,} bytes, SHA-256={sha256[:12]}...)")
    print(f"Skipped {variant_pointers} variantOf pointers; excluded {excluded_media_count} proprietary media files.")
    print(f"Licenses: {dict(license_counts)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
