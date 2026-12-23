# Agent workflow

How agents split the work of this repository. [AGENTS.md](../AGENTS.md) holds the rules every agent follows; this page holds the routing. The repository is the shared memory: a hand-off is a commit and a batch file, never a chat summary.

## Model routing

| Kind of batch | Model, effort | Agent |
|---|---|---|
| Documentation sweep, running checks, reading CI logs | Haiku, low | `docs-checker` |
| Tests, checkstyle fixes, a step of an agreed design, CI or script edits | Sonnet, medium | `test-writer`, `batch-sonnet` |
| New game rule or scene, engine integration, rendering, a design choice, a cross-module change | Opus, high | `batch-opus` |

Raise the effort for one reason that the block states (a subtle lifecycle, a concurrency issue). Lower it when the task is mechanical.

## One orchestrator, one branch, one pull request

One session orchestrates a run: it plans the batches from [the run template](templates/orchestration-run.md), starts each as a subagent, merges their commits on one branch, pushes it and opens one pull request, as the orchestrator line of the run file says. The subagents of a run never push and never open pull requests: the subagent header of the run file, at the top of each subagent prompt, says so. The run file is in [docs/batches](batches/README.md) while the run goes on.

The documents say what is true now; git and the merged pull requests keep the history. So the pull request of a run brings [architecture.md](architecture.md), [game.md](game.md) and the pages concerned to the present state, removes from the batch file the batches it did (the file when none is left) with their rows of [batches/README.md](batches/README.md), and removes its own run file in its last commit, once what the next sessions need is in those documents.

## Parallel batches

- Every batch declares its files in "Files you may edit" and its dependencies in "Depends on".
- Parallel batches have no overlapping declared files (a folder and a file in it overlap). A batch that depends on another, directly or not, does not run in parallel with it.
- One git worktree per parallel subagent. A file outside the declared set is reported, not edited.
- Check the run before starting: `python3 -I scripts/dispatch-check.py docs/batches/<run>.md` (exit 1 lists each overlapping pair).

## Reports and tokens

- A report has at most 30 lines: per item done, partial or gap, the commands with their result, the commit. No diff, no file content.
- Long output goes to a file; read only the failing lines.
- Read exact files, search before reading, and read a long document by section.

A batch block is written from [the batch template](templates/batch.md).
