"""Install the iOS application in a simulator, start the game and save a picture of it, on macOS with Xcode.

Usage (after "./ios/gradlew -p ios iosSimulatorApp"): python3 -I scripts/check-ios.py [--seconds 40] [--save <folder>]

The simulator is the first iPhone of the newest iOS installed. The check passes when the game still runs after the given
seconds and its screen passes the first scene check, game/src/test/resources/first-scene-check.json, the one of the desktop
and of Android. The warnings of the game are printed. --save keeps the picture and the log of the game.
"""
import argparse
import json
from pathlib import Path
import re
import struct
import subprocess
import sys
import tempfile
import time

BUILD = Path("ios/build/ios")
APPLICATION = "LionheartRemake.app"
PLIST = Path("ios/Info.plist")
CHECK = Path("game/src/test/resources/first-scene-check.json")
# The lines of the engine in the log of the system which tell of a problem.
PROBLEM = re.compile(r"lionengine (WARNING|ERROR).*")


def simctl(*arguments, check=True):
    """Run a command of the simulator; return its output."""
    return subprocess.run(["xcrun", "simctl", *(str(argument) for argument in arguments)], check=check,
                          capture_output=True, text=True).stdout


def choose(devices):
    """Return the identifier of the first iPhone of the newest iOS of a list of devices, as simctl gives it."""
    versions = {name: [int(part) for part in re.findall(r"\d+", name.split(".iOS-")[-1])] for name in devices
                if ".iOS-" in name and any("iPhone" in device["name"] for device in devices[name])}
    if not versions:
        raise ValueError("No iPhone simulator")
    newest = max(versions, key=versions.get)
    return next(device["udid"] for device in devices[newest] if "iPhone" in device["name"])


def coverage(bitmap, color, tolerance):
    """Return the share of the pixels of an uncompressed BMP picture within the tolerance of a color, "#rrggbb"."""
    start, = struct.unpack_from("<I", bitmap, 10)
    width, height, _, depth = struct.unpack_from("<iiHH", bitmap, 18)
    size = depth // 8
    if size not in (3, 4):
        raise ValueError(f"Not a picture of 24 or 32 bits: {depth}")
    # Blue, green, red, and lines of a multiple of 4 bytes.
    wanted = [int(color[index:index + 2], 16) for index in (5, 3, 1)]
    line, count = (width * size + 3) // 4 * 4, 0
    for top in range(start, start + abs(height) * line, line):
        row = bitmap[top:top + width * size]
        count += sum(all(abs(value - target) <= tolerance for value, target in zip(pixel, wanted))
                     for pixel in zip(row[0::size], row[1::size], row[2::size]))
    return count / (width * abs(height))


def main(seconds, folder):
    """Start the game and check it; return the exit code."""
    application, = BUILD.glob(f"*-simulator/{APPLICATION}")
    identifier = re.search(r"<key>CFBundleIdentifier</key>\s*<string>([^<]+)", PLIST.read_text(encoding="utf-8"))[1]
    device = choose(json.loads(simctl("list", "devices", "available", "--json"))["devices"])
    folder.mkdir(parents=True, exist_ok=True)
    simctl("boot", device, check=False)
    simctl("bootstatus", device, "-b")
    try:
        simctl("install", device, application)
        process = simctl("launch", device, identifier).rsplit(":", 1)[-1].strip()
        time.sleep(seconds)
        picture = folder / "ios.png"
        simctl("io", device, "screenshot", picture)
        name = APPLICATION.removesuffix(".app")
        log = simctl("spawn", device, "log", "show", "--last", "5m", "--style", "compact", "--predicate",
                     f'process == "{name}"', check=False)
        (folder / "ios.log").write_text(log, encoding="utf-8")
        for problem in PROBLEM.finditer(log):
            print(problem[0])
        # An application of the simulator is a process of the Mac.
        if subprocess.run(["ps", "-p", process], capture_output=True, check=False).returncode != 0:
            print(f"The game ended by itself within {seconds} seconds")
            return 1
        bitmap = Path(tempfile.mkdtemp()) / "screen.bmp"
        subprocess.run(["sips", "-s", "format", "bmp", picture, "--out", bitmap], check=True, capture_output=True)
        check = json.loads(CHECK.read_text(encoding="utf-8"))
        share = coverage(bitmap.read_bytes(), check["color"], check["tolerance"])
        print(f"First scene {check['name']} after {seconds} seconds, coverage {share:.4f}")
        if not check["coverage"] <= share <= check["most"]:
            print(check["description"])
            return 1
        return 0
    finally:
        simctl("shutdown", device, check=False)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--seconds", type=int, default=40)
    parser.add_argument("--save", type=Path)
    given = parser.parse_args()
    sys.exit(main(given.seconds, given.save or Path(tempfile.mkdtemp())))
