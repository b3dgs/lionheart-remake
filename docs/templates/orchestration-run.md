# Template: orchestration run

The file of one run, stored in [docs/batches](../batches/README.md) while the run goes on, and checked with `python3 -I scripts/dispatch-check.py <file>`. It holds the orchestrator line, the subagent header, one block per batch ([batch template](batch.md)) and the final pass. The orchestrator puts the subagent header at the top of every subagent prompt; the header does not apply to the orchestrating session, which follows the orchestrator line.

## Run file

```text
# Run: <topic>
Mode: <sequential | parallel (max <N>)>
Branch: <branch>

Orchestrator: when every batch passes its checks, merge their commits on <branch>, run `python3 -I scripts/check-sonar.py` and fix what it reports, then push it and open one pull request, ready for review.

Subagent header: You are a subagent of this run. You work unattended in your own worktree on <branch>. AGENTS.md is binding. Read only the files you need, edit only "Files you may edit", run the stated checks and the build of the changed modules (mvn -B -q verify), send long output to a file, commit in English with the trailers given; subagents never push, the orchestrator does. Report in at most 30 lines: per item done, partial or gap, commands with results, commit hash.

## S1: <title>
Model: Sonnet. Effort: medium (<reason>). Depends on: nothing.
Files you may edit: `<a>/**`, `<b>.md`.

- <task>

Acceptance: <result>.

## S2: <title>
Model: Opus. Effort: high (<reason>). Depends on: S1.
Files you may edit: `<c>/**`.

- <task>

Acceptance: <result>.
```

## Final pass

- [ ] Every batch reported; each gap is routed to a later batch.
- [ ] The branch is not behind `main`.
- [ ] `mvn -B verify`, `python3 -I scripts/check-docs.py` and the checks of the changed areas pass.
- [ ] Each case across systems has one owning block ([batch template](batch.md)), each changed stage its playtest expectations of
      effects and poses, each display change its screenshots of every scene in every display mode.
- [ ] The documents in the present state: what the next sessions need is in `docs/architecture.md`, `docs/game.md` or the page of its
      subject, without the name of a batch nor a date; each gap and each remark of the owner not done is in the batch that owns it or
      in `docs/game.md`; the batches done are out of the batch file and of its table; the last commit removes this run file.
- [ ] One pull request against `main`, with a report per batch; CI green.
