"""Check template links, agent entry points and version alignment."""
from pathlib import Path
import re
import sys

errors = []
for page in Path(".").rglob("*.md"):
    if set(page.parts) & {".engine", ".gradle", "target", "build", ".git", "node_modules", "lionengine"}:
        continue
    for target in re.findall(r'\]\(([^)# ]+)', page.read_text(encoding="utf-8")):
        if "://" not in target and not (page.parent / target).exists():
            errors.append(f"{page} links to missing {target}")
for folder in (".", "game", "desktop", "android", "web", "ios", "editor", "convert"):
    if (Path(folder) / "CLAUDE.md").read_text(encoding="utf-8").strip() != "@AGENTS.md":
        errors.append(f"Missing agent import in {folder}")
for skill in Path(".claude/skills").glob("*/SKILL.md"):
    if not (Path(".agents/skills") / skill.parent.name / skill.name).exists():
        errors.append(f"Missing agent entry for {skill}")
version = re.search(r"<lionengine.version>([^<]+)", Path("pom.xml").read_text(encoding="utf-8"))[1]
for path in ("README.md", "AGENTS.md", "android/build.gradle.kts", "web/build.gradle.kts",
             "ios/build.gradle.kts"):
    if version not in Path(path).read_text(encoding="utf-8"):
        errors.append(f"Check engine version in {path}")
pin = re.search(r"^ENGINE_REF=([0-9a-f]{40})$", Path("scripts/engine.env").read_text(encoding="utf-8"), re.M)[1]
stamp = Path(".claude/skills/lionengine/ENGINE-REVISION")
if not stamp.is_file() or stamp.read_text(encoding="utf-8").strip() != pin:
    errors.append(f"Run scripts/engine-pack.py: the agent pack is not the one of the pinned revision {pin}")
if "scripts/install-engine.sh" not in Path("README.md").read_text(encoding="utf-8"):
    errors.append("README.md must install the engine with scripts/install-engine.sh")
if errors:
    sys.exit("\n".join(errors))
