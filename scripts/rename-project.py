"""Give the project its own identity: step 1 of "Make it your own" in README.md.

Usage (from the repository root):
    python3 -I scripts/rename-project.py <name> <package> <title> [--repository OWNER/REPO]
    python3 -I scripts/rename-project.py stellar-rush com.example.stellar "Stellar Rush"

<name> names the Maven artifacts (<name>-game, <name>-desktop, <name>-editor), the JARs (<name>.jar,
<name>-editor.jar), the Gradle root project and the APK. <package> is the Maven groupId, the Java package of every
module (sources, tests and resources move with it), the Android namespace and application ID. <title> is the
display name: Maven names, the Android label, the title of the web page, the strings files, the headings of AGENTS.md and docs/game.md, and,
without spaces, the jpackage application and the CI artifacts. --repository sets the GitHub repository of the badges
and URLs (default: the origin remote when it is on GitHub and not the template's), and with it the SonarCloud
organization (OWNER) and project key (OWNER_REPO), as SonarCloud names a repository it imports from GitHub.

The current identity is read from the Android build, so running it again with the same arguments changes nothing.
Files left as they are: LICENSE, the engine agent pack, build outputs and other worktrees. The icon is the engine's.
"""
import argparse
from pathlib import Path
import json
import re
import shutil
import subprocess
import sys
import unicodedata

NAME = re.compile(r"^[a-z][a-z0-9]*(-[a-z0-9]+)*$")
PACKAGE = re.compile(r"^[a-z][a-z0-9]*(\.[a-z][a-z0-9]*)+$")
TITLE = re.compile(r"^[^\W_]+([ -][^\W_]+)*$")
REPOSITORY = re.compile(r"^[A-Za-z0-9-]+/[A-Za-z0-9._-]+$")
KEYWORDS = set("""abstract assert boolean break byte case catch char class const continue default do double else enum
extends final finally float for goto if implements import instanceof int interface long native new package private
protected public return short static strictfp super switch synchronized this throw throws transient try void volatile
while true false null var record yield sealed permits""".split())
SKIPPED_FOLDERS = {".git", "target", "build", ".gradle", ".idea", "node_modules", "__pycache__", ".engine"}
SKIPPED_PATHS = ("LICENSE", ".claude/skills/lionengine", ".agents/skills/lionengine", ".claude/worktrees")
SOURCE_ROOT = re.compile(r"(^|/)src/[^/]+/(java|resources)$")
MAX_TEXT = 2 * 1024 * 1024


def fail(message):
    sys.exit(f"rename-project: {message}")


def parse(argv):
    parser = argparse.ArgumentParser(description="Rename the project identity.")
    parser.add_argument("name", help="artifact name, lowercase and hyphenated: stellar-rush")
    parser.add_argument("package", help="Java package and application ID: com.example.stellar")
    parser.add_argument("title", help="display name, letters and digits with single spaces or hyphens: Stellar Rush")
    parser.add_argument("--repository", help="GitHub repository OWNER/REPO of the badges, URLs and SonarCloud project")
    parser.add_argument("--root", default=".", help=argparse.SUPPRESS)
    args = parser.parse_args(argv)
    if not NAME.match(args.name) or len(args.name) > 40:
        fail(f"invalid name {args.name!r}: lowercase letters and digits separated by single hyphens")
    if not PACKAGE.match(args.package) or len(args.package) > 100 or KEYWORDS & set(args.package.split(".")):
        fail(f"invalid package {args.package!r}: two or more lowercase segments, no Java keyword")
    if not TITLE.match(args.title) or len(args.title) > 40:
        fail(f"invalid title {args.title!r}: letters and digits separated by single spaces or hyphens")
    if not app_name(args.title):
        fail(f"invalid title {args.title!r}: no ASCII letter or digit for the application name")
    if args.repository is not None and not REPOSITORY.match(args.repository):
        fail(f"invalid repository {args.repository!r}: OWNER/REPO")
    return args


def app_name(title):
    """Return the application name of a title: its ASCII letters and digits, without spaces."""
    ascii_title = unicodedata.normalize("NFKD", title).encode("ascii", "ignore").decode("ascii")
    return re.sub(r"[^A-Za-z0-9]", "", ascii_title)


def read(root, path, pattern):
    match = re.search(pattern, (root / path).read_text(encoding="utf-8"), re.M)
    if match is None:
        fail(f"cannot read the current identity in {path}")
    return match[1]


def current(root):
    """Return the current name, package, title and repository of the project."""
    return (read(root, "android/settings.gradle.kts", r'^rootProject\.name = "([^"]+)"'),
            read(root, "android/build.gradle.kts", r'^\s*namespace = "([^"]+)"'),
            read(root, "android/src/main/AndroidManifest.xml", r'android:label="([^"]+)"'),
            read(root, "pom.xml", r"<url>https://github\.com/([^<]+)</url>"))


def origin(root):
    """Return the GitHub repository of the origin remote, or None."""
    try:
        url = subprocess.run(["git", "-C", str(root), "remote", "get-url", "origin"], capture_output=True,
                             text=True, check=False).stdout.strip()
    except OSError:
        return None
    match = re.search(r"github\.com[:/]([A-Za-z0-9-]+/[A-Za-z0-9._-]+?)(\.git)?$", url)
    return match[1] if match else None


def rules(old, new):
    """Return the (pattern, replacement, file filter) rules from the old identity to the new one."""
    (old_name, old_package, old_title, old_repository), (name, package, title, repository) = old, new
    o_name, o_title, o_app = re.escape(old_name), re.escape(old_title), re.escape(app_name(old_title))
    (o_owner, o_project), (owner, project) = map(re.escape, old_repository.split("/")), repository.split("/")
    everywhere = None
    return [
        (rf"(?<![\w.]){re.escape(old_package)}(?!\w)", package, everywhere),
        (rf"(?<![\w.-]){re.escape(old_package.replace('.', '/'))}(?!\w)", package.replace(".", "/"), everywhere),
        (rf"(?<![\w.-]){re.escape(old_repository)}(?![\w.-])", repository, everywhere),
        # The repository in the URL of a badge, the SonarCloud project key and organization.
        (rf"(?<=%2F){o_owner}%2F{o_project}(?=%2F)", f"{owner}%2F{project}", everywhere),
        (rf"(?<![\w.-]){o_owner}_{o_project}(?![\w.-])", f"{owner}_{project}", everywhere),
        (rf"(sonar\.organization=|ORGANIZATION = \"){o_owner}(?![\w.-])", rf"\g<1>{owner}", everywhere),
        (rf"(?<![\w.-]){o_name}(?=-(game|desktop|editor|debug|web|ios)\b)", name, everywhere),
        (rf"(?<![\w.-]){o_name}(?=\.(jar|apk|png)\b)", name, everywhere),
        (rf"<(artifactId|finalName)>{o_name}</", rf"<\1>{name}</", everywhere),
        (rf'rootProject\.name = "{o_name}"', f'rootProject.name = "{name}"', everywhere),
        (rf"<name>{o_title}(?=( Game| Desktop| Editor)?</name>)", f"<name>{title}", everywhere),
        (rf'android:label="{o_title}"', f'android:label="{title}"', everywhere),
        (rf'"@title@", "{o_title}"', f'"@title@", "{title}"', everywhere),
        (rf'"game\.title": "{o_title}"', f'"game.title": {json.dumps(title, ensure_ascii=False)}', everywhere),
        (rf"^(#+ .*?)(?<!\w){o_title}(?!\w)", rf"\g<1>{title}", lambda p: p.suffix == ".md"),
        (rf"<string>{o_title}</string>", f"<string>{title}</string>", lambda p: p.suffix == ".plist"),
        (rf"(?<![\w-]){o_app}(?![\w])", app_name(title),
         lambda p: p.suffix in (".yml", ".yaml", ".plist") or p.name in ("build.gradle.kts", "check-ios.py")),
        (rf"(?<!\w){o_title}( Project)?(?= Version)", title, lambda p: "ISSUE_TEMPLATE" in p.parts),
    ]


def text_files(root):
    """Yield the text files of the project that may be renamed."""
    for path in sorted(root.rglob("*")):
        relative = path.relative_to(root).as_posix()
        if set(path.relative_to(root).parts) & SKIPPED_FOLDERS or not path.is_file():
            continue
        if any(relative == skipped or relative.startswith(skipped + "/") for skipped in SKIPPED_PATHS):
            continue
        if path.stat().st_size > MAX_TEXT:
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        yield path, text


def replace(root, old, new):
    """Replace the identifiers in the text files; return the number of files changed."""
    compiled = [(re.compile(pattern, re.M), replacement, accept) for pattern, replacement, accept in rules(old, new)]
    changed = 0
    for path, text in text_files(root):
        result = text
        for pattern, replacement, accept in compiled:
            if accept is None or accept(path.relative_to(root)):
                result = pattern.sub(replacement, result)
        if result != text:
            path.write_text(result, encoding="utf-8", newline="")
            changed += 1
    return changed


def move_packages(root, old_package, package):
    """Move the package folders of every source root; return the number moved."""
    old_path, new_path = Path(*old_package.split(".")), Path(*package.split("."))
    moved = 0
    for source in sorted(p for p in root.rglob("*") if p.is_dir() and SOURCE_ROOT.search(p.relative_to(root).as_posix())
                         and not set(p.relative_to(root).parts) & SKIPPED_FOLDERS
                         and not p.relative_to(root).as_posix().startswith(SKIPPED_PATHS)):
        folder = source / old_path
        if old_path == new_path or not folder.is_dir():
            continue
        staging = source / ".rename-project"
        shutil.move(str(folder), str(staging))
        parent = folder.parent
        while parent != source and not any(parent.iterdir()):
            parent.rmdir()
            parent = parent.parent
        (source / new_path).parent.mkdir(parents=True, exist_ok=True)
        if (source / new_path).exists():
            fail(f"{source / new_path} exists already")
        shutil.move(str(staging), str(source / new_path))
        moved += 1
    return moved


def main(argv):
    args = parse(argv)
    root = Path(args.root).resolve()
    old = current(root)
    repository = args.repository or origin(root)
    if repository is None or repository == old[3] and args.repository is None:
        repository = old[3]
        print(f"Repository kept as {repository}: give --repository OWNER/REPO to change the badges and URLs")
    new = (args.name, args.package, args.title, repository)
    if old == new:
        print("Nothing to change: the project has this identity")
        return 0
    moved = move_packages(root, old[1], new[1])
    changed = replace(root, old, new)
    print(f"Renamed {old[0]} {old[1]} {old[2]!r} to {new[0]} {new[1]} {new[2]!r}: "
          f"{changed} file(s) changed, {moved} package folder(s) moved")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
