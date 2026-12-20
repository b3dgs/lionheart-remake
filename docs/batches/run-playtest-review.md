# Run: G24a, fixes of the owner's playtest of the whole game

Mode: parallel (max 3), in two waves. Wave 1: P1, P2, P3. Wave 2, from the branch with wave 1 merged: P4, P5, P6.
Branch: `claude/nifty-hypatia-zkulru`. Source: the owner's notes after playing the latest build, 2026-12-20 (G24, "The owner plays
the whole game"). Each item below quotes one note.

Orchestrator: when every batch passes its checks, merge their commits on the branch, apply the changes they ask of the lead (common
packages, `docs/game.md`, `docs/requirements.md`, `docs/architecture.md`), run `mvn -B verify`, `python3 -I scripts/check-sonar.py`
and fix what it reports, then push it and open one pull request, ready for review.

Subagent header: the shared header of [README.md](README.md), "Shared header", and: you work in your own worktree on your own
branch, given by the lead; commit there, never push. `docs/game.md`, `docs/requirements.md`, `docs/architecture.md` and
`docs/batches/` belong to the lead: report the exact change you want there. The declared files are the area of the batch; a small
change outside of it that a fix needs is allowed, kept minimal and named in the report (the lead merges the worktrees). Each fix
starts by finding the cause: the spec of the original (grep `docs/reference/INDEX.tsv`, then read the lines), the data
(`worlds/<world>/sprites/<actor>-type.json`, the stage files) and the code; a fix of data that a converter writes goes to the
converter or to an override file (docs/decisions/0008-converted-files.md). Each fixed rule gets a headless regression test. An item
that turns out to be right as the original does it, or that cannot be found without the owner, is reported with what was checked
and what the owner should look at. A display change: a screenshot under the scratchpad of the lead's choice, read by you, named in
the report (`xvfb-run -a -s "-screen 0 1280x800x24"`, see `/root/.claude/CLAUDE.md`). An engine defect (LionEngine at the revision
of `scripts/engine.env`, a checkout at `/home/user/lionengine`): stop that item and report the engine class, the defect, a
reproducer and the fix you propose; never edit the engine checkout.

## P1: screens, intro, extro, menu, continue
Model: Opus. Effort: high (timing against the music, flow of the scenes). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/cinematic/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/**`, `game/src/main/resources/cinematics/**`, `game/src/main/java/com/b3dgs/lionheart/menu/**`, `game/src/test/java/com/b3dgs/lionheart/menu/**`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/panel/LoadingPicture.java`, `game/src/main/java/com/b3dgs/lionheart/scene/CinematicScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/MenuScenes.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayLoading.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Startup.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StorySaves.java`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/cinematic/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/cinematic/**`

- Intro: "Music and sequence not in sync: the sequence is a little faster than the music. Compare the cave door opening and the
  flash of Valdyn, with an analysis of the sound buffer, as you cannot hear." Render the music of the intro offline with the
  engine codec, find the onsets of the music points named by the timeline (`original/timelines/intro.tsv`, `specs/cinematics.md`,
  `specs/audio.md` "Timer interrupt"), and compare with the steps where the scenes start. Find the drift (rate of the replay, the
  tempo, steps against seconds, a rounding) and fix it at its cause; a test that the scenes stay on the music points over the
  whole intro.
- Extro: "The citadel is not visible on the fade in."
- Menu: "No sound on the hover of a menu item" (keyboard move and mouse hover, as the original does, `specs/menu.md`).
- World picture: "The picture fades in too fast (check)." Check the fade of the loading picture of a world against the spec.
- Continue: "Must continue directly on the stage without showing the picture scene (I don't know if it was specified, else update)."
  Report the row of the requirements to add (owner, 2026-12-20).

## P2: picture of the play
Model: Opus. Effort: high (rendering, interpolation, engine boundary). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/main/resources/worlds/*/theme/**`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayPrompts.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/actor/platform/**`, `game/src/test/java/com/b3dgs/lionheart/actor/platform/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`

- Water: "Copper horizontal line shift glitch: missing rendering on the left border, so the shift must include the invisible
  part, from a buffer, or enlarge the rendering by the width of the shift."
- Pause: "Updates are not completely frozen: paused on something moving, the drawing goes back and forth by a few pixels."
  The interpolation alpha must not move anything while paused.
- "Pixel shift when drawing the world objects while the hero moves (seems to be on the LionEngine side)." Compare the camera and the
  objects interpolations and roundings; an engine defect goes to the report as the header says.
- "Composed objects on long items (such as rotating ones) can be invisible when close to the border of the camera: their total
  width must be taken into account, with a short margin to avoid an unwanted clipping, no need to be as strict as the Amiga."
- "`path-platform` (world 1) from hidden to visible is seen from too far on the wide screen (seen in stage 1_3): it must be based on
  the distance to the player, not on the view, as the wide view varies."
- Stage 5_1: "Invalid background offset of the ground when reaching the head of the boat and the camera scrolls a little."

## P3: collision of the ground and checkpoints
Model: Opus. Effort: high (collision of the tiles, converter of the levels). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/core/CollisionLayers.java`, `game/src/main/java/com/b3dgs/lionheart/core/Marks.java`, `game/src/test/java/com/b3dgs/lionheart/core/**`, `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/test/java/com/b3dgs/lionheart/stage/**`, `game/src/main/java/com/b3dgs/lionheart/scene/HeroPlace.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageStart.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageCells.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossCheckpoints.java`, `game/src/main/resources/worlds/*/levels/**`, `game/src/main/resources/worlds/*/tilesets/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/level/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/level/**`

- Stage 1_2: "Incorrect collision between a slope and the flat ground before the steep slide, at the beginning of the stage."
- Stage 3_3: "The red area at the beginning (it hurts the hero) can be crossed because of an incorrect collision."
- "The slope collision can be crossed when jumping over a spike on a slope (world 1)."
- "Start checkpoint too high: the hero does not start by falling in the original. More generally all the checkpoints: it seems to be
  simply an offset." Stage 7_2: "Start checkpoint too high." Find the convention of the original for a start and a checkpoint
  (the feet, the cell, the base line) and apply it to all of them.

## P4: hero against objects
Model: Opus. Effort: high (contacts of the hero, ride and flight). Depends on: P1, P2, P3.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/actor/walker/**`, `game/src/test/java/com/b3dgs/lionheart/actor/walker/**`, `game/src/main/java/com/b3dgs/lionheart/actor/duel/**`, `game/src/test/java/com/b3dgs/lionheart/actor/duel/**`, `game/src/main/java/com/b3dgs/lionheart/actor/drifter/**`, `game/src/test/java/com/b3dgs/lionheart/actor/drifter/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossPlace.java`, `game/src/main/java/com/b3dgs/lionheart/view/HeroSprites.java`, `game/src/main/java/com/b3dgs/lionheart/view/ActorSprites.java`

- "Hero death on the `eater` (world 1) shows the hero behind it in the original game (here still in front)."
- "`barrier` (world 3) does not stop the state of the hero: still walking, slowly, when colliding with it."
- "`burning-platform` (world 4) lets the hero fall right after being touched, instead of letting him walk over it until destroyed."
- Stage 6_1: "Invalid orientation of the dragon fire: up instead of straight when not moving vertically, down instead of up when
  moving up, none when moving down."
- Stage 6_e: "Invalid height offset of the hero from the dragon when trying to reach the platform of the metal dragon."

## P5: bosses and their sounds
Model: Opus. Effort: high (boss machines, effects and their priorities). Depends on: P1, P2, P3.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/boss/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/**`, `game/src/main/java/com/b3dgs/lionheart/actor/launcher/**`, `game/src/test/java/com/b3dgs/lionheart/actor/launcher/**`, `game/src/main/java/com/b3dgs/lionheart/actor/effect/**`, `game/src/test/java/com/b3dgs/lionheart/actor/effect/**`, `game/src/main/java/com/b3dgs/lionheart/actor/ground/Spike.java`, `game/src/test/java/com/b3dgs/lionheart/actor/ground/Spike*.java`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `game/src/main/resources/worlds/*/sprites/brood-boss-type.json`, `game/src/main/resources/worlds/*/sprites/hatchling-type.json`, `game/src/main/resources/worlds/*/sprites/boss-flyer-type.json`, `game/src/main/resources/worlds/*/sprites/bouncing-ball*-type.json`

- Stage 1_e: "No sound on the spawn of the boss `passive-part-2`." "`hatchling` must be mirrored." "`hatchling` explodes without the
  copper effect." "`brood-boss` not visible (maybe a wrong flickering drawing, as it flickers in the original)." "No sound on the
  death of the boss (explosions in a loop)."
- Stage 4_e: "No boss sound when the boss is hurt."
- Stage 8_1: "No bounce sounds, nor the sound of the spike raise."
- "`bouncing-ball`, `bouncing-ball-2`, `bouncing-ball-3` (world 4) make no sound at a bounce on the ground."
- Stage 7_2: "`boss-flyer` invalid: drawn big instead of little when idle, correct when moving."

## P6: behaviours of enemies and objects
Model: Opus. Effort: high (behaviours against the specs). Depends on: P1, P2, P3.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/climber/**`, `game/src/test/java/com/b3dgs/lionheart/actor/climber/**`, `game/src/main/java/com/b3dgs/lionheart/actor/stream/**`, `game/src/test/java/com/b3dgs/lionheart/actor/stream/**`, `game/src/main/java/com/b3dgs/lionheart/actor/part/**`, `game/src/test/java/com/b3dgs/lionheart/actor/part/**`, `game/src/main/java/com/b3dgs/lionheart/actor/flyer/**`, `game/src/test/java/com/b3dgs/lionheart/actor/flyer/**`, `game/src/main/java/com/b3dgs/lionheart/actor/ground/SinkingPlatform.java`, `game/src/test/java/com/b3dgs/lionheart/actor/ground/SinkingPlatform*.java`, `game/src/main/resources/worlds/*/sprites/dropping-climber-type.json`, `game/src/main/resources/worlds/*/sprites/hunting-climber-type.json`, `game/src/main/resources/worlds/*/sprites/leaper-type.json`, `game/src/main/resources/worlds/*/sprites/sinking-platform-type.json`, `game/src/main/resources/worlds/*/sprites/passive-part*-type.json`

- "`dropping-climber` (world 2) spawned on the ceiling must not fall alone, only when the hero is under it."
- "`hunting-climber` (world 2): incorrect height in the prepare attack and dead states (too low)."
- Stage 7_1: "`leaper` moves up fast after being hit (the left one, not the right one, tested only once)."
- "`passive-part` and `passive-part5` still visible on the hit of `flutterer` and `shuttle-flyer` when idle (world 1; world 3 is
  correct)."
- "`sinking-platform` (world 3) is above the water (wrong offset, I guess)."
