"""Unit tests of scripts/rename-project.py: python3 -I scripts/test_rename_project.py"""
import contextlib
import importlib.util
import io
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import unittest

SCRIPTS = Path(__file__).resolve().parent
ROOT = SCRIPTS.parent
SPEC = importlib.util.spec_from_file_location("rename_project", SCRIPTS / "rename-project.py")
RENAME = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(RENAME)

NEW = ["stellar-rush", "com.example.stellar", "Stellar Rush", "--repository", "example/stellar-rush"]
# Identifiers of the template: its package, its repository, its artifacts and JARs, its title.
LEFTOVERS = re.compile(r"com[./]b3dgs[./]sample|b3dgs(/|%2F|_)lionheart-remake|\bsample[-.][a-z]|[\"'>]sample[\"'<]"
                       r"|\bSample\b|organization=b3dgs\b|ORGANIZATION = \"b3dgs\"")
# Files that keep the template words: the license, the engine pack and the rename scripts themselves.
ALLOWED = ("LICENSE", ".claude/skills/lionengine/", ".agents/skills/lionengine/", "scripts/rename-project.py",
           "scripts/test_rename_project.py", "docs/batches/", "docs/reference/", "docs/requirements.md", "docs/game.md",
           "original/")


def copy_project(target):
    """Copy the files of the project that git sees, tracked or not ignored, into a folder."""
    files = subprocess.run(["git", "-C", str(ROOT), "ls-files", "--cached", "--others", "--exclude-standard", "-z"],
                           capture_output=True, check=True).stdout.decode("utf-8").split("\0")
    for name in filter(None, files):
        source = ROOT / name
        if source.is_file():
            (target / name).parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source, target / name)


def run(root, *args):
    """Run the script on a folder; return its exit code and output."""
    output = io.StringIO()
    with contextlib.redirect_stdout(output), contextlib.redirect_stderr(output):
        try:
            code = RENAME.main([*args, "--root", str(root)])
        except SystemExit as exit_code:
            code = exit_code.code if isinstance(exit_code.code, int) else 2
            output.write(str(exit_code.code))
    return code, output.getvalue()


class RenameProjectTest(unittest.TestCase):
    """The rename of a copy of the project."""

    maxDiff = None

    @classmethod
    def setUpClass(cls):
        cls.temp = tempfile.TemporaryDirectory()
        cls.root = Path(cls.temp.name)
        copy_project(cls.root)
        cls.first = run(cls.root, *NEW)
        cls.second = run(cls.root, *NEW)

    @classmethod
    def tearDownClass(cls):
        cls.temp.cleanup()

    def test_renamed(self):
        """The rename succeeds, moves the packages and sets each identifier."""
        self.assertEqual(0, self.first[0], self.first[1])
        self.assertTrue((self.root / "game/src/main/java/com/example/stellar/scene/Game.java").is_file())
        self.assertTrue((self.root / "game/src/main/resources/strings/en.json").is_file())
        self.assertTrue((self.root / "android/src/main/java/com/example/stellar/android/GameActivity.java").is_file())
        self.assertFalse((self.root / "game/src/main/java/com/b3dgs").exists())
        self.assertIn('applicationId = "com.example.stellar"', (self.root / "android/build.gradle.kts").read_text())
        self.assertIn('android:label="Stellar Rush"', (self.root / "android/src/main/AndroidManifest.xml").read_text())
        self.assertIn('"@title@", "Stellar Rush"', (self.root / "web/build.gradle.kts").read_text())
        self.assertIn("<finalName>stellar-rush</finalName>", (self.root / "desktop/pom.xml").read_text())
        self.assertIn('"game.title": "Stellar Rush"',
                      (self.root / "game/src/main/resources/strings/fr.json").read_text())
        workflow = self.root / ".github/workflows/build.yml"
        if workflow.is_file():
            self.assertIn("--name StellarRush --jar desktop/target/stellar-rush.jar", workflow.read_text())

    def test_repository(self):
        """The repository is set in the URLs and badges, and with it the SonarCloud organization and project key."""
        readme = (self.root / "README.md").read_text()
        self.assertIn("github.com/example/stellar-rush/actions", readme)
        self.assertIn("githubusercontent.com%2Fexample%2Fstellar-rush%2Fmain%2Fpom.xml", readme)
        self.assertIn("sonar/quality_gate/example_stellar-rush?", readme)
        self.assertIn('PROJECT = "example_stellar-rush"', (self.root / "scripts/check-sonar.py").read_text())
        self.assertIn('ORGANIZATION = "example"', (self.root / "scripts/check-sonar.py").read_text())
        workflow = self.root / ".github/workflows/build.yml"
        if workflow.is_file():
            self.assertIn("-Dsonar.organization=example", workflow.read_text())
            self.assertIn("-Dsonar.projectKey=example_stellar-rush ", workflow.read_text())

    def test_no_template_identifier_left(self):
        """No identifier of the template remains outside the allowed files."""
        found = []
        for path, text in RENAME.text_files(self.root):
            relative = path.relative_to(self.root).as_posix()
            if relative.startswith(ALLOWED):
                continue
            found += [f"{relative}:{number}: {line.strip()}" for number, line in enumerate(text.splitlines(), 1)
                      if LEFTOVERS.search(line)]
        self.assertEqual([], found)

    def test_idempotent(self):
        """A second run with the same arguments changes nothing."""
        self.assertEqual(0, self.second[0], self.second[1])
        self.assertIn("Nothing to change", self.second[1])

    def test_refuses_invalid_arguments(self):
        """Invalid names, packages, titles and repositories are refused before any change."""
        for args in (["Stellar", "com.example.stellar", "Stellar"], ["stellar", "stellar", "Stellar"],
                     ["stellar", "com.example.class", "Stellar"], ["stellar", "com.Example.stellar", "Stellar"],
                     ["stellar", "com.example.stellar", "Stellar <Rush>"], ["stellar", "com.example.stellar", " "],
                     ["stellar", "com.example.stellar", "Stellar", "--repository", "no-slash"]):
            code, output = run(self.root, *args)
            self.assertNotEqual(0, code, args)
            self.assertIn("invalid", output, args)


if __name__ == "__main__":
    unittest.main()
