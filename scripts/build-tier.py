"""Choose the build tier of a change: "short" or "long".

The long build runs every system, JDK and package. The short build runs on Linux only. A change is long when it
touches a path of .github/long-build-paths.txt, the one place that lists them, or when nothing says what changed.

Usage:
  python3 -I scripts/build-tier.py < changed-files     one path per line; prints "short" or "long" on the standard
                                                       output and the reason on the standard error. No path at all
                                                       is "long": the caller could not tell what changed.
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
IGNORED = {".git", "target", "build", "node_modules", ".gradle", ".engine"}


def patterns():
    """Return the patterns of the list, in order."""
    with open(PATHS, encoding="utf-8") as lines:
        return [line.strip() for line in lines if line.strip() and not line.startswith("#")]


def first_match(path, listed):
    """Return the first pattern that matches a path, or None."""
    for pattern in listed:
        if fnmatch.fnmatchcase(path, pattern):
            return pattern
    return None


def decide(changed, listed):
    """Return (tier, reason) of a list of changed paths."""
    changed = [path for path in changed if path]
    if not changed:
        return "long", "no changed file is known"
    for path in changed:
        pattern = first_match(path, listed)
        if pattern:
            return "long", f"{path} matches {pattern}"
    return "short", f"{len(changed)} changed file(s), none of the long build paths"


def changed_files(base, head):
    """Return the paths changed between two commits, old and new path of a rename included."""
    result = subprocess.run(["git", "diff", "--no-renames", "--name-only", "-z", base + "..." + head, "--"],
                            cwd=ROOT, capture_output=True, check=False)
    if result.returncode:
        return []
    return result.stdout.decode("utf-8").split("\0")


def check(listed):
    """Return the patterns that match no file of the repository."""
    files = []
    for folder, names, leaves in os.walk(ROOT):
        names[:] = [name for name in names if name not in IGNORED]
        files += [os.path.relpath(os.path.join(folder, leaf), ROOT).replace(os.sep, "/") for leaf in leaves]
    return [pattern for pattern in listed if not any(fnmatch.fnmatchcase(path, pattern) for path in files)]


def main(arguments):
    """Print the tier, or check the list; return the exit code."""
    listed = patterns()
    if arguments == ["--check"]:
        unused = check(listed)
        for pattern in unused:
            print(f"{PATHS}: the pattern {pattern} matches no file")
        return 1 if unused else 0
    if len(arguments) == 2:
        changed = changed_files(*arguments)
    elif not arguments:
        changed = sys.stdin.read().splitlines()
    else:
        print(__doc__)
        return 2
    tier, reason = decide(changed, listed)
    print(reason, file=sys.stderr)
    print(tier)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
