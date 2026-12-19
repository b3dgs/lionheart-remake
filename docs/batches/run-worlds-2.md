# Run: G18 and G19, worlds 4, 5, 6 and 8

Mode: parallel (max 2). G18 and G19a run together; G19b starts when both are merged and takes their switch gaps. Meanwhile the lead
gives 4_1 its entry `amulet` when the amulet is owned (`stage.StageProgress`, `scene.PlayScene`, the exit -8888 a plain checkpoint, no
loading picture).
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

Each batch: actors, then its stages made complete as G13 did for 1_1: themes, flow, three difficulties, comparison with the frames
of `original/screens` (pictures in `docs/pictures/<stage>/`), the rows of `docs/levels.md` (to the lead). No playtest (owner,
2026-12-19): the playtests of these stages, their checkpoint order (L13) and their boss beaten are batch G18c of
[game-4-worlds.md](game-4-worlds.md), made from the owner's recordings, as G15c; each report says where a playtest should start and
what it should expect (effects, poses). Boss parts keep the whole display of their stage; only the music and the other rules follow the original. Tests: numbers of
each type, phases of each boss with their lengths at 50 steps, the boss beaten in a headless test (scripted hits). Type files of every sheet a stage of your
worlds lists in its `actors`, also those of types owned by earlier batches (bouncing balls, chains, passive parts).

## G18: world 4 (4_1 and its boss) and 8_1
Model: Opus. Effort: high (new boss, the seamless boss part of 4_1, the secret way to 8_1, docs/agent-workflow.md "Model routing"). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/eruption/**`, `game/src/main/java/com/b3dgs/lionheart/actor/drifter/**`, `game/src/main/java/com/b3dgs/lionheart/actor/boss/segmented/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/stage/BossLinks.java`, `game/src/test/java/com/b3dgs/lionheart/actor/eruption/**`, `game/src/test/java/com/b3dgs/lionheart/actor/drifter/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/segmented/**`, `game/src/test/java/com/b3dgs/lionheart/scene/BossSwitchTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World4*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World8*.java`, `game/src/test/java/com/b3dgs/lionheart/stage/BossLinks*.java`, `game/src/main/resources/worlds/world-4/**`, `game/src/main/resources/worlds/world-8/**`, `docs/pictures/4-1/**`, `docs/pictures/4-e/**`, `docs/pictures/8-1/**`

- Types 48 to 50, 55 to 57 (`actor.eruption`: Fountain, FountainPiece, FountainStone, FireArc, ArcBall; and 55 BurningPlatform), 59 FloatingStone,
  61 Charger (`actor.drifter`), 58 SegmentedBoss (`actor.boss.segmented`). Read `objects-swamp-tower.md` types 48 to 57,
  `objects-castle-flight.md` types 59 and 61, `bosses.md` "Boss 4" and "Death of boss 4". Requirement P9: the fire arc with twice as many
  parts and half the pause (`docs/requirements.md`).
- 4_1: the boss part starts at point 5555 or when the boss is created, without a load (`scene.BossSwitch`, `stage.BossLinks`, as G15 did
  for 1_3); its sky stays normal (the owner judges it); `heroLine` 17 in the boss part (docs/game.md "Hero line and camera rules");
  lava line as docs/game.md "Display of the boss parts". Boss 4 dead: 200 steps, then 5_1.
- The secret point -8888 of 4_1 (amulet not owned) leads to 8_1; the amulet taken in 8_1: a pose of 350 steps, then 4_1 loaded again
  (`game-loop.md` "Order of the stages"). A change of `stage.StoryRun` or of the exits goes to the lead.
- Pictures of 4_1, its boss part and 8_1 beside the original.

Owns across systems: hero on the burning platforms and floating stones, hero and lava of 4_1, the fire arc on the hero, the switch to the boss part of 4_1 and its display, the secret way 4_1 to 8_1 and back.

Acceptance: tests of each type and of boss 4 (phases, lengths) pass, boss 4 beaten and the secret way 4_1, 8_1, 4_1 in headless tests; `mvn -B -q verify` of `game` and `convert` passes; `java -jar convert/target/lionheart-remake-convert.jar all --check` shows no difference.

## G19a: world 5 (5_1, the ride, the airship 5_e)
Model: Opus. Effort: high (the ride of the hero, a boss part, docs/agent-workflow.md "Model routing"). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/main/java/com/b3dgs/lionheart/actor/gunner/**`, `game/src/main/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayStage.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/stage/StoryRun.java`, `game/src/main/java/com/b3dgs/lionheart/stage/StageProgress.java`, `game/src/test/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/test/java/com/b3dgs/lionheart/actor/gunner/**`, `game/src/test/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/stage/StoryRun*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World5*.java`, `game/src/main/resources/worlds/world-5/**`, `docs/pictures/5-1/**`, `docs/pictures/5-e/**`

- The ride: `hero.md` "Ride, world 5", stroke 10 of `hero/strokes.json` (docs/game.md "Fight not done"), the ride layers and the mount
  sprites (docs/game.md "Layers and loading pictures"), the shots of the ride (`realFakeGround`, docs/game.md "Stage facts read by the
  actors": `StageActors` is G18's, ask the lead).
- Types 65 to 76 of `objects-castle-flight.md` (`actor.gunner`: 65, 71 to 76; `actor.thrower`: 66 to 70) and the scroller types of the
  set 5_1 (83 AimingFlyer, 84 CirclingShooter, 85 DroppedBall). The airship 5_e: `bosses.md` "Metal dragon and airship" (its part on the
  airship), reached at point 7777 without a load; the steersman dead: 150 steps, then 6_1. A change of `scene.BossSwitch` goes to the lead
  (G18 owns it). Requirements B3 (a death on the airship restarts at its start) and B4 (a continue on the ride shows the right part of
  the map).
- Pictures of 5_1 and 5_e beside the original.

Owns across systems: hero on the mount and the shots of the ride, the restart and the continue on the ride and the airship.

Acceptance: tests of each type and of the ride pass, the airship beaten, B3 and B4 in headless tests; `mvn -B -q verify` of `game` and `convert` passes; `java -jar convert/target/lionheart-remake-convert.jar all --check` shows no difference.

## G19b: world 6 (6_1, the flight, the metal dragon 6_e)
Model: Opus. Effort: high (the flight of the hero, the camera of world 6, a boss, docs/agent-workflow.md "Model routing"). Depends on: G19a, G18.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/main/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/main/java/com/b3dgs/lionheart/actor/boss/weakpoint/**`, `game/src/main/java/com/b3dgs/lionheart/actor/part/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayStage.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/stage/StoryRun.java`, `game/src/main/java/com/b3dgs/lionheart/stage/BossLinks.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/actor/ActorGround.java`, `game/src/test/java/com/b3dgs/lionheart/scene/BossSwitchTest.java`, `game/src/test/java/com/b3dgs/lionheart/stage/BossLinks*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World5*.java`, `game/src/test/java/com/b3dgs/lionheart/actor/gunner/**`, `game/src/main/java/com/b3dgs/lionheart/actor/gunner/**`, `game/src/test/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/test/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/weakpoint/**`, `game/src/test/java/com/b3dgs/lionheart/actor/part/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/stage/StoryRun*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World6*.java`, `game/src/main/resources/worlds/world-6/**`, `docs/pictures/5-e/**`, `docs/pictures/6-1/**`, `docs/pictures/6-e/**`

- The flight: `hero.md` "Flight, world 6", stroke 11, `collisions.md` "Fire balls of the flight" (B9 in docs/game.md "Fight not
  done"), the dragon, its saddle and its neck (type 25 marks 5 to 7, docs/game.md "Passive parts of the dragon"), the camera of world 6
  (`x 85 / 100`, `dracheOffset`, docs/game.md "Hero line and camera rules"). Requirement V5: 6_1 and 6_e drawn at the rate of the
  screen, option "original 25 pictures" (the option to the lead if it needs `save` or `menu`).
- Types 82, 86, 89 to 101 of `objects-castle-flight.md` (`actor.scroller`, `actor.boss.weakpoint`, 99 and 100 in `actor.thrower`,
  70 Blast of G19a reused). The metal dragon 6_e: `bosses.md` "Metal dragon and airship", reached at point 7777 without a load; dead:
  200 steps, then 7_1. Roles of 6_e (docs/game.md "Kinds of a stage"). Requirement B17: after a last hit given in the air, the victory
  starts at the first step where the hero is back on his dragon. A change of `scene.BossSwitch` goes to the lead.
- Left by G18 and G19a, first: the switch at point 7777 loads the map and placement of the boss part when it has its own (5-e, 6-e),
  in place, without a load picture (`scene.BossSwitch`, which throws "No boss in 5-e/stage.json" today): the airship of 5-e is the
  placed record 61 (flag bit 0), placed at screen x mod 16 + 16, cage 16 to (map width - 3) x 16, forceX 0.5 pixel per step, hero
  centre 144 to 176; a restart goes to the start of the airship (B3, tested). The hero line of a boss part (`BossSwitch.getHeroLine`,
  17 in the boss part of 4_1) given to the picture. One ride fact in `actor.ActorGround` (realFakeGround) instead of `GunnerRide`,
  `ThrowerRide`, `ScrollerRide`, and the ShotField forceX of the ride set by `StageActors`, not by `StagePlay` each step.
- Pictures of 5_e, 6_1 and 6_e beside the original.

Owns across systems: hero on the flying dragon, its fire balls on the enemies, the camera of world 6, the victory over the metal dragon.

Acceptance: tests of each type, of the flight and of the metal dragon pass, the dragon beaten, B3 and B17 in headless tests, 5-e and 6-e reached at 7777 in a play test; `mvn -B -q verify` of `game` and `convert` passes; `java -jar convert/target/lionheart-remake-convert.jar all --check` shows no difference.

## L14: 4_1 with the amulet
Model: Sonnet. Effort: medium (an agreed rule of the story on existing classes, docs/agent-workflow.md "Model routing"). Depends on: G18, G19a.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/stage/StageProgress.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageStart.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayLoading.java`, `game/src/test/java/com/b3dgs/lionheart/stage/StageProgress*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/PlayScene*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/AmuletReturn*.java`

- When the amulet is owned (`stage.StoryRun.hasAmulet`), 4_1 starts at its level entry `amulet` (578.625, 6.875), not `start`: at the
  return from 8_1 and at any later load of 4_1 (`game-loop.md` "Order of the stages": 8_1, amulet taken, pose of 350 steps, then 4_1
  loaded again). Its secret exit (-8888, exit 76 of the level) then acts as a plain checkpoint, and the loading picture of 4_1 is not
  shown (docs/game.md "Layers and loading pictures").

Owns across systems: the return from 8_1 to 4_1.

Acceptance: headless tests of the three rules pass; `mvn -B -q verify` of `game` passes.

## G19c: the rest of world 6 (types 89 to 101, the metal dragon)
Model: Opus. Effort: high (a boss with a neck and weak points, docs/agent-workflow.md "Model routing"). Depends on: G19b, L14.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/Actors.java`, `game/src/main/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/main/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/main/java/com/b3dgs/lionheart/actor/boss/weakpoint/**`, `game/src/main/java/com/b3dgs/lionheart/actor/part/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/fight/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/save/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageActors.java`, `game/src/main/java/com/b3dgs/lionheart/stage/BossLinks.java`, `game/src/test/java/com/b3dgs/lionheart/actor/ActorsTest.java`, `game/src/test/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/test/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/test/java/com/b3dgs/lionheart/actor/boss/weakpoint/**`, `game/src/test/java/com/b3dgs/lionheart/actor/part/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/fight/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/save/**`, `game/src/test/java/com/b3dgs/lionheart/scene/BossSwitchTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World6*.java`, `game/src/main/resources/worlds/world-5/sprites/area-guard-type.json`, `game/src/main/resources/worlds/world-6/**`, `docs/pictures/5-e/**`, `docs/pictures/6-1/**`, `docs/pictures/6-e/**`

- Left by G19b: `Actors.setSet(ActorSet)`, called by `BossSwitch.placePart`, so the placement of 6_e spawns from the set 6_e; the
  fields `cage` [1, 3], `force` 32768, `screen` 16, `heroCenter` [144, 176] in `area-guard-type.json`, then the defaults of
  `BossSwitch` removed.
- Types 89 to 101 of `objects-castle-flight.md` in 6_1 and 6_e (`actor.scroller` 90 to 97, `actor.boss.weakpoint` 89, 98, 101,
  `actor.thrower` 99, 100), their type files. The metal dragon 6_e: `bosses.md` "Metal dragon and airship"; dead: 200 steps, then
  7_1; B17 (the victory starts at the first step where the hero is back on his dragon); roles of 6_e (docs/game.md "Kinds of a stage").
- V5: 6_1 and 6_e drawn at the rate of the screen; the option "original 25 pictures" in the options file (`save`), its menu left to G21.
- Pictures of 5_e, 6_1 and 6_e beside the original (`original/screens`, `original/screenshots`).

Owns across systems: the fire balls of the flight on the new types, the victory over the metal dragon.

Acceptance: tests of each type and of the metal dragon (phases, lengths, beaten by scripted hits, B17) pass; `mvn -B -q verify` of `game` and `convert` passes; `convert all --check` shows no difference.

## Final pass

- [ ] Every batch reported; each gap is routed to a later batch, the playtest notes to G18c.
- [ ] The branch is not behind `main`.
- [ ] `mvn -B verify`, `python3 -I scripts/check-docs.py`, `check-assets.py --require-editor`, `convert all --check` pass.
- [ ] One pull request against `main`, with a report per batch; CI green.
