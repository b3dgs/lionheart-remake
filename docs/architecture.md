# Architecture

How the code of the remake is organised. Every batch reads this page; [game.md](game.md) has the rules of the code, [decisions/](decisions/0001-units-and-scale.md) the reasons.

## Modules

| Module | Holds | Shipped |
|---|---|---|
| `game` | All the logic and drawing, platform-free, and all the resources | In both launchers |
| `desktop` | AWT launcher: window, keyboard and mouse, `FileStorageProvider.forUserData("lionheart-remake")` | Yes |
| `android` | Gradle build of the sources of `game` with its activity, `ApplicationStorage.forFilesFolder(context)` | Yes |
| `editor` | Editor of the data of `game`, with the playtest hook | Never |
| `convert` | Converters from `original/` to the resources of `game`, `java -jar convert/target/lionheart-remake-convert.jar <converter...\|all> [--check]` | Never |

Each module has its own package tree under `com.b3dgs.lionheart`, with a `package-info.java` in each package. `game` never calls another module.

## Packages of `game` and what each may call

Besides the engine. A package calls only those of its row; nothing but `scene` calls `debug`, `gallery` or `random`, and nothing but `reach` calls `scene` (outside of `game`, the launchers use `scene`, the module `convert` `gallery.Contents`, the module `editor` `gallery`, `scene`, `reach` and `random`).

| Package | Role | May call | Owner |
|---|---|---|---|
| `core` | `Simulation` (the one world of a play, its cameras), `Scale`, `Slots`, `Events`, `Marks` (of the cells), `CollisionLayers`, `DataFiles` | engine only | G01, then the lead |
| `input` | Actions and default bindings | engine only | G01, G11 |
| `strings` | Texts in six languages | core | G04, G21 |
| `sound` | `SoundService`, effects and music | core | G10 |
| `theme` | Tiles, parallax and colour effects of a world | core | G09 |
| `actor` | `Actor` trait, `ActorRegistry`, spawn and pickup systems, `ActorUnits` (whole pixels, hero looked at, creation of what an object makes) and the state of the play that several packages read: `WaterLine`, `ShotField`, `LevelHeight`, `HeroLook`, `ShotParams` | core | G08 |
| `actor.<behaviour>` | The types of the table below, one registry each | core, actor, actor.boss; a boss, `climber` and `scroller` also `actor.part` (the parts they drive) | table below |
| `actor.catalog` | `ActorCatalog`: every registry, one owner per type | actor.* | G01, G08 |
| `hero` | Moves of the hero, from the actions of his player | core, input | G06 |
| `fight` | Strokes, hits given and taken | core, input, hero, actor | G07 |
| `view` | Views V1 to V3, `PlayerView` (one camera per view, V3 anchor), drawing of a world | core, theme, actor, actor.boss (`BossBody`, `BossPart`), hero (all read only) | G01, G09 |
| `panel` | Energy, lives, points, keys | core, strings, hero, view (`ViewMode`) | G10 |
| `stage` | Readers of world, stage, story, difficulty; rules of a stage (checkpoints, exits, restart) | all of the above | G01b, G13 |
| `save` | Options and saves through the engine storage | core, input, strings, view | G01b, G21 |
| `menu` | Menus and options screens of the original; the launcher menu, the first scene of the game (`GameMode`, `Launcher*`) | core, input, strings, sound, stage (readers), save, view | G21, launcher menu |
| `cinematic` | Intro, endings, between worlds; `SceneEffects` places the dynamic effects of the remake in the shots | core, input, strings, sound, view, cinematic.effect | G22, G23 |
| `cinematic.effect` | Dynamic effects of the cinematics (requirement S8): `EffectFilter`, a post filter of the engine per effect, its fragment shader and the same arithmetic on the CPU | engine only | Owner request, 2026-12-21 |
| `scene` | `Game`, `Startup`, the scenes and the way from one to the next (`MenuScenes`, `LauncherFlow`); builds a play: world, systems, views, listeners | all | G01, G13, G21 |
| `reach` | The tool "can this place be reached": `Reach` searches a route (`Route`) with the real hero to a `Goal` within a `Budget`, headless, or plays one again (docs/levels.md, "Can this place be reached"). Never created during a play | core, input, actor, hero, fight, stage, strings, view, scene | G30 |
| `random` | The random levels: `RandomStage` makes the files of the level of a seed from blocks (`BlockChooser`, `JoinedLevel`), served in memory before those of the game (docs/remake/random-levels.md) | core, actor, stage | G30 |
| `debug`, `gallery` | Debug view (G11), plus the F12 screenshots in every build (G24d); gallery of the converted material (G01b, G05). Development builds only, but the screenshots | all, read only | as named |

`convert` has `convert` (command line, G01b), `convert.level` (G02), `convert.picture`, `convert.theme`, `convert.sound` (G03), `convert.text` (G04), `convert.menu` (G21), `convert.cinematic` (G22, G23), `convert.cave` (G26), `convert.underworld` (G25). It may call `game`.
A development build ([0009](decisions/0009-development-build.md)): desktop `--development`, Android a debuggable APK with the extra `development`; it starts on the gallery.

## One step

`GameLoop` at `Scale.RATE` = 50 per second calls the scene, which calls `Simulation.step`:

1. the inputs of each player advance (from the devices, or from recorded `ActionFrame`s in tests and playtests);
2. each camera captures its position;
3. the world runs its systems by slot: transform capture (engine, first), hero `Slots.HERO` 500, actors `ACTORS` 1500, movement
   (engine) 3000, collision (engine) 4000, hero contacts `HERO_CONTACTS` 4100, fight `FIGHT` 4500, pickups `PICKUPS` 4600, spawn `SPAWN` 6000, stage rules `STAGE` 7000;
   then the world applies the creations and removals;
4. `Events.dispatch` gives the events of the step (sound, hit, pickup, end of stage) to the listeners in posting order;
5. each camera moves (follow, bounds, shake).

The drawing runs at the screen rate with the alpha of the loop and changes nothing: each position is drawn between its value at the start
and at the end of the last step (`Scale.interpolate`, the engine camera and transform capture).

In `scene`, `StagePlay` runs the play of a stage. `PlayCameras` (a system at `StagePlay.CAMERA_SLOT`, after the stage rules) moves
the camera of each player, places its view and gives the ride and the flight their forced scrolling. `PlayMusic` holds the sounds
and the music of the stage, steps them after the simulation and plays the songs of the boss part. `PlayCheats` holds the cheat
mode, which the play scene reads through `StagePlay.getCheats()`. In `hero`, `HeroSteed` (`Hero.getSteed()`) holds the mount of
the ride, the orders to the dragon and the cheat flight.

## From one scene to the next

The first scene is the launcher menu (`menu.LauncherScene`), in a logical frame twice the frame of the play, as the other menu screens.
It chooses the mode (`menu.GameMode`), the story set, the difficulty and the options, in panels (`menu.LauncherPanels`). `scene.LauncherFlow`, wired at the start by `scene.LauncherStart`, starts the mode:

- story: the introduction, the main menu of the original, the play of the story set, its end; the quit of the main menu comes back to the launcher menu;
- a stage mode (speedrun): the stage chosen at once, alone, without introduction, menu nor loading picture (`PlayScene.alone`), then the launcher menu, after the time of the run ([speedrun](remake/speedrun.md)); the
  training and the random mode play a stage of their own. The random mode gives the play the files of its level, made from the seed (`PlayServices.withResources`).

To offer an option, add a row to its panel in `menu.LauncherPanels` and its change to `menu.LauncherModel`; a new subject is a new panel and its row in the panel of the options;
a new mode is a constant of `menu.GameMode` and its start in `scene.LauncherFlow`. The screen places the rows itself, in its large font while the box holds them, else in its small one, and scrolls them.

## Who owns what

| What | Owner | Rule |
|---|---|---|
| State of a play | `Simulation` and its world | No static field that changes, no global hero |
| Randomness | `Simulation.getRandom()`, seeded per world | No `java.util.Random`, no `Math.random` |
| Inputs | One engine `Player` per player, `Simulation.getInput(player)` | Only actions of `input.Actions`, never keys |
| Cameras | One per `PlayerView`, registered in `Simulation.addCamera` | The stage sets its bounds, the hero is its target |
| Heroes | One object per player, `Simulation.setHero` by the hero package | The actors find the heroes through `getHero` and `getPlayerOf`, never through the hero package |
| Events | `Simulation.getEvents()` | Posted by systems, read by listeners: `SoundService`, panel, stage |
| Units | `core.Scale` | 1 tile = 1 m = 16 px, y up, 50 steps per second; specs convert only through it |

## Resources and data files

All under `game/src/main/resources/`, lowercase hyphenated, a `provenance.json` per folder. `<world>` and `<stage>` are named by G02.

| Path | Holds | Written by |
|---|---|---|
| `strings/` | Texts, six languages | G04, G21 |
| `worlds/<world>/world.json` | World file (`stage`) | G02 |
| `worlds/<world>/levels/<stage>/stage.json`, its map | Stage file (`stage`) | G02 |
| `worlds/<world>/tilesets/` | Tile sheets and collisions | G02 |
| `worlds/<world>/theme/` | Theme file and pictures (`theme`) | G03, G09 |
| `worlds/<world>/sprites/` | Sheets `<class>.png` and `.json` (G03), an actor type file `<actor>-type.json` beside them (`actor`) | G03, actor batches |
| `worlds/random/` | The blocks of the random levels, their places, the stage that names the level made from them | `editor.RandomBlocks` (G30); `stage.json` by hand |
| `worlds/test/` | Test stages of the hero | G06 |
| `hero/`, `panel/`, `sounds/`, `music/` | Hero, panel, effects, music | G03 |
| `stories/<story>/story.json`, `difficulties/<difficulty>.json` | Story and difficulty files (`stage`) | G13 |
| `stories/stories.json` | The story sets the launcher menu offers, in its order: a new story set is a folder of `stories/` and a line here | By hand |
| `playtests/` | Editor playtest scripts | G01, G13 |
| `menu/` | Pictures of the menu screens, from `original/programs/x_x_opt`; `launcher-frame.png` and `launcher-logo.png` of the launcher menu, from `original/unused` | `convert.menu` (G21) |
| `cinematics/intro/`, `cinematics/extro/` | Timelines of the intro and the extro, their pictures and the credits, from `original/programs/x_*_int`, `x_*_ext` | `convert.cinematic` (G22, G23); `intro.json` and `extro.json` by hand |
| `cinematics/effects/` | Fragment shaders of the dynamic effects of the cinematics, read by a renderer on the GPU from the resources of the game | By hand, each with its CPU version in `cinematic.effect` |
| `gallery/<converter>.json` | List of the files each converter wrote (`gallery.Contents`) | `convert`, each run |

Converted files are written again, never edited ([0008](decisions/0008-converted-files.md)): each converter writes its whole output, the same bytes
for the same input; `--check` lists what differs. A hand change is an override `<name>-override.<ext>` next to the converted file, read instead of it.

User data folder: `options.json` and `saves/<story>-<difficulty>.json`, one save per story and difficulty with a backup copy, written at each
stage end and in the background (`save`, [0007](decisions/0007-saves.md)); `times.json`, the best times of the speedrun.

Data files ([0006](decisions/0006-data-formats.md)): strict JSON, `format` and `version` first. The fields are in the Javadoc and the schema of each reader.

| File | Format, version | Reader | Example |
|---|---|---|---|
| `worlds/<world>/world.json` | `lionheart.world` 1 | `stage.WorldFile` | `data/world.json` |
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` 1 | `stage.StageFile` | `data/stage.json` |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` 1 | `theme.ThemeFile` | `data/theme.json` |
| `worlds/<world>/sprites/<actor>-type.json` | `lionheart.actor` 1 | `actor.ActorTypeFile` | `data/actor.json` |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` 1 | `actor.PlacementFile` | `PlacementFileTest` |
| `worlds/<world>/levels/<stage>/hard.json` | `lionheart.differences` 1 | `stage.DifferencesFile` | `data/differences.json` |
| `worlds/random/places.json` | `lionheart.blocks` 1 | `random.PlacesFile` | `PlacesFileTest`; `blocks.json` beside it is a `lionengine.blocks` of the engine |
| `worlds/<world>/sprites/<sheet>-offsets.json` | `lionheart.offsets` 1 | `actor.ActorSheet` | Beside the sheets of `game/src/main/resources/worlds/` |
| `hero/moves.json` | `lionheart.hero-moves` 1 | `hero.MovesFile` | `data/hero-moves.json` |
| `hero/strokes.json` | `lionheart.hero-strokes` 1 | `fight.StrokesFile` | The file itself |
| `hero/frames.json` | `lionheart.hero-frames` 1 | `view.HeroFrames` | The file itself |
| `sounds/sounds.json` | `lionheart.sounds` 1 | `sound.SoundBank` | The file itself |
| `music/music.json` | `lionheart.music` 1 | `sound.MusicTable` | The file itself |
| `difficulties/<difficulty>.json` | `lionheart.difficulty` 1 | `stage.DifficultyFile` | `data/difficulty.json` |
| `stories/<story>/story.json` | `lionheart.story` 1 | `stage.StoryFile` | `data/story.json` |
| `stories/stories.json` | `lionheart.stories` 1 | `stage.StoryIndex` | `data/stories.json` |
| `options.json` (user data) | `lionheart.options` 1 | `save.OptionsFile` | `OptionsFileTest` |
| `saves/<story>-<difficulty>.json` (user data) | `lionheart.save` 1 | `save.ProgressFile` | `ProgressFileTest` |
| `times.json` (user data) | `lionheart.times` 1 | `save.BestTimesFile` | `BestTimesTest` |
| `gallery/<converter>.json` | `lionheart.gallery` 1 | `gallery.Contents` | `game/src/main/resources/gallery/` |
| `cinematics/<program>/<program>.json` | `lionheart.cinematic` 1 | `cinematic.CinematicFile` | `cinematics/intro/intro.json` |
| `cinematics/<program>/pictures.json` | `lionheart.cinematic-pictures` 1 | `cinematic.PictureTable` | `cinematics/intro/pictures.json` |
| `cinematics/extro/credits.json` | `lionheart.cinematic-credits` 1 | `cinematic.Credits` | `cinematics/extro/credits.json` |

Examples under `game/src/test/resources/`. The editor registers every format but `lionheart.offsets`, so `validate` checks them.

## Actors

Each type is the column `tactic` of `original/enemies.tsv`. `ActorCatalogTest` checks that every type is in one registry and that each
package has one batch.

| Package `actor.` | Batch | Types and classes |
|---|---|---|
| `platform` | G08 | 0 PathPlatform, 2 FreezablePlatform |
| `walker` | G08 | 3 HoleJumper, 4 BlockCrawler, 7 SlopeWalker, 8 Eater |
| `pickup` | G08 | 5, 38, 39, 40, 54, 60 Pickup |
| `effect` | G08 | 10, 11 Explosion, 16 Debris |
| `device` | G08 | 6 Target, 12 Checkpoint, 13 Generator, 14 BreakableTiles, 15 BreakablePart |
| `shooter` | G12 | 18 TimedShooter, 19 Shot, 20 Nest, 21 JumpingShooter |
| `flyer` | G12 | 23 StraightFlyer, 26 ShuttleFlyer |
| `ground` | G12 | 17 Spike, 22 SinkingPlatform, 24 TongueRiser |
| `part` | G12 | 25 PassivePart |
| `boss` | G15 | Shared part of the bosses, no type |
| `boss.brood` | G15 | 45 BroodBoss, 46 Egg, 47 Hatchling, 51 Flutterer, 52 FollowingBox, 53 RisingExplosion |
| `climber` | G16 | 27 DroppingClimber, 28 HuntingClimber |
| `launcher` | G17 | 29 BallLauncher, 30 BouncingBall, 31 LidShooter, 32 ArcShot, 33 WallCannon, 43 HidingThrower, 44 ThrownStone |
| `chain` | G17 | 34 RotatingChain, 35, 37 ChainLink, 36 SwingingPlatform |
| `duel` | G17 | 41 Duelist, 42 Barrier |
| `eruption` | G18 | 48 Fountain, 49 FountainPiece, 50 FountainStone, 56 FireArc, 57 ArcBall |
| `drifter` | G18 | 55 BurningPlatform, 59 FloatingStone, 61 Charger |
| `boss.segmented` | G18 | 58 SegmentedBoss |
| `thrower` | G19 | 66 Catapult, 67 CatapultStone, 68 BarrelThrower, 69 Barrel, 70 Blast, 99 GrenadeThrower, 100 Grenade |
| `gunner` | G19 | 65 TurretHead, 71 Laser, 72, 73 LaserFlash, 74 LaserDust, 75 DivingFlyer, 76 AreaGuard |
| `scroller` | G19 | 82 Mount, 83 AimingFlyer, 84 CirclingShooter, 85 DroppedBall, 86 MountFireBall, 90 WaveFlyer, 91 MagicCaster, 92 FireSpitter, 93 TurningFireSpitter, 94 CrossingFlyer, 95 DriftingMine, 96 DelayedExplosion, 97 MagicFire; helpers `Flight`, `FlightFactories`, `FlashHits` |
| `boss.weakpoint` | G19 | 89 NeckHead, 98 HeadBeam, 101 WeakPoint; the fight `DragonFight` |
| `stream` | G20 | 62 StreamMarker, 63 SpittingHead, 64 Leaper |
| `boss.phased` | G20 | 77 PhasedBoss, 78 BossFlyer, 79 WallLander, 80 LanderShot, 81 Post, 87 ThrownPlatform, 88 ScatterBall |
| `swimmer` | G25 | 102 TideSwimmer, a type of the remake alone, after those of the original ([underworld.md](remake/underworld.md)) |
| `boss.deep` | G25 | 103 PitBoss, 104 AimedBubble, types of the remake alone ([underworld.md](remake/underworld.md), "Boss"); what the boss makes, `PitMaker` |

G08 may change the value of every registry (a class name today) into a factory, before the other actor batches start.

## Later batches

| Batch | Packages | Resources |
|---|---|---|
| G01b | `save`, `stage` (readers), `gallery`, module `convert` | `game/src/test/resources/data/` |
| G02, G03, G04 | `convert.level`; `convert.picture`, `convert.theme`, `convert.sound`; `convert.text` | `worlds/*/levels`, `tilesets`; `theme`, `sprites`, `hero`, `panel`, `sounds`, `music`; `strings` |
| G06, G07, G08 | `hero`; `fight`; `actor` and its G08 rows | `worlds/test/`; none; `worlds/*/sprites` of their types |
| G09, G10, G11 | `theme`, `view`; `sound`, `panel`; `input`, `debug` | none of the converted files |
| G12, G15 to G20 | Their rows of the actor table | The actor type files of their types |
| G13 | `stage` (rules), `scene` (play) | `stories/`, `playtests/` |
| G21, G22, G23 | `menu`, `save`, `strings`, `convert.menu`; `cinematic`, `convert.cinematic` | `strings/`, `menu/`; `cinematics/` |
