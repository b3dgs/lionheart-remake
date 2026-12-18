"""Unit tests of scripts/package-desktop.py: python3 -I scripts/test_package_desktop.py"""
import importlib.util
from pathlib import Path
import tempfile
import unittest

SPEC = importlib.util.spec_from_file_location("package_desktop", Path(__file__).resolve().parent / "package-desktop.py")
PACKAGE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(PACKAGE)
ROOT = Path(__file__).resolve().parent.parent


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
        """The command names the application, its version and the icon of the system, which exists."""
        for system, icon in PACKAGE.ICONS.items():
            command = PACKAGE.jpackage_command(ROOT, system, "MyApp", "target/my-app.jar", "2.0.0", "input", "dist")
            self.assertEqual("MyApp", command[command.index("--name") + 1])
            self.assertEqual("my-app.jar", command[command.index("--main-jar") + 1])
            self.assertEqual("2.0.0", command[command.index("--app-version") + 1])
            self.assertTrue(command[command.index("--icon") + 1].endswith(icon))
            self.assertTrue((ROOT / PACKAGE.PACKAGE / icon).is_file())

    def test_other_system(self):
        """A system that is not packaged is refused."""
        with self.assertRaises(ValueError):
            PACKAGE.jpackage_command(ROOT, "Darwin", "MyApp", "target/my-app.jar", "2.0.0", "input", "dist")


if __name__ == "__main__":
    unittest.main()
