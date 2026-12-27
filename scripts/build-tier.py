"""Choose the build tier of a change: "none", "short" or "long".

The long build runs every system, JDK and package. The short build runs on Linux only. No build runs for documents.
A change is long when it touches a path of .github/long-build-paths.txt, the one place that lists them, or when nothing
says what changed. It is "none" when every changed path is one of .github/no-build-paths.txt, the one place that lists
the files no build step reads (a line starting with "!" takes paths back out of that list). Anything else is short.

Usage:
  python3 -I scripts/build-tier.py < changed-files     one path per line; prints the tier on the standard output and
                                                       the reason on the standard error. No path at all is "long":
                                                       the caller could not tell what changed.
  python3 -I scripts/build-tier.py BASE HEAD           the files changed between two commits, as a pull request
  python3 -I scripts/build-tier.py --check             fails when a pattern matches no file of the repository.

Standard library only.
"""
import fnmatch
import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PATHS = os.path.join(ROOT, ".github", "long-build-paths.txt")
DOCUMENTS = os.path.join(ROOT, ".github", "no-build-paths.txt")
IGNORED = {".git", "target", "build", "node_modules", ".gradle", ".engine"}


def patterns(path=PATHS):
    """Return the patterns of a list, in order."""
    with open(path, encoding="utf-8") as lines:
        return [line.strip() for line in lines if line.strip() and not line.startswith("#")]


def is_document(path, documents):
    """Tell whether a path is one no build step reads: a pattern matches it and no "!" pattern takes it back."""
    kept = [pattern[1:] for pattern in documents if pattern.startswith("!")]
    listed = [pattern for pattern in documents if not pattern.startswith("!")]
    return first_match(path, listed) is not None and first_match(path, kept) is None


def first_match(path, listed):
    """Return the first pattern that matches a path, or None."""
    for pattern in listed:
        if fnmatch.fnmatchcase(path, pattern):
            return pattern
    return None


def decide(changed, listed, documents=()):
    """Return (tier, reason) of a list of changed paths."""
    changed = [path for path in changed if path]
    if not changed:
        return "long", "no changed file is known"
    for path in changed:
        pattern = first_match(path, listed)
        if pattern:
            return "long", f"{path} matches {pattern}"
    built = [path for path in changed if not is_document(path, documents)]
    if not built:
        return "none", f"{len(changed)} changed file(s), all of the paths no build reads"
    return "short", f"{len(changed)} changed file(s), none of the long build paths, {built[0]} is built"


def changed_files(base, head):
    """Return the paths changed between two commits, old and new path of a rename included."""
    result = subprocess.run(["git", "diff", "--no-renames", "--name-only", "-z", base + "..." + head, "--"],
                            cwd=ROOT, capture_output=True, check=False)
    if result.returncode:
        return []
    return result.stdout.decode("utf-8").split("\0")


def check(listed):
    """Return the patterns that match no file of the repository; a "!" pattern is checked without its mark."""
    files = []
    for folder, names, leaves in os.walk(ROOT):
        names[:] = [name for name in names if name not in IGNORED]
        files += [os.path.relpath(os.path.join(folder, leaf), ROOT).replace(os.sep, "/") for leaf in leaves]
    return [pattern for pattern in listed
            if not any(fnmatch.fnmatchcase(path, pattern.removeprefix("!")) for path in files)]


def main(arguments):
    """Print the tier, or check the list; return the exit code."""
    listed = patterns()
    documents = patterns(DOCUMENTS)
    if arguments == ["--check"]:
        unused = [(PATHS, pattern) for pattern in check(listed)] + [(DOCUMENTS, pattern) for pattern in check(documents)]
        for path, pattern in unused:
            print(f"{path}: the pattern {pattern} matches no file")
        return 1 if unused else 0
    if len(arguments) == 2:
        changed = changed_files(*arguments)
    elif not arguments:
        changed = sys.stdin.read().splitlines()
    else:
        print(__doc__)
        return 2
    tier, reason = decide(changed, listed, documents)
    print(reason, file=sys.stderr)
    print(tier)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
