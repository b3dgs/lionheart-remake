# G26 to G36: after the story

What is still to do, one session per batch; the owner chooses the order ([README.md](README.md)). The names of the engine below are those of
the lionengine skill: read it before any call.

| Batch | Subject | Model, effort | Waits for | Can run with |
|---|---|---|---|---|
| G26 | Beginner levels | Sonnet, medium. Opus, high for the match of the cells | | |
| G29 | Battle, versus, co-op, network | Opus, high | The owner plays each mode before the next | |
| G32 | Themes: tints, ambience, day, dawn, cold, generator, fade | Opus, high | | |
| G33 | Routes of the hard levels | Opus, high | | |
| G34 | Gamepad on the desktop, safe area of the touch controls | Opus, high | | |
| G35 | Sound of the remake, sword level in the panel | Opus, high | The decisions of the owner | |
| G36 | Leftovers of the code | Sonnet, medium. Opus, high for the colours and the hang | | |

## G26: beginner levels

The difficulty beginner plays the normal levels (`"levels": "normal"` of `difficulties/beginner.json`). To do: the beginner levels of the
old remake, imported as levels of this difficulty for the stages of the original. The branch `old` has seven (swamp, spidercave1,
ancienttown, lava, secret, airship, tower, each a `.lvl` and its picture `stage.png` in `level/*/beginner/`, on the tile sheets of `old`) and the
twelve stage files of `stage/story/beginner/`. No table gives their cells as tiles of the original, as `cave3-map.tsv` does for the third
cave: the batch starts by matching each cell of `stage.png` with the tiles of the stage it comes from (requirement E6, import of a
level rip in PNG), or by asking the reference repository for such a table ([game.md](../game.md), "For the reference repository").

A stage names its difficulties and their levels ([levels.md](../levels.md), "Hard levels"). The format of a `.lvl` is in
[remake/underworld.md](../remake/underworld.md), "Format of a `.lvl`", with its reader in `convert.underworld`. The small maps of Underworld
(`original/underworld/`) are its beginner levels: same batch.

Test: no new picture in the resources; each imported stage loads, its objects are created, a route or a walk ends it; the four
difficulties of `scene.WholeStoryTest` still pass.

## G29: other modes

One session per mode, in this order, each played by the owner before the next: battle, versus, co-op on one screen then split, network
with `lionengine-multiplayer`. The speedrun is built ([remake/speedrun.md](../remake/speedrun.md)); the owner plays it before the battle.

[remake/modes.md](../remake/modes.md) has what the old remake had, what the game has today, the places of the code written for one player,
and the questions, whose defaults are taken (owner, 2026-12-22). The modes are listed in `menu.GameMode` and cannot be started; a mode
starts in `scene.LauncherFlow`. Each mode built gets its own page in `docs/remake/`.

- Battle: one player, one arena and its waves. No rule of several players.
- Versus: two players, so two devices (batch G34), colours, strokes that hurt a hero (`fight.FightRules` tests the actors only).
- Co-op: the places written for one player are corrected first: the stock of the story, one game over and one restart for all, the
  screen of the first player read by the actors of the ride and the flight, one `Flight` and one `DragonFight` for all, the dragon
  that follows the nearest hero and not its rider.
- Network: last.

## G32: themes

Requirements T1 to T4, and the cut and the fade of a link (T5: a link `seamless` is done, `cut` and `fade` are read by no code). Today a
theme is one file with sky, gradation, layers, ground, water and light, and only the dusk theme was added. To do:

- A tint by group (background, foreground, enemies): the tints are one palette of 32 registers.
- The ambience: the member `ambience` is accepted and read by nothing (particles; the music stays a rule of the stage unless the owner
  moves it).
- The sky filled between two stops: a stop keeps its colour to the next one today, only the generator writes many stops.
- What "Part of a theme" of the requirements asks and the file does not hold: a speed of a layer on y (`ThemeScroll` is horizontal), the
  2.5D ground given by its far speed, its near speed and its stretch (it is a list of one period per line), the period of the wave (fixed
  in the code), another light than the moon (`panel/moon.png`).
- The themes day, dawn and cold. The mountains of the theme `dusk` are drawn as outlines: to correct first.
- The choices of the generator (hour, warm or cold, contrast) as inputs of the editor: those of the dusk are constants of
  `editor.DuskTheme`. "Amiga" limits checked: 4,096 colours, one change per line.
- The fade between two themes, during a stage or between two: `ThemeFade` of the engine (module `lionengine-scenery`) takes a `Theme` of the
  engine, made from a file `lionengine.theme`: see first whether the theme of the game can be given to it. The passage without
  interruption then slides its colours over 2 seconds ([remake/transition-and-random-levels.md](../remake/transition-and-random-levels.md),
  question 7) and a link `fade` or `cut` shows what its questions 3 and 4 say.

## G33: routes of the hard levels

Requirements section 2, "Enemies, bosses". The hard levels are loaded and played 200 steps by `scene.HardLevelsTest`, and
`scene.WholeStoryTest` walks the story in hard and lionhard without playing the stages; no route plays one to its end. One playtest per
hard level, found with the tools of [levels.md](../levels.md), "Finding a playtest": the five levels of their own (1-1, 2-1, 2-2, 3-1, 3-2),
then the six made of differences (1-2, 1-3, 3-3, 4-1, 7-1, 8-1), each with the effects and poses it meets. The order of their checkpoints
by first touch (game.md, "Order of the checkpoints": the levels of their own keep x then y until then, since the converter does not tell
`Levels` the difficulty it builds). A whole story in hard chained from them, as `scene.WholeStoryRoutesTest` does in normal.

## G34: gamepad on the desktop, safe area

The desktop launcher reads the keyboard and the mouse only, while the default bindings already name the buttons and Android plays with a
gamepad. Wire the gamepads in `desktop` (module `lionengine-input-sdl`, `SdlGamepads`, skill task "Play with gamepads on desktop"), with the
natives in the packages of Windows and Linux and a start that goes on without them when SDL cannot start (`SdlGamepads.openOrNone`, which logs
it), unless the desktop launcher of the engine gives them already (`context.getGamepads()`). The buttons in the keys panel of the launcher
menu, and the keys of the second player. The owner tries it with a pad: the cloud has none. The safe area of the touch controls: the engine
keeps the surface clear of the display cutout on Android but gives the game no insets; if the controls must also avoid the gesture
areas of the system, an engine change request first. The pad and the buttons have three sizes and a hand in the menu, no size in pixels.

## G35: sound of the remake, sword level

Decided by the owner ([game.md](../game.md), "Open points", rows "Sound of the remake (S6)" and "Sword level in the panel (S1)").
The option "Original game" keeps the sound and the panel of the original: one centred voice, no sword.

- Overlap (S6), base and wide views: `sound.SoundArbiter` keeps the priority and the lock of the original to accept an effect, and
  `sound.AudioEffects` no longer stops the running effect: 4 voices, the lowest priority cut when they are busy, then the oldest.
  `AudioEffectsTest#testFullGainAnywhere` (one voice) stays true with "Original game" only.
- Stereo (S6), base and wide views: an effect is panned by the place of its source in the view, from the centre to at most 50 % to one
  side at the edges; the effects of the hero stay centred (`sound.SoundService` already takes the x of the source).
- The three unused effects of S6, in every view: 9 when the hero sinks in the water, 23 when the metal dragon spits its beam, 57 when the
  dragon of the hero spits (requirements.md, S6; audio.md, table of the effects): each one asked at that event, with a headless test of the
  event and its effect. The other effects with a sample that are never asked (10, 20, 24, 32, 33, 42, 44, 47, 54) stay silent; Underworld
  plays the effect 24 for a bubble.
- Sword level (S1): a row of the launcher menu sets `swordLevel` (off by default, strings in six languages); on, the panel shows the picture
  of the sword pickup (type 54), small, beside the crystal counter, in the colours of the trail of the current level (hud-text.md, "The
  sword"), in every view but "Original game". The place fits the panel in the three views and with two players.

## G36: leftovers of the code

One session, in this order, each with its tests:

- Colours of the bosses (P10): the flash of the scenery when the lantern of the metal dragon is hit (`DragonFight.isFlashColors` is
  computed and never drawn; its palette is in game.md, "World 6 and the metal dragon"), the palette 6 of boss 7 (its last points keep the
  palette 5).
- The hero on the `HangSystem` of the engine (game.md, "Hang of the engine").
- `fight.Fights` names four actor types (`PhasedBoss`, `SwingingPlatform`, `Duelist`, `Eater`): shared facts in `actor` instead.
- `panel.PanelView` leaks three images at each load of a stage.
- The members that nothing references (`cinematic.LandscapeScript.getUpper`, `scene.PassageRun.getWaited`; search the others), and those that only
  a test reads where the test can do without.
- About 20 comments that cite a private place of the source of the original (an address of a program, as in `cinematic.FortressScript`, `CastleScript`,
  `Explosions`, `ProgramRandom`): the spec and its section instead.
- The generator of the original written twice (`actor.boss.BossRandom`, `cinematic.ProgramRandom`) and the colour of 12 bits widened in five
  classes (`cinematic.Palettes`, `theme.ThemeColor`, `menu.MenuFade`, `view.BossColours`, `panel.LoadingFade`).
- The origin of about 220 constants that name a file only or nothing (the cinematic scripts first; rule 4 of game.md).
- The long files, over 900 lines: `PhasedBoss`, `StagePicture` (ground, layers), `PlayScene`, `HeroSystem`, `BossSwitch` (cage, victory, creation),
  `HuntingClimber` (head and ball), `BroodBoss`, `HeroContacts`, `FightRules` (hits taken, strokes); then `Actors`, `StagePlay`, `ActorSpawn`, `PlayCheats`.
- Mods without a build (G7), decided by the owner: a data folder beside the application, read before the resources of the package
  (a file there replaces the packaged file of the same path, a new one adds to them); on Android, the external files folder of the
  application unless the owner chooses otherwise (game.md, "Open points", "Files replaced without a build").
