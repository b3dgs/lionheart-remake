"""Copy or check the LionEngine agent pack of the pinned engine revision.

The pack is the folder docs/agent-pack of the engine repository: what an agent
needs to use the engine API, without an engine checkout. Its copy is the skill
.claude/skills/lionengine, with the revision it was taken at in ENGINE-REVISION.
The pinned revision is ENGINE_REF of scripts/engine.env.

    python3 -I scripts/engine-pack.py [--engine DIR]          replace the copy
    python3 -I scripts/engine-pack.py --check [--engine DIR]  compare, change nothing

With --engine, the pack is read from that engine checkout, which must be at the
pinned revision. Without it, an update downloads only the pack from GitHub with
git, and a check compares the recorded revision alone.
"""
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parent.parent
PIN = ROOT / "scripts/engine.env"
COPY = ROOT / ".claude/skills/lionengine"
STAMP = "ENGINE-REVISION"
SOURCE = "docs/agent-pack"
REMOTE = "https://github.com/b3dgs/lionengine.git"


def git(folder, *arguments):
    """Run git in a folder and return its output."""
    result = subprocess.run(["git", "-C", str(folder), *arguments], capture_output=True, text=True, check=False)
    if result.returncode:
        sys.exit(f"git {' '.join(arguments)} failed: {result.stderr.strip()}")
    return result.stdout.strip()


def pinned():
    """Return the engine revision the build is pinned to."""
    return re.search(r"^ENGINE_REF=([0-9a-f]{40})$", PIN.read_text(encoding="utf-8"), re.M)[1]


def files(folder):
    """Return {relative path: bytes} of a pack folder, without the revision stamp."""
    return {path.relative_to(folder).as_posix(): path.read_bytes()
            for path in sorted(folder.rglob("*")) if path.is_file() and path.name != STAMP}


def checkout_pack(engine, revision):
    """Return the pack folder of an engine checkout, which must be at the pinned revision."""
    head = git(engine, "rev-parse", "HEAD")
    if head != revision:
        sys.exit(f"{engine} is at {head}, the pinned revision is {revision}")
    if git(engine, "status", "--porcelain", "--", SOURCE):
        sys.exit(f"{engine}/{SOURCE} has local changes")
    return Path(engine) / SOURCE


def download_pack(revision, work):
    """Fetch only the pack of a revision from GitHub into a work folder and return its folder."""
    git(work, "init", "-q")
    git(work, "remote", "add", "origin", REMOTE)
    git(work, "sparse-checkout", "set", SOURCE)
    git(work, "fetch", "-q", "--depth", "1", "--filter=blob:none", "origin", revision)
    git(work, "checkout", "-q", "FETCH_HEAD")
    return Path(work) / SOURCE


def main(arguments):
    """Replace or check the copy; return the exit code."""
    check = "--check" in arguments
    engine = arguments[arguments.index("--engine") + 1] if "--engine" in arguments else None
    revision = pinned()
    recorded = (COPY / STAMP).read_text(encoding="utf-8").strip() if (COPY / STAMP).is_file() else None
    if check and recorded != revision:
        print(f"{COPY.relative_to(ROOT)} is the pack of {recorded}, the pinned revision is {revision}: "
              "run python3 -I scripts/engine-pack.py")
        return 1
    if check and engine is None:
        print(f"OK: the agent pack is recorded at the pinned revision {revision}.")
        return 0
    with tempfile.TemporaryDirectory() as work:
        pack = checkout_pack(engine, revision) if engine else download_pack(revision, work)
        if not (pack / "SKILL.md").is_file():
            sys.exit(f"the engine revision {revision} has no {SOURCE}")
        expected = files(pack)
        if check:
            actual = files(COPY)
            different = sorted(name for name in expected.keys() | actual.keys()
                               if expected.get(name) != actual.get(name))
            for name in different:
                print(f"differs from the engine: {COPY.relative_to(ROOT)}/{name}")
            print("run python3 -I scripts/engine-pack.py" if different
                  else f"OK: the agent pack is the one of the pinned revision {revision} ({len(expected)} files).")
            return 1 if different else 0
        if COPY.exists():
            shutil.rmtree(COPY)
        for name, content in expected.items():
            target = COPY / name
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(content)
        (COPY / STAMP).write_text(revision + "\n", encoding="utf-8")
    print(f"Copied the agent pack of {revision} to {COPY.relative_to(ROOT)} ({len(expected)} files).")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
