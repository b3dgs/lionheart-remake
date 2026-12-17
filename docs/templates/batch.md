# Template: batch block

One batch of an orchestration run. Copy it, fill the angle brackets, delete empty lines. Keep it short: every line costs tokens at each read. "Files you may edit" is checked by `scripts/dispatch-check.py`: comma-separated paths or globs, backticks optional.

```text
## <id>: <title>
Model: <Sonnet | Opus | Haiku>. Effort: <low | medium | high> (<one reason>, docs/agent-workflow.md "Model routing"). Depends on: <batch ids | nothing>.
Files you may edit: `<folder>/**`, `<file>`.

- <task, with the exact files to read>
- <task>

Acceptance: <observable result: a test name, a command that ends OK>.
```
