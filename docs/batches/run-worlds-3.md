# Run: G20, world 7

Mode: sequential. G20a (7_1) first, then G20b (7_2): both move the line of the water or the lava during the play, G20a makes it a
state of the logic, G20b uses it for the lava of boss 7.
Branch: `claude/keen-galileo-q8duxu`. Batch file: [game-4-worlds.md](game-4-worlds.md). G20 is split by stage: the stream actors
and the rising water of 7_1, then the last boss, too much for one subagent.

Orchestrator: when every batch passes its checks, merge their commits on the branch, apply the changes they ask of the lead (common
packages, `docs/game.md`, `docs/levels.md`), run `python3 -I scripts/check-sonar.py` and fix what it reports, then push it and open
one pull request, ready for review.

Subagent header: the shared header of [README.md](README.md), "Shared header", and: you work on the run branch in the main working
tree, alone (sequential run); commit there, never push. The common packages (`core`, `actor` itself, `actor.boss` itself but the
files declared below, the files of `scene` and `stage` not declared below, `convert`), `docs/game.md`, `docs/levels.md` and
`playtests/` belong to the lead: report the exact change you want there (open points as TO BE DEFINED, rows of the levels).
Each batch: actors, then its stage made complete as G13 did for 1_1: themes, flow, three difficulties, comparison with the frames
of `original/screens` (pictures in `docs/pictures/<stage>/`), the rows of `docs/levels.md` (to the lead). No playtest (owner,
2026-12-19): the playtests of 7_1 and 7_2, their checkpoint order (L13) and the boss beaten in a playtest are batch G20c of
[game-4-worlds.md](game-4-worlds.md), made from the owner's recordings; each report says where a playtest should start and what it
should expect (effects, poses, contacts). Tests: numbers of each type, phases of the boss with their lengths at 50 steps, the boss
beaten in a headless test (scripted hits). Type files of every sheet a stage of world 7 lists in its `actors`, also those of types
owned by earlier batches (chains, swinging platforms, passive parts).

## G20a: 7_1, the stream actors and the rising water
Model: Opus. Effort: high (the water line becomes a state of the step shared by hero, actors and view, docs/agent-workflow.md "Model routing"). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/stream/**`, `game/src/main/java/com/b3dgs/lionheart/actor/ground/WaterLine.java`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/test/java/com/b3dgs/lionheart/actor/stream/**`, `game/src/test/java/com/b3dgs/lionheart/actor/ground/WaterLine*.java`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/scene/World7*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/StageLevel*.java`, `game/src/main/resources/worlds/world-5/sprites/stream-marker*-type.json`, `game/src/main/resources/worlds/world-6/sprites/stream-marker*-type.json`, `game/src/main/resources/worlds/world-5/sprites/provenance-override.json`, `game/src/main/resources/worlds/world-6/sprites/provenance-override.json`, `game/src/main/resources/worlds/world-7/sprites/stream-marker-type.json`, `game/src/main/resources/worlds/world-7/sprites/spitting-head-type.json`, `game/src/main/resources/worlds/world-7/sprites/leaper-type.json`, `game/src/main/resources/worlds/world-7/sprites/swinging-platform-type.json`, `game/src/main/resources/worlds/world-7/sprites/chain-link*-type.json`, `game/src/main/resources/worlds/world-7/sprites/provenance-override.json`, `game/src/main/resources/worlds/world-7/levels/7-1/**`, `docs/pictures/7-1/**`

- Types 62 StreamMarker, 63 SpittingHead, 64 Leaper (`actor.stream`): `objects-castle-flight.md` "62 WaterSpeed", "63 StoneHead",
  "64 SuperFish". 62 in every world: forceX in world 5 (none placed), forceX 0 in 6_e (the forced scrolling stops near the right
  end), the water of 7_1 elsewhere; its type files in worlds 5, 6 and 7 (G19a: box 0, 0, 32, 32, base line 60).
- Rising water (requirement of the batch file): in 7_1 the water line rises by `waterClimbSpeed x 536 / 65536` pixel per step, speed
  50 at each start, changed by the markers 62 (`copper.md` "Water: 28966-29602", step 1, read only that part). Make the line a state
  of the shared step, set at each start and restart, read by the heroes (drowning), the actors (`actor.ground.WaterLine`, the
  `realWaterLine` of 63 and 64: wave included) and the view (`view.WaterLevel` draws it, never steps it alone). Owns the moving line
  for G20b: give it a method to set the line and its speed that the lava of 7_2 can use.
- Type files of the other sheets of 7_1 (swinging platforms, chains of `actor.chain`); 7_1 with its three difficulties (`hard.json`).
- Pictures of 7_1 beside the original, the water at the start and risen.

Owns across systems: the water line of 7_1 for the hero, the actors and the view; the hero on the stone heads; the leapers and the water.

Acceptance: tests of each type (period of 63 `p1 + 22`, three leaps and three shots of 64, each effect of 62), the line of 7_1 after
N steps from a start and after a marker, a hero drowned by the rising water, in headless tests; `mvn -B -q verify` of `game` and
`convert` passes; `java -jar convert/target/lionheart-remake-convert.jar all --check` shows no difference.

## G20b: 7_2, boss 7
Model: Opus. Effort: high (the last boss: flyer, statue, demon, posts, platforms, balls, the rising lava, docs/agent-workflow.md "Model routing"). Depends on: G20a.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/boss/phased/**`, `game/src/main/java/com/b3dgs/lionheart/actor/boss/BossPart.java`, `game/src/main/java/com/b3dgs/lionheart/actor/boss/BossBody.java`, `game/src/main/java/com/b3dgs/lionheart/actor/ground/WaterLine.java`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossVictory.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossPlace.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossCheckpoints.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageCells.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/stage/BossLinks.java`, `game/src/main/java/com/b3dgs/lionheart/stage/StoryRun.java`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/phased/**`, `game/src/test/java/com/b3dgs/lionheart/actor/ground/WaterLine*.java`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/scene/BossSwitchTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World7*.java`, `game/src/test/java/com/b3dgs/lionheart/stage/BossLinks*.java`, `game/src/test/java/com/b3dgs/lionheart/stage/StoryRun*.java`, `game/src/main/resources/worlds/world-7/sprites/phased-boss-type.json`, `game/src/main/resources/worlds/world-7/sprites/passive-part-*-type.json`, `game/src/main/resources/worlds/world-7/sprites/boss-flyer-type.json`, `game/src/main/resources/worlds/world-7/sprites/wall-lander-type.json`, `game/src/main/resources/worlds/world-7/sprites/lander-shot-type.json`, `game/src/main/resources/worlds/world-7/sprites/post-type.json`, `game/src/main/resources/worlds/world-7/sprites/thrown-platform-type.json`, `game/src/main/resources/worlds/world-7/sprites/scatter-ball-type.json`, `game/src/main/resources/worlds/world-7/sprites/provenance-override.json`, `game/src/main/resources/worlds/world-7/levels/7-2/**`, `docs/pictures/7-2/**`

- Types 77 PhasedBoss, 78 BossFlyer, 79 WallLander, 80 LanderShot, 81 Post, 87 ThrownPlatform, 88 ScatterBall (`actor.boss.phased`;
  the names are planned, the spec wins, docs/game.md "Type 87"). Read `bosses.md` "Shared", "Boss 7", "Colours of boss 7",
  "Horizontal speeds of the 17 balls of boss 7", "Boss 7: before the demon", "Boss 7: the demon", "Death of boss 7", "The statue
  in colours 3, 4, 5", "Checked on the recording of boss 7", and the object rows of these types in `objects-castle-flight.md`.
- 7_2 is a stage of its own, no cage: at each start and after each death the whole fight starts again, the statue tiles written in
  the map (`scene.StageCells`), the lava line at the bottom of the map, then raised by the boss (lava counter 0 to 116) through the
  moving line of G20a; the lava hurts the hero as hero.md "4. Water and lava" (docs/game.md "Fight not done": lava of 7-2).
- Requirements P11 (from the victory no object hurts the hero, balls and shots in flight included) and B17 (the statue lands from
  the wall: an earthquake of 16 with effect 65 at the first landing too). Death of boss 7: state 12, happy pose of 400 steps after the
  landing, song 3, the demon, its parts and the platforms explode, then the end of the story (the extro is G23: the flow of
  `stage.StoryRun` today).
- Wide view: the map of 7_2 is 432 pixels wide (requirement V2): check the camera and the black borders.
- Pictures of 7_2 beside the original (`original/screens`, `original/screenshots`): statue, demon, lava risen.

Owns across systems: the lava of 7_2 on the hero, the statue in the map and as an object, the victory and the end of the story.

Acceptance: tests of each type and of boss 7 (each state and its length at 50 steps, 7 hits of the statue with a flash of 19, the
demon beaten by 5 hits of 60 from 269 points, P11, B17, the lava counter), boss 7 beaten in a headless test; `mvn -B -q verify` of
`game` and `convert` passes; `java -jar convert/target/lionheart-remake-convert.jar all --check` shows no difference.

## Final pass

- [ ] Every batch reported; each gap is routed to a later batch, the playtest notes to G20c.
- [ ] The branch is not behind `main`.
- [ ] `mvn -B verify`, `python3 -I scripts/check-docs.py`, `check-assets.py --require-editor`, `convert all --check` pass.
- [ ] One pull request against `main`, with a report per batch; CI green.
