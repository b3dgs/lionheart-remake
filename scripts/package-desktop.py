"""Package the desktop application: a jpackage application image with its own Java runtime, its name and version.

Usage (from the repository root, after "mvn -DskipTests verify"):
    python3 -I scripts/package-desktop.py --name <Name> --jar desktop/target/<name>.jar [--dest dist] [--vendor <vendor>]
        [--installer]

Made for the system and the architecture of the machine that runs it. Writes in the current folder <Name>-Windows.zip,
<Name>-Linux.tar.gz or <Name>-macOS.tar.gz (a zip would lose the execution rights) and prints its size. With --installer,
also the installer of the system, made from the same application:
- <Name>-Windows.msi, for the current user, without administrator rights (jpackage needs the WiX Toolset 3);
- <Name>-Linux.deb (dpkg-deb and fakeroot), which depends on the libraries of the distribution that made it: it installs
  on that release or a later one, and the archive serves the other distributions;
- <Name>-macOS.dmg, whose application the player drags to Applications.
Nothing is signed: Windows SmartScreen and macOS Gatekeeper ask the player to confirm the first start.
The version is the one of pom.xml without -SNAPSHOT (jpackage wants numbers: 1.0.0, the first one not 0 on macOS). The
icon is desktop/src/main/package/icon.ico (Windows), icon.png (Linux) or icon.icns (macOS) when the game has one, the one
of jpackage otherwise.
The Java runtime of the application is the one of the JDK of the PATH, 25 in the build workflow, linked by jlink with
only the modules jdeps finds in the JAR, and the locale data of the languages of the game.
The application starts with the memory options below (MEMORY_OPTIONS), chosen by the measures of docs/memory.md: without
them Java sizes its heap after the machine of the player, not after the game. When the JAR holds LWJGL:
- on Java 24 or later, the application starts with the options the engine gives its own packages for such a runtime
  (scripts/package-showcase.sh of the engine): the JNI bindings of LWJGL as Java 21 reads them, and no warning of the JDK
  about JNI and sun.misc.Unsafe. A Java 21 runtime needs none, and would refuse the last one;
- on macOS, it starts on the first thread, which OpenGL needs and AWT must not have: a second launcher in the application,
  Contents/MacOS/<Name>-AWT, starts without it with the argument --awt.
"""
from pathlib import Path
import platform
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
import xml.etree.ElementTree as ElementTree
import zipfile

ICONS = {"Windows": "icon.ico", "Linux": "icon.png", "Darwin": "icon.icns"}
# The name of a system in the files made, when it is not the one of Python.
LABELS = {"Darwin": "macOS"}
# The installer of each system, and its own options.
INSTALLERS = {"Windows": ("msi", ("--win-per-user-install", "--win-menu", "--win-shortcut", "--win-dir-chooser")),
              "Linux": ("deb", ("--linux-shortcut", "--linux-menu-group", "Game")),
              "Darwin": ("dmg", ())}
# The first Java version whose runtime needs the options below to run LWJGL as Java 21 does, and the options.
LATER_JAVA = 24
LWJGL = "org/lwjgl/"
# The memory of the application (docs/memory.md, "The options of the desktop package"): one thread for the collections, a
# first heap above the largest stage, a limit far above what was ever used, no full collection when the classes reach
# their first size, and the first compiler only, whose code is enough for the game and which keeps far less memory.
MEMORY_OPTIONS = ("-XX:+UseSerialGC", "-Xms48m", "-Xmx256m", "-XX:MetaspaceSize=48m", "-XX:TieredStopAtLevel=1")
LWJGL_OPTIONS = ("-Djdk.util.jar.version=21", "--enable-native-access=ALL-UNNAMED",
                 "--sun-misc-unsafe-memory-access=allow")
FIRST_THREAD = "-XstartOnFirstThread"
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


def java_options(jar, feature, system):
    """Return the JVM options of the application: those of its memory and, when the JAR holds LWJGL, those of a later
    runtime and of macOS."""
    options = list(MEMORY_OPTIONS)
    with zipfile.ZipFile(jar) as zipped:
        if not any(entry.startswith(LWJGL) for entry in zipped.namelist()):
            return options
    if feature >= LATER_JAVA:
        options += LWJGL_OPTIONS
    if system == "Darwin":
        options.append(FIRST_THREAD)
    return options


def awt_launcher(name, options):
    """Return the properties of the AWT launcher of macOS: the same options without the first thread, never empty, since
    an empty value would keep the options of the first launcher."""
    kept = [option for option in options if option != FIRST_THREAD]
    return f"arguments=--awt\njava-options={' '.join([*kept, f'-Dapple.awt.application.name={name}'])}\n"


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
                     awt=None, modules=None):
    """Return the jpackage command for a system ("Windows", "Linux" or "Darwin"); awt is the properties file of the
    second launcher, if any, and modules the ones of its Java runtime, all of them by default."""
    if system not in ICONS:
        raise ValueError(f"Not packaged on {system}")
    if system == "Darwin" and version.split(".")[0] == "0":
        raise ValueError(f"The version {version} starts with 0, which macOS refuses")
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
    if awt:
        command += ["--add-launcher", f"{name}-AWT={awt}"]
    return command


def installer_command(system, name, version, image, dest, vendor=None):
    """Return the jpackage command that makes the installer of a system from the application image."""
    kind, options = INSTALLERS[system]
    command = ["jpackage", "--type", kind, "--app-image", str(image), "--name", name, "--app-version", version,
               "--description", name, "--dest", str(dest), *options]
    if vendor:
        command += ["--vendor", vendor]
    return command


def installer(system, name, version, image, vendor=None):
    """Make the installer of the application image; return its path."""
    kind = INSTALLERS[system][0]
    path = Path(f"{name}-{LABELS.get(system, system)}.{kind}")
    with tempfile.TemporaryDirectory() as folder:
        subprocess.run(installer_command(system, name, version, image, folder, vendor), check=True)
        made, = Path(folder).glob(f"*.{kind}")
        shutil.move(made, path)
    return path


def archive(image, name, system):
    """Archive the application image; return the path of the archive."""
    label = LABELS.get(system, system)
    if system == "Windows":
        path = Path(f"{name}-{label}.zip")
        with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as zipped:
            for file in sorted(image.rglob("*")):
                zipped.write(file, file.relative_to(image.parent))
    else:
        path = Path(f"{name}-{label}.tar.gz")
        with tarfile.open(path, "w:gz") as tarred:
            tarred.add(image, arcname=image.name)
    return path


def main(root, name, jar, dest, vendor=None, install=False):
    """Build the application image, its archive and, when asked, its installer."""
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
    options = java_options(jar, feature, system)
    with tempfile.TemporaryDirectory() as folder:
        awt = None
        if FIRST_THREAD in options:
            awt = Path(folder) / "awt.properties"
            awt.write_text(awt_launcher(name, options), encoding="utf-8")
        subprocess.run(jpackage_command(root, system, name, jar, version, input_folder, dest, vendor, options, awt,
                                        jar_modules(jar)), check=True)
    image = dest / (f"{name}.app" if system == "Darwin" else name)
    paths = [archive(image, name, system)]
    if install:
        paths.append(installer(system, name, version, image, vendor))
    for path in paths:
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

    sys.exit(main(".", option("--name"), option("--jar"), option("--dest", "dist"), option("--vendor", required=False),
                  "--installer" in arguments))
