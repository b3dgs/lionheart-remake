# Run: G24c, second round of the owner's playtest

Mode: sequential (owner, 2026-12-21), after the batch C1 of [run-airship-colours.md](run-airship-colours.md): D1, then D2, then
D3, each in its own worktree started from the run branch with the batch before it merged.
Branch: `claude/nifty-hypatia-zkulru`. Source: the owner's notes of 2026-12-21 after playing the build of #407. Each item quotes
one note.

Orchestrator and subagent header: those of [run-playtest-review.md](run-playtest-review.md).

## D1: world 1, tongue riser and the 1_e boss area
Model: Opus. Effort: high (offsets of composed actors, camera, drawing order). Depends on: C1.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/ground/**`, `game/src/main/java/com/b3dgs/lionheart/actor/part/**`, `game/src/test/java/com/b3dgs/lionheart/actor/ground/**`, `game/src/test/java/com/b3dgs/lionheart/actor/part/**`, `game/src/main/resources/worlds/world-1/**`, `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/test/java/com/b3dgs/lionheart/stage/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/level/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/level/**`

- "tongue-riser (world 1): horizontal offset incorrect when pointing left (mirror offset maybe)."
- "passive-part-4 of the tongue-riser: offset incorrect on spawn (end part)."
- "Stage 1_e must lock the camera left on the border of the boss area as the new left limit (it is still possible to scroll and
  see the block-crawler)."
- "Stage 1_e: the boss explosion must be behind the map, as the boss is, to keep the drawing consistent."

## D2: bosses of 4_e and 7_e
Model: Opus. Effort: high (boss scripts against the spec, pictures, colours). Depends on: D1.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/boss/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/**`, `game/src/main/resources/worlds/world-4/**`, `game/src/main/resources/worlds/world-7/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World4*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World7*.java`, `convert/src/main/java/com/b3dgs/lionheart/convert/picture/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/picture/**`

- "Stage 4_e: the boss head is shown only at the end of its spawn (the limbs are seen first without the head); everything must be
  visible while it moves on top, before the attack phase."
- "Stage 4_e: the boss is drawn in the wrong layer: it seems hidden by the last tiles at the bottom, up to the top of the door of
  the boss area for example."
- "Stage 7_e, first boss: still wrong (not the same path, no flight up and down)."
- "Stage 7_e, second boss: wrong colours, animation, and direction of its jump depending on the action of the hero; the 4 posts
  (pillars) are still drawn and move up and down after the first boss is killed."
- "Stage 7_e, final boss: wrong walk before the transform, wrong frames after it (the man is still drawn, not the monster), wrong
  colours of the monster (as the boss of 1_e: 3 colours that shift with its health)."

## D3: flow of the play, menu and extro
Model: Opus. Effort: high (scenes, saves, music, cheat mode). Depends on: D2.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/scene/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/menu/**`, `game/src/test/java/com/b3dgs/lionheart/menu/**`, `game/src/main/java/com/b3dgs/lionheart/save/**`, `game/src/test/java/com/b3dgs/lionheart/save/**`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/cinematic/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/**`, `game/src/main/resources/cinematics/**`, `game/src/main/java/com/b3dgs/lionheart/actor/pickup/**`, `game/src/test/java/com/b3dgs/lionheart/actor/pickup/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/cinematic/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/cinematic/**`

- "Pickup items can still be taken while cheating: that must not be the case."
- "Stage 1_e: the victory music is still playing on the loading picture of the next stage, 3_1; it must be stopped (the case of
  each boss)."
- "Original play: Start game from the menu must not continue the save; Start game also shows the picture of stage 1, but goes on
  with the last save."
- "Extro: Valdyn and the dragon are not shown on the fade in (as it was for the citadel before its fix)."

Acceptance of each batch: `mvn -B verify` green; a display check for each drawing change.
