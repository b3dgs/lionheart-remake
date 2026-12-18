"""Check that a package of the game holds no file of original/ (the material of the original, never shipped).

Usage: python3 -I scripts/check-apk.py <file.apk|file.aab|file.zip>...

The converters write the data of the game from original/ (some files, such as the sounds, come out unchanged, by decision
of the owner), so the check does not compare contents: a package fails when one of its entries is under a folder named
"original", is a file of the formats only the converters read (.mus, .map, .hma, .tsv), or is a development file
(provenance.json, a playtest). Exit code 0 when every package passes, 1 when one fails, 2 without package.
"""
import sys
import zipfile

ORIGINAL = "original"
# The formats of original/ that the game never reads: only the converters do.
RAW = (".mus", ".map", ".hma", ".tsv")
DEVELOPMENT = ("provenance.json",)


def check_package(package):
    """Return the problems of a package: its entries that come from original/ or are development files."""
    problems = []
    with zipfile.ZipFile(package) as zipped:
        for info in zipped.infolist():
            if info.is_dir():
                continue
            parts = info.filename.split("/")
            name = parts[-1]
            if ORIGINAL in parts[:-1]:
                problems.append(f"{package}: {info.filename} is in a folder {ORIGINAL}")
            elif name.lower().endswith(RAW):
                problems.append(f"{package}: {info.filename} is in a format of {ORIGINAL}/ the game never reads")
            elif name in DEVELOPMENT or "playtests" in parts[:-1]:
                problems.append(f"{package}: {info.filename} is a development file")
    return problems


def main(packages):
    """Check each package; return the exit code."""
    if not packages:
        print("Usage: check-apk.py <package>...")
        return 2
    problems = []
    for package in packages:
        found = check_package(package)
        with zipfile.ZipFile(package) as zipped:
            count = len(zipped.namelist())
        print(f"{package}: {count} entries, {len(found)} problem(s)")
        problems += found
    for problem in problems:
        print(problem)
    print("FAILED" if problems else "OK")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
