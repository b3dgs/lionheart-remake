"""Unit tests of scripts/check-apk.py: python3 -I scripts/test_check_apk.py"""
import contextlib
import importlib.util
import io
from pathlib import Path
import tempfile
import unittest
import zipfile

SPEC = importlib.util.spec_from_file_location("check_apk", Path(__file__).resolve().parent / "check-apk.py")
APK = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(APK)


class CheckApkTest(unittest.TestCase):
    """A package with and without files of original/."""

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.package = Path(self.temp.name) / "game.apk"

    def tearDown(self):
        self.temp.cleanup()

    def pack(self, names):
        with zipfile.ZipFile(self.package, "w") as zipped:
            for name in names:
                zipped.writestr(name, b"{}")

    def run_main(self):
        with contextlib.redirect_stdout(io.StringIO()):
            return APK.main([str(self.package)])

    def test_clean(self):
        """A package of the game, with its converted sounds and music, passes."""
        self.pack(["classes.dex", "assets/music/1-e.sa", "assets/sounds/1-e/sample-09.wav", "res/mipmap-mdpi/ic_launcher.png"])
        self.assertEqual(0, self.run_main())

    def test_folder(self):
        """An entry under a folder original fails, at any depth."""
        self.pack(["assets/original/levels/1_1.png", "original/stages.txt"])
        self.assertEqual(2, len(APK.check_package(self.package)))
        self.assertEqual(1, self.run_main())

    def test_raw_formats(self):
        """A module, a map or a table of the original fails, whatever the folder."""
        self.pack(["assets/music/1_e.MUS", "assets/levels/1_1.HMA", "assets/levels/1_1.MAP", "assets/stages.tsv"])
        self.assertEqual(4, len(APK.check_package(self.package)))

    def test_development_files(self):
        """A provenance file or a playtest fails."""
        self.pack(["assets/worlds/provenance.json", "assets/playtests/one.json"])
        self.assertEqual(2, len(APK.check_package(self.package)))

    def test_no_package(self):
        """Without a package the check fails instead of passing for nothing."""
        self.assertEqual(2, APK.main([]))


if __name__ == "__main__":
    unittest.main()
