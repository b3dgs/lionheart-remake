# R0: clean start of lionheart-remake

Model: Sonnet. Effort: medium (mechanical, but nothing may be lost). Alone, no subagent.

Depends on: batch S merged. Branch `old` exists and holds the old game. `main` is the default branch.

Check first, and stop if one is false:
- `git ls-remote origin old` gives a commit, and `git merge-base --is-ancestor 46c2eeb7 origin/old` succeeds.
- `sha256sum -c docs/reference/EXPORT.sha256` passes on `main`.

Scope:
- Keep: the files of `docs/reference/EXPORT.sha256`, `docs/reference/EXPORT.sha256`, `docs/reference/README.md`, `docs/game.md`, `docs/batches/**`,
  `original/README.md`, `original/provenance.json`, `.claude/agents/spec-reader.md`, `LICENSE`, `.git`. Remove every other file from `main`.
- Copy the content of `b3dgs/sample-project` at the last commit of its `main`, without its history. Files kept above win, `docs/game.md` included.
- Run `scripts/rename-project.py` : name `lionheart-remake`, package `com.b3dgs.lionheart`, title `Lionheart Remake`. The application id of Android is the
  one of the old game (`git grep applicationId origin/old`), so that an installed game is updated.
- `AGENTS.md`: the game, then `docs/game.md`, `docs/reference/README.md` and `docs/batches/README.md` in "Read first". Names of files under `original/` are exempt from
  the asset naming rule. `original/` is never put in a package.
- `README.md`: what the remake is, how to build, where the old game is (branch `old`, releases up to `v1.3.0`). No picture yet.
- `.gitattributes`: `original/** -text`, so that the sums stay right.

Acceptance: `mvn -B verify` passes; desktop and Android show the first scene; the sums of `EXPORT.sha256` still pass; the long build is green.

Report to the owner: open pull requests and issues of the old game, one line each, with a proposal (close, keep). Close none.
