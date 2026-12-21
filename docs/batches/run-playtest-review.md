# Run: G24a, fixes of the owner's playtest of the whole game

Mode: P1, P2 and P3 in parallel, then sequential (owner, 2026-12-20): P4, then P3b in its own task and, at the same time, P5, P6,
P7 and P8 one after the other in a single task (owner, 2026-12-20: P3b is long), the routes left to P3b. Then P9 on the branch
with all of them merged, P10 beside it, then P11a and P11b in parallel for the routes left, then P11c for 5-e beside P11a, then P11d for 1-3, then P12 for the size of two classes that Sonar reports.
Branch: `claude/nifty-hypatia-zkulru`. Source: the owner's notes after playing the latest build, 2026-12-20 (G24, "The owner plays
the whole game"). Each item below quotes one note. P7 adds the cheat mode of the original (owner, 2026-12-20, requirement P13).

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

## P3b: floors kept as marks, playtests searched again
Model: Opus. Effort: high (marks of the cells, converter, playtest search). Depends on: P4.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/core/Marks.java`, `game/src/main/java/com/b3dgs/lionheart/core/CollisionLayers.java`, `game/src/test/java/com/b3dgs/lionheart/core/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StageCells.java`, `game/src/main/java/com/b3dgs/lionheart/scene/HeroPlace.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/main/resources/worlds/*/levels/**`, `game/src/main/resources/worlds/*/tilesets/**`, `game/src/main/resources/playtests/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/level/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/level/**`, `editor/src/test/java/**`, `docs/levels.md`

P3 (branch `claude/nifty-hypatia-zkulru-p3`, commits 203eb9ed and 8686c771) found the causes and left the build red: 14 playtests
and 10 editor tests fail. Its report, written here by the lead:

- 1_2 (27,50), 3_3 (19,41) and the spikes on the slopes of world 1 (tile 877: 1_1 x9, 1_2 (18,45), 1_3 x4): the usual collision of
  the tile replaced a floor, a slope or a hurting floor of the original. P3 kept the original bytes through 94 variant tiles; the
  owner chose marks instead (2026-12-20, requirements section 7, row 2,060): a cell where the usual collision would make a floor or
  a slope appear, disappear or change keeps the original floor as a mark painted over the tile, as the hurt and climb marks. The
  tilesets go back to their tiles, the editor tests to their figures (the dusk stage 59 cells without a solution).
- Starts and checkpoints (commit 8686c771, kept): the original puts the hero at x - 6, y + 2 of the record, then searches the ground
  at heroX + 8 down 21 rows, fakeGround the lowest (game-loop.md "Start and restart" 10); `HeroPlace.findFeet` does it at each start
  and restart. The flight stages (world 6) keep the height of their entry (owner, 2026-12-20).
- Work on the branch of P3 in `/home/user/wt-p3`: merge the run branch into it first, replace the variant tiles of 203eb9ed by the
  marks, keep 8686c771, then search again each playtest that no longer reaches its end (starts: 1-1-pickups, 1-3, 1-e, 3-1, 3-2,
  3-3, 4-1, 5-e, 7-1, 7-2, 8-1; collision: 1-1, 2-1, 2-2), from the docs/levels.md "Finding a playtest" method, segment by segment
  from a saved prefix. A route that cannot be found: report the stage, the place where the search stalls and why.
- docs/levels.md: "Units and places", a start or a checkpoint is on the ground found at heroX + 8 from y + 2 down 21 rows,
  fakeGround the lowest, not in the flight; the table of the replacements says which cells keep their floor as a mark.

Acceptance: `mvn -B verify` green, `java -jar convert/target/lionheart-remake-convert.jar all --check` without difference.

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
Model: Opus. Effort: high (boss machines, effects and their priorities). Depends on: P3b.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/boss/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/**`, `game/src/main/java/com/b3dgs/lionheart/actor/launcher/**`, `game/src/test/java/com/b3dgs/lionheart/actor/launcher/**`, `game/src/main/java/com/b3dgs/lionheart/actor/effect/**`, `game/src/test/java/com/b3dgs/lionheart/actor/effect/**`, `game/src/main/java/com/b3dgs/lionheart/actor/ground/Spike.java`, `game/src/test/java/com/b3dgs/lionheart/actor/ground/Spike*.java`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `game/src/main/resources/worlds/*/sprites/brood-boss-type.json`, `game/src/main/resources/worlds/*/sprites/hatchling-type.json`, `game/src/main/resources/worlds/*/sprites/boss-flyer-type.json`, `game/src/main/resources/worlds/*/sprites/bouncing-ball*-type.json`

- Stage 1_e: "No sound on the spawn of the boss `passive-part-2`." "`hatchling` must be mirrored." "`hatchling` explodes without the
  copper effect." "`brood-boss` not visible (maybe a wrong flickering drawing, as it flickers in the original)." "No sound on the
  death of the boss (explosions in a loop)."
- Stage 4_e: "No boss sound when the boss is hurt."
- Stage 8_1: "No bounce sounds, nor the sound of the spike raise."
- "`bouncing-ball`, `bouncing-ball-2`, `bouncing-ball-3` (world 4) make no sound at a bounce on the ground."
- Stage 7_2: "`boss-flyer` invalid: drawn big instead of little when idle, correct when moving."

## P6: behaviours of enemies and objects
Model: Opus. Effort: high (behaviours against the specs). Depends on: P5.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/climber/**`, `game/src/test/java/com/b3dgs/lionheart/actor/climber/**`, `game/src/main/java/com/b3dgs/lionheart/actor/stream/**`, `game/src/test/java/com/b3dgs/lionheart/actor/stream/**`, `game/src/main/java/com/b3dgs/lionheart/actor/part/**`, `game/src/test/java/com/b3dgs/lionheart/actor/part/**`, `game/src/main/java/com/b3dgs/lionheart/actor/flyer/**`, `game/src/test/java/com/b3dgs/lionheart/actor/flyer/**`, `game/src/main/java/com/b3dgs/lionheart/actor/ground/SinkingPlatform.java`, `game/src/test/java/com/b3dgs/lionheart/actor/ground/SinkingPlatform*.java`, `game/src/main/resources/worlds/*/sprites/dropping-climber-type.json`, `game/src/main/resources/worlds/*/sprites/hunting-climber-type.json`, `game/src/main/resources/worlds/*/sprites/leaper-type.json`, `game/src/main/resources/worlds/*/sprites/sinking-platform-type.json`, `game/src/main/resources/worlds/*/sprites/passive-part*-type.json`

- "`dropping-climber` (world 2) spawned on the ceiling must not fall alone, only when the hero is under it."
- "`hunting-climber` (world 2): incorrect height in the prepare attack and dead states (too low)."
- Stage 7_1: "`leaper` moves up fast after being hit (the left one, not the right one, tested only once)."
- "`passive-part` and `passive-part5` still visible on the hit of `flutterer` and `shuttle-flyer` when idle (world 1; world 3 is
  correct)."
- "`sinking-platform` (world 3) is above the water (wrong offset, I guess)."

## P7: cheat mode
Model: Opus. Effort: high (new actions across input, play, hero and stage). Depends on: P6.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/input/**`, `game/src/test/java/com/b3dgs/lionheart/input/**`, `game/src/main/java/com/b3dgs/lionheart/scene/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/test/java/com/b3dgs/lionheart/stage/**`, `game/src/main/java/com/b3dgs/lionheart/panel/**`, `game/src/test/java/com/b3dgs/lionheart/panel/**`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/save/**`, `game/src/test/java/com/b3dgs/lionheart/save/**`, `desktop/src/main/java/**`

- Read `specs/game-loop.md` "Pause", "Keys" and "Cheat mode" (grep `docs/reference/INDEX.tsv`), requirement P13.
- Switch on and off as the original: kneeling when the pause starts, CTRL held, HELP pressed; the screen shakes for 16 steps.
  Releasing CTRL first ends the pause.
- Once on: no life lost (damage the same); stage jumps F1 to F10 and 1 to 4 (black screen, sound stopped, load on release; sword,
  amulet, crystals and lives kept; 6 to 9 as the "Edge cases"); pose of 100 steps then the extro (5); test sound up, down and S;
  flying by the mouse with CTRL, CTRL again ends it; second jump button switch (HELP); earthquake of 16 steps (Return); death
  without losing a life (D); music off and on from its beginning (M); single step (right button on and off, left click per step,
  ESC runs and opens the quit question). The switches without effect in the shipped game (Space flashes, keypad Enter, Del, X)
  are left out and listed in the report.
- Through actions of `input` and their default bindings, never raw keys in the logic (docs/game.md "Rules of the code"). HELP of the
  Amiga is Page Down on the PC (owner, 2026-12-20). The cheat state belongs to the play
  of one player, never a static field.
- Headless tests for each effect, with the numbers of the spec.

## P8: creation of the objects by the reach of the original
Model: Opus. Effort: high (common spawn of the actors, playtests). Depends on: P7.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/*.java`, `game/src/test/java/com/b3dgs/lionheart/actor/*.java`, `game/src/main/java/com/b3dgs/lionheart/actor/platform/**`, `game/src/test/java/com/b3dgs/lionheart/actor/platform/**`, `game/src/main/java/com/b3dgs/lionheart/actor/chain/**`, `game/src/test/java/com/b3dgs/lionheart/actor/chain/**`, `game/src/main/java/com/b3dgs/lionheart/actor/device/**`, `game/src/test/java/com/b3dgs/lionheart/actor/device/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/view/StageCamera.java`, `game/src/main/resources/playtests/**`, `game/src/test/java/com/b3dgs/lionheart/scene/World*PlaytestTest.java`

Found by P2 (its report, written here by the lead):

- "`path-platform` from hidden to visible is seen from too far on the wide screen (1_3)." Cause: records 171 and 172 are created only
  by the generators 169 and 170, whose flag "create even in view" makes them act as soon as the creation window of the wide view
  reaches them. Wanted: each player's window of the original (280 x 208, `StageCamera` screenX and screenY) published to the actors
  at each step from `StagePlay.stepCameras` (a setter on `ActorSpawn`, or the like); a generator with that flag waits (delay 1) until
  its area touches that window plus `CREATION` for its first try, and plus its removal margin after. Making them wait for a window
  around the hero broke `World1PlaytestTest.testStage13`: a route that needs it searched again is part of the batch.
- "Composed objects on long items (rotating ones) invisible when close to the border of the camera: their total width with a short
  margin." Cause: creation and removal test only the 1 x 1 area of the pivot (3_3: the swinging platform reaches about 104 px plus
  its platform). Wanted: a reach per behaviour from its record (for example `ActorFactory.of(type, supplier, reach)`):
  `RotatingChain` 12 + (n - 1) x distance + ball size, `SwingingPlatform` 8 + links x distance + end piece; `ActorSpawn.isCreated`
  and `isFar` widen the area of the record by the reach plus 16 px.

## P9: routes searched again, last fixes before the pull request
Model: Opus. Effort: high (playtest search on the merged behaviours). Depends on: P8.
Files you may edit: `game/src/main/resources/playtests/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/save/**`, `game/src/test/java/com/b3dgs/lionheart/save/**`, `game/src/main/java/com/b3dgs/lionheart/input/**`, `game/src/test/java/com/b3dgs/lionheart/input/**`, `game/src/main/java/com/b3dgs/lionheart/actor/**`, `game/src/test/java/com/b3dgs/lionheart/actor/**`, `docs/levels.md`

On the run branch with P1 to P8 merged, `mvn -B verify` fails on 9 recorded routes (reached x in px): 1-3 (1541), 2-1 (1471),
3-2 (1836), 3-3 (503), 4-1 (306), 5-e (the stage does not end), 7-1 (467), 7-2 ("state 0": the boss flyer is never killed),
8-1 (868). Causes reported by the batches: starts on the ground (P3b), the engine carry of 1a940e9 (4-1, 3-2), the box of the big
spider (P6, 2-1), the leaper staying in the water (P6, 7-1), the swings created earlier by their reach (P8, 3-3, 3-2, 8-1), the
generators waiting for the window of the original (P8, 5-e), the pictures of the boss flyer swapped (P5, 7-2).

- Before searching a route, check that the behaviour that changed it is the one of the original (the spec of the object): in 7-2,
  a boss flyer that can no longer be killed is a bug of P5 to fix, not a route to change; in 7-1, the leaper after a hit as the spec
  says. Then search each route again (docs/levels.md "Finding a playtest"), keeping its expectations; the probes of 4-1 and 8-1 now
  hear the bounces as sound 41 and 72 (P5).
- `dropping-climber` (2_1) "must not fall alone, only when the hero is under it": check it now that the floors of the original are
  marks (P3b), fix it if not.
- An options file written before P7 has no binding for the actions of the cheat mode and fails to read: the missing actions take
  their default bindings, with a test.

Acceptance: `mvn -B verify` green.

## P10: the engine features of lionengine#1404 in the game
Model: Opus. Effort: high (music timing, raster drawing of the views). Depends on: P8.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/cinematic/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `desktop/src/test/java/com/b3dgs/lionheart/desktop/MusicRateTest.java`

The engine a7ae552 (pinned) plays a Sonic Arranger module at a fractional replay rate and draws a guard band for a line scroll.

- Music: the modules of the original open at 709379 / 14321 Hz (`new SonicArrangerDecoder(player, Sc68Decoder.DEFAULT_SAMPLE_RATE,
  Sc68Decoder.DEFAULT_MAX_FRAMES, rate)` in `sound`); `cinematic.Timeline.MUSIC_RATE` back to `ORIGINAL_RATE`; the intro and the extro
  on the music points of the original, the drift between points gone (P1 measured the cave door 0.43 s late, the corridor hold 31 of
  101 frames short): the tests of P1 (`TimelineTest`, `MusicRateTest`) at the new rate.
- Water: `commands.getGuardBand().setColumns(6)` once; the play layers and the line scroll of `WaterWobble` drawn in a viewport
  widened by 6 columns each side, the camera 6 columns further left, `resetViewport()` before the panel; in the original view and
  the split views widen the outer edges only. The frames of `World7FramesTest` (`7-1-risen.png`, lines 128 to 208) show real pixels at
  x 0 to 3. Screenshots of a stage with water in the three views.

Acceptance: `mvn -B verify` green but for the routes P9 searches.

## P11a: routes left, worlds 1 and 3
Model: Opus. Effort: high (playtest search). Depends on: P9, P10.
Files you may edit: `game/src/main/resources/playtests/stage-1-3.json`, `game/src/main/resources/playtests/stage-3-2.json`, `game/src/main/resources/playtests/stage-3-3.json`, `game/src/test/java/com/b3dgs/lionheart/scene/World1PlaytestTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World3PlaytestTest.java`

- Search again 1-3, 3-2 and 3-3 on the run branch (docs/levels.md "Finding a playtest", "Runs of P3b", "Runs of P9"), every
  expectation kept. The old routes fail at steps 657 (1-3) and 697 (3-3); 3-2 reaches (241.2, 33) at step 2158 and stalls at 2 hit
  points around step 3545 (P9). A behaviour that blocks a route and differs from the spec: report it, do not change it.

## P11b: routes left, worlds 4, 5 and 7
Model: Opus. Effort: high (playtest search). Depends on: P9, P10.
Files you may edit: `game/src/main/resources/playtests/stage-4-1.json`, `game/src/main/resources/playtests/stage-5-e.json`, `game/src/main/resources/playtests/stage-7-1.json`, `game/src/test/java/com/b3dgs/lionheart/scene/World4PlaytestTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World5PlaytestTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World7PlaytestTest.java`

- Search again 4-1, 5-e and 7-1 on the run branch, every expectation kept. The old 4-1 falls into the lava at step 93, 5-e fails at
  step 1696; 7-1 reaches the swing at (23.5, 45) at step 863 and (11.4, 60) at step 1271 with 4 hit points and both potions, then
  never gets onto the turning platform at x 31.75 (P9). A behaviour that blocks a route and differs from the spec: report it.

Acceptance of P11a and P11b together: `mvn -B verify` green.

## P11c: route of 5-e
Model: Opus. Effort: high (playtest search, a tool of the search). Depends on: P11b.
Files you may edit: `game/src/main/resources/playtests/stage-5-e.json`, `game/src/test/java/com/b3dgs/lionheart/scene/World5PlaytestTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/RouteSearch.java`, `game/src/test/java/com/b3dgs/lionheart/scene/RouteSearchTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/PlaytestSearch.java`, `game/src/test/java/com/b3dgs/lionheart/scene/PlaytestSearchTest.java`

- Search again 5-e on the run branch, every expectation kept (docs/levels.md "Runs of P11b"): the old keys match up to step 3070
  (shifted by 4), the swings created by their reach move out of phase after that, and the search stalls at about 4734 of 15290.
  A search that restarts from step 0 for each try is too slow there: give the search a way to go on from a kept state (replay of
  the kept prefix once, then tries from a copy, or a checkpoint of the prefix), with a headless test. A behaviour that blocks the
  route and differs from the spec: report it, do not change it.

Acceptance: `World5PlaytestTest` green, `mvn -B verify` green but for the routes of P11a.

## P11d: route of 1-3
Model: Opus. Effort: high (playtest search). Depends on: P11a, P11c.
Files you may edit: `game/src/main/resources/playtests/stage-1-3.json`, `game/src/test/java/com/b3dgs/lionheart/scene/World1PlaytestTest.java`, `game/src/main/resources/playtests/provenance.json`

- Search again 1-3 on the run branch, every expectation kept (docs/levels.md "Runs of P11a"): the route from the start on the
  ground reaches the boss switch at step 11481 without a jump of a jumping shooter in view (sfx14); a kneel at step 304 makes one
  jump at step 330 and the routes kept from there lose one heart more and die near x 354 to 390. Use the copies of a kept run of
  P11c (`RouteSearch.Run.fork`) to search from a kept state. A behaviour that blocks the route and differs from the spec: report
  it, do not change it.

Acceptance: `mvn -B verify` green.

## P12: size of `StagePlay` and `Hero`
Model: Opus. Effort: high (cross-package refactor). Depends on: P11d.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `editor/src/main/java/**`, `android/src/**`, `desktop/src/main/java/**`

- Sonar (`java:S1448`, at most 50 methods) reports `StagePlay` with 61 methods and `Hero` with 52, since the cheat mode (P7) and
  the starts on the ground (P3b). Move a responsibility out of each into its own class of the same package (for `StagePlay` the
  cheat mode, the music and the pointer; for `Hero` the cheat flight), keep the behaviour and every test, and keep the step order
  of docs/architecture.md. No play change: every playtest stays green.

Acceptance: `mvn -B verify` green, `python3 -I scripts/check-sonar.py` reports neither class.
