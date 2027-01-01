"""Install the game on a dedicated emulator, check the first scene on launch and resume, and tap a row of it.

Usage: python3 scripts/check-android.py [<file.apk>]   (the debug APK built by Gradle without one; the APK must be signed)

The first scene check is game/src/test/resources/first-scene-check.json, the one the desktop screen test reads:
the share of the pixels within "tolerance" of "color" (per channel) must be between "coverage" and "most".

The tap goes on a row of the launcher menu that the cursor is not on, the difficulty, found by the grey of its text: the
touch must bring the cursor on it, so that the row is not grey any more.
"""
from io import BytesIO
from pathlib import Path
import json
import re
import subprocess
import sys
import time

from PIL import Image

CHECK = Path("game/src/test/resources/first-scene-check.json")
BUILD = Path("android/build.gradle.kts")
# The row tapped, from the first grey one: the cursor is on the mode, then come the story set and the difficulty.
TAPPED_ROW = 1
# Taps sent before the check fails: those sent during a fade of the menu are lost.
TAPS = 3
# Screens read after a tap, one per second.
READS = 10


def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=240)


def capture():
    return Image.open(BytesIO(adb("exec-out", "screencap", "-p"))).convert("RGB")


def get_color(check):
    return tuple(int(check["color"][i:i + 2], 16) for i in (1, 3, 5))


def match(image, color, tolerance):
    """Return the mask of the pixels of an RGB image within the tolerance of the color on each channel."""
    bands = [band.point(lambda value, c=c: 255 if abs(value - c) <= tolerance else 0)
             for band, c in zip(image.split(), color)]
    matching = bands[0]
    for band in bands[1:]:
        matching = Image.composite(band, matching, matching)
    return matching


def coverage(image, color, tolerance):
    """Return the share of the pixels of an RGB image within the tolerance of the color on each channel."""
    return match(image, color, tolerance).histogram()[255] / (image.width * image.height)


def find_rows(image, color, tolerance):
    """Return the first line and the line after the last of each row of text of the color, from the top."""
    mask = match(image, color, tolerance)
    rows = []
    for y in range(mask.height):
        if mask.crop((0, y, mask.width, y + 1)).getbbox():
            if rows and rows[-1][1] == y:
                rows[-1] = (rows[-1][0], y + 1)
            else:
                rows.append((y, y + 1))
    return rows


def check_tap(check, read, tap, wait=time.sleep):
    """Tap a grey row of the menu, centred on the screen, until the cursor is on it: its text is not grey any more."""
    color = get_color(check)
    for _ in range(TAPS):
        wait(3)
        before = read()
        rows = find_rows(before, color, check["tolerance"])
        if len(rows) <= TAPPED_ROW:
            raise RuntimeError(f"No row to tap in {check['name']}: {len(rows)} found")
        top, bottom = rows[TAPPED_ROW]
        area = (0, top, before.width, bottom)
        grey = coverage(before.crop(area), color, check["tolerance"])
        tap(before.width // 2, (top + bottom) // 2)
        for _ in range(READS):
            wait(1)
            if coverage(read().crop(area), color, check["tolerance"]) < grey / 4:
                print(f"Tap on the row at {top} to {bottom} of {check['name']}: the cursor is on it")
                return
    raise RuntimeError(f"The tap on the row at {top} to {bottom} of {check['name']} changed nothing")


def check_frame(application, check):
    color = get_color(check)
    share = None
    for _ in range(30):
        time.sleep(1)
        if f"{application}/".encode() not in adb("shell", "dumpsys", "window", "windows").split(
                b"mCurrentFocus=")[-1].splitlines()[0]:
            continue
        image = capture()
        share = coverage(image, color, check["tolerance"])
        if check["coverage"] <= share <= check["most"]:
            print(f"First scene {check['name']}", image.size, f"coverage {share:.3f}")
            return
    raise RuntimeError(f"First scene check {check['name']} failed: {check['description']} Coverage {share}")


def main(package=None):
    check = json.loads(CHECK.read_text(encoding="utf-8"))
    application = re.search(r'applicationId = "([^"]+)"', BUILD.read_text(encoding="utf-8"))[1]
    if package is None:
        package, = Path("android/build/outputs/apk/debug").glob("*.apk")
    adb("install", "-r", str(package))
    adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
    adb("shell", "wm", "dismiss-keyguard")
    # A new device shows a system hint over the first immersive window, which would take the focus.
    adb("shell", "settings", "put", "secure", "immersive_mode_confirmations", "confirmed")
    for launch in range(2):
        adb("shell", "am", "start", "-W", "-n", f"{application}/.android.GameActivity")
        check_frame(application, check)
        if launch == 0:
            check_tap(check, capture, lambda x, y: adb("shell", "input", "tap", str(x), str(y)))
        adb("shell", "input", "keyevent", "KEYCODE_HOME")
        time.sleep(2)


if __name__ == "__main__":
    main(*sys.argv[1:2])
