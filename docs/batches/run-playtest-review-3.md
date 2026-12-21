# Run: G24d, third round of the owner's playtest

Mode: sequential (owner, 2026-12-21): F1, F3, F4, F3b, F2, F5, then F6, each in its own worktree started from the run branch with
the batch before it merged.
Branch: `claude/intelligent-noether-zxvjhp`. Source: the owner's notes of 2026-12-21 after playing the build of #408, with two
screenshots (`picture1.png`: 3_3, the hero stands inside the red ground; `picture2.png`: 5_1 on the ride, the road is missing at
the bottom). Each item quotes one note.

Orchestrator and subagent header: those of [run-playtest-review.md](run-playtest-review.md).

Recordings of the original (owner, 2026-12-21): the specs were written from these videos, so a recording of the owner is the
main reference. Where a spec disagrees with it, follow the recording and fix the spec (`docs/reference/specs/`), with the frame
numbers as evidence.

## F1: screens, window and music of the flow
Model: Opus. Effort: high (scenes, timing, desktop launcher). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/cinematic/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/**`, `game/src/main/resources/cinematics/**`, `game/src/main/java/com/b3dgs/lionheart/menu/**`, `game/src/test/java/com/b3dgs/lionheart/menu/**`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/panel/**`, `game/src/test/java/com/b3dgs/lionheart/panel/**`, `game/src/main/java/com/b3dgs/lionheart/debug/**`, `game/src/main/java/com/b3dgs/lionheart/scene/CinematicScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/MenuScenes.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayLoading.java`, `game/src/main/java/com/b3dgs/lionheart/scene/LoadSteps.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossVictory.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayMusic.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Startup.java`, `game/src/main/java/com/b3dgs/lionheart/scene/Game.java`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/main/resources/strings/**`, `desktop/src/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/cinematic/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/cinematic/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/sound/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/sound/**`, `game/src/main/resources/music/**`

- "Add a custom key (F12 seems to be free) to take a screenshot from the raw buffer (to get the original unscaled rendering, for
  advanced debug and comparison), stored where it fits best (standard OS pictures folder, or game folder), the file name with the
  current date and time, the stage and the world coordinates." Check that F12 is free in the actions and the cheat keys.
- "Intro: if the intro is left (fade out) while a text is displayed, the text does not fade out (feels ugly)."
- "Hide the cursor." (desktop window, while playing; the menu keeps what its mouse needs, decide and report.)
- "Intro: lower the height by a few pixels of the last part with pictures (the top lines of the pictures are missing)."
- "Menu end (after Start game) seems to load the stage before showing the picture: fade the picture in, then load the stage,
  then show the prompt to press action."
- "Stages x_e: the victory music is cut by the loading of the next picture; await its duration (just 1 or 2 seconds missing)."
- "Extro: switch to the slow credits scroll (the A500 speed)."
- "Extro: the music loop is wrong (with the amulet, it loops from the amulet sequence instead of the pure credits part, a sub part
  of the song, maybe in the same file)." Find the loop points in the module of the extro (`specs/audio.md`, `specs/cinematics.md`).

## F2: cheat mode, spawns and borders of the stages
Model: Opus. Effort: high (input, spawn of the objects, camera limits). Depends on: F1, F3, F4, F3b.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/scene/PlayCheats.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayCameras.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageStart.java`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/actor/*.java`, `game/src/main/java/com/b3dgs/lionheart/actor/pickup/**`, `game/src/test/java/com/b3dgs/lionheart/actor/*.java`, `game/src/test/java/com/b3dgs/lionheart/actor/pickup/**`, `game/src/main/java/com/b3dgs/lionheart/input/**`, `game/src/test/java/com/b3dgs/lionheart/input/**`, `game/src/main/java/com/b3dgs/lionheart/view/StageCamera.java`, `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/test/java/com/b3dgs/lionheart/stage/**`, `game/src/main/resources/worlds/world-2/levels/**`, `desktop/src/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/level/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/level/**`

- "Lock the mouse on the hero fly cheat."
- "The hero flying in cheat mode can leave objects unspawned (maybe because of the fast movement, but it was not the case on the
  Amiga). They spawn if the hero moves off screen and comes back slowly."
- "The cheat mode switch sometimes disables the up action (so jumping is impossible while cheating; switching the cheat mode again
  makes it work)."
- "The item pickup is fixed on the cheat fly mode, but it also disabled the normal pickup: disable pickup only while flying."
- "Stages 2_1 and 2_2 are not blocked at the map border (it is possible to cross the map at the left border)."
- "Stages: is it still necessary to keep an area where all objects are placed (usually an unreachable area)? It was a trick on the
  Amiga for performance, not needed now I think." Answer from the spec and the converter: what the area is, whether the game
  still needs it, and what removing it would change; change nothing there, report the answer.

## F3: actors of worlds 1 and 2
Model: Opus. Effort: high (behaviours against the spec, composed actors, drawing order). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/**` except the files of the root package `actor`, `game/src/test/java/com/b3dgs/lionheart/actor/**` except its root package, `game/src/main/resources/worlds/world-1/**`, `game/src/main/resources/worlds/world-2/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`

A playtest route or a converted placement that a fix needs to change is reported to the lead (F4 holds them).

- "Stage 1_1: the block-crawler that lets the hero reach the secret area (plenty of pickup-3, at the top of the stage) no longer
  comes when jumping on the last path-platform-2, so the area is unreachable."
- "World 2, hunting-climber: its passive-part is not synced with the body position (late by one loop turn when moving, it must be
  updated after the body, which is the reference)."
- "Stage 1_e: the brood-boss is definitely not visible, check with a screenshot (maybe drawn behind the boss, as it is drawn with
  the tiles, so check the drawing priority if it is really drawn)."
- "Stage 1_e: the shuttle-flyer or flutterer (the one the boss uses) still shows passive-part or passive-part-5 on hit (not the case
  for the others in the other stages)."
- "World 1: merge shuttle-flyer and flutterer into a single one, as they seem to have the same behaviour." Check the spec first;
  merge only what is the same, keep the placements and the playtests working, report any difference found.

## F3b: dropping climber of world 2
Model: Opus. Effort: high (behaviour against the recording). Depends on: F3, F4.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/climber/**`, `game/src/test/java/com/b3dgs/lionheart/actor/climber/**`, `game/src/main/resources/worlds/world-2/sprites/**`

Source: the owner's recording of 2_1 in the original (`d1f6736f-2_1.mp4`, 320 x 240, 50 fps, 42 s, in the uploads of the session).

- "Check also dropping-climber: the ones moving on the ceiling are not destroyed (followed by an explosion) on hit, but fall on
  the ground and then explode (between 20 s and 26 s of the recording)."

## F4: ground and colours of worlds 3 and 5
Model: Opus. Effort: high (collision of the tiles, copper, converters). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/core/CollisionLayers.java`, `game/src/main/java/com/b3dgs/lionheart/core/Marks.java`, `game/src/test/java/com/b3dgs/lionheart/core/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StageCells.java`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/main/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/test/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/main/resources/worlds/world-3/**`, `game/src/main/resources/worlds/world-5/**`, `game/src/main/resources/playtests/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/level/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/level/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/picture/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/picture/**`

- "Stage 3_3: still an invalid collision (the ground can be crossed): see picture1.png" (the hero stands inside the red ground of
  the start, under its surface).
- "Stage 5_1: still missing road once the boat head area is reached, see picture2.png" (the ride: only a thin line of the road is
  drawn at the bottom).
- "Stage 5_1: 5-1-foreground drawn with the wrong colours (not as the original file)."
- "World 5: barrel-thrower does not explode when it touches the ground (once killed by the hero and falling)."
- "World 5: the resources in game/src/main/resources are not updated with the latest ones (from the original folder), but are
  correctly displayed on screen; which did you use? Update game/src/main/resources with the right ones." Run the converters on
  `original/` and compare with the committed resources (`all --check`); explain which files the screen uses and commit the
  converted ones.

## F5: world 7
Model: Opus. Effort: high (boss and enemy scripts against the spec). Depends on: F2.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/**` except the files of the root package `actor`, `game/src/test/java/com/b3dgs/lionheart/actor/**` except its root package, `game/src/main/resources/worlds/world-7/**`, `game/src/main/resources/playtests/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`

Source: the owner's recording of 7_2 in the original (`c66a43fa-7_2.mp4` in the uploads of the session): the reference for
the three items; frame numbers as evidence.

- "Stage 7_2: boss-flyer still attacks the places in the wrong order (not like the original, as if it skips some places)."
- "Stage 7_2: wall-lander still plays a wrong rotation animation before jumping."
- "Stage 7_2: the walking animation of phased-boss seems reversed, or at least wrong for its movement."
- Stage 1_e (owner, 2026-12-21): "the flutterer's hit flash must be pale pink", as in the recording of 1_e (frames 997 to 1016),
  not white. F3b found the same in 2_1: the remake flashes pure white, the original pale grey-green (frames 1136 to 1142), the
  colour 17 of the world given by `objects.md`, "Colour of the hit flash". Apply that colour to the hit flash of every actor,
  in every world, and check it against the recordings of 1_e, 2_1 and 7_2.

## F6: stage 6
Model: Opus. Effort: high (spawn, ride, camera). Depends on: F2, F5.
Files you may edit: those of F2, and `game/src/main/resources/worlds/world-6/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`

- "Stage 6: wrong monster spawn (they spawn at the last third of the screen to the right, instead of off screen)."
- "Stage 6: if the hero is hurt, he may go above the dragon and stay there (maybe a side effect of the usual move backward on
  hurt); normally, hurt on the dragon he stays on it and just flickers."
- "Stage 6: the camera shifts by a few pixels without any input; maybe the automatic camera move against the hero position and
  the update order."

Acceptance of each batch: `mvn -B verify` green; a display check for each drawing change.
