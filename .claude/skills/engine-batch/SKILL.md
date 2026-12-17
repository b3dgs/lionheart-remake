---
name: engine-batch
description: Update LionEngine dependencies or use a new engine capability.
---

# engine-batch

1. Find the task in the [lionengine](../lionengine/SKILL.md) skill and identify the smallest module exposing the API.
2. Align Maven, Gradle and the pin in `scripts/engine.env`. Keep platform classes out of game.
   After moving the pinned revision, run `python3 -I scripts/engine-pack.py` and commit the new pack with it.
3. Run `bash scripts/install-engine.sh` (the pinned revision, all modules), then build from a clean tree. Report resolution failures separately.
