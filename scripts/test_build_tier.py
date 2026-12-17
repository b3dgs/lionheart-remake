"""Unit tests of scripts/build-tier.py: python3 -I scripts/test_build_tier.py"""
import importlib.util
from pathlib import Path
import unittest

SPEC = importlib.util.spec_from_file_location("build_tier", Path(__file__).resolve().parent / "build-tier.py")
TIER = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(TIER)


class BuildTierTest(unittest.TestCase):
    """The tier of the changes of a pull request."""

    def tier(self, *paths):
        """Return the tier of changed paths, with the real list."""
        return TIER.decide(list(paths), TIER.patterns())[0]

    def test_one_game_line_is_short(self):
        """A change of the game sources is the short build."""
        self.assertEqual("short", self.tier("game/src/main/java/com/b3dgs/lionheart/scene/Game.java"))
        self.assertEqual("short", self.tier("game/src/test/java/com/b3dgs/lionheart/scene/GameTest.java", "docs/game.md"))

    def test_documentation_is_short(self):
        """Documentation and skills are the short build."""
        self.assertEqual("short", self.tier("README.md", "AGENTS.md", ".claude/skills/lionengine/SKILL.md"))

    def test_build_files_are_long(self):
        """The build files, the workflows and the Android module are the long build."""
        for path in ("pom.xml", "game/pom.xml", "desktop/pom.xml", ".github/workflows/build.yml",
                     ".github/actions/setup-build/action.yml", "android/build.gradle.kts",
                     "android/src/main/AndroidManifest.xml", "scripts/engine.env"):
            self.assertEqual("long", self.tier(path), path)

    def test_one_long_path_makes_the_change_long(self):
        """One platform path among many game files is enough."""
        self.assertEqual("long", self.tier("game/src/main/java/A.java", "desktop/pom.xml", "docs/game.md"))

    def test_unknown_change_is_long(self):
        """No known changed file is the long build."""
        self.assertEqual("long", self.tier())
        self.assertEqual("long", self.tier(""))

    def test_every_pattern_matches_a_file(self):
        """The list has no stale pattern."""
        self.assertEqual([], TIER.check(TIER.patterns()))


if __name__ == "__main__":
    unittest.main()
