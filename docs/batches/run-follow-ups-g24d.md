# Run: G24e, follow-ups of the third playtest round

Mode: parallel (owner, 2026-12-21: "do parallel as much as you want for this session"): H1, H2 and H3 at the same time, each in its
own worktree started from main after #409.
Branch: `claude/intelligent-noether-zxvjhp`. Source: the points G24d left to the lead in docs/game.md, the owner's go of
2026-12-21 ("Run the follow-ups").

Orchestrator and subagent header: those of [run-playtest-review.md](run-playtest-review.md), and the paragraph "Recordings of the
original" of [run-playtest-review-3.md](run-playtest-review-3.md) (a recording of the owner comes before the specs).

## H1: ground search from a cell boundary, falls into the water
Model: Opus. Effort: high (collision queries of the actors, playtests). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/ActorGround.java`, `game/src/main/java/com/b3dgs/lionheart/actor/HitCheck.java`, `game/src/test/java/com/b3dgs/lionheart/actor/ActorGroundTest.java`, `game/src/test/java/com/b3dgs/lionheart/actor/HitCheckTest.java`, `game/src/main/java/com/b3dgs/lionheart/actor/climber/**`, `game/src/test/java/com/b3dgs/lionheart/actor/climber/**`, `game/src/main/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/test/java/com/b3dgs/lionheart/actor/thrower/**`, `game/src/main/java/com/b3dgs/lionheart/actor/walker/**`, `game/src/test/java/com/b3dgs/lionheart/actor/walker/**`, `game/src/main/java/com/b3dgs/lionheart/actor/flyer/**`, `game/src/test/java/com/b3dgs/lionheart/actor/flyer/**`, `game/src/main/resources/playtests/stage-1-1.json`, `game/src/main/resources/playtests/stage-1-2.json`, `game/src/main/resources/playtests/stage-1-3.json`, `game/src/main/resources/playtests/stage-2-1.json`, `game/src/main/resources/playtests/stage-2-2.json`, `game/src/main/resources/playtests/stage-3-1.json`, `game/src/main/resources/playtests/stage-3-2.json`, `game/src/main/resources/playtests/stage-3-3.json`, `game/src/main/resources/playtests/stage-4-1.json`, `game/src/main/resources/playtests/stage-5-1.json`, `game/src/main/resources/playtests/stage-5-e.json`

- docs/game.md, row "Dropping climber (G24d F3b)": `actor.ActorGround.find` takes `floor(y)`, so a search from a point on a cell
  boundary (`HitCheck.land`, the scans of the dropping climber) looks one cell higher than the original's `y >> 4`. F3b fixed
  only the dying search, half a pixel lower. Find every caller, apply the rule of the original once (in `ActorGround` if all the
  callers mean the same), with a headless test per kind of caller; a playtest that changes is searched again (docs/levels.md).
- docs/game.md, row "Walls of the original (G24d F4)": "the explosion of a falling object under `realWaterLine`" is not done. Find
  the rule in the spec (objects.md GegnerHitCheck, `realWaterLine`) and do it, with a test.

## H2: world 6, removal windows and the ground of 6_e
Model: Opus. Effort: high (spawn windows, flight, a boss playtest). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/ActorSpawn.java`, `game/src/test/java/com/b3dgs/lionheart/actor/ActorSpawnTest.java`, `game/src/main/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/test/java/com/b3dgs/lionheart/actor/scroller/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World6*.java`, `game/src/main/java/com/b3dgs/lionheart/hero/Heroes.java`, `game/src/main/resources/playtests/stage-6-1.json`, `game/src/main/resources/playtests/stage-6-e.json`

Source: the owner's recording of 6_1 (`6_1.mp4` in the uploads of the session) for the world 6 rules it shows.

- docs/game.md, row "Spawn of a fast view and the objects area (G24d F2)": the removal windows of world 6 use the view, not
  camY = screenY x 85 / 100 (objects.md "Windows"). Do the rule of the spec, with a test.
- docs/game.md, row "World 6 and the boss maps (G19b)": 6-e keeps `Heroes.FLIGHT_GROUND` because its G18c route stands on it;
  the dragon clears `fakeGround` at its first step (objects-castle-flight.md, "82 Flugdrache") in 6_e too. Remove it there and
  search the 6-e playtest again (docs/levels.md), with a test that a hurt hero falls back on his dragon in 6-e.

## H3: a short press of F12
Model: Sonnet. Effort: medium (input of one action). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/scene/FrameRender.java`, `game/src/main/java/com/b3dgs/lionheart/debug/**`, `game/src/test/java/com/b3dgs/lionheart/scene/ScreenshotsTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/FrameRenderTest.java`

- docs/game.md, row "Spawn of a fast view and the objects area (G24d F2)": F12 is read with `isDown` at render time, so a very
  short tap can be missed. Read the press so that a tap between two renders is kept (an edge of the input of the step, as the
  other actions of the play are read; see the lionengine skill for the input API), with a test of a tap shorter than a frame.

Acceptance of each batch: `mvn -B verify` green; `java -jar convert/target/lionheart-remake-convert.jar all --check` with 0
differences.
