---
name: project-orchestration
description: Plan a game change spanning modules or agents.
---

# project-orchestration

1. Map the brief to a requirement in docs/requirements.md and list unknowns.
2. Split by file ownership and agree on shared signatures before editing.
3. Write the batches from `docs/templates/orchestration-run.md`, check them with `python3 -I scripts/dispatch-check.py`, and route models as in `docs/agent-workflow.md`.
4. Integrate one change at a time. Review both platform checks and summarize gaps.
