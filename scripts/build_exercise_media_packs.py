#!/usr/bin/env python3
"""
Local media pack builder/validator for REVO.
Packages ONLY user-provided, license-verified media directories (never scrapes or bundles Gym visual).
"""
from __future__ import annotations

import argparse
import hashlib
import json
import pathlib
import sys
import zipfile


def main() -> int:
    parser = argparse.ArgumentParser(description="Build a local REVO exercise media pack zip with SHA-256 manifest.")
    parser.add_argument("--input-dir", required=True, help="Directory containing verified-license media files named <exerciseId>.<ext>")
    parser.add_argument("--quality", choices=["standard_180", "plus_240", "hd_360"], default="plus_240")
    parser.add_argument("--license", required=True, help="Verified SPDX license identifier")
    parser.add_argument("--attribution", required=True, help="Author/source attribution string")
    parser.add_argument("--output", required=True, help="Output .zip path")
    args = parser.parse_args()

    src = pathlib.Path(args.input_dir).resolve()
    if not src.is_dir():
        print(f"ERROR: Input directory not found: {src}", file=sys.stderr)
        return 1

    files = sorted(p for p in src.rglob("*") if p.is_file() and p.suffix.lower() in {".webp", ".png", ".jpg", ".gif", ".mp4"})
    entries = []
    out_zip = pathlib.Path(args.output).resolve()
    out_zip.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(out_zip, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        for p in files:
            data = p.read_bytes()
            sha = hashlib.sha256(data).hexdigest()
            rel = p.relative_to(src).as_posix()
            zf.write(p, arcname=rel)
            entries.append({"file": rel, "bytes": len(data), "sha256": sha})
        manifest = {
            "quality": args.quality,
            "license": args.license,
            "attribution": args.attribution,
            "count": len(entries),
            "files": entries,
        }
        zf.writestr("pack_manifest.json", json.dumps(manifest, indent=2))

    print(f"Built {out_zip} with {len(entries)} files ({out_zip.stat().st_size:,} bytes).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
