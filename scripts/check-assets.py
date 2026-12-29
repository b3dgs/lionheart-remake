"""Check the game assets: provenance, names, sizes, and the data files through the editor.

Usage (from the repository root): python3 -I scripts/check-assets.py [--require-editor]

Every file under an asset folder (ASSET_FOLDERS) has an entry in the provenance.json of its folder, its name is
lowercase and hyphenated, its type is listed in LIMITS and its size within the limit of its type; every entry names
a file of the folder. A provenance.json is strict JSON:
    {"format": "game.provenance", "version": 1, "files": {"<file name>": {
        "author": "...", "source": "hand-made" | "generated" | "third-party", "license": "<SPDX expression>",
        "tools": ["<tool>", ...], "url": "<required for third-party>", "comment": "<optional>"}}}
"tools" lists the tools and models that made the file, at least one for a generated file.
A folder whose provenance.json is written by a converter (docs/decisions/0008-converted-files.md) lists the files made by
hand beside the converted ones (an override, a data file of the game) in a provenance-override.json of the same form,
written by hand and never by a converter: its entries are added to those of provenance.json, and a name in both is a problem.
The data files (*.json) are then checked by the "validate" command of the editor of the game, skipped with a line
when editor/target/*-editor.jar is not built (mvn -q -DskipTests package); with --require-editor (the build of the
pull request does) a missing jar is a problem. Exit code 0 when everything passes.
"""
from pathlib import Path
import json
import re
import shutil
import subprocess
import sys

ASSET_FOLDERS = ("game/src/main/resources", "desktop/src/main/resources", "desktop/src/main/package",
                 "android/src/main/assets")
PROVENANCE = "provenance.json"
PROVENANCE_OVERRIDE = "provenance-override.json"
FORMAT = "game.provenance"
KIB = 1024
MIB = 1024 * KIB
# Allowed types and their size limit; add a type here with its limit before adding such a file.
LIMITS = {
    ".json": 256 * KIB,
    ".png": 2 * MIB,
    ".gif": 2 * MIB,
    ".ico": 256 * KIB,
    ".icns": MIB,
    ".fnt": 256 * KIB,
    ".wav": 8 * MIB,
    ".ogg": 8 * MIB,
    ".sa": 256 * KIB,
    ".bin": 16 * KIB,
    ".tmj": MIB,
    ".tsj": 256 * KIB,
    ".vert": 64 * KIB,
    ".frag": 64 * KIB,
}
SOURCES = ("hand-made", "generated", "third-party")
REQUIRED = ("author", "source", "license", "tools")
OPTIONAL = ("url", "comment")
NAME = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*$")
SPDX = re.compile(r"^\(?[A-Za-z0-9.+-]+\)?(\s+(AND|OR|WITH)\s+\(?[A-Za-z0-9.+-]+\)?)*$")


def strict(pairs):
    keys = [key for key, _ in pairs]
    duplicates = sorted({key for key in keys if keys.count(key) > 1})
    if duplicates:
        raise ValueError(f"duplicate key(s) {', '.join(duplicates)}")
    return dict(pairs)


def refuse_constant(name):
    raise ValueError(f"invalid number {name}")


def check_entry(where, entry):
    """Return the problems of one provenance entry."""
    if not isinstance(entry, dict):
        return [f"{where}: entry is not an object"]
    problems = [f"{where}: missing \"{field}\"" for field in REQUIRED if field not in entry]
    problems += [f"{where}: unknown field \"{field}\"" for field in sorted(set(entry) - set(REQUIRED) - set(OPTIONAL))]
    for field in ("author", "license", "url", "comment"):
        if field in entry and (not isinstance(entry[field], str) or not entry[field].strip()):
            problems.append(f"{where}: \"{field}\" must be a non-empty string")
    if entry.get("source", SOURCES[0]) not in SOURCES:
        problems.append(f"{where}: \"source\" must be one of {', '.join(SOURCES)}")
    if isinstance(entry.get("license"), str) and not SPDX.match(entry["license"].strip()):
        problems.append(f"{where}: \"license\" must be an SPDX identifier or expression")
    tools = entry.get("tools", [])
    if not isinstance(tools, list) or not all(isinstance(t, str) and t.strip() for t in tools):
        problems.append(f"{where}: \"tools\" must be a list of non-empty strings")
    elif entry.get("source") == "generated" and not tools:
        problems.append(f"{where}: \"tools\" must name the tools and models of a generated file")
    if entry.get("source") == "third-party" and "url" not in entry:
        problems.append(f"{where}: \"url\" is required for a third-party file")
    return problems


def read_provenance(path):
    """Return the entries of a provenance file by file name, and its problems."""
    try:
        root = json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=strict, parse_constant=refuse_constant)
    except (OSError, ValueError) as error:
        return {}, [f"{path}: unreadable ({error})"]
    if not isinstance(root, dict) or root.get("format") != FORMAT or root.get("version") != 1 \
            or not isinstance(root.get("files"), dict) or set(root) != {"format", "version", "files"}:
        return {}, [f"{path}: must be {{\"format\": \"{FORMAT}\", \"version\": 1, \"files\": {{...}}}}"]
    problems = []
    for name, entry in root["files"].items():
        problems += check_entry(f"{path}: {name}", entry)
    return root["files"], problems


def check_folder(folder):
    """Return the number of asset files under a folder and their problems."""
    count = 0
    problems = []
    for directory in sorted([folder, *(p for p in folder.rglob("*") if p.is_dir())]):
        if directory != folder and not NAME.match(directory.name):
            problems.append(f"{directory}: folder name must be lowercase and hyphenated")
        files = sorted(p for p in directory.iterdir()
                       if p.is_file() and p.name not in (PROVENANCE, PROVENANCE_OVERRIDE))
        provenance = directory / PROVENANCE
        entries = {}
        if provenance.is_file():
            entries, found = read_provenance(provenance)
            problems += found
        override = directory / PROVENANCE_OVERRIDE
        if override.is_file():
            added, found = read_provenance(override)
            problems += found
            for name in sorted(set(added) & set(entries)):
                problems.append(f"{override}: entry {name} already in {provenance}")
            entries = {**added, **entries}
        for path in files:
            count += 1
            stem, dot, extension = path.name.partition(".")
            if not NAME.match(stem) or not re.fullmatch(r"[a-z0-9]+(\.[a-z0-9]+)*", extension):
                problems.append(f"{path}: name must be lowercase and hyphenated")
            limit = LIMITS.get(path.suffix)
            if limit is None:
                problems.append(f"{path}: type {path.suffix or '(none)'} not allowed, add it to LIMITS")
            elif path.stat().st_size > limit:
                problems.append(f"{path}: {path.stat().st_size} bytes, over the {limit} bytes of {path.suffix}")
            if path.name not in entries:
                problems.append(f"{path}: no entry in {provenance}")
        for name in sorted(set(entries) - {p.name for p in files}):
            problems.append(f"{provenance}: unused entry {name}")
    return count, problems


def validate_data(root, folders, required=False):
    """Run the validate command of the editor on the data files; return its problems.

    A missing editor jar, or a missing java, skips the check, or is a problem when it is required."""
    jars = [jar for jar in sorted((root / "editor" / "target").glob("*-editor.jar"))
            if not jar.name.startswith("original-")]
    java = shutil.which("java")
    if not jars or java is None:
        message = "the editor jar is not built (mvn -q -DskipTests package) or java is missing"
        if required:
            return [f"data files: {message}"]
        print(f"SKIP data files: {message}")
        return []
    result = subprocess.run([java, "-jar", str(jars[0]), "validate", *map(str, folders)],
                            capture_output=True, text=True, encoding="utf-8", check=False)
    lines = [line for line in result.stdout.splitlines() if line.strip()]
    print(lines[-1] if lines else "No output from the editor")
    if result.returncode != 0:
        return lines[:-1] + [line for line in result.stderr.splitlines() if not line.startswith("Picked up")]
    return []


def main(root, required=False):
    root = Path(root)
    folders = [root / folder for folder in ASSET_FOLDERS if (root / folder).is_dir()]
    count = 0
    problems = []
    for folder in folders:
        found, issues = check_folder(folder)
        count += found
        problems += issues
    problems += validate_data(root, folders, required)
    for problem in problems:
        print(problem)
    print(f"{'FAILED' if problems else 'OK'}: {count} asset file(s), {len(problems)} problem(s)")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(".", "--require-editor" in sys.argv[1:]))
