# Batches

What is still to do, and how a session starts it. One line to paste starts a session. The session reads this page, then only its own
block. How the game is made today is in [architecture.md](../architecture.md) and [game.md](../game.md); what was done, and how, is in git
and the merged pull requests, never here. Format and rules are those of LionEngine (`docs/agent-workflow.md`, `docs/templates/` of
`b3dgs/lionengine`).

## What to start, and when

The order is a proposal: the owner chooses. One session at a time, but G31 can run beside any other. A session starts when what its last
column names is there. The blocks are in [game-6-more.md](game-6-more.md), those of the Desert in [game-7-desert.md](game-7-desert.md).

| Order | Session | Orchestrator | Paste | After |
|---|---|---|---|---|
| 1 | G26, beginner levels | Opus, high | `Run batch G26 of docs/batches/game-6-more.md.` | |
| 2 | G31, debug view of the development build | Opus, high | `Run batch G31 of docs/batches/game-6-more.md.` | |
| 3 | G33, routes of the hard levels | Opus, high | `Run batch G33 of docs/batches/game-6-more.md.` | |
| 4 | G36, leftovers of the code | Opus, high | `Run batch G36 of docs/batches/game-6-more.md.` | |
| 5 | G32, themes | Opus, high | `Run batch G32 of docs/batches/game-6-more.md.` | |
| 6 | G34, gamepad on the desktop, safe area. **You try it** with a pad | Opus, high | `Run batch G34 of docs/batches/game-6-more.md.` | |
| 7 | G29, battle, then versus, co-op, network: one session each. **You play** each before the next | Opus, high | `Run mode <battle, versus, co-op or network> of batch G29 of docs/batches/game-6-more.md.` | The owner played the mode before it (the speedrun for the battle). Versus, co-op: G34 |
| 8 | G35, sound of the remake, sword level | Opus, high | `Run batch G35 of docs/batches/game-6-more.md.` | The two decisions of the owner ([game.md](../game.md), "Waiting for the owner") |
| 9 | G37 to G39, the Desert: a new world. **You play** | Opus, high | `Run batches G37, G38 and G39 of docs/batches/game-7-desert.md. Mode: sequential.` | |

## Which model does what

The orchestrator starts each batch as a subagent with the model and effort of its block. It writes no code itself, except to join the batches.

| Model, effort | For |
|---|---|
| Haiku, low | Checks, stale mentions, reading CI logs (`docs-checker`) |
| Sonnet, low | Questions on the original (`spec-reader`) |
| Sonnet, medium | Work on a decided contract, converters, tests (`batch-sonnet`, `test-writer`) |
| Opus, high | New contract, gameplay, engine API (`batch-opus`) |
| Opus, xhigh | A decision that binds every later batch |
| Fable, high | An integrated review of the whole game |

A batch that proves harder than its model stops and goes one model up. It is never forced.

## Shared header: give it to every subagent

```text
You work unattended on the branch given by the lead. Earlier batches may already be on it: build on them.
AGENTS.md is binding (read it only if it is not in your context), and docs/game.md "Rules of the code". For the engine, use the lionengine skill only.
Read only what your block lists. Find a section of the specs with grep in docs/reference/INDEX.tsv, then read its lines only. For a single fact
ask the spec-reader subagent. Never read a whole spec, a whole table of original/ or a build log: write long output to a file and read its end.
Change only your declared files. A need outside of them goes to the lead, with the exact change wanted.
Unit tests for each rule, headless, with the numbers of the specs. Never skip or disable a test.
A capability the engine lacks: stop this part, report game need, code you would like to write, engine revision. No workaround.
A choice nobody made: take the simplest, write it in docs/game.md under "Open points" as TO BE DEFINED, continue.
Text of the player: strings files, six languages. Everything else in English.
Before the end: mvn -B verify on your modules must pass. One signed Conventional Commit. Never push.
Report in 30 lines at most: done, partial or gap for each item, commands run with their result, files changed, commit.
```

## What the orchestrator does

1. Reads this page, its file, `docs/game.md` and `docs/architecture.md`. Not the specs.
2. A batch cut in several blocks gets a run file here, from [the template](../templates/orchestration-run.md). In parallel mode, runs
   `python3 -I scripts/dispatch-check.py` on it. One worktree per subagent; it starts from main, so each block starts with a fast-forward to
   the run branch.
3. Merges one batch at a time, in the order of the file. Builds after each. Sends a gap to the next batch that can close it.
4. At the end: full build, checks of the scripts, one pull request. Its text holds a report per batch, the gaps, and the tokens per batch.
5. When the table says "You play": the pull request says where the packages are, what to try in 10 lines at most, and what is known to be missing.
   The owner's remarks are done in the same session, then it is merged.
6. Brings the documents to the present state in the pull request of the run: they are the memory between sessions. `docs/architecture.md`,
   `docs/game.md` and the pages concerned say what is true now, without the name of a batch nor a date. The batches done leave the batch
   file and the table above (the file goes when none is left in it). The run removes its own run file in its last commit, once what the
   next sessions need is in those documents: a gap or a remark of the owner not done goes to the batch that owns it, or to `docs/game.md`.
7. Keeps the game in line with the specs (owner). `docs/reference` is generated from a private repository and never
   edited here. When a spec was missing, unclear or wrong, or a fix departs from the original: what the original does and what was
   decided go in `docs/game.md`, a departure decided by the owner in `docs/requirements.md`, and the pull request lists, under
   "For the reference repository", the exact question or correction for the owner to send there; `docs/game.md` keeps those not answered
   yet in its section of the same name. A fix that only follows a spec
   gap is named so, not called a bug.
8. On the software emulator, closes the dialog "System UI isn't responding" (Wait) before `scripts/check-android.py`.
