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
        """Return the tier of changed paths, with the real lists."""
        return TIER.decide(list(paths), TIER.patterns(), TIER.patterns(TIER.DOCUMENTS))[0]

    def test_one_game_line_is_short(self):
        """A change of the game sources is the short build."""
        self.assertEqual("short", self.tier("game/src/main/java/com/b3dgs/lionheart/scene/Game.java"))
        self.assertEqual("short", self.tier("game/src/test/java/com/b3dgs/lionheart/scene/GameTest.java", "docs/game.md"))

    def test_documents_start_no_build(self):
        """Documents, agent instructions and the website alone start no build."""
        self.assertEqual("none", self.tier("README.md", "AGENTS.md", "docs/game.md"))
        self.assertEqual("none", self.tier(".claude/skills/ci-improvement/SKILL.md", ".claude/agents/batch-opus.md"))
        self.assertEqual("none", self.tier("website/src/index.md", "presentation/index.html"))

    def test_documents_a_build_step_reads_are_short(self):
        """A document a test or a check of the build reads is built: the "!" lines of the list."""
        for path in ("docs/levels.md", "docs/reference/README.md", ".claude/skills/lionengine/SKILL.md"):
            self.assertEqual("short", self.tier(path), path)

    def test_one_built_file_among_documents_is_short(self):
        """One file of the build among documents is enough for a build."""
        self.assertEqual("short", self.tier("docs/game.md", "game/src/main/resources/level/swamp.json"))
        self.assertEqual("short", self.tier("README.md", ".github/workflows/website.yml"))

    def test_exception_wins_over_its_pattern(self):
        """A "!" pattern takes a path back whatever the order of the lines."""
        self.assertEqual("none", TIER.decide(["docs/a.md"], [], ["!docs/kept/*", "docs/*"])[0])
        self.assertEqual("short", TIER.decide(["docs/kept/a.md"], [], ["!docs/kept/*", "docs/*"])[0])
        self.assertEqual("short", TIER.decide(["docs/kept/a.md"], [], ["docs/*", "!docs/kept/*"])[0])
        self.assertEqual("short", TIER.decide(["docs/a.md"], [])[0])

    def test_long_wins_over_documents(self):
        """A long build path is long even when the documents list names it."""
        self.assertEqual("long", TIER.decide(["pom.xml", "docs/a.md"], ["pom.xml"], ["*"])[0])

    def test_build_files_are_long(self):
        """The build files, the workflows and the Android module are the long build."""
        for path in ("pom.xml", "game/pom.xml", "desktop/pom.xml", ".github/workflows/build.yml",
                     ".github/actions/setup-build/action.yml", "android/build.gradle.kts",
                     "android/src/main/AndroidManifest.xml", "web/build.gradle.kts", "scripts/engine.env"):
            self.assertEqual("long", self.tier(path), path)

    def test_one_long_path_makes_the_change_long(self):
        """One platform path among many game files is enough."""
        self.assertEqual("long", self.tier("game/src/main/java/A.java", "desktop/pom.xml", "docs/game.md"))

    def test_unknown_change_is_long(self):
        """No known changed file is the long build."""
        self.assertEqual("long", self.tier())
        self.assertEqual("long", self.tier(""))

    def test_every_pattern_matches_a_file(self):
        """The lists have no stale pattern."""
        self.assertEqual([], TIER.check(TIER.patterns()))
        self.assertEqual([], TIER.check(TIER.patterns(TIER.DOCUMENTS)))


if __name__ == "__main__":
    unittest.main()
