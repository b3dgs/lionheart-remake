"""Install the desktop package of this system, start the game it installed, then uninstall it, or start its archive.

Usage (after scripts/package-desktop.py --installer; under a display, xvfb-run on Linux):
    python3 -I scripts/check-installer.py --name <Name> [--seconds 10] [--opengl-agent <file>]
        [--screens <folder>] [--archive <file>]

With --archive, the .zip or .tar.gz of the application is unpacked in a temporary folder and the game started from it:
nothing is installed.

The game must still run after the given seconds, on macOS with a window on the screen. It changes the machine while it
runs: use it on a build server or a machine made for it. Linux needs the rights of sudo; Windows installs for the current
user. On macOS the application is
copied from the disk image to a temporary folder instead of Applications, and its AWT launcher is the one started when
it has two: a hosted Mac has no OpenGL graphics card, and the OpenGL launcher cannot fall back to AWT there (AWT hangs on
the first thread). With --opengl-agent, the library made from scripts/mac-software-gl/software-gl.m of the engine, the
OpenGL launcher is started too, drawn by the software renderer of macOS. With --screens, macOS saves a picture of the
screen for each launcher, <launcher>.png.
"""
import os
from pathlib import Path
import platform
import re
import shutil
import signal
import subprocess
import sys
import tempfile
import time

# Counts the windows of a process on the screen of macOS, 100 pixels wide at least.
MAC_WINDOWS = """ObjC.import('CoreGraphics');
function run(argv) {
    const windows = ObjC.deepUnwrap(ObjC.castRefToObject($.CGWindowListCopyWindowInfo(1, 0)));
    return windows.filter(w => w.kCGWindowOwnerPID == argv[0] && w.kCGWindowBounds.Width >= 100).length;
}"""


def run(*command):
    """Run a command that must succeed."""
    subprocess.run([str(part) for part in command], check=True)


def deb_package(name):
    """Return the Debian package name jpackage makes from the name of the application."""
    return re.sub(r"[^a-z0-9+.-]", "", re.sub(r"\s+", "-", name.lower()))


def install(system, name, folder):
    """Install the package of a system; return the launchers of the game, the one that needs no graphics card first, and
    the call that uninstalls it."""
    if system == "Windows":
        package = Path(f"{name}-Windows.msi").resolve()
        run("msiexec", "/i", package, "/qn", "/norestart")
        launcher = Path(os.environ["LOCALAPPDATA"]) / name / f"{name}.exe"
        return [launcher], lambda: run("msiexec", "/x", package, "/qn", "/norestart")
    if system == "Linux":
        package = deb_package(name)
        # A server without desktop has no menu folder, and the installation of the menu entry fails without one.
        run("sudo", "mkdir", "-p", "/usr/share/desktop-directories")
        run("sudo", "apt-get", "install", "-y", Path(f"{name}-Linux.deb").resolve())
        return [Path("/opt") / package / "bin" / name], lambda: run("sudo", "apt-get", "remove", "-y", package)
    mount = Path(folder) / "mount"
    run("hdiutil", "attach", f"{name}-macOS.dmg", "-nobrowse", "-readonly", "-mountpoint", mount)
    try:
        # ditto keeps the links, the rights and the signature of the bundle.
        run("ditto", mount / f"{name}.app", Path(folder) / f"{name}.app")
    finally:
        run("hdiutil", "detach", mount, "-force")
    launcher = Path(folder) / f"{name}.app" / "Contents" / "MacOS" / name
    awt = launcher.with_name(f"{name}-AWT")
    return [awt, launcher] if awt.is_file() else [launcher], lambda: None


def unpack(system, name, archive, folder):
    """Unpack the archive of the application; return its launchers, as install does, and nothing to uninstall."""
    if system == "Windows":
        shutil.unpack_archive(archive, folder)
        return [Path(folder) / name / f"{name}.exe"], lambda: None
    # The tar of the system keeps the rights and the links.
    run("tar", "-xf", Path(archive).resolve(), "-C", folder)
    if system == "Linux":
        return [Path(folder) / name / "bin" / name], lambda: None
    launcher = Path(folder) / f"{name}.app" / "Contents" / "MacOS" / name
    awt = launcher.with_name(f"{name}-AWT")
    return [awt, launcher] if awt.is_file() else [launcher], lambda: None


def has_window(game):
    """Tell whether the game shows a window on macOS, where a game that hangs at its start still runs. Without one, the
    JVM writes its threads, which tell where it waits."""
    count = subprocess.run(["osascript", "-l", "JavaScript", "-e", MAC_WINDOWS, str(game.pid)],
                           check=True, capture_output=True, text=True).stdout.strip()
    print(f"{count} window(s) on the screen", flush=True)
    if count != "0":
        return True
    game.send_signal(signal.SIGQUIT)
    time.sleep(2)
    return False


def stays_open(launcher, seconds, agent=None, screens=None):
    """Start the game, with a JVM agent if any; tell whether it still runs after the given seconds, on macOS with a
    window, then stop it."""
    environment = dict(os.environ)
    if agent:
        environment["JAVA_TOOL_OPTIONS"] = f"-agentpath:{Path(agent).resolve()}"
    game = subprocess.Popen([str(launcher)], env=environment)
    try:
        time.sleep(seconds)
        if game.poll() is not None:
            print(f"{launcher} ended by itself with {game.returncode}")
            return False
        if screens and platform.system() == "Darwin":
            Path(screens).mkdir(parents=True, exist_ok=True)
            run("screencapture", "-x", Path(screens) / f"{launcher.name}.png")
        if platform.system() == "Darwin" and not has_window(game):
            print(f"{launcher} opened no window")
            return False
        return True
    finally:
        if game.poll() is None:
            if platform.system() == "Windows":
                # The launcher runs the game in a child process.
                subprocess.run(["taskkill", "/F", "/T", "/PID", str(game.pid)], check=False)
            else:
                game.terminate()
            game.wait(30)


def main(name, seconds, agent=None, screens=None, archive=None):
    """Install, start and uninstall, or unpack the archive and start."""
    folder = tempfile.mkdtemp()
    try:
        if archive:
            launchers, uninstall = unpack(platform.system(), name, archive, folder)
        else:
            launchers, uninstall = install(platform.system(), name, folder)
        try:
            if not launchers[0].is_file():
                print(f"The package installed no {launchers[0]}")
                return 1
            opened = stays_open(launchers[0], seconds, screens=screens)
            if opened and agent and len(launchers) > 1:
                opened = stays_open(launchers[1], seconds, agent, screens)
        finally:
            uninstall()
        if not archive and platform.system() != "Darwin" and launchers[0].exists():
            print(f"{launchers[0]} is still there after the uninstallation")
            return 1
    finally:
        shutil.rmtree(folder, ignore_errors=True)
    if opened:
        print(f"{name} ran {seconds} seconds from its {'archive' if archive else 'installation, then was uninstalled'}")
    return 0 if opened else 1


if __name__ == "__main__":
    flags = dict(zip(sys.argv[1::2], sys.argv[2::2]))
    if "--name" not in flags:
        raise SystemExit("Missing --name")
    sys.exit(main(flags["--name"], int(flags.get("--seconds", "10")), flags.get("--opengl-agent"),
                  flags.get("--screens"), flags.get("--archive")))
