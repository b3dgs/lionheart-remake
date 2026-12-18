"""Package the desktop application: a jpackage application image with its own Java runtime, its name, icon and version.

Usage (from the repository root, after "mvn -DskipTests verify"):
    python3 -I scripts/package-desktop.py --name LionheartRemake --jar desktop/target/lionheart-remake.jar [--dest dist]

Windows and Linux only (macOS is not packaged). Writes <name>-<system>.zip (Windows) or <name>-<system>.tar.gz (Linux, a zip
would lose the execution rights) in the current folder, and prints its size.
The version is the one of pom.xml without -SNAPSHOT (jpackage wants numbers: 2.0.0), the icon comes from
desktop/src/main/package (scripts/make-icons.py).
"""
from pathlib import Path
import platform
import re
import shutil
import subprocess
import sys
import tarfile
import xml.etree.ElementTree as ElementTree
import zipfile

ICONS = {"Windows": "icon.ico", "Linux": "icon.png"}
PACKAGE = "desktop/src/main/package"
POM = "{http://maven.apache.org/POM/4.0.0}"
VENDOR = "Byron 3D Games Studio"


def app_version(root):
    """Return the version of the project as jpackage wants it: up to three numbers, without -SNAPSHOT."""
    version = ElementTree.parse(Path(root) / "pom.xml").getroot().find(f"{POM}version").text.strip()
    number = re.sub(r"-SNAPSHOT$", "", version)
    if not re.fullmatch(r"\d+(\.\d+){0,2}", number):
        raise ValueError(f"The version {version} is not a number jpackage accepts")
    return number


def jpackage_command(root, system, name, jar, version, input_folder, dest):
    """Return the jpackage command for a system ("Windows" or "Linux")."""
    if system not in ICONS:
        raise ValueError(f"Not packaged on {system}")
    return ["jpackage", "--type", "app-image", "--input", str(input_folder), "--main-jar", Path(jar).name,
            "--name", name, "--app-version", version, "--icon", str(Path(root) / PACKAGE / ICONS[system]),
            "--description", name, "--vendor", VENDOR, "--dest", str(dest)]


def archive(image, name, system):
    """Archive the application image; return the path of the archive."""
    if system == "Windows":
        path = Path(f"{name}-{system}.zip")
        with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as zipped:
            for file in sorted(image.rglob("*")):
                zipped.write(file, file.relative_to(image.parent))
    else:
        path = Path(f"{name}-{system}.tar.gz")
        with tarfile.open(path, "w:gz") as tarred:
            tarred.add(image, arcname=image.name)
    return path


def main(root, name, jar, dest):
    """Build the application image and its archive."""
    root = Path(root)
    system = platform.system()
    jar = root / jar
    if not jar.is_file():
        print(f"{jar} is missing: run mvn -DskipTests verify first")
        return 1
    version = app_version(root)
    dest = Path(dest)
    input_folder = dest.parent / "package-input"
    for folder in (dest, input_folder):
        shutil.rmtree(folder, ignore_errors=True)
    input_folder.mkdir(parents=True)
    shutil.copy(jar, input_folder)
    subprocess.run(jpackage_command(root, system, name, jar, version, input_folder, dest), check=True)
    path = archive(dest / name, name, system)
    print(f"{path}: {path.stat().st_size / (1024 * 1024):.1f} MiB, version {version}")
    return 0


if __name__ == "__main__":
    arguments = sys.argv[1:]

    def option(flag, default=None):
        """Return the value that follows a flag, or the default."""
        if flag in arguments:
            return arguments[arguments.index(flag) + 1]
        if default is None:
            raise SystemExit(f"Missing {flag}")
        return default

    sys.exit(main(".", option("--name"), option("--jar"), option("--dest", "dist")))
