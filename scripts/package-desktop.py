"""Package the desktop application: a jpackage application image with its own Java runtime, its name and version.

Usage (from the repository root, after "mvn -DskipTests verify"):
    python3 -I scripts/package-desktop.py --name <Name> --jar desktop/target/<name>.jar [--dest dist] [--vendor <vendor>]

Windows and Linux only (macOS is not packaged). Writes <Name>-<system>.zip (Windows) or <Name>-<system>.tar.gz (Linux, a zip
would lose the execution rights) in the current folder, and prints its size.
The version is the one of pom.xml without -SNAPSHOT (jpackage wants numbers: 1.0.0). The icon is
desktop/src/main/package/icon.ico (Windows) or icon.png (Linux) when the game has one, the one of jpackage otherwise.
The Java runtime of the application is the one of the JDK of the PATH, 25 in the build workflow, linked by jlink with
only the modules jdeps finds in the JAR, and the locale data of the languages of the game. When it is Java 24 or later
and the JAR holds LWJGL, the application starts with the options the engine gives its own packages for such a runtime
(scripts/package-showcase.sh of the engine): the JNI bindings of LWJGL as Java 21 reads them, and no warning of the JDK
about JNI and sun.misc.Unsafe. A Java 21 runtime needs none, and would refuse the last one.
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
# The first Java version whose runtime needs the options below to run LWJGL as Java 21 does, and the options.
LATER_JAVA = 24
LWJGL = "org/lwjgl/"
LWJGL_OPTIONS = ("-Djdk.util.jar.version=21", "--enable-native-access=ALL-UNNAMED",
                 "--sun-misc-unsafe-memory-access=allow")
# The runtime: the class files read as Java 21 loads them, the module jdeps cannot find (locale data is a service), and
# what jlink leaves out. The languages are those of the strings files of the game.
JAR_RELEASE = "21"
LOCALE_MODULE = "jdk.localedata"
JLINK_OPTIONS = ("--strip-native-commands --strip-debug --no-man-pages --no-header-files "
                 "--include-locales=en,fr,es,de,pt,it")
PACKAGE = "desktop/src/main/package"
POM = "{http://maven.apache.org/POM/4.0.0}"


def app_version(root):
    """Return the version of the project as jpackage wants it: up to three numbers, without -SNAPSHOT."""
    version = ElementTree.parse(Path(root) / "pom.xml").getroot().find(f"{POM}version").text.strip()
    number = re.sub(r"-SNAPSHOT$", "", version)
    if not re.fullmatch(r"\d+(\.\d+){0,2}", number):
        raise ValueError(f"The version {version} is not a number jpackage accepts")
    return number


def java_feature(text):
    """Return the feature number of a Java version as jpackage --version prints it ("21.0.5", "25", "26-ea")."""
    found = re.match(r"\s*(\d+)", text)
    if not found:
        raise ValueError(f"Not a Java version: {text!r}")
    return int(found.group(1))


def java_options(jar, feature):
    """Return the JVM options of the application: those of LWJGL on a later runtime, when the JAR holds LWJGL."""
    if feature < LATER_JAVA:
        return []
    with zipfile.ZipFile(jar) as zipped:
        if not any(entry.startswith(LWJGL) for entry in zipped.namelist()):
            return []
    return list(LWJGL_OPTIONS)


def runtime_modules(text):
    """Return the modules of the runtime from the output of jdeps, whose last line lists them after its warnings."""
    lines = text.strip().splitlines()
    if not lines or not re.fullmatch(r"[a-z][\w.]*(,[a-z][\w.]*)*", lines[-1].strip()):
        raise ValueError(f"No list of modules from jdeps: {text!r}")
    return f"{lines[-1].strip()},{LOCALE_MODULE}"


def jar_modules(jar):
    """Return the modules of the runtime of a JAR."""
    return runtime_modules(subprocess.run(
        ["jdeps", "--multi-release", JAR_RELEASE, "--ignore-missing-deps", "--print-module-deps", str(jar)],
        capture_output=True, text=True, check=True).stdout)


def jpackage_command(root, system, name, jar, version, input_folder, dest, vendor=None, options=(),
                     modules=None):
    """Return the jpackage command for a system ("Windows" or "Linux"); modules are the ones of its Java runtime, all of
    them by default."""
    if system not in ICONS:
        raise ValueError(f"Not packaged on {system}")
    command = ["jpackage", "--type", "app-image", "--input", str(input_folder), "--main-jar", Path(jar).name,
               "--name", name, "--app-version", version, "--description", name, "--dest", str(dest)]
    if modules:
        command += ["--add-modules", modules, "--jlink-options", JLINK_OPTIONS]
    icon = Path(root) / PACKAGE / ICONS[system]
    if icon.is_file():
        command += ["--icon", str(icon)]
    if vendor:
        command += ["--vendor", vendor]
    for option in options:
        command += ["--java-options", option]
    return command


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


def main(root, name, jar, dest, vendor=None):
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
    feature = java_feature(subprocess.run(["jpackage", "--version"], capture_output=True, text=True, check=True).stdout)
    options = java_options(jar, feature)
    subprocess.run(jpackage_command(root, system, name, jar, version, input_folder, dest, vendor, options,
                                    jar_modules(jar)), check=True)
    path = archive(dest / name, name, system)
    print(f"{path}: {path.stat().st_size / (1024 * 1024):.1f} MiB, version {version}")
    return 0


if __name__ == "__main__":
    arguments = sys.argv[1:]

    def option(flag, default=None, required=True):
        """Return the value that follows a flag, or the default."""
        if flag in arguments:
            return arguments[arguments.index(flag) + 1]
        if default is None and required:
            raise SystemExit(f"Missing {flag}")
        return default

    sys.exit(main(".", option("--name"), option("--jar"), option("--dest", "dist"), option("--vendor", required=False)))
