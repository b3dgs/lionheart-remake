# Template: batch block

One batch of an orchestration run. Copy it, fill the angle brackets, delete empty lines. Keep it short: every line costs tokens at each read. "Files you may edit" is checked by `scripts/dispatch-check.py`: comma-separated paths or globs, backticks optional.

```text
## <id>: <title>
Model: <Sonnet | Opus | Haiku>. Effort: <low | medium | high> (<one reason>, docs/agent-workflow.md "Model routing"). Depends on: <batch ids | nothing>.
Files you may edit: `<folder>/**`, `<file>`.

- <task, with the exact files to read>
- <task>

Owns across systems: <cases that span two systems this batch answers for, e.g. "hero on the platforms", "sound of a pickup" | none>.

Acceptance: <observable result: a test name, a command that ends OK>. A change of the play adds an expectation to the playtest of the stage
(a sound, a pose or a contact seen at least once). A change of the display shows each scene (loading, play, menu) in each display mode
(wide, base, `--original`) in a screenshot named in the report.
```

Three checks the owner asked for after the play of 1-1 (2026-12-19), each case that fell between two batches:
1. **One owner per case across systems.** Hero and object, pickup and sound, actor and water: the block that touches either side names
   the case in "Owns across systems" and tests it; the orchestrator gives each such case to exactly one block.
2. **Playtests check what happens, not only how far.** Besides the distance and the restarts, the playtest of a stage expects at least
   once the effects and poses its route meets (`docs/levels.md` "What a playtest expects").
3. **Every display mode is looked at.** A display change is checked by a screenshot of each scene in each mode, not only of the play.
