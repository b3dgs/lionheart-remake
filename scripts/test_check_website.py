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

    def test_game(self):
        """The game is no page of the site, its links are bound to the base; another bound link must resolve."""
        link = """<a :href="withBase('/play/')" target="_self">Play</a>\n"""
        self.write("website/src/index.md", PAGE + link)
        code, output = self.run_check()
        self.assertEqual(0, code, output)
        self.refused(PAGE + link.replace("play", "other"), "/other/ does not resolve")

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

    def test_private_places_in_decks(self):
        """A deck of the presentation is read for the places of the private source, its notes included."""
        deck = "---\nmarp: true\n---\n\n# Slide\n\n[site](https://example.org)\n\n<!--\n[0:00 - 1 min]\nNotes, 2026-12-22.\n-->\n"
        self.write("presentation/deck.en.md", deck)
        code, output = self.run_check()
        self.assertEqual(0, code, output)
        self.assertIn("1 file(s) of presentation/", output)

        self.write("presentation/deck.en.md", deck.replace("Notes,", "See 28966-29602,"))
        code, output = self.run_check()
        self.assertEqual(1, code)
        self.assertIn("presentation/deck.en.md:11: a range of line numbers of the private source", output)

    def test_external_addresses(self):
        """Only the two repositories are linked."""
        for url in ("https://example.org/a", "https://github.com/b3dgs/another-game", "//example.org"):
            with self.subTest(url=url):
                self.refused(PAGE + f"[x]({url})\n", "external address")

    def test_unused_and_unrecorded_pictures(self):
        """A picture is used and recorded."""
        self.write("website/src/public/shots/b.png", "png")
        code, output = self.run_check()
        self.assertEqual(1, code)
        self.assertIn("b.png: used by no page", output)
        self.assertIn("b.png: no entry", output)


ENGLISH = """---
title: Home
description: A home.
hero:
  image:
    src: /shots/a.png
    alt: A picture
  actions:
    - text: Downloads
      link: /01-download/
---

<!-- Sources: docs/a.md -->

## Title

| A | B |
|---|---|
| 1 | 2 |

<img src="/shots/a.png" alt="A picture">

See [download](./01-download/index.md#title).
"""
FRENCH = (ENGLISH.replace("link: /01-download/", "link: /fr/01-download/").replace("## Title", "## Titre")
          .replace("index.md#title", "index.md#titre").replace("A picture", "Une image"))
DOWNLOAD = """---
title: Downloads
description: Downloads.
---

<!-- Sources: docs/a.md -->

# Downloads
"""
LABELS = {"label": "English", "nav": [{"text": "The game", "link": "/"}], "notFound": {"title": "Not found"}}


class CheckTranslationTest(unittest.TestCase):
    """A complete translation passes, each difference with the English site is refused."""

    write = CheckWebsiteTest.write
    run_check = CheckWebsiteTest.run_check

    def test_heavy_picture(self):
        """A picture is light enough for a page."""
        self.write("website/src/public/shots/a.png", "x" * (CHECK.SHOT_LIMIT + 1))
        self.refused(PAGE, "a.png: over 300 KiB")


ENGLISH = """---
title: Home
description: A home.
hero:
  image:
    src: /shots/a.png
    alt: A picture
  actions:
    - text: Downloads
      link: /01-download/
---

<!-- Sources: docs/a.md -->

## Title

| A | B |
|---|---|
| 1 | 2 |

<img src="/shots/a.png" alt="A picture">

See [download](./01-download/index.md#title).
"""
FRENCH = (ENGLISH.replace("link: /01-download/", "link: /fr/01-download/").replace("## Title", "## Titre")
          .replace("index.md#title", "index.md#titre").replace("A picture", "Une image"))
DOWNLOAD = """---
title: Downloads
description: Downloads.
---

<!-- Sources: docs/a.md -->

# Downloads
"""
LABELS = {"label": "English", "nav": [{"text": "The game", "link": "/"}], "notFound": {"title": "Not found"}}


class CheckTranslationTest(unittest.TestCase):
    """A complete translation passes, each difference with the English site is refused."""

    write = CheckWebsiteTest.write
    run_check = CheckWebsiteTest.run_check

    def setUp(self):
        CheckWebsiteTest.setUp(self)
        self.write("website/src/index.md", ENGLISH)
        self.write("website/src/01-download/index.md", DOWNLOAD)
        self.write("website/src/fr/index.md", FRENCH)
        self.write("website/src/fr/01-download/index.md", DOWNLOAD)
        self.labels("en", LABELS)
        self.labels("fr", {**LABELS, "label": "Fran\u00e7ais", "nav": [{"text": "Le jeu", "link": "/fr/"}]})

    def labels(self, lang, labels):
        self.write(f"website/.vitepress/locales/{lang}.json", json.dumps(labels))

    def assert_refused(self, *expected):
        code, output = self.run_check()
        self.assertEqual(1, code, output)
        for text in expected:
            self.assertIn(text, output)

    def test_complete_translation(self):
        """A complete translation passes, with its own anchors and texts."""
        code, output = self.run_check()
        self.assertEqual(0, code, output)
        self.assertIn("translations: fr", output)

    def test_missing_and_extra_pages(self):
        """A translation has the pages of the English site and no other."""
        self.write("website/src/fr/02-more.md", DOWNLOAD)
        (self.root / "website/src/fr/01-download/index.md").unlink()
        self.assert_refused("no translation website/src/fr/01-download/index.md",
                            "website/src/fr/02-more.md: no English page")

    def test_differences(self):
        """Sources, pictures, links, headings and table rows are those of the English page."""
        self.write("docs/b.md", "b")
        picture = "<img src=\"/shots/a.png\" alt=\"Une image\">"
        for page, expected in ((FRENCH.replace("docs/a.md", "docs/b.md"), "Sources line differ"),
                               (FRENCH.replace(picture, ""), "pictures differ"),
                               (FRENCH.replace("./01-download/index.md#titre", "./index.md"), "link targets differ"),
                               (FRENCH.replace("## Titre", "### Titre"), "headings by level differ"),
                               (FRENCH.replace("| 1 | 2 |\n", ""), "table rows differ")):
            with self.subTest(expected=expected):
                self.write("website/src/fr/index.md", page)
                self.assert_refused("website/src/fr/index.md: " + expected)

    def test_link_prefix(self):
        """A link of the site keeps the reader in the language."""
        self.write("website/src/fr/index.md", FRENCH.replace("link: /fr/01-download/", "link: /01-download/"))
        self.assert_refused("website/src/fr/index.md: link /01-download/ lacks the /fr/ prefix")

    def test_labels(self):
        """The labels have the keys of English and navigate in the language."""
        nav = [{"text": "Le jeu", "link": "/"}]
        for labels, expected in (({"label": "F", "nav": nav}, "no key \"notFound.title\""),
                                 ({**LABELS, "extra": "x"}, "key \"extra\" is not in en.json"),
                                 ({**LABELS, "nav": nav}, "nav link / lacks the /fr/ prefix"),
                                 ({**LABELS, "nav": [{"text": "x", "link": "/fr/none"}]}, "does not resolve")):
            with self.subTest(expected=expected):
                self.labels("fr", labels)
                self.assert_refused("website/.vitepress/locales/fr.json: ", expected)
        (self.root / "website/.vitepress/locales/fr.json").unlink()
        self.assert_refused("fr.json: missing")

    def test_private_places_in_translation(self):
        """The checks of a page apply to every language."""
        self.write("website/src/fr/index.md", FRENCH + "lion.s\n")
        self.assert_refused("website/src/fr/index.md", "private source")


if __name__ == "__main__":
    unittest.main()
