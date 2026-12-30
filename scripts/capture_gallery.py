"""Capture REVO tabs only on a disposable GitHub Actions emulator."""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

from capture_screen import PACKAGE, ROOT


def shell(*args):
    return subprocess.check_output(["adb", "-e", "shell", *args], timeout=25).decode()


def tap(label):
    for attempt in range(10):
        time.sleep(1)
        focus = [line for line in shell("dumpsys", "window").splitlines() if "mCurrentFocus" in line]
        try:
            shell("uiautomator", "dump", "/sdcard/revo-gallery.xml")
            tree = ET.fromstring(shell("cat", "/sdcard/revo-gallery.xml"))
        except (ET.ParseError, subprocess.SubprocessError):
            continue
        nodes = list(tree.iter("node"))
        if attempt in (0, 5):
            print("Looking for", label, focus, [n.get("text") for n in nodes if n.get("text")][:14])
        if not any(PACKAGE + "/" in line for line in focus):
            if any("com.android.permissioncontroller/" in line for line in focus):
                shell("input", "keyevent", "BACK")
            continue
        candidates = []
        for node in nodes:
            values = [node.get(key, "").strip().casefold() for key in ("text", "content-desc")]
            if label.casefold() not in values:
                continue
            x, y, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
            candidates.append(((bottom + y) // 2, (right + x) // 2))
        if candidates:
            y, x = max(candidates)
            shell("input", "tap", str(x), str(y))
            return
        if label == "Skip" and any(n.get("text", "").lower() == "insights" for n in nodes):
            return
    print(shell("logcat", "-d", "-b", "crash", "-t", "50"))
    raise RuntimeError(f"Missing REVO control {label}")


if __name__ == "__main__":
    if os.getenv("GITHUB_ACTIONS") != "true" or shell("getprop", "ro.kernel.qemu").strip() != "1":
        sys.exit("Use only on the isolated CI emulator.")
    shell("input", "keyevent", "KEYCODE_WAKEUP")
    shell("wm", "dismiss-keyguard")
    print(shell("am", "start", "-W", "-n", PACKAGE + "/com.physicaltracker.app.MainActivity"))
    time.sleep(4)
    tap("Skip")
    images = []
    for tab in ("Today", "Plan", "Train", "Body", "Insights"):
        tap(tab)
        time.sleep(2)
        slug = tab.lower()
        subprocess.run([sys.executable, "scripts/capture_screen.py", slug, "--synthetic"], check=True)
        images.append(f'<img src="docs/screenshots/{slug}.png" alt="REVO {tab}" width="19%" />')
    readme = Path("README.md").read_text(encoding="utf-8")
    gallery = '<p align="center">\n' + "\n".join(images) + "\n</p>"
    (ROOT.parent.parent / "README.md").write_text(
        readme.replace("<!-- device-gallery -->", gallery)
              .replace("Device screenshots are pending.", "Android emulator captures appear below."),
        encoding="utf-8")
