# Run: G18 and G19, worlds 4, 5, 6 and 8

Mode: parallel (max 2). G18 and G19a run together; G19b starts when G19a is merged.
Branch: `claude/dazzling-hypatia-zkq8v7`. Batch file: [game-4-worlds.md](game-4-worlds.md). G19 is split by world (G19a world 5,
G19b world 6): both change the hero, the fight and the view, too much for one subagent.

Orchestrator: when every batch passes its checks, merge their commits on the branch, apply the changes they ask of the lead (common
packages, `docs/game.md`, `docs/levels.md`, `playtests/provenance.json`), run `python3 -I scripts/check-sonar.py` and fix what it
reports, then push it and open one pull request, ready for review.

Subagent header: the shared header of [README.md](README.md), "Shared header", and: you work in your own worktree, on a branch of
your own made from the run branch; commit there, never push. The common packages (`core`, `actor` itself, `actor.boss` itself, the
files of `scene` and `stage` not declared below, `convert`), `docs/game.md`, `docs/levels.md` and `playtests/provenance.json` belong
to the lead: report the exact change you want there (open points as TO BE DEFINED, rows of the levels, provenance entries).
Paths below are under `game/src/main/java/com/b3dgs/lionheart/` (code, `<J>`), `game/src/test/java/com/b3dgs/lionheart/` (tests,
`<T>`) and `game/src/main/resources/` (`<R>`), written in full in the fields.

Each batch: actors, then its stages made complete as G13 did for 1_1: themes, flow, three difficulties, one playtest per stage
(`docs/levels.md`, "Finding a playtest"; tools `scene.PlaytestSearch`, `scene.RouteSearch`), comparison with the frames of
`original/screens` (pictures in `docs/pictures/<stage>/`), the checkpoint order of the playtest (L13), the rows of `docs/levels.md` (to
the lead). Boss parts keep the whole display of their stage; only the music and the other rules follow the original. Tests: numbers of
each type, phases of each boss with their lengths at 50 steps, a boss beaten by a playtest. Type files of every sheet a stage of your
worlds lists in its `actors`, also those of types owned by earlier batches (bouncing balls, chains, passive parts).

## G18: world 4 (4_1 and its boss) and 8_1
Model: Opus. Effort: high (new boss, the seamless boss part of 4_1, the secret way to 8_1, docs/agent-workflow.md "Model routing"). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/eruption/**`, `game/src/main/java/com/b3dgs/lionheart/actor/drifter/**`, `game/src/main/java/com/b3dgs/lionheart/actor/boss/segmented/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/stage/BossLinks.java`, `game/src/test/java/com/b3dgs/lionheart/actor/eruption/**`, `game/src/test/java/com/b3dgs/lionheart/actor/drifter/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/segmented/**`, `game/src/test/java/com/b3dgs/lionheart/scene/BossSwitchTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World4*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World8*.java`, `game/src/test/java/com/b3dgs/lionheart/stage/BossLinks*.java`, `game/src/main/resources/worlds/world-4/**`, `game/src/main/resources/worlds/world-8/**`, `game/src/main/resources/playtests/stage-4-*.json`, `game/src/main/resources/playtests/stage-8-*.json`, `convert/src/main/resources/com/b3dgs/lionheart/convert/level/checkpoint-order/4-1.json`, `convert/src/main/resources/com/b3dgs/lionheart/convert/level/checkpoint-order/8-1.json`, `docs/pictures/4-1/**`, `docs/pictures/4-e/**`, `docs/pictures/8-1/**`

- Types 48 to 50, 55 to 57 (`actor.eruption`: Fountain, FountainPiece, FountainStone, FireArc, ArcBall; and 55 BurningPlatform), 59 FloatingStone,
  61 Charger (`actor.drifter`), 58 SegmentedBoss (`actor.boss.segmented`). Read `objects-swamp-tower.md` types 48 to 57,
  `objects-castle-flight.md` types 59 and 61, `bosses.md` "Boss 4" and "Death of boss 4". Requirement P9: the fire arc with twice as many
  parts and half the pause (`docs/requirements.md`).
- 4_1: the boss part starts at point 5555 or when the boss is created, without a load (`scene.BossSwitch`, `stage.BossLinks`, as G15 did
  for 1_3); its sky stays normal (the owner judges it); `heroLine` 17 in the boss part (docs/game.md "Hero line and camera rules");
  lava line as docs/game.md "Display of the boss parts". Boss 4 dead: 200 steps, then 5_1.
- The secret point -8888 of 4_1 (amulet not owned) leads to 8_1; the amulet taken in 8_1: a pose of 350 steps, then 4_1 loaded again
  (`game-loop.md` "Order of the stages"). A change of `stage.StoryRun` or of the exits goes to the lead.
- Playtests: 4_1 to the boss beaten, 8_1 to the amulet. Pictures of 4_1, its boss part and 8_1 beside the original.

Owns across systems: hero on the burning platforms and floating stones, hero and lava of 4_1, the fire arc on the hero, the switch to the boss part of 4_1 and its display, the secret way 4_1 to 8_1 and back.

Acceptance: tests of each type and of boss 4 (phases, lengths) pass; `World4PlaytestTest` and `World8PlaytestTest` reach the boss beaten and the amulet, with the effects and poses met; `mvn -B -q verify` of `game` and `convert` passes; `java -jar convert/target/lionheart-remake-convert.jar all --check` shows no difference.

## G19a: world 5 (5_1, the ride, the airship 5_e)
Model: Opus. Effort: high (the ride of the hero, a boss part, docs/agent-workflow.md "Model routing"). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/main/java/com/b3dgs/lionheart/actor/gunner/**`, `game/src/main/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayStage.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/stage/StoryRun.java`, `game/src/main/java/com/b3dgs/lionheart/stage/StageProgress.java`, `game/src/test/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/test/java/com/b3dgs/lionheart/actor/gunner/**`, `game/src/test/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/stage/StoryRun*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World5*.java`, `game/src/main/resources/worlds/world-5/**`, `game/src/main/resources/playtests/stage-5-*.json`, `convert/src/main/resources/com/b3dgs/lionheart/convert/level/checkpoint-order/5-1.json`, `docs/pictures/5-1/**`, `docs/pictures/5-e/**`

- The ride: `hero.md` "Ride, world 5", stroke 10 of `hero/strokes.json` (docs/game.md "Fight not done"), the ride layers and the mount
  sprites (docs/game.md "Layers and loading pictures"), the shots of the ride (`realFakeGround`, docs/game.md "Stage facts read by the
  actors": `StageActors` is G18's, ask the lead).
- Types 65 to 76 of `objects-castle-flight.md` (`actor.gunner`: 65, 71 to 76; `actor.thrower`: 66 to 70) and the scroller types of the
  set 5_1 (83 AimingFlyer, 84 CirclingShooter, 85 DroppedBall). The airship 5_e: `bosses.md` "Metal dragon and airship" (its part on the
  airship), reached at point 7777 without a load; the steersman dead: 150 steps, then 6_1. A change of `scene.BossSwitch` goes to the lead
  (G18 owns it). Requirements B3 (a death on the airship restarts at its start) and B4 (a continue on the ride shows the right part of
  the map).
- Playtests: 5_1 to the airship, the airship beaten. Pictures of 5_1 and 5_e beside the original.

Owns across systems: hero on the mount and the shots of the ride, the restart and the continue on the ride and the airship.

Acceptance: tests of each type and of the ride pass; `World5PlaytestTest` reaches the airship beaten with the effects and poses met; `mvn -B -q verify` of `game` and `convert` passes; `java -jar convert/target/lionheart-remake-convert.jar all --check` shows no difference.

## G19b: world 6 (6_1, the flight, the metal dragon 6_e)
Model: Opus. Effort: high (the flight of the hero, the camera of world 6, a boss, docs/agent-workflow.md "Model routing"). Depends on: G19a.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/main/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/main/java/com/b3dgs/lionheart/actor/boss/weakpoint/**`, `game/src/main/java/com/b3dgs/lionheart/actor/part/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayStage.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/stage/StoryRun.java`, `game/src/main/java/com/b3dgs/lionheart/stage/StageProgress.java`, `game/src/test/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/test/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/weakpoint/**`, `game/src/test/java/com/b3dgs/lionheart/actor/part/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/stage/StoryRun*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World6*.java`, `game/src/main/resources/worlds/world-6/**`, `game/src/main/resources/playtests/stage-6-*.json`, `convert/src/main/resources/com/b3dgs/lionheart/convert/level/checkpoint-order/6-1.json`, `docs/pictures/6-1/**`, `docs/pictures/6-e/**`

- The flight: `hero.md` "Flight, world 6", stroke 11, `collisions.md` "Fire balls of the flight" (B9 in docs/game.md "Fight not
  done"), the dragon, its saddle and its neck (type 25 marks 5 to 7, docs/game.md "Passive parts of the dragon"), the camera of world 6
  (`x 85 / 100`, `dracheOffset`, docs/game.md "Hero line and camera rules"). Requirement V5: 6_1 and 6_e drawn at the rate of the
  screen, option "original 25 pictures" (the option to the lead if it needs `save` or `menu`).
- Types 82, 86, 89 to 101 of `objects-castle-flight.md` (`actor.scroller`, `actor.boss.weakpoint`, 99 and 100 in `actor.thrower`,
  70 Blast of G19a reused). The metal dragon 6_e: `bosses.md` "Metal dragon and airship", reached at point 7777 without a load; dead:
  200 steps, then 7_1. Roles of 6_e (docs/game.md "Kinds of a stage"). Requirement B17: after a last hit given in the air, the victory
  starts at the first step where the hero is back on his dragon. A change of `scene.BossSwitch` goes to the lead.
- Playtests: 6_1 to the dragon, the dragon beaten. Pictures of 6_1 and 6_e beside the original.

Owns across systems: hero on the flying dragon, its fire balls on the enemies, the camera of world 6, the victory over the metal dragon.

Acceptance: tests of each type, of the flight and of the metal dragon pass; `World6PlaytestTest` reaches the dragon beaten with the effects and poses met; `mvn -B -q verify` of `game` and `convert` passes; `java -jar convert/target/lionheart-remake-convert.jar all --check` shows no difference.

## Final pass

- [ ] Every batch reported; each gap is routed to a later batch.
- [ ] The branch is not behind `main`.
- [ ] `mvn -B verify`, `python3 -I scripts/check-docs.py`, `check-assets.py --require-editor`, `convert all --check` pass.
- [ ] One pull request against `main`, with a report per batch; CI green.
