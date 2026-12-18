"""Unit tests of scripts/check-sonar.py: python3 -I scripts/test_check_sonar.py"""
import importlib.util
from pathlib import Path
import unittest

SPEC = importlib.util.spec_from_file_location("check_sonar", Path(__file__).resolve().parent / "check-sonar.py")
SONAR = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(SONAR)


def issue(rule, path, message, line=1):
    """Return an issue as the web API of SonarCloud gives it."""
    return {"rule": rule, "component": SONAR.PROJECT + ":" + path, "message": message, "line": line}


class CheckSonarTest(unittest.TestCase):
    """The issues of the analysis branch that main does not have."""

    def test_same_issue_on_another_line_is_not_new(self):
        """An issue of main moved by unrelated edits stays known: the line is ignored."""
        main = [issue("java:S1", "game/A.java", "Message", 10)]
        branch = [issue("java:S1", "game/A.java", "Message", 42)]
        self.assertEqual([], SONAR.new_issues(branch, main))

    def test_each_issue_of_main_matches_once(self):
        """A second identical issue in the branch is new."""
        main = [issue("java:S1", "game/A.java", "Message")]
        branch = [issue("java:S1", "game/A.java", "Message", 1), issue("java:S1", "game/A.java", "Message", 2)]
        self.assertEqual(1, len(SONAR.new_issues(branch, main)))

    def test_other_rule_file_or_message_is_new(self):
        """The rule, the file and the message each make an issue new, sorted by file, line and rule."""
        main = [issue("java:S1", "game/A.java", "Message")]
        branch = [issue("java:S2", "game/A.java", "Message", 3), issue("java:S1", "game/B.java", "Message", 1),
                  issue("java:S1", "game/A.java", "Other", 2)]
        found = SONAR.new_issues(branch, main)
        self.assertEqual([("game/A.java", 2), ("game/A.java", 3), ("game/B.java", 1)],
                         [(SONAR.path_of(item), item["line"]) for item in found])

    def test_project(self):
        """The analysis goes to the project of the game."""
        self.assertEqual("b3dgs_lionheart-remake", SONAR.PROJECT)


if __name__ == "__main__":
    unittest.main()
