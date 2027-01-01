# Requirements of the remake

From the answers of the owner in REVIEW.md, 2026-12-17, and after it. `R` is a number of that document. Where both differ, this one wins.
The specs give the numbers. Nothing has to be bit-perfect.

**(default)** marks a detail the owner did not decide: a choice made here, to be changed at will.

## 1 Rules for everything

| Id | Requirement | From |
|---|---|---|
| G1 | Readable first: clear and clean code, well organised, no name of a world or a stage in the code | Wishes |
| G2 | New code on the branch `main` of `lionheart-remake`, started from `sample-project`, with nothing of the old game left in it. The old game stays on the branch `old` (tag `v1.3.0` and 137 commits after it) and is not a reference for the implementation | R4 |
| G3 | What the engine lacks and another game could use goes to LionEngine v11, **first**, in its own batches | R6, section 10 |
| G4 | One game logic, 50 steps per second, drawn between two steps at 60, 120 Hz or more. Only display options, no "original routine" | R1, R2 |
| G5 | Ready for several players, then for the network, from the first hero: no global hero, inputs by player, one camera per view, seeded random, no logic in the drawing | R8, wishes |
| G6 | Windows, Linux and Android. Android is built by each long build and playable at each step, with touch controls made for it | R9, wishes |
| G7 | Easy to change: texts, pictures, sounds, levels, themes and worlds are files in folders, replaced or added without building: a data folder beside the application, read before the packaged resources | Wishes. Owner, 2026-12-25 |
| G8 | Debug view, in the game with `--debug` and in development builds: layers, collision of the tiles, boxes, start, checkpoints, exits, hit points, state of the hero, and what `lionengine-debug` already shows | Wishes |

## 2 Accepted when

| Area | Criterion |
|---|---|
| Hero | Top speed and durations equal, jump heights within 1 pixel, same reach of the strokes: automatic tests on the tables of the specs |
| Enemies, bosses | Same behaviour, speed, hits and rhythm. Played, and compared with the videos |
| Picture | Same colours and layers, nothing visible side by side with the extracted frames, in the original view |
| Intro, extro | Scenes on the same music points |
| Music, sounds | By ear, by the owner |

## 3 Game

| Id | Requirement | From |
|---|---|---|
| P1 | Rules of the original for the story: hearts, tries, continues. Beginner added. A difficulty is data: hearts, continues, strength, levels | R11, R12 |
| P2 | Progress saved at each stage; Start game starts a new game (owner, 2026-12-21). The row Continue of the launcher menu resumes the saved story at the stage reached, without introduction nor main menu (owner, 2026-12-26; docs/remake/launcher.md, "Events") | R12 |
| P3 | The restart is at the farthest checkpoint, not at the last touched | R13 |
| P4 | Option "assisted jump", off by default | R14 |
| P5 | Jump with up or with a button, freely assigned | R15 |
| P6 | The hero shows his new picture at once, without the delay of 2 steps. Kept as a constant to compare when playing step 3 | R16 |
| P7 | No new move in the original stages. Swimming: no state and no pictures for now; the cells of the hero sheets after 124 stay free for it | R17, R41. Owner, 2026-12-18 |
| P8 | Objects appear just outside of the view in use. No limit of 32 | R18 |
| P9 | Effects of the fast Amiga everywhere: more explosions, debris and sparks, **and the fire arc with twice as many parts and half the pause** | R19 |
| P10 | Bosses: phases, pauses, attacks and colours of the specs | Section 3 |
| P11 | From the victory over a boss the hero cannot be hurt or die | B2 |
| P12 | First boss: two flags in its data, "dies at the end of its attack" and "wrong flash colours", both on. Off, it dies at once and has the right colours | B16 |
| P13 | Cheat mode of the original: switched on and off by the same keys, the same effects and keys once on (game-loop.md "Cheat mode", "Keys"). In the story for one player, the training and the random levels only; in the speedrun, the battle, the versus, the co-op and every network game its keys answer nothing, but with `--debug` or in a development build, over the network when every machine has it. The free flight is switched by the left control key only, the stroke is on the right one only | Owner, 2026-12-20; modes, owner, 2026-12-26; keys, owner, 2026-12-27 |

### Bugs of the original

The specs describe the original, bugs included. This table says what the remake does.

| Id | In the original | Remake |
|---|---|---|
| B1 | Dying while touching an exit loads the next stage and costs a life | Fixed: he dies and restarts |
| B2 | Dying just after killing a boss can lose the end of the stage, or win it and lose a life | Fixed: see P11 |
| B3 | A death on the airship restarts at its far end and skips it | Fixed: start of the airship |
| B4 | A continue on the ride shows a wrong part of the map | Fixed |
| B5 | 2_2 Hard has no start position | Fixed in the level |
| B6 | 100 crystals are lost when 8 hearts are reached | Fixed: an extra life |
| B7 | Picking up a lower sword lowers the level | Fixed |
| B8 | Broken tiles stay broken after a death | Kept |
| B9 | With sword 4, a dragon fireball heals a flashing enemy | Fixed |
| B10 | Being hit while on guard strikes back at once | Kept |
| B11 | Damaging ground hurts up to 16 pixels before the contact | Fixed: 4 pixels at most |
| B12 | After some drops from an edge he slides on a 45 degree slope and cannot run | Fixed |
| B13 | A dying hero drifts with the platform | Fixed |
| B14 | The floating platform sinks without limit | Kept |
| B15 | All the wasps count for the last nest created | Fixed: each nest counts its own |
| B16 | First boss: killed, it goes on until the end of its attack. Wrong flash colours | Kept, as two flags: see P12 |
| B17 | The statue of the last stage lands from the wall without shaking the screen. After a last hit given in the air, the victory over the metal dragon does not start | Fixed: an earthquake of 16 with effect 65 at the first landing too. The victory starts at the first step where the hero is back on his dragon |
| B18 | Intro, landscape: the objects in front start to scroll one step after it | Fixed: they start together |
| B19 | Intro, corridor: the right pillars, and one of the left, are drawn with a black border over what is behind them | Fixed: every pillar has a transparent border |
| B20 | Kneeling, one step without the guard between the end of the leg sweep and the guard | Fixed: the guard at once |

Modes after the story: training first, then speedrun, battle ([remake/battle.md](remake/battle.md)), versus ([remake/versus.md](remake/versus.md)), co-op on one screen or a split one ([remake/coop.md](remake/coop.md)), and the versus and the co-op over the
network ([remake/network.md](remake/network.md)) with `lionengine-multiplayer`.

## 4 Picture

| Id | Requirement | From |
|---|---|---|
| V1 | Three views: **original** 280 x 208, **base** 320 x 240, **wide** 240 high and as wide as the screen. The player chooses Base or Wide; the original view is the option **"Original game"**, which makes the remake the original game in every aspect (its view and rules, V4, V5, no dynamic effect in the cinematics) and which the original display forces | R3. "Original game", owner, 2026-12-24 |
| V2 | Wide goes up to 426 pixels (16:9), then black borders. The map of 7_2 is 432 pixels wide: its blank first tile column stays black, as the original has it | Owner, 2026-12-17; the column, owner, 2026-12-26 |
| V3 | In the taller views the feet of the hero stay at the same proportion of the height, and 150 of 280 becomes the same proportion of the width **(default)** | R3 |
| V4 | No flicker by default: the mean of every element that alternates, in every world (the two sky colours and their light, the waves of the water and of the lava, the second playfield under them). The option "Original game" shows the flicker of the original on a display of 50 Hz or a multiple of it, the mean at another rate | R20. Owner, 2026-12-24 |
| V5 | 6_1 and 6_e drawn at the rate of the screen. The option "Original game" draws them at 25 pictures a second | R22. Owner, 2026-12-24 |
| V6 | Hit hero blinks and enemies flash, by steps and not by pictures of the screen. Hit on his dragon the hero blinks, by pictures of the flight, as the original: the recording `play/6_1.mp4` is at 25 pictures a second over a video of 50 Hz, so the blink falls on frames it does not show. On the deck of 6_e he does not blink and is only invincible for the same 135 steps, a rule read from the same recording that may be wrong for the same reason | R21. Owner, 2026-12-21; the dragon, owner, 2026-12-24 |
| V7 | Filters of the engine offered, off by default. Accidents of the Amiga display not reproduced. World 2 without gradation | R23 to R25 |
| V8 | Under water each line of a sprite, the hero included, moves with the wobble of its own group of 8 lines, as the tiles. The original moves the hero as a whole by the group of his feet (camera-display.md "Edge cases") | Owner, 2026-12-19 |
| V9 | The original view (`--original`) shows the play in 280 x 208 at its place on a screen of 320 x 240, in a window; the other screens use the whole 320 x 240 | Owner, 2026-12-19 |
| V10 | The base and the wide views play alike: one window of the logic of 426 x 240 creates and removes the actors, ends the shots and gives the sounds and the edges of the objects of world 6 and of the fire balls; the forced scrolling holds the hero by the edges of the view drawn; a view starts at the column of the margin and the line 16 at the earliest and ends at the last column of the original. The view of the original mode keeps the play and the timings of before at every step (docs/remake/views.md, "Decisions") | Owner, 2026-12-24 |
| V11 | The mouse wheel zooms the picture of the play in and out by notches (270, 240, 216, 180, 160 lines) in the base and the wide views of one player. It changes the drawing only, and never shows the outside of the map nor an actor appear. A press of the wheel gives the own size back. The picture fills the same part of the window at every size, whatever the scaling, and slides to a notch by the time of the frames (owner, 2026-12-27). The panel keeps its size (owner, 2026-12-28), but with a filter, with touch controls or in a small window (views.md, "Zoom") | Owner, 2026-12-26; the range, **(default)** |
| V12 | Option "Vsync", the vertical synchronization of the window: on by default, each picture is shown whole; off, a picture may tear, at the same rate. It is a row of the launcher menu (S9) where the player has the choice, on the desktop with OpenGL; the AWT window never has it, Android always does, and neither shows the row. On the original display (`--original`) the 50 pictures per second are kept: on a screen faster than 50 Hz the engine then goes without it, whatever the option | Owner, 2026-12-26 |

**What 240 lines ask for.** The original only made pictures for 208:

| Part | Original | Solution **(default)** |
|---|---|---|
| Marsh and lava | 96 lines. Up to about 126 are needed at the bottom of a map | Perspective floor continued with the same progression |
| Clouds | 128 lines, which is also the highest place of the mountains | Clear sky above the last band |
| Colour lists | Made for 208 lines | Last colour repeated |
| World 2 | 192 lines, black behind the panel | Map shown on the full height |

## 5 Screens and sound

| Id | Requirement | From |
|---|---|---|
| S1 | Original panel at the borders of the view. Option to show the sword level: the sword of the level of the player, 1 to 4, as the picture of the panel of the original draws it, between the number of the crystals and the amulet | R26. Owner, 2026-12-25, 2026-12-26 |
| S2 | Original look of menu, continue and loading pictures. New pages in the same style | R27, R28 |
| S3 | Intro and extro on the same music points, skipped with one press. Credits at 1 line per 4 steps, the pace of the A500, the slowest one. Those of the original stay the same, translated, with the names and the messages of the remake added ([credits.md](remake/credits.md)) | R29. Owner, 2026-12-21, 2027-01-01 |
| S4 | English, French, German, Spanish, Portuguese, Italian. A language is one file. A test checks that each text is complete and **fits its place** | R30 |
| S5 | Original Sonic Arranger modules, played by `lionengine-audio-codec-sc68` with the replay program, which is in the public repository. Fallback: SC68 files | R31, owner, 2026-12-17 |
| S6 | Music never cut, the effects on one voice with the original priorities (an accepted effect cuts the one before), softer stereo by the place of the source, at most 50 % to one side, the three unused effects, ready and turned off for now: 9 when the hero sinks in the water, 23 when the metal dragon spits its beam, 57 when the dragon of the hero spits (audio.md, table of the effects). A spike that rises is heard in the worlds 1, 5, 7 and 8, as the owner hears it in the original, where the reference has the sound in world 1 only. The same with "Original game" ([remake/sound.md](remake/sound.md)) | R32 to R34. Owner, 2026-12-25; one voice, the same in both modes, the three effects off, the spikes of the four worlds, 2026-12-26 |
| S7 | A continue restarts the stage at once, without loading picture and without load: the stage keeps its state (killed enemies, pickups, used checkpoints, water line, hit points of the boss), crystals 0, lives 2, the music from its start (game-loop.md "Game over and continue"). Done: the question is shown over the play, which goes on unchanged after a YES; the hero restarts at the start of the stage, the checkpoints he passed stay used and the others still work (docs/game.md, "Continue") | Owner, 2026-12-20 |
| S8 | Option "dynamic effects", one for the cinematics and the play, on by default and never in the original game nor on the original display: off, none of them anywhere; on, the ambience of the worlds with its sounds (S10) and the effects of the cinematics. In the cinematics, the lit border of the clouds glows and the rays of light move in the landscape of the intro, a little dust falls from the old gate as it opens, the flame of the candle dances in the hall, where a low fog and dust on the ground between the pillars show the way made while walking, the wind of the wings blows behind the dragon when it takes off, and dust and earth are raised behind it and carried to the left: the first gust is light (the push of the legs), the second the strongest (the beat of the wings); the flight over the plain of the extro has the breaths of wind of world 6. Each effect has a shader and a CPU version, for every renderer. The option is one row of the launcher menu (S9) | Owner, 2026-12-21; reviewed 2026-12-26; one option with S10, on by default, owner 2026-12-26 |
| S9 | A launcher menu is the first screen: the mode of the game (story, training, random, speedrun, battle, versus, co-op and the modes to come), the story set (the original, custom ones), the difficulty, and every option of the remake (language, "Original game", view, filter, scaling, vsync, dynamic effects, volumes, joystick, assisted jump, keys of each player, touch controls, sword level), in panels that a new option extends. In the frame of the menu in high resolution, in the gold frame of a picture of the ending (`original/programs/x_3_ext/hall.png`), the title at the top, the values in the middle, the actions at the bottom. The story goes on to the introduction, then to its first stage; the main menu of the original is shown in the original game only (owner, 2026-12-26). Another mode plays its stage at once, without introduction, menu nor loading picture, and comes back to this menu when it ends | Owner, 2026-12-21 |
| S10 | Ambience of the worlds, shown with the option "dynamic effects" (S8): on by default, never in the original game, subtle, random and slow effects in the world, drawn over the actors and the heroes (owner, 2026-12-27), but for the breaths of wind of a flight, behind every object and at random behind or before the tiles (owner, 2026-12-28). They are drawn in the colours of the tiles, through their colours by line (the copper), as the tiles are; each comes and goes at random, in time and in place. Swamp: a few leaves of its trees, born on their foliage only, never in the open sky, at random times; spider cave: banks of fog here and there on the ground; ancient town: showers of random length and strength, always before the tiles, with a splash, and in some of them lightnings that reach the ground with a short flash (never full white, never more than three in a second); lava: dust by puffs, thick over the lava and thinner with the height; forest (5-1): a few fireflies that blink among the trees; desert: the same dust low over the sand, with the breaths of wind; airship (5-e) and dragonfly: breaths of wind; Underworld: drops of water of several sizes that fall from the ceilings, with a splash; citadel that floods (7-1): the same drops, fewer; hall of Norka (7-2): embers that the lava throws while it is seen; secret stage: a few wisps, small lights that wander and pulse between its trees and over its water. None is over an actor, a shot or the hero, none changes the play. Three of them are heard: the thunder of a lightning and the end of a drop (Underworld and 7-1), each made from the music of its stage and played as the other effects, on their voice only while no effect of the play sounds, and the rain, a bed of noise on voices of its own that swells with the shower ([remake/sound.md](remake/sound.md), "Sounds of the ambience"). [Spec](remake/themes.md) | Owner, 2026-12-26 |

## 6 Themes

| Id | Requirement | From |
|---|---|---|
| T1 | A theme is one file, apart from tiles and levels: sky, gradation, tints, layers, 2.5D ground, water, light, pulse, ambience | Section 7 |
| T2 | The original stages are the first themes, made from the decoded lists. Then day, dusk, dawn, cold | Section 7 |
| T3 | Generator from a few choices, each colour then changed by hand. "Amiga" limits on by default | R35 |
| T4 | Themes fade into each other, during a stage or between two | R36 |
| T5 | Passage between two stages, chosen on the link: cut, fade, or **without any interruption**, the next stage being loaded before | R36 |

| Part of a theme | What is set |
|---|---|
| Sky | Colours at chosen heights, the lines between them are filled |
| Gradation of the foreground | For each colour of the tileset: colours at chosen map heights |
| Tint by group | Background, foreground, enemies, separately |
| Layers | Picture, speed on x and y, height, automatic movement, repeat, bands of lines with their own speed |
| 2.5D ground | Speed of the far line and of the near line, stretch |
| Water or lava | Level, colours, wave height and period, ripple |
| Light source | Moon or sun: picture, position, colours taken from the sky |
| Pulse | One colour of the tiles and of the objects that changes in time: the red of the hall of 7_2, as in the original |
| Ambience | Leaves, fog, rain, dust, sand, drops, wisps, fireflies, wind, snow, embers; music |

The generator starts from the hour, warm or cold, contrast. "Amiga" limits: 4,096 colours and one colour change per line.

T5 can only be without interruption where the ground of both stages meets. The original stages were not drawn for it, so they use a fade **(default)**. New stages can be made to meet.

## 7 Editor

| Id | Requirement | From |
|---|---|---|
| E1 | In the Swing editor of LionEngine, general tools in the engine, Lionheart tools in an extension | R5 |
| E2 | **The brush is the aim**: draw the shape, the editor finds the tiles. Reached in three levels: blocks, assistant, brush | R7, section 8 |
| E3 | The collision comes from the tile, never drawn by hand. Rules below | Section 8 |
| E4 | Objects, markers, stage map, play from the cursor, checks: table below | Section 8 |
| E5 | A level is a plain folder that can be shared. It names its difficulties. Differences by difficulty on one level, except 1_1, 2_1, 2_2, 3_1, 3_2 | R37, R38 |
| E6 | Import of the old levels of the remake, and of any **level rip in PNG** with its tileset | R39 |
| E7 | Later: random levels that can always be finished. Made of blocks whose entries and exits are known, then checked with the real jumps of the hero | R7 |

| Level of E2 | What it does |
|---|---|
| Blocks | Groups of tiles cut from the original maps, put with one click, their collision with them |
| Assistant | Offers only the tiles seen next to these neighbours, best first. Marks in red a pair never seen, "accept" teaches it |
| Brush | The shape is drawn: ground, slope, hole, ceiling. The editor finds the tiles and leaves in red the cells where nothing fits. Castle, ride and flight are unique pictures: blocks only |

| Tool of E4 | Content |
|---|---|
| Objects | Placed from a list with their picture. Properties in pixels, seconds, tiles. Path points dragged in the view, links between objects drawn |
| Markers | Start, checkpoints, exits, boss arena with its limits, water level |
| Stage map | Stages as boxes, exits as arrows: next, secret and return, boss victory, conditions such as the amulet. A stage without way in or out is shown |
| Play | Starts the game at the cursor, back to the editor with one key |
| Checks | Object without ground, missing start, unknown pair of tiles, exit to nowhere |

E7 and the checks of E4 share one tool, "can this place be reached", so it is written once.

### Collision from the tile

Measured on all the maps: [collision-exceptions.tsv](reference/formats/collision-exceptions.tsv), explained in [map.md](reference/formats/map.md). 4,936 cells differ from the usual collision of their tile (a normal map and its hard version both count):

| Cells | What | Rule |
|---|---|---|
| 2,008 | First and last column: walls that keep the hero in the map | Border of the level: the walls of the original kept as marks where the tile lacks them (converter `Levels`, owner's playtest 2026-12-21) |
| 868 | Same picture as harmless ground elsewhere, but it hurts (615), or an edge that can be climbed (253) | **Kept**, as a mark painted over the tile |
| 2,060 | Wall, floor or ceiling slightly different | **Replaced by the usual collision of the tile**, as you proposed, for walls and ceilings. A cell where the usual collision would make a floor or a slope appear, disappear or change (about 650) keeps the floor of the original, as a mark painted over the tile, like the line above: the tiles and the brush do not change (owner's playtest, 2026-12-20: 1_2, 3_3, spikes on the slopes of world 1). The walls of the original are kept as marks in 3_3 (owner's playtest, 2026-12-21) |

The second line cannot be replaced: harmless ground would appear where the original hurts, and some edges could no longer be climbed.
For the third one, the converter lists the places where a floor or a slope appears or disappears. They are looked at once when the stage is played.

The 97 to 100 % of the review counted the ground only, not these marks.

## 8 Worlds

| Id | Requirement | From |
|---|---|---|
| W1 | A world is a folder. Code only for a new behaviour | Section 9 |
| W2 | A story is a level set: original story, Underworld, third spider cave, Desert | R40, R43 |
| W4 | Third spider cave: tiles and objects of world 2 with a colour shift, so they are the same objects. No picture is copied from the old remake. The shift is one new colour for each colour, measured in [cave3-colors.tsv](reference/formats/cave3-colors.tsv) and [cave3-sprites.tsv](reference/formats/cave3-sprites.tsv), the level in [cave3-map.tsv](reference/formats/cave3-map.tsv) | Owner, 2026-12-17 |
| W3 | Underworld added without changing the code of the other worlds. Its own music, new: `original/music/underworld.mus`. Fallback: the music of the secret stage. Its tiles have a gradation of their colours along the height of each stage, as the swamp has one, in colours of its own palette | R42, owner, 2026-12-17 and 2026-12-26 |
| W5 | Desert: a new world drawn for the remake, added as Underworld without changing the code of the other worlds. Two stages and the place of its boss, three themes (dusk, day, dawn) over one set of pictures, quicksand, four monsters, the giant of bones. Its own music, new: `original/music/desert.mus`; the boss has the music of the other bosses and only sounds of the game. A story set of its own: no place in the original story yet. Pictures, levels and rules: `original/desert/` | Owner, 2026-12-22 |

### Pictures and sounds used

Only what is decoded from the original. From the old remake, as a fallback and **noted in a list in the public repository**, what the original does not have:
Underworld, the places of the objects of the third cave, beginner levels, translations, swimming pictures, letters with accents if the original font lacks them, SC68 files if the modules cannot be played.
New, made for the remake and noted in the same list: the music of Underworld, and the Desert with its pictures, its levels and its music.

## 9 Delivery

| Id | Requirement |
|---|---|
| D1 | Short build for each change: compile, fast tests, data checks. Long build for a release, for a change of platform or build, and once a day when something changed: all platforms, all tests, pictures |
| D2 | The CI makes the packages: Windows, Linux, Android |
| D3 | Website as for LionEngine v11: the game, downloads, how the remake works, how to mod, and **how the original works**: the tricks that made it possible on an A500 |

The pages on the original are written from the specs and formats, never with an excerpt of the source.

## 10 Order of work

The batches, with their model, effort and what can run at the same time, are in [batches/](batches/README.md).

| Step | Result | Place |
|---|---|---|
| 1 | Review and requirements | Done |
| 2 | `sample-project` made ready as a base for a game. Files chosen and copied to `lionheart-remake`, without any asm. Empty project built in the cloud, short and long builds, Android included | Both |
| 3 | Engine batches, below | LionEngine |
| 4 | Hero complete on a test level, measured against the tables | Cloud, then you play |
| 5 | Stage 1_1 with its final picture, enemies, sounds, panel, touch controls | Cloud, then you play |
| 6 | Lionheart part of the editor, trial of the brush on the swamp | Cloud, then you judge |
| 7 | Other worlds in the order of the story, bosses included | Cloud, then you play |
| 8 | Menu, intro, extro, languages, save | Cloud |
| 9 | Underworld, third cave, training, website | Cloud |
| 10 | Other modes, network, random levels | Cloud |

### Engine batches

In this order, because the game can start after batch 5 and the editor is needed later. Each follows the rules of LionEngine: a feature page that you validate, then the code.

| | Batch (all done: the pinned engine has them) | In v11 before it, 2026-12-17 |
|---|---|---|
| 1 | Tile collision: 60 degrees, walls and ceilings by side | Floors up to 45 degrees only, steeper ones are excluded by its feature page |
| 2 | Ropes and climbing edges | Missing |
| 3 | Projectiles, checkpoints, links between stages | Missing |
| 4 | Debug drawing of the tile collision and of markers | Boxes of objects only |
| 5 | Comparison of a captured frame with a reference picture | Capture exists, comparison missing |
| 6 | Blocks of tiles, tiling learnt from existing maps | Rules on filled neighbours only |
| 7 | Editor: blocks, stage map, import from PNG | Missing |
| 8 | Editor: themes and palette generator. Fade between themes | Missing |
| 9 | Next stage loaded during the play, for T5 | To be checked |

## 11 Left open

| Point | When |
|---|---|
| Replay program of the music: taken from a music file of the old remake (6,530 bytes) | Settled: the v11 decoder plays the modules with it (S5) |
| How the hero swims | Underworld works without it; kept for a future feature (docs/game.md) |
| Quality of the brush | Tried in step 6, judged by the owner: the line tool followed ([editor.md](editor.md)) |
| Desert: theme of each stage, sword at the start of its story set, licence of its pictures and music, numbers of the monsters and of the boss, music never listened to | The four choices settled by the owner ([remake/desert.md](remake/desert.md), "Decisions"); the numbers and the music wait for the play of the owner |
