---
name: project-orchestration
description: Plan and deliver a change of the game that spans modules or needs several agents: from the owner's words to batches with declared files, run in worktrees, merged on one branch and delivered as one pull request. Use it when a request is larger than one batch, or asks for a plan.
---

# Plan and deliver a large request

- [ ] 1. The brief is the owner's words. A request for a plan or a discussion changes no file: answer and stop.
- [ ] 2. Map it to the documents: the requirement or the section of `docs/game.md` it changes, what is already
  decided, what is left open. Ask the open points in one round, each with a recommendation; a design choice is the
  owner's, recorded in `docs/game.md`.
- [ ] 3. Check the pin first ([engine-batch](../engine-batch/SKILL.md)): a pin move is the first commit, alone.
- [ ] 4. Write the run from [the run template](../../../docs/templates/orchestration-run.md): one block per batch
  ([batch template](../../../docs/templates/batch.md)) with its model, the files it may edit, its tasks and an
  observable acceptance. Split by files, never two batches on one file; give each case that spans two systems to
  exactly one batch. `python3 -I scripts/dispatch-check.py <run file>` refuses overlapping sets.
- [ ] 5. Route each batch as [docs/agent-workflow.md](../../../docs/agent-workflow.md) says: checks and sweeps to
  `docs-checker`, tests and mechanical steps to `test-writer` or `batch-sonnet`, design, rendering and cross-module
  work to `batch-opus`.
- [ ] 6. Parallel batches each get a worktree and a branch: `git worktree add ../wt/<id> -b batch/<id>`. They share
  the processors: no more batches at once than half of them when each runs the tests. A subagent never pushes, never
  runs `install-engine.sh`, never moves the pin, and reports in a few lines: per item done, partial or gap, the test
  that failed before the fix, the commands with their result, the commit.
- [ ] 7. A defect batch writes the failing test first; a finding it cannot make fail is reported as not a defect.
- [ ] 8. Integrate one batch at a time on the one branch (`git cherry-pick <commit>`), read its diff, run its
  tests, and only then start what depends on it. Shared documents are edited by the orchestrator, after the batches.
- [ ] 9. Final pass of the run template, then the pre-push sequence of [game-batch](../game-batch/SKILL.md) section 4:
  `mvn -B verify`, the display and Android checks, the scripts, Sonar. One pull request, ready for review, with a
  report per batch; say what was not run and what waits for the owner.
- [ ] 10. When other sessions have branches for `main`, open the pull request on its turn of
  [the merge queue](../../../docs/agent-workflow.md#landing-parallel-branches).
- [ ] 11. Remove the worktrees and the batch branches (`git worktree remove`, `git branch -D`), and the run file in
  the last commit, once what the next sessions need is in the documents.
