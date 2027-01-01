"""Unit tests of scripts/package-desktop.py: python3 -I scripts/test_package_desktop.py"""
import importlib.util
from pathlib import Path
import re
import tempfile
import unittest
import zipfile

SPEC = importlib.util.spec_from_file_location("package_desktop", Path(__file__).resolve().parent / "package-desktop.py")
PACKAGE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(PACKAGE)
ROOT = Path(__file__).resolve().parent.parent


def value(command, flag):
    """Return the value that follows a flag of a command."""
    return command[command.index(flag) + 1]


class PackageDesktopTest(unittest.TestCase):
    """The name, the icon and the version of the application."""

    def test_version(self):
        """The version of the project without -SNAPSHOT, three numbers at most."""
        self.assertRegex(PACKAGE.app_version(ROOT), r"^\d+(\.\d+){0,2}$")

    def test_version_refused(self):
        """A version that is not numbers is refused."""
        with tempfile.TemporaryDirectory() as folder:
            (Path(folder) / "pom.xml").write_text(
                '<project xmlns="http://maven.apache.org/POM/4.0.0"><version>1.0.0-beta</version></project>')
            with self.assertRaises(ValueError):
                PACKAGE.app_version(folder)

    def test_command(self):
        """The command names the application, its JAR and its version; no icon nor vendor unless given."""
        with tempfile.TemporaryDirectory() as folder:
            for system in PACKAGE.ICONS:
                command = PACKAGE.jpackage_command(folder, system, "MyApp", "target/my-app.jar", "2.0.0", "input", "dist")
                self.assertEqual("MyApp", value(command, "--name"))
                self.assertEqual("my-app.jar", value(command, "--main-jar"))
                self.assertEqual("2.0.0", value(command, "--app-version"))
                self.assertNotIn("--icon", command)
                self.assertNotIn("--vendor", command)
                self.assertNotIn("--java-options", command)

    def test_icon_and_vendor(self):
        """The icon of the system is used when the game has one, and the vendor when it is given."""
        with tempfile.TemporaryDirectory() as folder:
            icons = Path(folder) / PACKAGE.PACKAGE
            icons.mkdir(parents=True)
            for system, icon in PACKAGE.ICONS.items():
                (icons / icon).write_bytes(b"icon")
                command = PACKAGE.jpackage_command(folder, system, "MyApp", "my-app.jar", "2.0.0", "input", "dist", "Me")
                self.assertEqual(str(icons / icon), value(command, "--icon"))
                self.assertEqual("Me", value(command, "--vendor"))

    def test_java_feature(self):
        """The feature number is the first number of the version jpackage prints."""
        self.assertEqual([21, 25, 26], [PACKAGE.java_feature(text) for text in ("21.0.5\n", "25", "26-ea")])
        with self.assertRaises(ValueError):
            PACKAGE.java_feature("jpackage")

    def test_java_options(self):
        """Every application gets the memory options; LWJGL its own from Java 24 on, another JAR and an earlier runtime
        none of them."""
        memory = list(PACKAGE.MEMORY_OPTIONS)
        with tempfile.TemporaryDirectory() as folder:
            plain, native = Path(folder) / "plain.jar", Path(folder) / "native.jar"
            for jar, entry in ((plain, "com/example/Game.class"), (native, "org/lwjgl/glfw/GLFW.class")):
                with zipfile.ZipFile(jar, "w") as zipped:
                    zipped.writestr(entry, b"")
            self.assertEqual(memory, PACKAGE.java_options(native, 21, "Linux"))
            self.assertEqual(memory, PACKAGE.java_options(plain, 25, "Darwin"))
            self.assertEqual([*memory, PACKAGE.FIRST_THREAD], PACKAGE.java_options(native, 21, "Darwin"))
            options = PACKAGE.java_options(native, 24, "Linux")
            self.assertEqual([*memory, *PACKAGE.LWJGL_OPTIONS], options)
            command = PACKAGE.jpackage_command(folder, "Linux", "MyApp", native, "2.0.0", "input", "dist", options=options)
            given = [command[index + 1] for index, word in enumerate(command) if word == "--java-options"]
            self.assertEqual(options, given)

    def test_memory_options(self):
        """The heap has a first size and a limit, and the memory document names every option."""
        sizes = {option[:4]: int(option[4:-1]) for option in PACKAGE.MEMORY_OPTIONS if option.startswith("-Xm")}
        self.assertLess(sizes["-Xms"], sizes["-Xmx"])
        text = (ROOT / "docs/memory.md").read_text(encoding="utf-8")
        for option in PACKAGE.MEMORY_OPTIONS:
            self.assertIn(f"`{option}`", text)

    def test_runtime_modules(self):
        """The runtime holds the modules of the last line of jdeps and the locale data; other output is refused."""
        modules = PACKAGE.runtime_modules("Warning: split package: a b\njava.base,java.desktop\r\n")
        self.assertEqual("java.base,java.desktop,jdk.localedata", modules)
        command = PACKAGE.jpackage_command(ROOT, "Linux", "MyApp", "my-app.jar", "2.0.0", "input", "dist", modules=modules)
        self.assertEqual(modules, value(command, "--add-modules"))
        self.assertEqual(PACKAGE.JLINK_OPTIONS, value(command, "--jlink-options"))
        for text in ("", "Error: no such file"):
            with self.assertRaises(ValueError):
                PACKAGE.runtime_modules(text)

    def test_languages(self):
        """The runtime holds the locale data of the languages of the strings files."""
        kept = PACKAGE.JLINK_OPTIONS.partition("--include-locales=")[2].split(",")
        found = {path.stem for path in (ROOT / "game/src/main/resources").glob("**/strings/*.json")} - {"provenance"}
        self.assertEqual(found, set(kept))

    def test_icons_of_the_project(self):
        """The project has the icon of every packaged system, or of none."""
        present = [(ROOT / PACKAGE.PACKAGE / icon).is_file() for icon in PACKAGE.ICONS.values()]
        self.assertIn(present, ([False] * len(present), [True] * len(present)))

    def test_awt_launcher(self):
        """The AWT launcher of macOS has the argument and every option but the first thread, and is never without one."""
        text = PACKAGE.awt_launcher("MyApp", ["-Done=1", PACKAGE.FIRST_THREAD])
        self.assertEqual("arguments=--awt\njava-options=-Done=1 -Dapple.awt.application.name=MyApp\n", text)
        command = PACKAGE.jpackage_command(ROOT, "Darwin", "MyApp", "my-app.jar", "2.0.0", "input", "dist", awt="a.txt")
        self.assertEqual("MyApp-AWT=a.txt", value(command, "--add-launcher"))

    def test_mac_version(self):
        """macOS refuses a version that starts with 0, the other systems take it."""
        PACKAGE.jpackage_command(ROOT, "Linux", "MyApp", "my-app.jar", "0.1.0", "input", "dist")
        with self.assertRaises(ValueError):
            PACKAGE.jpackage_command(ROOT, "Darwin", "MyApp", "my-app.jar", "0.1.0", "input", "dist")

    def test_installer_command(self):
        """The installer of each system is made from the application image."""
        for system, kind in (("Windows", "msi"), ("Linux", "deb"), ("Darwin", "dmg")):
            command = PACKAGE.installer_command(system, "MyApp", "2.0.0", "dist/MyApp", "out", "Me")
            self.assertEqual(kind, value(command, "--type"))
            self.assertEqual("dist/MyApp", value(command, "--app-image"))
            self.assertEqual("2.0.0", value(command, "--app-version"))
            self.assertEqual("Me", value(command, "--vendor"))

    def test_other_system(self):
        """A system that is not packaged is refused."""
        with self.assertRaises(ValueError):
            PACKAGE.jpackage_command(ROOT, "SunOS", "MyApp", "target/my-app.jar", "2.0.0", "input", "dist")


if __name__ == "__main__":
    unittest.main()
