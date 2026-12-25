# Run: leftovers of the code, then the themes
Mode: parallel (max 4)
Branch: claude/exciting-bell-9sxnek

Orchestrator: when every batch passes its checks, merge their commits on claude/exciting-bell-9sxnek, run `python3 -I scripts/check-sonar.py` and fix what it reports, then push it and open one pull request, ready for review.

Subagent header: the shared header of [README.md](README.md), with the trailers and the worktree given by the orchestrator.

## S1: colours of the bosses
Model: Opus. Effort: high (rendering). Depends on: nothing.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/actor/boss/weakpoint/**`, `game/src/*/java/com/b3dgs/lionheart/actor/boss/phased/**`, `game/src/*/java/com/b3dgs/lionheart/actor/boss/*.java`, `game/src/*/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/BossDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/resources/worlds/world-6/**`, `game/src/main/resources/worlds/world-7/**`.

- The flash of the scenery when the lantern of the metal dragon is hit, from `DragonFight.isFlashColors` and its palette.
- The palette 6 of boss 7, its last points.

Owns across systems: the colours a boss writes and the drawing of the stage.

Acceptance: tests of both rules, screenshots of the flash and of the palette in the wide, base and original displays.

## S2: hang of the engine
Model: Opus. Effort: high (physics of the hero). Depends on: nothing.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/scene/StageLevel.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StageCells.java`, `game/src/main/resources/hero/moves.json`.

- The hero hangs, moves along, climbs and climbs down by the `HangSystem` of the engine; the code that does it in `HeroContacts` goes.

Owns across systems: the hero on ropes and ledges, his fight and his hurt while hanging.

Acceptance: hero.md "Down", "Climb" and its ropes tested with their numbers; every playtest passes unchanged.

## S3: small leftovers
Model: Sonnet. Effort: medium (mechanical). Depends on: nothing.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/panel/**`, `game/src/*/java/com/b3dgs/lionheart/cinematic/**`, `game/src/*/java/com/b3dgs/lionheart/scene/Passage*.java`, `game/src/*/java/com/b3dgs/lionheart/stage/**`, `game/src/*/java/com/b3dgs/lionheart/sound/**`, `game/src/*/java/com/b3dgs/lionheart/theme/**`, `convert/src/**`, `editor/src/**`.

- The images `panel.PanelView` leaks, the members nothing references, the comments that cite a private place, the origins of the constants of `cinematic`.

Acceptance: a test of the released images; no member without a reference, no private place left in the declared files.

## S4: data folder beside the application
Model: Sonnet. Effort: medium (decided contract). Depends on: nothing.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/core/**`, `game/src/*/java/com/b3dgs/lionheart/scene/Game.java`, `game/src/*/java/com/b3dgs/lionheart/scene/Startup*.java`, `game/src/*/java/com/b3dgs/lionheart/scene/Launch.java`, `desktop/**`, `android/**`, `docs/modding.md`, `README.md`.

- The folder of G7 on the desktop and on Android.

Acceptance: tests of a replaced, a new and a missing file; the packaged desktop and the APK read a file of the folder.

## S5: shared facts, generator, colours of 12 bits
Model: Sonnet. Effort: medium (refactoring). Depends on: S1, S2, S3, S4.
Files you may edit: `game/src/*/java/**`.

- The facts the actors read of the hero in `actor`; one generator of the original; one widening of the colours of 12 bits.

Acceptance: `fight.Fights` imports no `actor.<behaviour>`; one class each.

## S6: long files of the view
Model: Sonnet. Effort: medium (refactoring). Depends on: S5.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/view/**`, `game/src/*/java/com/b3dgs/lionheart/theme/**`, `game/src/*/java/com/b3dgs/lionheart/stage/**`, `game/src/*/java/com/b3dgs/lionheart/sound/**`.

- `StagePicture` cut by subject (ground, layers); the origins of the constants of these packages.

Acceptance: no file over 900 lines, the same pictures.

## S12: long files of the scenes
Model: Sonnet. Effort: medium (refactoring). Depends on: S5.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/scene/**`, `game/src/*/java/com/b3dgs/lionheart/core/**`, `game/src/*/java/com/b3dgs/lionheart/menu/**`, `game/src/*/java/com/b3dgs/lionheart/panel/**`, `game/src/*/java/com/b3dgs/lionheart/save/**`, `game/src/*/java/com/b3dgs/lionheart/input/**`, `desktop/src/**`, `android/src/**`.

- `PlayScene`, `BossSwitch`, `StagePlay`, `PlayCheats` cut by subject; the data folder given by the launch, not by a static field; the origins of the constants.

Acceptance: no file over 900 lines, the same tests green.

## S7: long files of the actors
Model: Sonnet. Effort: medium (refactoring). Depends on: S5.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/actor/**`, `convert/src/**`.

- `PhasedBoss`, `HuntingClimber`, `BroodBoss`, `Actors`, `ActorSpawn` cut by subject; the members nothing references and the origins of the constants of `actor`.

Acceptance: no file over 900 lines, the same tests green.

## S8: long files of the hero and the fight
Model: Sonnet. Effort: medium (refactoring). Depends on: S2, S5.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/hero/**`, `game/src/*/java/com/b3dgs/lionheart/fight/**`.

- `HeroSystem`, `HeroContacts`, `FightRules` cut by subject; the members nothing references and the origins of the constants of `actor`.

Acceptance: no file over 900 lines, the same tests green.

## S13: members only a test reads, what is left of the comments
Model: Sonnet. Effort: medium (mechanical). Depends on: S7, S8, S12.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/actor/**`, `game/src/*/java/com/b3dgs/lionheart/hero/**`, `game/src/*/java/com/b3dgs/lionheart/fight/**`, `game/src/*/java/com/b3dgs/lionheart/core/**`, `game/src/*/java/com/b3dgs/lionheart/menu/**`, `game/src/*/java/com/b3dgs/lionheart/panel/**`, `game/src/*/java/com/b3dgs/lionheart/save/**`, `game/src/*/java/com/b3dgs/lionheart/input/**`, `game/src/*/java/com/b3dgs/lionheart/random/**`, `game/src/*/java/com/b3dgs/lionheart/reach/**`, `game/src/*/java/com/b3dgs/lionheart/debug/**`, `game/src/*/java/com/b3dgs/lionheart/gallery/**`, `game/src/*/java/com/b3dgs/lionheart/cinematic/**`, `game/src/*/java/com/b3dgs/lionheart/scene/**`, `convert/src/**`.

- The members only a test reads, the comments that still name a private place or a finished batch.

Acceptance: each member of the list removed or kept for a reason; the same tests green.

## S9: themes of the generator (batch G32)
Model: Opus. Effort: high (colours, a choice of look). Depends on: S1, S2, S3.
Files you may edit: `editor/**`, `game/src/main/resources/worlds/custom/theme/**`, `docs/editor.md`.

- The mountains of the theme `dusk`, the choices of the generator as inputs, its Amiga limits, the themes day, dawn and cold.

Acceptance: the four themes rendered over the dusk stage and looked at; the limits tested on each.

## S10: what a theme file holds (batch G32)
Model: Opus. Effort: high (rendering, a file format). Depends on: S6, S9, S13.
Files you may edit: `game/src/*/java/com/b3dgs/lionheart/theme/**`, `game/src/*/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `docs/remake/themes.md`.

- Tint by group, sky filled between two stops, speed of a layer on y, ground by its far and near speeds, period of the wave, another light, ambience.

Acceptance: each member read, refused when wrong, drawn; the original themes drawn to the same pixels as before.

## S11: fade between two themes, links cut and fade (batch G32)
Model: Opus. Effort: high (cross-module). Depends on: S10, S13.
Files you may edit: `game/src/**`, `docs/remake/**`.

- The colours slide over 2 seconds at a passage without interruption and during a stage; a link `fade` or `cut` shows what its question says.

Acceptance: tests of the slide and of both links, screenshots of a slide in the three views.
