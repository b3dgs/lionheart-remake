#!/usr/bin/env python3
"""Dispatch check of the batches of an orchestration run.

Usage (from the repository root):
    python3 -I scripts/dispatch-check.py RUN_FILE...

A run file (docs/templates/orchestration-run.md) holds batch blocks, each starting with a heading such as
"## S1: title". The check reads two fields of each block:
  "Files you may edit": one line, comma-separated paths (backticks optional): a file, a folder (dir/ or dir/**) or a
      glob (* and ** are allowed); text after " (" is a comment;
  "Depends on:": batch ids, or "nothing".
Two batches can run in parallel unless one depends on the other, directly or through other batches. It fails when a
block declares no file, or when two parallel batches declare paths that may name a common file (a folder and a file
in it, two globs whose fixed parts overlap, the same file).
Exit code 0 when everything holds, 1 otherwise, 2 for a usage error. Standard library only.
"""
import fnmatch
import re
import sys

HEADING = re.compile(r"^##\s+([A-Za-z][\w.-]*)\s*:", re.M)
FILES_FIELD = "Files you may edit"
DEPENDS = re.compile(r"Depends on:\s*([^\n]*)")
GLOB = re.compile(r"[*?\[]")


class RunError(Exception):
    """A run file lacks a field or is unreadable."""


def parse(path):
    """Return {batch id: (declared paths, dependencies)} for a run file."""
    with open(path, encoding="utf-8") as handle:
        text = handle.read()
    marks = list(HEADING.finditer(text))
    batches = {}
    for index, mark in enumerate(marks):
        end = marks[index + 1].start() if index + 1 < len(marks) else len(text)
        block = text[mark.start():end]
        ident = mark.group(1)
        lines = [line for line in block.splitlines() if line.startswith(FILES_FIELD)]
        if len(lines) != 1:
            raise RunError(f"{path}: batch {ident}: one line starting with '{FILES_FIELD}' expected, "
                           f"found {len(lines)}")
        value = lines[0].split(":", 1)[1] if ":" in lines[0] else ""
        paths = []
        for entry in value.split(","):
            entry = entry.strip().rstrip(".").strip("`").split(" (", 1)[0].strip().strip("`").strip()
            if entry:
                paths.append(entry)
        if not paths:
            raise RunError(f"{path}: batch {ident}: no file declared")
        depends = DEPENDS.search(block)
        deps = {d.rstrip(".") for d in re.findall(r"[A-Za-z][\w.-]*\d[\w.-]*", depends.group(1))} if depends else set()
        batches[ident] = (paths, deps)
    if not batches:
        raise RunError(f"{path}: no batch block found (headings like '## S1: title')")
    return batches


def normalize(path):
    return path + "**" if path.endswith("/") else path


def fixed_part(path):
    match = GLOB.search(path)
    return path if not match else path[:match.start()]


def overlap(first, second):
    """Tell whether two declared paths may name a common file (conservative for globs)."""
    first, second = normalize(first), normalize(second)
    if not GLOB.search(first) and not GLOB.search(second):
        return first == second or first.startswith(second + "/") or second.startswith(first + "/")
    if not GLOB.search(first):
        return fnmatch.fnmatchcase(first, second) or fixed_part(second).startswith(first + "/")
    if not GLOB.search(second):
        return fnmatch.fnmatchcase(second, first) or fixed_part(first).startswith(second + "/")
    fixed_a, fixed_b = fixed_part(first), fixed_part(second)
    return fixed_a.startswith(fixed_b) or fixed_b.startswith(fixed_a)


def ancestors(batches, ident):
    """Return every batch that ident depends on, directly or not."""
    found, todo = set(), list(batches[ident][1])
    while todo:
        current = todo.pop()
        if current in found or current not in batches:
            continue
        found.add(current)
        todo.extend(batches[current][1])
    return found


def check(path):
    """Return the problems of a run file: one line per overlapping pair of parallel batches."""
    batches = parse(path)
    errors = []
    idents = list(batches)
    for index, first in enumerate(idents):
        for second in idents[index + 1:]:
            if second in ancestors(batches, first) or first in ancestors(batches, second):
                continue
            for a in batches[first][0]:
                for b in batches[second][0]:
                    if overlap(a, b):
                        errors.append(f"{path}: {first} and {second} run in parallel but {a} overlaps {b}")
    print(f"{path}: {len(batches)} batch(es) checked.")
    return errors


def main(arguments):
    if not arguments or any(argument.startswith("--") for argument in arguments):
        print(__doc__)
        return 2
    errors = []
    try:
        for path in arguments:
            errors.extend(check(path))
    except (RunError, OSError) as error:
        errors.append(str(error))
    if errors:
        print(f"{len(errors)} problem(s) found:")
        for message in errors:
            print(f"  - {message}")
        return 1
    print("OK.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
