"""Capture a reviewed synthetic REVO debug screen from one dedicated Android emulator."""
import argparse
import datetime
import json
from pathlib import Path
import re
import subprocess

ROOT = Path(__file__).resolve().parents[1] / "docs" / "screenshots"
PACKAGE = "com.physicaltracker.app.debug"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("screen", help="Lowercase slug such as today-dark")
    parser.add_argument("--synthetic", required=True, action="store_true",
                        help="Confirm this is a dedicated test emulator with no personal data")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-z][a-z0-9-]{1,55}", args.screen):
        parser.error("Invalid screenshot slug")

    def adb(*command):
        return subprocess.check_output(["adb", "-e", *command], timeout=20)

    def shell(*command):
        return adb("shell", *command).decode("utf-8", errors="replace").strip()

    if shell("getprop", "ro.kernel.qemu") != "1":
        parser.error("An emulator is required")
    focus = shell("dumpsys", "window", "windows")
    if not any("mCurrentFocus" in line and PACKAGE + "/" in line for line in focus.splitlines()):
        parser.error("Bring the REVO debug app to the foreground")
    version = re.search(r"versionName=(\S+)", shell("dumpsys", "package", PACKAGE))
    if not version:
        parser.error("Cannot verify the installed version")
    target = ROOT / (args.screen + ".png")
    manifest = ROOT / "manifest.json"
    entries = json.loads(manifest.read_text(encoding="utf-8"))
    if target.exists() or any(item["filename"] == target.name for item in entries):
        parser.error("Capture already exists")
    metadata = dict(filename=target.name, screen=args.screen.replace("-", " ").title(),
                    version=version.group(1), api=shell("getprop", "ro.build.version.sdk"),
                    size=shell("wm", "size"), density=shell("wm", "density"),
                    date=datetime.date.today().isoformat(), synthetic=True)
    png = adb("exec-out", "screencap", "-p")
    if not png.startswith(b"\x89PNG\r\n\x1a\n") or not png.endswith(b"IEND\xaeB`\x82"):
        parser.error("Incomplete PNG")
    with target.open("xb") as output:
        output.write(png)
    entries.append(metadata)
    manifest.write_text(json.dumps(entries, indent=2) + "\n", encoding="utf-8")
    print("Review locally before adding to the gallery:", target.name)


if __name__ == "__main__":
    main()
