# Batches

One line to paste starts a session. The session reads this page, then only its own file. Format and rules are those of LionEngine
(`docs/agent-workflow.md`, `docs/templates/` of `b3dgs/lionengine`).

## What to start, and when

Same line of the table: can run at the same time, in different sessions.

| Order | Session | Repository | Orchestrator | Paste | After |
|---|---|---|---|---|---|
| 1 | S, sample project ready | sample-project | Opus, high | `Run batch S of <B>sample-project.md. Mode: parallel (max 2).` | |
| 1 | E0, engine pages to validate | lionengine | Opus, xhigh | `Run batch E0 of <B>engine.md.` | |
| 2 | R0, clean start | lionheart-remake | Sonnet, medium | `Run batch R0 of docs/batches/repository.md.` | S |
| 2 | E1, E5 | lionengine | Opus, high | `Run batches E1 and E5 of <B>engine.md. Mode: parallel (max 2).` | E0 validated |
| 3 | G01 to G05, foundation | lionheart-remake | Opus, high | `Run docs/batches/game-1-foundation.md. Mode: parallel (max 3).` | R0 |
| 3 | E2, E3, E8a | lionengine | Opus, high | `Run batches E2, E3 and E8a of <B>engine.md. Mode: parallel (max 2).` | E1 |
| 4 | G06 to G11, hero. **You play** | lionheart-remake | Opus, high | `Run docs/batches/game-2-hero.md. Mode: parallel (max 3).` | G05, E3, E5 |
| 4 | E4, E6, E9 | lionengine | Opus, high | `Run batches E4, E6 and E9 of <B>engine.md. Mode: parallel (max 3).` | E3, E8a |
| 5 | G12, G13, stage 1_1. **You play** | lionheart-remake | Opus, high | `Run batches G12 and G13 of docs/batches/game-3-swamp.md. Mode: parallel (max 2).` | G11 |
| 5 | E7, E8b, editor | lionengine | Opus, high | `Run batches E7 and E8b of <B>engine.md. Mode: sequential.` | E4, E6 |
| 6 | G14, brush. **You judge** | lionheart-remake | Opus, high | `Run batch G14 of docs/batches/game-3-swamp.md.` | G13, E7, E8b |
| 6 | G15 to G20, other worlds. **You play** | lionheart-remake | Opus, high | `Run docs/batches/game-4-worlds.md. Mode: parallel (max 3).` | G13 |
| 7 | G21 to G24, menu, intro, extro, review. **You play** | lionheart-remake | Fable, high | `Run docs/batches/game-5-screens.md. Mode: parallel (max 3).` | G20 |
| 8 | G25 to G30, Underworld and the rest | lionheart-remake | Opus, high | `Run batch <n> of docs/batches/game-6-more.md.` | G24, E9 |

`<B>` is `https://raw.githubusercontent.com/b3dgs/lionheart-remake/main/docs/batches/`.
To spend fewer tokens per day, replace the mode by `sequential`, or name fewer batches.

## Which model does what

The orchestrator starts each batch as a subagent with the model and effort of its block. It writes no code itself, except to join the batches.

| Model, effort | For |
|---|---|
| Haiku, low | Checks, stale mentions, reading CI logs (`docs-checker`) |
| Sonnet, low | Questions on the original (`spec-reader`) |
| Sonnet, medium | Work on a decided contract, converters, tests (`batch-sonnet`, `test-writer`) |
| Opus, high | New contract, gameplay, engine API (`batch-opus`) |
| Opus, xhigh | Two decisions that bind everything: E0, G01 |
| Fable, high | Integrated review of G24 |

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
2. In parallel mode, runs `python3 -I scripts/dispatch-check.py` on the blocks. One worktree per subagent.
3. Merges one batch at a time, in the order of the file. Builds after each. Sends a gap to the next batch that can close it.
4. At the end: full build, checks of the scripts, one pull request. Its text holds a report per batch, the gaps, and the tokens per batch.
5. When the table says "You play": the pull request says where the packages are, what to try in 10 lines at most, and what is known to be missing.
   The owner's remarks are done in the same session, then it is merged.
6. Updates the state below in the pull request. It is the memory between sessions: short facts, no story.

## State

| Batch | State | Facts the next batches need |
|---|---|---|
| | | |
