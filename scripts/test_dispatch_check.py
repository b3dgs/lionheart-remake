"""Tests of scripts/dispatch-check.py. Run: python3 -I scripts/test_dispatch_check.py"""
import contextlib
import importlib.util
import io
import os
import tempfile
import unittest

SPEC = importlib.util.spec_from_file_location(
    "dispatch_check", os.path.join(os.path.dirname(os.path.abspath(__file__)), "dispatch-check.py"))
CHECK = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CHECK)


def run(text):
    """Write a run file, check it and return (exit code, output)."""
    with tempfile.TemporaryDirectory() as folder:
        path = os.path.join(folder, "run.md")
        with open(path, "w", encoding="utf-8") as handle:
            handle.write(text)
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            code = CHECK.main([path])
        return code, out.getvalue()


def block(ident, depends, files):
    return (f"## {ident}: title\nModel: Sonnet. Effort: medium (x). Depends on: {depends}.\n"
            f"Files you may edit: {files}.\n\n- task\n\nAcceptance: ok.\n\n")


class DispatchCheckTest(unittest.TestCase):
    """Overlap detection between parallel batches."""

    def test_overlap_is_found(self):
        code, out = run(block("S1", "nothing", "`game/**`") + block("S2", "nothing", "`game/AGENTS.md`, `x.md`"))
        self.assertEqual(1, code)
        self.assertIn("S1 and S2", out)

    def test_hidden_folder_glob_overlap(self):
        code, _ = run(block("S1", "nothing", "`.claude/**`") + block("S2", "nothing", "`.claude/settings.json`"))
        self.assertEqual(1, code)

    def test_clean_run_passes(self):
        code, out = run(block("S1", "nothing", "`game/**`, `a.md`") + block("S2", "nothing", "`desktop/**`, `b.md`"))
        self.assertEqual(0, code)
        self.assertIn("OK.", out)

    def test_dependent_batches_are_not_reported(self):
        text = (block("S1", "nothing", "`game/**`") + block("S2", "S1", "`x/**`")
                + block("S3", "S2", "game/AGENTS.md"))
        code, _ = run(text)
        self.assertEqual(0, code)

    def test_missing_files_line_fails(self):
        code, _ = run("## S1: title\nDepends on: nothing.\n")
        self.assertEqual(1, code)


if __name__ == "__main__":
    unittest.main()
