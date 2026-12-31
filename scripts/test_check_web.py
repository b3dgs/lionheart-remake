"""Unit tests of scripts/check-web.py: python3 -I scripts/test_check_web.py"""
import importlib.util
from pathlib import Path
import tempfile
import unittest
import zipfile

SPEC = importlib.util.spec_from_file_location("check_web", Path(__file__).with_name("check-web.py"))
check_web = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(check_web)


def result(**changes):
    """Return the result of a page that plays, with changes."""
    return {"started": True, "seconds": 1.0, "colors": 200, "music": 250, "frames": 100, "errors": [], "picture": "", **changes}


class CheckWebTest(unittest.TestCase):
    """The verdict on a page and on its files."""

    def test_page_that_plays(self):
        self.assertEqual([], check_web.judge(result()))

    def test_page_that_fails(self):
        self.assertEqual(1, len(check_web.judge(None)))
        self.assertEqual(["the game did not start"], check_web.judge(result(started=False, colors=1, music=0, frames=0)))
        self.assertEqual(1, len(check_web.judge(result(colors=1))))
        self.assertIn("music", check_web.judge(result(music=0))[0])
        self.assertIn("before the first stage", check_web.judge(result(frames=0))[0])
        self.assertEqual(["an error: lost"], check_web.judge(result(errors=["lost"])))

    def test_development_files(self):
        with tempfile.TemporaryDirectory() as folder:
            page = Path(folder)
            (page / "assets" / "playtests").mkdir(parents=True)
            (page / "assets" / "sea.png").write_text("")
            self.assertEqual([], check_web.development_files(page))
            (page / "assets" / "playtests" / "walk.json").write_text("")
            with zipfile.ZipFile(page / "assets" / "game.zip", "w") as zipped:
                zipped.writestr("ui/provenance.json", "")
                zipped.writestr("ui/menu.json", "")
            self.assertEqual(["assets/game.zip/ui/provenance.json", "assets/playtests/walk.json"],
                             check_web.development_files(page))

    def test_without_page(self):
        with tempfile.TemporaryDirectory() as folder:
            self.assertEqual(2, check_web.main(["--page", folder, "--browser", "none"]))


if __name__ == "__main__":
    unittest.main()
