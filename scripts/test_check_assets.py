"""Unit tests of scripts/check-assets.py: python3 -I scripts/test_check_assets.py"""
import contextlib
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest

SPEC = importlib.util.spec_from_file_location("check_assets", Path(__file__).resolve().parent / "check-assets.py")
ASSETS = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(ASSETS)

ENTRY = {"author": "Someone", "source": "hand-made", "license": "CC0-1.0", "tools": ["text editor"]}


class CheckAssetsTest(unittest.TestCase):
    """The asset rules on a temporary repository."""

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.folder = self.root / "game/src/main/resources/com/example/strings"
        self.folder.mkdir(parents=True)
        self.write("en.json", "{}")
        self.provenance({"en.json": dict(ENTRY)})

    def tearDown(self):
        self.temp.cleanup()

    def write(self, name, text):
        (self.folder / name).write_text(text, encoding="utf-8")

    def provenance(self, files):
        self.write(ASSETS.PROVENANCE, json.dumps({"format": ASSETS.FORMAT, "version": 1, "files": files}))

    def problems(self):
        """Return the problems of the asset folder of the temporary repository."""
        return ASSETS.check_folder(self.root / ASSETS.ASSET_FOLDERS[0])[1]

    def assert_problem(self, text):
        problems = self.problems()
        self.assertTrue(any(text in problem for problem in problems), problems)

    def test_valid(self):
        """A file with its entry passes, and the editor is skipped without its jar."""
        self.assertEqual([], self.problems())
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            self.assertEqual(0, ASSETS.main(self.root))
        self.assertIn("SKIP data files", output.getvalue())

    def test_editor_required(self):
        """Without the editor jar, a required validation is a problem and a skipped one is not."""
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            self.assertEqual(1, ASSETS.main(self.root, True))
        self.assertIn("data files: the editor jar is not built", output.getvalue())
        self.assertNotIn("SKIP", output.getvalue())

    def test_missing_entry(self):
        """A file without an entry fails."""
        self.write("fr.json", "{}")
        self.assert_problem("fr.json: no entry")

    def test_missing_provenance(self):
        """A folder without provenance file fails for each file."""
        (self.folder / ASSETS.PROVENANCE).unlink()
        self.assert_problem("en.json: no entry")

    def test_unused_entry(self):
        """An entry without its file fails."""
        self.provenance({"en.json": dict(ENTRY), "de.json": dict(ENTRY)})
        self.assert_problem("unused entry de.json")

    def test_name(self):
        """A file or folder name with capitals or underscores fails."""
        self.write("Big_File.json", "{}")
        self.provenance({"en.json": dict(ENTRY), "Big_File.json": dict(ENTRY)})
        self.assert_problem("Big_File.json: name must be lowercase and hyphenated")
        (self.folder / "Sub").mkdir()
        self.assert_problem("Sub: folder name")

    def test_type_and_size(self):
        """A type without limit, or a file over the limit of its type, fails."""
        self.write("notes.txt", "x")
        self.write("big.json", "x" * (ASSETS.LIMITS[".json"] + 1))
        self.provenance({name: dict(ENTRY) for name in ("en.json", "notes.txt", "big.json")})
        self.assert_problem("type .txt not allowed")
        self.assert_problem("over the")

    def test_entry_fields(self):
        """An entry needs an SPDX license, tools for a generated file and a URL for a third-party one."""
        bad = dict(ENTRY, license="not a license", source="generated", tools=[])
        self.provenance({"en.json": bad})
        self.assert_problem("SPDX")
        self.assert_problem("tools")
        self.provenance({"en.json": dict(ENTRY, source="third-party", extra=1)})
        self.assert_problem("\"url\" is required")
        self.assert_problem("unknown field \"extra\"")

    def test_provenance_format(self):
        """A provenance file of another format, or with a duplicate key, fails."""
        self.write(ASSETS.PROVENANCE, json.dumps({"format": "other", "version": 1, "files": {}}))
        self.assert_problem("must be")
        self.write(ASSETS.PROVENANCE, '{"format": "game.provenance", "format": "game.provenance"}')
        self.assert_problem("duplicate key")

    def test_provenance_override(self):
        """A hand file beside converted ones has its entry in provenance-override.json, never in both files."""
        self.write("en-override.json", "{}")
        self.assert_problem("en-override.json: no entry")
        override = {"format": ASSETS.FORMAT, "version": 1, "files": {"en-override.json": dict(ENTRY)}}
        self.write(ASSETS.PROVENANCE_OVERRIDE, json.dumps(override))
        self.assertEqual([], self.problems())
        override["files"]["en.json"] = dict(ENTRY)
        self.write(ASSETS.PROVENANCE_OVERRIDE, json.dumps(override))
        self.assert_problem("entry en.json already in")
        self.write(ASSETS.PROVENANCE_OVERRIDE, json.dumps({"format": ASSETS.FORMAT, "version": 1, "files": {}}))
        self.assert_problem("en-override.json: no entry")


if __name__ == "__main__":
    unittest.main()
