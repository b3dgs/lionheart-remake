---
name: ci-improvement
description: Change workflows, toolchains or build caching.
---

# ci-improvement

1. Reproduce the failing job locally with the recorded JDK and the engine revision of `scripts/engine.env` (`bash scripts/install-engine.sh`).
2. Pin action revisions, use read-only permissions and keep credentials out of build steps.
3. Validate workflow syntax and run affected commands. Check artifacts and required job conclusions.
