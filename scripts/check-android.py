"""Install the debug game on a dedicated emulator and check the first scene on launch and resume.

The first scene check is game/src/test/resources/first-scene-check.json, the one the desktop screen test reads:
the share of the pixels within "tolerance" of "color" (per channel) must be between "coverage" and "most".
"""
from io import BytesIO
from pathlib import Path
import json
import re
import subprocess
import time

from PIL import Image

CHECK = Path("game/src/test/resources/first-scene-check.json")
BUILD = Path("android/build.gradle.kts")


def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=240)


def coverage(image, color, tolerance):
    """Return the share of the pixels of an RGB image within the tolerance of the color on each channel."""
    bands = [band.point(lambda value, c=c: 255 if abs(value - c) <= tolerance else 0)
             for band, c in zip(image.split(), color)]
    matching = bands[0]
    for band in bands[1:]:
        matching = Image.composite(band, matching, matching)
    return matching.histogram()[255] / (image.width * image.height)


def check_frame(application, check):
    color = tuple(int(check["color"][i:i + 2], 16) for i in (1, 3, 5))
    share = None
    for _ in range(30):
        time.sleep(1)
        if f"{application}/".encode() not in adb("shell", "dumpsys", "window", "windows").split(
                b"mCurrentFocus=")[-1].splitlines()[0]:
            continue
        image = Image.open(BytesIO(adb("exec-out", "screencap", "-p"))).convert("RGB")
        share = coverage(image, color, check["tolerance"])
        if check["coverage"] <= share <= check["most"]:
            print(f"First scene {check['name']}", image.size, f"coverage {share:.3f}")
            return
    raise RuntimeError(f"First scene check {check['name']} failed: {check['description']} Coverage {share}")


def main():
    check = json.loads(CHECK.read_text(encoding="utf-8"))
    application = re.search(r'applicationId = "([^"]+)"', BUILD.read_text(encoding="utf-8"))[1]
    apk, = Path("android/build/outputs/apk/debug").glob("*.apk")
    adb("install", "-r", str(apk))
    adb("shell", "input", "keyevent", "KEYCODE_WAKEUP")
    adb("shell", "wm", "dismiss-keyguard")
    # A new device shows a system hint over the first immersive window, which would take the focus.
    adb("shell", "settings", "put", "secure", "immersive_mode_confirmations", "confirmed")
    for _ in range(2):
        adb("shell", "am", "start", "-W", "-n", f"{application}/.android.GameActivity")
        check_frame(application, check)
        adb("shell", "input", "keyevent", "KEYCODE_HOME")
        time.sleep(2)


if __name__ == "__main__":
    main()
