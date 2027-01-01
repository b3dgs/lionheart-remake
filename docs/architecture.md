# Architecture

How the code of the remake is organised. Every session reads this page; [game.md](game.md) has the rules of the code, [decisions/](decisions/0001-units-and-scale.md) the reasons.

## Modules

| Module | Holds | Shipped |
|---|---|---|
| `game` | All the logic and drawing, platform-free, and all the resources | In both launchers |
| `desktop` | Desktop launcher, over the launchers of the engine: `LwjglLauncher` (an OpenGL window), or `AwtLauncher` without OpenGL or with the argument `--awt`, as `DesktopLauncher.isOpenGl` chooses. The engine opens and closes the window, the renderer, the keyboard and the mouse, the gamepads (SDL, its natives in the jar; without them the game starts with the keyboard) and the sound. `Desktop` gives it the options of the launch and the factory of the game (`Game.createFactory`); it keeps the choice of the window, asked once and before the display request, whose vertical synchronization depends on it, the storage `FileStorageProvider.forUserData("lionheart-remake")`, and the folders of the data and of the screenshots (`DesktopFolders`) | Yes |
| `android` | Gradle build of the sources of `game` with its activity, `ApplicationStorage.forFilesFolder(context)` | Yes |
| `web` | Gradle build of the sources of `game` with TeaVM, over the launcher of the engine for a browser (`WebLauncher`): the page in `web/build/web`, WebAssembly and JavaScript. No class path, native library nor socket there, so it has an edition of its own (`scene.Edition`): the resources in one ZIP file read into the memory (`PagePackage`), the songs of the modules rendered by the build to one pack of OGG songs per module (`SongPacker`, read by `sound.SongPackDecoder`), no network play. The saves are kept by the browser | Yes, published nowhere |
| `ios` | Gradle build of the sources of `game` with RoboVM, over the launcher of the engine for iOS (`GameApplication`). No native library of sc68 there: the edition of `Lionheart` plays the packs of songs of `web`, and has no network play | Yes, not signed |
| `editor` | Editor of the data of `game`, with the playtest hook | Never |
| `convert` | Converters from `original/` to the resources of `game`, `java -jar convert/target/lionheart-remake-convert.jar <converter...\|all> [--check]` | Never |

Each module has its own package tree under `com.b3dgs.lionheart`, with a `package-info.java` in each package. `game` never calls another module.

The versions of the engine modules come from its `lionengine-bom`, imported once in the root `pom.xml`, once in each of `android/build.gradle.kts`, `ios/build.gradle.kts` and `web/build.gradle.kts`: a module
names the engine modules it uses without a version.

## Packages of `game` and what each may call

Besides the engine. A package calls only those of its row; nothing but `scene` calls `debug`, `gallery` or `random`, and nothing but `reach` calls `scene` (outside of `game`, the launchers use `scene`, the module `convert` `gallery.Contents`, the module `editor` `gallery`, `scene`, `reach` and `random`).

| Package | Role | May call |
|---|---|---|
| `core` | `Simulation` (the one world of a play, its cameras), `Scale`, `Slots`, `Events`, `Marks` (of the cells), `CollisionLayers`, `DataFiles`, `Stock` (hearts, lives, sword, crystals of a player), `Sine` (the one table of the sine, on `StrictMath`: the same on a desktop and on Android), `OriginalRandom` (the generator of the original, for the bosses and the cinematics), `Rgb12` (the colour of 12 bits on 8 bits by component), `DataFolder` (the files of the player read before the packaged ones) | engine only |
| `input` | Actions, default bindings and keys of each player (`PlayerBindings`), the devices given to the players, the keyboard shared (`DeviceSet`) | engine only |
| `strings` | Texts in six languages; `StringsTest` checks the keys, the placeholders, the characters of the font of each key and its width (72 pixels for `hud.*`, 250 for the menus, 320 for the stories) | core |
| `sound` | `SoundService`, effects and music | core |
| `theme` | Tiles, parallax, colour effects, tints, pulse (`ThemePulse`: the red of 7-2, a colour from the steps of the play) and ambience of a world | core |
| `actor` | `Actor` trait, `ActorRegistry`, spawn and pickup systems, `ActorUnits` (whole pixels, hero looked at, creation of what an object makes) and the state of the play that several packages read: `WaterLine`, `ShotField`, `LevelHeight`, `HeroSight` (the `HeroLook` of the play), `Meals`, `ShotParams` | core |
| `actor.<behaviour>` | The types of the table below, one registry each | core, actor, actor.boss; a boss, `climber` and `scroller` also `actor.part` (the parts they drive) |
| `actor.catalog` | `ActorCatalog`: every registry, one owner per type | actor.* |
| `hero` | Moves of the hero, from the actions of his player | core, input |
| `fight` | Strokes, hits given and taken, strokes between heroes (`HeroDuel`) | core, input, hero, actor |
| `view` | Views V1 to V3, `PlayerView` (one camera per view, V3 anchor), drawing of a world, tints by group of its theme | core, theme, view.ambience, actor, actor.boss (`BossBody`, `BossPart`), hero (all read only) |
| `view.ambience` | Ambience of a theme over a view: `AmbienceDrawing`, an effect by kind (leaves, fog, rain with its lightnings, dust, sand, drops, wisps, fireflies, wind, snow, the embers of a lava), each drawn in the colours of the tiles through their line palette (`TilePictures`), the `Air` that follows the camera, the gusts. Its random source is its own, the play never reads it. It tells an `AmbienceEar` the thunder of a lightning, the strength of the rain and the end of a drop | core, theme |
| `panel` | Energy, lives, points, keys | core, strings, hero, view (`ViewMode`) |
| `stage` | Readers of world, stage, story, difficulty; rules of a stage (checkpoints, exits, restart) | all of the above |
| `save` | Options and saves through the engine storage | core, input, strings, view |
| `menu` | Menus and options screens of the original; the launcher menu, the first scene of the game (`GameMode`, `Launcher*`) | core, input, strings, sound, stage (readers), save, view, network |
| `cinematic` | Intro, endings, between worlds; `SceneEffects` places the dynamic effects of the remake in the shots | core, input, strings, sound, view, cinematic.effect |
| `cinematic.effect` | Dynamic effects of the cinematics (requirement S8): `EffectFilter`, a post filter of the engine per effect, its fragment shader and the same arithmetic on the CPU | engine only |
| `scene` | `Game`, `Startup`, the scenes and the way from one to the next (`MenuScenes`, `LauncherFlow`); builds a play: world, systems, views, listeners | all |
| `reach` | The tool "can this place be reached": `Reach` searches a route (`Route`) with the real hero to a `Goal` within a `Budget`, headless, or plays one again (docs/levels.md, "Can this place be reached"). Never created during a play | core, input, actor, hero, fight, stage, strings, view, scene |
| `random` | The random levels: `RandomStage` makes the files of the level of a seed from blocks (`BlockChooser`, `JoinedLevel`), served in memory before those of the game (docs/remake/random-levels.md) | core, actor, stage |
| `network` | The sessions of a network game over the engine: `Lobby`, `HostSession`, `GuestSession`, `GameSearch`; the form of what is sent (`Shown*`, `StageOrder`, `GuestBeat`), the number of the version (`NetworkVersion`). No rule and no drawing: the play is written and shown by `scene.PlayWriter` and `scene.PlayMirror` (docs/remake/network.md) | core, input, sound, stage |
| `arena` | The waves of an arena: `WaveFile` reads them, `Waves` creates their enemies as the play goes; the potion of the versus (`SupplyFile`, `Supply`); the rules of the fight are `scene.PlayArena` (docs/remake/battle.md, docs/remake/versus.md) | core, actor |
| `debug`, `gallery` | Debug view (a class by family, switched by `DebugSwitches`: docs/remake/debug-view.md) and the statistics of the frames, plus the F12 screenshots in every build; gallery of the converted material. Development builds only, but the screenshots | all, read only |

`convert` has `convert` (command line; `Converters` lists every converter), `convert.level`, `convert.picture`, `convert.theme`, `convert.sound`, `convert.text`, `convert.menu`, `convert.cinematic`, `convert.cave`, `convert.beginner`, `convert.underworld`, `convert.desert`, `convert.arena`. It may call `game`.
A development build ([0009](decisions/0009-development-build.md)): desktop `--development`, Android a debuggable APK with the extra `development`; it starts on the gallery. The debug view alone, in the game of the player: desktop `--debug`, Android the extra `debug`.

## One step

`GameLoop` at `Scale.RATE` = 50 per second calls the scene, which calls `Simulation.step`:

1. the inputs of each player advance (from the devices, or from recorded `ActionFrame`s in tests and playtests);
2. each camera captures its position;
3. the world runs its systems by slot: transform capture (engine, first), hero `Slots.HERO` 500, actors `ACTORS` 1500, movement
   (engine) 3000, collision (engine) 4000, hero on the ropes (`HangSystem` of the engine) `HERO_HANG` 4050, hero contacts `HERO_CONTACTS` 4100, fight `FIGHT` 4500, pickups `PICKUPS` 4600, spawn `SPAWN` 6000, stage rules `STAGE` 7000;
   then the world applies the creations and removals;
4. `Events.dispatch` gives the events of the step (sound, hit, pickup, end of stage) to the listeners in posting order;
5. each camera moves (follow, bounds, shake).

The drawing runs at the screen rate with the alpha of the loop and changes nothing: each position is drawn between its value at the start
and at the end of the last step (`Values.lerp` of the engine, the engine camera and transform capture).

In `scene`, `StagePlay` runs the play of a stage. `PlayCameras` (a system at `StagePlay.CAMERA_SLOT`, after the stage rules) moves
the camera of each player, or the one that all share ([co-op](remake/coop.md), "View": `SharedFocus`), and places its view; `PlayMounts` gives the ride and the flight their forced scrolling and each rider his orders. `PlayTeam` follows the deaths: the start again of the stage, and with several heroes their returns and the game over. `stage.Arrivals` remembers who reached an exit or the point of a boss (`BossWait`), so that both wait for all. `PlayMusic` holds the sounds
and the music of the stage, steps them after the simulation and plays the songs of the boss part. `PlayCheats` holds the cheat
mode, which the play scene reads through `StagePlay.getCheats()`, and `CheatFlight` its flight by the mouse; `CheatRule` alone tells the plays that can have it. In `PlayScene`,
`CurrentStage` holds the stage and its loads, `PlayFlow` what follows a step (story, stage mode, continue). `BossSwitch` starts the
boss part with `BossPlace` (cage and camera), `BossMap` (a part with a map of its own) and `BossVictory` (its end). In `hero`, `HeroSteed` (`Hero.getSteed()`) holds the mount of
the ride, the orders to the dragon and the cheat flight.

A start is wired on the `GameWiring` of the engine, which holds the loop, the scenes and the command buffer of the frame. `scene.Startup` is the one wiring code, over a
`scene.FrontEnd` that comes from a launcher of the engine (the desktop, iOS and the web page: `Game.createFactory`, over a `GameContext`) or from the launcher of the game
(Android and the tests: `Game.create`, over a `scene.Launch`). What only the game knows of its start is in `scene.GameSetup`, the same for all; what a platform
does in its own way (the files of the game, its music, the network) is the `scene.Edition` of the setup. `scene.FrameRender` is the
`LoopHook` of the wiring: the scaling of the window before the scene is drawn, black or the statistics over it, the screenshot and the cursor after it, and the time of a load dropped.

## How a play is built

`scene.StagePlay` builds it in this order, since each part reads the ones before: `StageLevel` (the level, its collision, the placement
of the difficulty), `Simulation`, `Heroes.load`, `StageActors.create` (the actors of the stage, `ShotField`, `WaterLine`, `LevelHeight`),
`Fights.load`, the rules (`PassageRules` over `stage.StageProgress`), `BossSwitch`, then a hero, a camera and a panel per player, and the
systems of the scene: the water at `WATER_SLOT`, before the heroes, the rules at `Slots.STAGE`, the cameras at `CAMERA_SLOT`. `scene.PlayStage` holds the play with its drawing (`PlayDrawing`), its hints and its passage to the next stage.

- **Actors.** `ActorCatalog.getFactory` gives the behaviour of a type; `ActorSpawn` creates an object when its area comes near the view of
  any player and removes it farther away, without a limit of number. An actor is a type file `<sheet>-type.json`, its values read by its behaviour.
- **Death.** `Fights.isRestartWanted(player)`, then `StagePlay.restart`: the hero is placed at the farthest checkpoint, the actors restart,
  nothing is loaded again. Lives below 0 are the game over.
- **Boss.** `BossSwitch` starts the boss part in the same play when its point is reached: in the map of the stage (1-3, 4-1) or in a map of its
  own that replaces it (5-1 to 5-e, 6-1 to 6-e: `StageLevel.switchMap`, `Actors.setSet`). Its files are read and its drawing made with the stage
  (`BossFiles`, `StageMap`, `MapDrawing`, `DrawnMap`), so the switch loads nothing. `stage.BossLinks` reads it from the `seamless` links of the story.
- **Drawing.** `view.StageCamera` steps, then places the view; `view.StagePicture` draws the stage by its colour lists, with a hook
  (`PictureHook`) for the actors and the heroes between its layers; `panel.PanelView` comes last, then the touch controls and the debug view.
  `view.ThemeScenery` holds what one theme draws, `view.ThemeSlide` mixes two of them by `view.SlideSteps`; `scene.StageFade` is the black of a
  link `fade`.
- **Sound.** `sound.AudioSetup` is made once at the start, over the backend of the launcher (silent without a sound line), paused in the
  background and closed at the end, after the scenes, by who opened it: the launcher of the engine, or `scene.GameRun` for the launcher of the game. `sound.Sounds` listens to the events of the play and steps after the simulation. The effects have one
  voice, and `scene.PlayPan` gives the side of each effect in the view ([sound](remake/sound.md)). The sounds of the ambience
  (`sound.AmbientSounds`, asked by the views through `scene.PlayAmbience`) take that voice only while no effect of the play sounds.

## From one scene to the next

The first scene is the launcher menu (`menu.LauncherScene`), in a logical frame twice the frame of the play, as the other menu screens.
It chooses the mode (`menu.GameMode`), the story set, the difficulty and the options, in panels (`menu.LauncherPanels`). `scene.LauncherFlow`, wired at the start by `scene.LauncherStart`, starts the mode:

- story: the introduction, the play of the story set, its end, then the launcher menu; or the saved story at once (`menu.LauncherContinue`). The main menu of the original is shown in the original game only, after the introduction and the play;
- co-op: the same for two players, on one view or on a half of the screen each (`save.Options.splitScreen`), on a save of its own ([co-op](remake/coop.md));
- network: the versus or the co-op with another machine ([network](remake/network.md)): the host runs `PlayScene` with a `HostLink`, the guest `GuestScene`, both created by `NetworkStart`;
- the speedrun: the stage chosen at once, alone, without introduction, menu nor loading picture (`PlayScene.alone`), then the launcher menu, after the time of the run ([speedrun](remake/speedrun.md)); the
  training, the random mode, the battle and the versus play a stage of their own; the battle tells the time held ([battle](remake/battle.md)), the versus its winner ([versus](remake/versus.md)). The random mode gives the play the files of its level, made from the seed (`PlayServices.withResources`).

To offer an option, add a row to its panel in `menu.LauncherPanels` and its change to `menu.LauncherModel` (a control of the players to `menu.LauncherControls`); a new subject is a new panel and its row in the panel of the options;
a new mode is a constant of `menu.GameMode` and its start in `scene.LauncherFlow`. The screen places the rows itself, in its large font while the box holds them, else in its small one, and scrolls them.

## Who owns what

| What | Owner | Rule |
|---|---|---|
| State of a play | `Simulation` and its world | No static field that changes, no global hero |
| Randomness | `Simulation.getRandom()`, seeded per world | No `java.util.Random`, no `Math.random` |
| Inputs | One engine `Player` per player, `Simulation.getInput(player)` | Only actions of `input.Actions`, never keys |
| Cameras | One per `PlayerView`, registered in `Simulation.addCamera` | The stage sets its bounds, the hero is its target |
| Heroes | One object per player, `Simulation.setHero` by the hero package | The actors find the heroes through `getHero`, never through the hero package |
| Events | `Simulation.getEvents()` | Posted by systems, read by listeners: `SoundService`, panel, stage |
| Units | `core.Scale` | 1 tile = 1 m = 16 px, y up, 50 steps per second; specs convert only through it |

## Resources and data files

All under `game/src/main/resources/`, lowercase hyphenated, a `provenance.json` per folder. `<world>` and `<stage>` are named in [levels.md](levels.md).

| Path | Holds | Written by |
|---|---|---|
| `strings/` | Texts, six languages, one file each | By hand; `convert.text` checks them against the original |
| `worlds/<world>/world.json` | World file (`stage`) | `convert.level` |
| `worlds/<world>/levels/<stage>/stage.json`, its map | Stage file (`stage`) | `convert.level` |
| `worlds/<world>/tilesets/` | Tile sheets and collisions | `convert.level` |
| `worlds/<world>/theme/` | Theme file and pictures (`theme`) | `convert.theme` |
| `worlds/<world>/sprites/` | Sheets `<class>.png` and `.json`, an actor type file `<actor>-type.json` beside them (`actor`) | `convert.picture`; the type files by hand, listed in `provenance-override.json` |
| `worlds/random/` | The blocks of the random levels, their places, the stage that names the level made from them | `editor.RandomBlocks`; `stage.json` by hand |
| `worlds/arena/` | The arena of the battle, its waves (`waves.json`), the egg and the hatchling with its ground; the pictures are those of world 1. The versus in the same arena, with its `supply.json` | `convert.arena`; `levels/versus/` by hand |
| `worlds/test/` | Test stages of the hero | By hand |
| `coop/` | Pennant of a hero who waits for the other one | By hand |
| `hero/`, `panel/` | Hero (sheets of the body and of the trail, `moves.json`, `strokes.json`, `frames.json`, `colors.json`), panel and its fonts | `convert.picture`; `moves.json` and `colors.json` by hand |
| `sounds/<module>/`, `music/` | Effects of each module as samples, listed in `sounds.json`; the Sonic Arranger modules `<name>.sa`, played by the original replay program `replay.bin` (`SonicArrangerDecoder`), listed in `music.json`, where a module without effects of its own names the module of sounds of its stages ([remake/sound.md](remake/sound.md), "Effects of a stage") | `convert.sound`; the sound of the menu by `convert.menu` |
| `stories/<story>/story.json`, `difficulties/<difficulty>.json` | Story and difficulty files (`stage`); a story may have another chain of stages for a version of the levels ([beginner.md](remake/beginner.md)) | By hand |
| `stories/stories.json` | The story sets the launcher menu offers, in its order: a new story set is a folder of `stories/` and a line here | By hand |
| `playtests/` | Editor playtest scripts | The searches of [levels.md](levels.md), "Finding a playtest" |
| `menu/` | Pictures of the menu screens, from `original/programs/x_x_opt`, with those of the launcher menu in the same gold: `launcher-title.png`, the logo of `original/programs/x_1_int/title.png`, and `launcher-frame.png`, built from the frame of `original/programs/x_3_ext/hall.png` | `convert.menu` |
| `cinematics/intro/`, `cinematics/extro/` | Timelines of the intro and the extro, their pictures and the credits, from `original/programs/x_*_int`, `x_*_ext` | `convert.cinematic`; `intro.json` and `extro.json` by hand |
| `cinematics/credits/` | What each language translates in the credits and what the remake adds to them ([remake/credits.md](remake/credits.md)) | By hand, from the texts of `old` |
| `cinematics/effects/` | Fragment shaders of the dynamic effects of the cinematics, read by a renderer on the GPU from the resources of the game | By hand, each with its CPU version in `cinematic.effect` |
| `gallery/<converter>.json` | List of the files each converter wrote (`gallery.Contents`) | `convert`, each run |

The launcher opens the data folder of the player (`Game.openDataFolder`, [modding.md](modding.md)) and gives it in `scene.GameSetup`:
`Game.createPlayerResources` puts its files before the packaged ones, for every reader.

Converted files are written again, never edited ([0008](decisions/0008-converted-files.md)): each converter writes its whole output, the same bytes
for the same input; `--check` lists what differs. A hand change is an override `<name>-override.<ext>` next to the converted file, read instead of it.

User data folder: `options.json` and `saves/<story>-<difficulty>.json`, one save per story and difficulty with a backup copy, written at each
stage end, in the background and when the game is closed (`save`, [0007](decisions/0007-saves.md)); `times.json`, the best times of the speedrun and of the battle.
Each file is a `SavedDocument` of the engine, held by `save.Saves`: it is read once, written only when it changed, and a write that fails is
logged once and tried again by the next one.

Data files ([0006](decisions/0006-data-formats.md)): strict JSON, `format` and `version` first. The fields are in the Javadoc and the schema of each reader.

| File | Format, version | Reader | Example |
|---|---|---|---|
| `worlds/<world>/world.json` | `lionheart.world` 1 | `stage.WorldFile` | `data/world.json` |
| `worlds/<world>/levels/<stage>/stage.json` | `lionheart.stage` 1 | `stage.StageFile` | `data/stage.json` |
| `worlds/<world>/theme/<theme>.json` | `lionheart.theme` 1 | `theme.ThemeFile` | `data/theme.json` |
| `worlds/<world>/sprites/<actor>-type.json` | `lionheart.actor` 1 | `actor.ActorTypeFile` | `data/actor.json` |
| `worlds/custom/theme/choices/<theme>.json` | `lionheart.theme-choices` 1 | `editor.theme.ThemeChoices` | `worlds/custom/theme/choices/dusk.json` |
| `worlds/<world>/levels/<stage>/placement.json` | `lionheart.placement` 1 | `actor.PlacementFile` | `PlacementFileTest` |
| `worlds/<world>/levels/<stage>/hard.json` | `lionheart.differences` 1 | `stage.DifferencesFile` | `data/differences.json` |
| `worlds/random/places.json` | `lionheart.blocks` 1 | `random.PlacesFile` | `PlacesFileTest`; `blocks.json` beside it is a `lionengine.blocks` of the engine |
| `worlds/<world>/sprites/<sheet>-offsets.json` | `lionheart.offsets` 1 | `actor.ActorSheet` | Beside the sheets of `game/src/main/resources/worlds/` |
| `hero/moves.json` | `lionheart.hero-moves` 1 | `hero.MovesFile` | `data/hero-moves.json` |
| `hero/strokes.json` | `lionheart.hero-strokes` 1 | `fight.StrokesFile` | The file itself |
| `hero/frames.json` | `lionheart.hero-frames` 2 | `view.HeroFrames` | The file itself |
| `hero/colors.json` | `lionheart.hero-colors` 1 | `view.HeroColors` | The file itself |
| `sounds/sounds.json` | `lionheart.sounds` 1 | `sound.SoundBank` | The file itself |
| `music/music.json` | `lionheart.music` 1 | `sound.MusicTable` | The file itself |
| `difficulties/<difficulty>.json` | `lionheart.difficulty` 1 | `stage.DifficultyFile` | `data/difficulty.json` |
| `stories/<story>/story.json` | `lionheart.story` 1 | `stage.StoryFile` | `data/story.json` |
| `stories/stories.json` | `lionheart.stories` 1 | `stage.StoryIndex` | `data/stories.json` |
| `options.json` (user data) | `lionheart.options` 4 | `save.OptionsFile` | `OptionsFileTest` |
| `saves/<story>-<difficulty>.json`, `saves/<story>-coop-<difficulty>.json` (user data) | `lionheart.save` 1 | `save.ProgressFile` | `ProgressFileTest` |
| `times.json` (user data) | `lionheart.times` 1 | `save.BestTimesFile` | `BestTimesTest` |
| `gallery/<converter>.json` | `lionheart.gallery` 1 | `gallery.Contents` | `game/src/main/resources/gallery/` |
| `cinematics/<program>/<program>.json` | `lionheart.cinematic` 1 | `cinematic.CinematicFile` | `cinematics/intro/intro.json` |
| `cinematics/<program>/pictures.json` | `lionheart.cinematic-pictures` 1 | `cinematic.PictureTable` | `cinematics/intro/pictures.json` |
| `cinematics/extro/credits.json` | `lionheart.cinematic-credits` 1 | `cinematic.Credits` | `cinematics/extro/credits.json` |
| `cinematics/credits/<language>.json` | `lionheart.cinematic-credits-language` 1 | `cinematic.CreditsLanguage` | `cinematics/credits/fr.json` |

Examples under `game/src/test/resources/`. The editor registers every format but `lionheart.offsets`, so `validate` checks them.

## Actors

Each type is the column `tactic` of `original/enemies.tsv`; a number after 101 is a type of the remake alone. `ActorCatalogTest` checks
that every type is in one registry.

| Package `actor.` | Types and classes |
|---|---|
| `platform` | 0 PathPlatform, 2 FreezablePlatform |
| `walker` | 3 HoleJumper, 4 BlockCrawler, 7 SlopeWalker, 8 Eater |
| `pickup` | 5, 38, 39, 40, 54, 60 Pickup |
| `effect` | 10, 11 Explosion, 16 Debris |
| `device` | 6 Target, 12 Checkpoint, 13 Generator, 14 BreakableTiles, 15 BreakablePart |
| `shooter` | 18 TimedShooter, 19 Shot, 20 Nest, 21 JumpingShooter |
| `flyer` | 23 StraightFlyer, 26 ShuttleFlyer |
| `ground` | 17 Spike, 22 SinkingPlatform, 24 TongueRiser |
| `part` | 25 PassivePart |
| `boss` | Shared part of the bosses, no type |
| `boss.brood` | 45 BroodBoss, 46 Egg, 47 Hatchling, 51 Flutterer, 52 FollowingBox, 53 RisingExplosion |
| `climber` | 27 DroppingClimber, 28 HuntingClimber |
| `launcher` | 29 BallLauncher, 30 BouncingBall, 31 LidShooter, 32 ArcShot, 33 WallCannon, 43 HidingThrower, 44 ThrownStone |
| `chain` | 34 RotatingChain, 35, 37 ChainLink, 36 SwingingPlatform |
| `duel` | 41 Duelist, 42 Barrier |
| `eruption` | 48 Fountain, 49 FountainPiece, 50 FountainStone, 56 FireArc, 57 ArcBall |
| `drifter` | 55 BurningPlatform, 59 FloatingStone, 61 Charger |
| `boss.segmented` | 58 SegmentedBoss |
| `thrower` | 66 Catapult, 67 CatapultStone, 68 BarrelThrower, 69 Barrel, 70 Blast, 99 GrenadeThrower, 100 Grenade |
| `gunner` | 65 TurretHead, 71 Laser, 72, 73 LaserFlash, 74 LaserDust, 75 DivingFlyer, 76 AreaGuard |
| `scroller` | 82 Mount, 83 AimingFlyer, 84 CirclingShooter, 85 DroppedBall, 86 MountFireBall, 90 WaveFlyer, 91 MagicCaster, 92 FireSpitter, 93 TurningFireSpitter, 94 CrossingFlyer, 95 DriftingMine, 96 DelayedExplosion, 97 MagicFire; helpers `Flight`, `FlightFactories`, `FlashHits` |
| `boss.weakpoint` | 89 NeckHead, 98 HeadBeam, 101 WeakPoint; the fight `DragonFight` |
| `stream` | 62 StreamMarker, 63 SpittingHead, 64 Leaper |
| `boss.phased` | 77 PhasedBoss, 78 BossFlyer, 79 WallLander, 80 LanderShot, 81 Post, 87 ThrownPlatform, 88 ScatterBall |
| `swimmer` | 102 TideSwimmer, a type of the remake alone, after those of the original ([underworld.md](remake/underworld.md)) |
| `boss.deep` | 103 PitBoss, 104 AimedBubble, types of the remake alone ([underworld.md](remake/underworld.md), "Boss"); what the boss makes, `PitMaker` |
| `ambush` | 105 Striker, 106 Lurker, 107 WaveDiver, types of the remake alone ([desert.md](remake/desert.md), "Actors") |
| `boss.crumbling` | 108 CrumblingBoss, 109 LobbedShot, types of the remake alone ([desert.md](remake/desert.md), "Boss"); its parts `BoneParts` |
