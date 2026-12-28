#!/usr/bin/env python3
"""Consistency check of the website (website/).

Usage (from the repository root): python3 -I scripts/check-website.py [repository-root]

Standard library only, no Node.js. Exit code 0 when the website is consistent, 1 otherwise.

Checks (every Markdown page of website/src):
  1. a front-matter with "title" and "description", and a comment "<!-- Sources: file, file -->" whose files exist;
  2. every relative link, site link and picture resolves; a picture of shots/ has an alternative text;
  3. every picture of src/public/shots is used by a page and has its entry in shots/provenance.json, with author,
     source, license and tools, every entry names a picture, and none is over 300 KiB;
  4. no page holds a place of the private source of the original (a range of line numbers, a source or program file name,
     a program offset, a hexadecimal address), nor an external address other than the two repositories;
  5. each translation (a two-letter folder website/src/<lang>/, English being the root) has the pages of the English site
     and no other, each with the Sources line, the pictures, the link targets (a link of the site starting with
     /<lang>/), the number of headings by level and of table rows of its English page; its labels
     website/.vitepress/locales/<lang>.json have the keys of en.json and "nav" links starting with /<lang>/.

The Markdown files of presentation/ (the decks of the talk, their notes included) are read for the places of the private
source (check 4) only.
"""
import collections
import json
import os
import re
import sys

PAGES = os.path.join("website", "src")
PUBLIC = os.path.join(PAGES, "public")
SHOTS = os.path.join(PUBLIC, "shots")
LOCALES = os.path.join("website", ".vitepress", "locales")
DECKS = "presentation"
PROVENANCE = "provenance.json"
SHOT_LIMIT = 300 * 1024
ENTRY_KEYS = ("author", "source", "license", "tools")
ALLOWED = ("https://github.com/b3dgs/lionheart-remake", "https://github.com/b3dgs/lionengine")

FRONT_MATTER = re.compile(r"\A---\r?\n(.*?)\r?\n---\r?\n", re.S)
SOURCES = re.compile(r"<!--\s*Sources:(.*?)-->", re.S)
MARKDOWN_LINK = re.compile(r"(!?)\[([^\]]*)\]\(\s*<?([^)\s>]+)>?(?:\s+\"[^\"]*\")?\s*\)")
HTML_TAG = re.compile(r"<(img|a)\b([^>]*)>", re.S)
ATTRIBUTE = re.compile(r"(\w+)\s*=\s*\"([^\"]*)\"")
FRONT_PATH = re.compile(r"^\s+(?:-\s+)?(src|link):\s*(\S+)\s*$", re.M)
FRONT_ALT = re.compile(r"^\s+alt:\s*\S", re.M)
FENCE = re.compile(r"^(```|~~~).*?^\1\s*$", re.M | re.S)
URL = re.compile(r"(?:[a-z][a-z0-9+.-]*://|mailto:)[^\s)\"'<>`]+", re.I)
# The game itself, put beside the pages by website.yml, and a link bound to the base of the site (Vue).
GAME = "/play/"
BOUND = re.compile(r"^withBase\('([^']*)'\)$")
LANGUAGE = re.compile(r"[a-z]{2}")
HEADING = re.compile(r"^(#{1,6})[ \t]", re.M)
TABLE_ROW = re.compile(r"^[ \t]*\|", re.M)
PRIVATE = (
    ("a range of line numbers", re.compile(r"\b\d{4,5}\s*[-\u2013]\s*\d{4,5}\b")),
    ("a source file name", re.compile(r"lion\.s\b", re.I)),
    ("a path of the assembly", re.compile(r"\basm/", re.I)),
    ("a program offset", re.compile(r"\bx_[0-9x]_(?:int|ext|opt)\b", re.I)),
    ("a memory address", re.compile(r"\$[0-9A-Fa-f]{4,}")),
)


def read(path):
    with open(path, encoding="utf-8") as handle:
        return handle.read()


def resolve(root, page, target):
    """Return True if a link or picture of a page resolves to a file of the site."""
    target = target.split("#", 1)[0].split("?", 1)[0]
    if not target or target == GAME:
        return True
    if target.startswith("/"):
        relative = target.lstrip("/")
        candidates = [os.path.join(root, PUBLIC, relative), os.path.join(root, PAGES, relative)]
    else:
        candidates = [os.path.join(os.path.dirname(page), target)]
    for candidate in candidates:
        for path in (candidate, candidate + ".md", os.path.join(candidate, "index.md")):
            if os.path.isfile(path):
                return True
    return False


def references(text):
    """Return (target, is picture, alternative text) of every link and picture of a page."""
    found = []
    front = FRONT_MATTER.match(text)
    body = text[front.end():] if front else text
    if front:
        alt = "x" if FRONT_ALT.search(front.group(1)) else ""
        for key, value in FRONT_PATH.findall(front.group(1)):
            found.append((value.strip("'\""), key == "src", alt))
    body = FENCE.sub("", body)
    found += [(target, bool(bang), alt) for bang, alt, target in MARKDOWN_LINK.findall(body)]
    for tag, attributes in HTML_TAG.findall(body):
        values = dict(ATTRIBUTE.findall(attributes))
        target = values.get("src" if tag == "img" else "href")
        if target:
            found.append((BOUND.sub(r"\1", target), tag == "img", values.get("alt", "")))
    return found


def check_private(where, text, errors):
    """Refuse the places of the private source in a text."""
    for number, line in enumerate(text.splitlines(), 1):
        for what, pattern in PRIVATE:
            found = pattern.search(line)
            if found:
                errors.append(f"{where}:{number}: {what} of the private source: {found.group(0)}")


def check_decks(root, errors):
    """Check the Markdown files of presentation/ and return their number."""
    count = 0
    for directory, _, files in os.walk(os.path.join(root, DECKS)):
        for name in sorted(files):
            if name.endswith(".md"):
                path = os.path.join(directory, name)
                check_private(os.path.relpath(path, root).replace(os.sep, "/"), read(path), errors)
                count += 1
    return count


def check_page(root, path, errors, used):
    """Check one page and add the pictures of shots/ it shows to used."""
    where = os.path.relpath(path, root).replace(os.sep, "/")
    text = read(path)
    front = FRONT_MATTER.match(text)
    if not front:
        errors.append(f"{where}: no front-matter")
    for key in ("title", "description"):
        if not front or not re.search(rf"^{key}:\s*\S", front.group(1), re.M):
            errors.append(f"{where}: no \"{key}\" in the front-matter")

    sources = SOURCES.search(text)
    names = [name.strip() for name in sources.group(1).split(",")] if sources else []
    if not any(names):
        errors.append(f"{where}: no \"<!-- Sources: ... -->\" line")
    for name in filter(None, names):
        if not os.path.isfile(os.path.join(root, name)):
            errors.append(f"{where}: source {name} does not exist")

    check_private(where, text, errors)
    for number, line in enumerate(text.splitlines(), 1):
        for url in URL.findall(line):
            url = url.rstrip(".,;:")
            if not any(url == allowed or url.startswith((allowed + "/", allowed + "#", allowed + "?"))
                       for allowed in ALLOWED) or "/.." in url:
                errors.append(f"{where}:{number}: external address {url}")

    for target, picture, alt in references(text):
        if target.startswith("//"):
            errors.append(f"{where}: external address {target}")
            continue
        if re.match(r"^[a-z][a-z0-9+.-]*:", target, re.I):
            continue
        if not resolve(root, path, target):
            errors.append(f"{where}: {target} does not resolve")
        if picture and "shots/" in target:
            used.add(os.path.basename(target))
            if not alt.strip():
                errors.append(f"{where}: picture {target} has no alternative text")


def check_shots(root, used, errors):
    """Check that every picture of shots/ is used and recorded."""
    folder = os.path.join(root, SHOTS)
    pictures = set()
    if os.path.isdir(folder):
        pictures = {name for name in os.listdir(folder) if name != PROVENANCE}
    entries = {}
    record = os.path.join(folder, PROVENANCE)
    if os.path.isfile(record):
        try:
            entries = json.loads(read(record))["files"]
        except (ValueError, KeyError) as error:
            errors.append(f"{SHOTS}/{PROVENANCE}: not readable ({error})")
    for name in sorted(pictures):
        if name not in used:
            errors.append(f"{SHOTS}/{name}: used by no page")
        if os.path.getsize(os.path.join(folder, name)) > SHOT_LIMIT:
            errors.append(f"{SHOTS}/{name}: over {SHOT_LIMIT // 1024} KiB")
        entry = entries.get(name)
        if entry is None:
            errors.append(f"{SHOTS}/{name}: no entry in {PROVENANCE}")
        elif any(not entry.get(key) for key in ENTRY_KEYS):
            errors.append(f"{SHOTS}/{PROVENANCE}: {name} needs {', '.join(ENTRY_KEYS)}")
    for name in sorted(set(entries) - pictures):
        errors.append(f"{SHOTS}/{PROVENANCE}: {name} names no picture")


def shape(path, lang):
    """Return what a translation keeps of its English page, and the links of the site without the /<lang>/ prefix."""
    text = read(path)
    front = FRONT_MATTER.match(text)
    body = FENCE.sub("", text[front.end():] if front else text)
    sources = SOURCES.search(text)
    pictures, links, unprefixed = [], [], []
    for target, picture, _ in references(text):
        if picture:
            pictures.append(target)
            continue
        if lang and target.startswith("/") and not target.startswith(("//", "/shots/", GAME)):
            if target.startswith(f"/{lang}/"):
                target = target[len(lang) + 1:]
            else:
                unprefixed.append(target)
        # An anchor is made from a heading, which is translated.
        links.append(target.split("#", 1)[0])
    kept = {
        "Sources line": [name.strip() for name in sources.group(1).split(",")] if sources else [],
        "pictures": sorted(pictures),
        "link targets": sorted(links),
        "headings by level": sorted(collections.Counter(len(marks) for marks in HEADING.findall(body)).items()),
        "table rows": len(TABLE_ROW.findall(body)),
    }
    return kept, unprefixed


def key_values(value, prefix=""):
    """Return the values of a JSON document by their dotted paths."""
    if isinstance(value, dict):
        items = value.items()
    elif isinstance(value, list):
        items = enumerate(value)
    else:
        return {prefix: value}
    found = {}
    for key, item in items:
        found.update(key_values(item, f"{prefix}.{key}" if prefix else str(key)))
    return found


def read_labels(root, lang, errors):
    """Return the labels of a language by key, or None with the reason added to errors."""
    where = f"website/.vitepress/locales/{lang}.json"
    try:
        return key_values(json.loads(read(os.path.join(root, LOCALES, lang + ".json"))))
    except FileNotFoundError:
        errors.append(f"{where}: missing")
    except ValueError as error:
        errors.append(f"{where}: not readable ({error})")
    return None


def check_labels(root, lang, english, errors):
    """Check the labels of a translation against the English ones."""
    labels = read_labels(root, lang, errors)
    if labels is None or english is None:
        return
    where = f"website/.vitepress/locales/{lang}.json"
    for key in sorted(set(english) - set(labels)):
        errors.append(f"{where}: no key \"{key}\" of en.json")
    for key in sorted(set(labels) - set(english)):
        errors.append(f"{where}: key \"{key}\" is not in en.json")
    for key, value in sorted(labels.items()):
        if not (key.startswith("nav.") and key.endswith(".link")):
            continue
        if not str(value).startswith(f"/{lang}/"):
            errors.append(f"{where}: nav link {value} lacks the /{lang}/ prefix")
        elif not resolve(root, os.path.join(root, PAGES, "index.md"), value):
            errors.append(f"{where}: nav link {value} does not resolve")


def check_translations(root, pages, errors):
    """Check every translation folder against the English pages; pages are paths relative to website/src."""
    pages_root = os.path.join(root, PAGES)
    languages = sorted(name for name in os.listdir(pages_root)
                       if LANGUAGE.fullmatch(name) and os.path.isdir(os.path.join(pages_root, name)))
    if not languages:
        return languages
    english = {page for page in pages if page.split("/")[0] not in languages}
    labels = read_labels(root, "en", errors)
    for lang in languages:
        translated = {page[len(lang) + 1:] for page in pages if page.startswith(lang + "/")}
        for page in sorted(english - translated):
            errors.append(f"website/src/{page}: no translation website/src/{lang}/{page}")
        for page in sorted(translated - english):
            errors.append(f"website/src/{lang}/{page}: no English page website/src/{page}")
        for page in sorted(english & translated):
            where = f"website/src/{lang}/{page}"
            expected = shape(os.path.join(pages_root, page), "")[0]
            found, unprefixed = shape(os.path.join(pages_root, lang, page), lang)
            for target in unprefixed:
                errors.append(f"{where}: link {target} lacks the /{lang}/ prefix")
            for what, value in expected.items():
                if found[what] != value:
                    errors.append(f"{where}: {what} differ from the English page: {found[what]} instead of {value}")
        check_labels(root, lang, labels, errors)
    return languages


def main(root):
    root = os.path.abspath(root)
    pages_root = os.path.join(root, PAGES)
    if not os.path.isdir(pages_root):
        print(f"No {PAGES} folder.")
        return 1
    errors = []
    used = set()
    pages = []
    for directory, dirnames, files in os.walk(pages_root):
        dirnames[:] = sorted(d for d in dirnames if d != "public" and not d.startswith("."))
        for name in sorted(files):
            if name.endswith(".md"):
                path = os.path.join(directory, name)
                pages.append(os.path.relpath(path, pages_root).replace(os.sep, "/"))
                check_page(root, path, errors, used)
    languages = check_translations(root, pages, errors)
    check_shots(root, used, errors)
    decks = check_decks(root, errors)
    if errors:
        print(f"{len(errors)} problem(s) found:")
        for message in errors:
            print(f"  - {message}")
        return 1
    print(f"OK: {len(pages)} page(s), {len(used)} picture(s), translations: {', '.join(languages) or 'none'}, "
          f"{decks} file(s) of {DECKS}/.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else "."))
