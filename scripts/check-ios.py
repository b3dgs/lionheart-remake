"""Install the iOS application in a simulator, start the game and save a picture of it, on macOS with Xcode.

Usage (after "./ios/gradlew -p ios iosSimulatorApp"): python3 -I scripts/check-ios.py [--seconds 40] [--save <folder>]

The simulator is the first iPhone of the newest iOS installed. The check passes when the game still runs after the given
seconds and the picture of its screen is not of one color only. --save keeps the picture and the log of the game.
"""
import argparse
import json
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import time

BUILD = Path("ios/build/ios")
APPLICATION = "LionheartRemake.app"
PLIST = Path("ios/Info.plist")
# A picture of one color takes a few kilobytes once compressed, the launcher menu far more.
LEAST_PICTURE = 60_000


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
        (folder / "ios.log").write_text(simctl("spawn", device, "log", "show", "--last", "5m", "--style", "compact",
                                               "--predicate", f'process == "{name}"', check=False), encoding="utf-8")
        # An application of the simulator is a process of the Mac.
        if subprocess.run(["ps", "-p", process], capture_output=True, check=False).returncode != 0:
            print(f"The game ended by itself within {seconds} seconds")
            return 1
        if picture.stat().st_size < LEAST_PICTURE:
            print(f"The screen is empty: a picture of {picture.stat().st_size} bytes")
            return 1
        print(f"The game runs after {seconds} seconds, picture of {picture.stat().st_size} bytes")
        return 0
    finally:
        simctl("shutdown", device, check=False)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--seconds", type=int, default=40)
    parser.add_argument("--save", type=Path)
    given = parser.parse_args()
    sys.exit(main(given.seconds, given.save or Path(tempfile.mkdtemp())))
