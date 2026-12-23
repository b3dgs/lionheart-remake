---
name: showcase-creation
description: Turn the template into a new playable game or scene.
---

# showcase-creation

1. Define the first frame, controls and exit behavior in docs/game.md.
2. Rename packages and IDs with `scripts/rename-project.py`. Add a deterministic update rule and headless test.
3. Submit the scene through the shared renderer and revise the check of the first scene (`game/src/test/resources/first-scene-check.json`) for both targets.
