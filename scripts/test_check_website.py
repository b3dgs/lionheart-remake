"""Unit tests of scripts/check-website.py: python3 -I scripts/test_check_website.py"""
import contextlib
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest

SPEC = importlib.util.spec_from_file_location("check_website", Path(__file__).resolve().parent / "check-website.py")
CHECK = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CHECK)

PAGE = """---
title: Page
description: A page.
---

<!-- Sources: docs/a.md -->

# Page

<img src="/shots/a.png" alt="A picture">

See [home](./index.md) and [the game](https://github.com/b3dgs/lionheart-remake/releases), 2026-12-22.
"""


class CheckWebsiteTest(unittest.TestCase):
    """A sound site passes, each fault is refused."""

    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.write("docs/a.md", "a")
        self.write("website/src/index.md", PAGE)
        self.write("website/src/public/shots/a.png", "png")
        entry = {"author": "a", "source": "s", "license": "MIT", "tools": ["t"]}
        self.write("website/src/public/shots/provenance.json", json.dumps({"files": {"a.png": entry}}))

    def write(self, name, text):
        path = self.root / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")

    def run_check(self):
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            code = CHECK.main(str(self.root))
        return code, output.getvalue()

    def refused(self, page, expected):
        self.write("website/src/index.md", page)
        code, output = self.run_check()
        self.assertEqual(1, code, output)
        self.assertIn(expected, output)

    def test_sound_site(self):
        """A sound site passes, a date is not a range of lines."""
        code, output = self.run_check()
        self.assertEqual(0, code, output)

    def test_front_matter(self):
        """A page needs its front-matter."""
        self.refused(PAGE.replace("description: A page.\n", ""), "no \"description\"")
        self.refused(PAGE.split("---\n", 2)[2], "no front-matter")

    def test_sources(self):
        """A page names sources that exist."""
        self.refused(PAGE.replace("<!-- Sources: docs/a.md -->", ""), "Sources")
        self.refused(PAGE.replace("docs/a.md", "docs/b.md"), "docs/b.md does not exist")

    def test_links_and_pictures(self):
        """Links and pictures resolve and have a text."""
        self.refused(PAGE + "[x](./none.md)\n", "./none.md does not resolve")
        self.refused(PAGE.replace("/shots/a.png", "/shots/b.png"), "/shots/b.png does not resolve")
        self.refused(PAGE.replace("alt=\"A picture\"", "alt=\"\""), "no alternative text")

    def test_private_places(self):
        """A place of the private source is refused."""
        for fault in ("lines 28966-29602", "see lion.s", "asm/programs", "x_x_opt", "at $4F000", "$DFF180"):
            with self.subTest(fault=fault):
                self.refused(PAGE + fault + "\n", "private source")

    def test_external_addresses(self):
        """Only the two repositories are linked."""
        for url in ("https://example.org/a", "https://github.com/b3dgs/lionheart-remake-other", "//example.org"):
            with self.subTest(url=url):
                self.refused(PAGE + f"[x]({url})\n", "external address")

    def test_unused_and_unrecorded_pictures(self):
        """A picture is used and recorded."""
        self.write("website/src/public/shots/b.png", "png")
        code, output = self.run_check()
        self.assertEqual(1, code)
        self.assertIn("b.png: used by no page", output)
        self.assertIn("b.png: no entry", output)


if __name__ == "__main__":
    unittest.main()
