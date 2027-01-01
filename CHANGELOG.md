# Changelog

All notable changes to this project are listed in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to
[Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [2.0.0] - Unreleased

Lionheart Remake written again from scratch, on a new engine (LionEngine 11). Compared to [1.3.0](https://github.com/b3dgs/lionheart-remake/releases/tag/v1.3.0), it is closer to the Amiga game, has more to play, and also runs in a web browser.

### Highlights

- **Play in the browser**, with nothing to install.
- **The whole story for two players**, on one screen, a split screen, or two machines.
- **"Original game" option**: one switch to play as on the Amiga.
- **New content**: the Desert world, random levels, and a real training level.
- **Living worlds**: rain and lightning, fog, falling leaves, fireflies, embers and more.

### Platforms

| Platform | 1.3.0 | 2.0.0 |
|---|---|---|
| Windows | x86, x86-64 | x86, x86-64, **arm64** |
| Linux | x86, x86-64 | x86, x86-64, **arm64** |
| macOS | x86-64 | x86-64, **arm64** (Apple silicon) |
| Android | 5 and later | 8 and later |
| iOS | No | **New** (all modes except network) |
| Web browser | No | **New** (all modes except network) |

The desktop versions include their own Java runtime, as before.

### Added

**Game modes**
- Co-op: the whole story for two, each with their own hearts, lives and mount, and a separate save
- Network game for co-op and versus: one player hosts, the other joins from a list or by address, with no account or server
- Random levels: each number from 0 to 9999 gives its own level, which can always be finished
- Training level that teaches every move, with hints showing your own keys
- Speedrun on any stage of the story sets, with a clock and your best times saved

**Worlds**
- Desert: a new world with quicksand, its own monsters, boss and music
- Underworld and the third spider cave can now be played as separate stories
- New music for Underworld

**Gameplay**
- "Original game" option: original view, rules, timing and flicker
- Assisted jump option, more forgiving at the edge of a platform and just before landing
- Progress saved at each checkpoint, not only at each stage
- Cheat menu opened from the pause, now also on phones and in the browser (one-player story, training and random levels)

**Picture and sound**
- Weather and ambience in every world, with the sound of thunder, rain and water drops
- Light, dust, fog and wind effects in the intro and the ending
- All these effects can be turned off with one option

**Customization**
- Mods without building the game: put your own texts, pictures, sounds, music or levels in a `data` folder
- Screenshots with F12 on desktop

### Changed

**Gameplay**
- Hero, enemies and bosses rebuilt from a detailed study of the original game: speeds, jumps, sword reach and attack patterns
- 13 bugs of the Amiga game itself fixed on purpose, such as losing a life when dying on an exit
- A continue resumes the stage as you left it, instead of starting it over
- The Beginner story no longer goes through Underworld, which is now a story of its own
- Battle is now for one player, and versus for two

**Picture and sound**
- Colors, skies, water and backgrounds rebuilt line by line from the original
- Simple choice of a 4:3 view or a wide view, up to 16:9
- Smooth movement at the refresh rate of your screen, while the game keeps its original speed
- Music played from the original Amiga modules, and sound effects placed left or right according to where they happen

**Menus and controls**
- One launcher menu inside the game for the mode, story, difficulty and all options, on every platform; it replaces the separate configuration window
- Keys and gamepad buttons can be changed for each player
- Touch controls in three sizes, for right-handed or left-handed players, with a pause button

**Editor**
- New level editor: draw the ground or the clouds with a brush that finds the right tiles, put trees and plants on it, move a whole piece of ground, place objects, edit color themes, and play from the cursor
- It is built from the source code and no longer comes as a download

### Performance

- Drawing now uses the graphics card (OpenGL) on desktop, with a fallback for machines without it
- Boss areas load with their stage, so the fight starts without a pause
- Almost no memory is allocated while playing, to avoid stutters
- Desktop packages come with tuned memory settings, so they use less memory
- Smaller Android app: under 14 MB, compared to 48 MB

| Platform | Peak memory measured | Recommended minimum (estimate) |
|---|---|---|
| Desktop (measured on Linux) | 240 MB | 1 GB |
| Android | 132 MB | 1 GB |
| Web browser | 543 MB | 2 GB |

### Removed

- Support for Android 5 to 7
- Games with three or four players
- The separate speedrun maps and the multiplayer race
- The veteran stages, except those of Underworld and the third spider cave
- The alternative attack gameplay and the scanline filter
- Progress from 1.3.0 is not carried over

### Known limits

- The browser version is tested with Chrome, Firefox on Windows and Safari on iOS; other browsers have not been checked
- On 32-bit Linux, the game runs without the graphics card and without gamepads
- The iOS version has only been tested in the simulator, not on a real device
- The Windows and macOS packages are not signed, so the system shows a security warning at first start

## [1.3.0] - 2023-05-12

### Added

**Game modes**
- New game modes (Story, Training, Speedrun, Battle, Coop)
- Local multiplayer (up to 4 players split screen)
- Stage progress save and load

**Gameplay**
- Alternative player attack gameplay with more trivial feeling
- More cheats and access to all stages set

**Picture**
- Automatic desktop resolution by default
- In game zoom-in zoom-out
- Water flickering option

**Menus and controls**
- New game menu
- Start game without launcher with custom configuration

**Languages**
- Portuguese language
- Italian language
- Language automatically detected

**Android**
- Android left analog stick
- Android Menu navigation with dpad and x button
- Android UI overlay hidden when controller is connected
- Android automatic screen ratio
- Android 5 compatible

**Packages**
- JAR signature

### Changed

- Filters performance improved and quality increased

### Fixed

**Worlds and enemies**
- Swamp Flower explode effect position incorrect
- AncientTown executioner wall can be crossed with attack jump
- AncientTown corrupted Veteran stage 6
- Lava FloaterCube hit force too low
- Airship road invalid on zoom
- Airship catapult projectile missing respawn
- Airship wall can be crossed on top of ground
- Dragonfly monsters hit interrupts movement
- Dragonfly Dragon fire time invalid
- Dragonfly bullet destroyed on collide on bomb explode
- Dragonfly Original stage duplicated Bomb location
- Dragonfly boss invalid head
- Tower Rotating length a little bit too short
- Norka first boss body collision missing on attack
- Norka second boss wrong collision and bullet hit

**Gameplay**
- Stages and Boss not reloaded on respawn
- Weird gameplay on player Hurt transition
- RotatingPlatformControlled invalid behavior
- Monsters falling on killed must be always updated
- Bullet destroy on ground hit box not large enough
- Movement clamped to zero when changing direction on jump

**Sound**
- Music on MacOS
- Sfx audio bad rendering and latency on Linux

**Controls and system**
- Joystick 2 buttons mode working
- Android liana cut crash
- Antivirus detections on "Lionheart Remake.exe"
- Memory leak on State changes

## [1.2.0] - 2022-01-29

### Added

**Worlds**
- Underworld theme added with new stages, objects and boss
- New beginner stages added to play without headache

**Gameplay**
- New beginner difficulty (more starting health and life)

**Picture and sound**
- Basic CRT filter added (without shader)
- Direct raster implemented (no need cached files, overall size reduced)
- Catapult Rock projectile sfx

**Menus and controls**
- More default key configuration
- Launcher tool tips
- Launcher logo click go to website

**Editor**
- Editor run from Launcher

### Changed

- Resources moved from Jar to external directory

### Fixed

**Worlds and enemies**
- Norka bullet bowl missing body collision with backward
- Norka Boss2 stuck if hit on attack end
- Dragonfly boss head body collision with backward on hurt
- Swamp Dragon does not respawn once offscreen
- Swamp Bee missing steep collision on fallen
- Grasshopper launch even if not on sight
- MeltingPlatform animation speed
- Geyzer default delay and height
- Canon Secret ground collision offset invalid
- Unreachable Talisment at Veteran Lava stage
- Invalid area Veteran Airship stage
- Invalid map objects delay
- Projectile Secret Bullet invalid vertical collision
- Original Hard Stages corrections
- Missing Veteran AncientTown stage tile
- Frog spawn even if camera starts after location

**Gameplay**
- Object Body and Ground collision overlapped with AttackFall
- AttackJump transition on vertical collide when moving down
- Double jump when hurt on AttackFall
- Missing StateWin transitions

**Picture and sound**
- Menu select sfx may not be heard
- Rotating objects layer display invalid
- Resolution scaling not pixel perfect
- Music on arm64-v8

**Editor**
- Editor do not save correct rate if changed from resolution list

**System**
- Linux libsdl2gdx64 udev missing dependency warning

## [1.1.0] - 2021-10-03

### Added

**Worlds**
- New stages (Swamp, Spidercave, Ancient Town, Lava, Secret, Airship, Dragonfly, Tower)

**Picture**
- Original 50Hz support added with fullscreen
- Sword level on hud

**Menus and controls**
- Game launcher configuration
- Gamepad support (PC & Android)
- Cheats menu added
- Click and touch support to menu
- Android virtual keyboard diagonal support

**Languages**
- Multi language support (shipped with English, French, German, Spanish)

**Editor**
- Full editor with stage entities properties and checkpoints edition

### Changed

**Picture and sound**
- Intro and Extro reviewed with perfect original timing
- Font converted to bitmap to be rendered same on any platform
- Backdrop non flicker mode with more color
- Sfx converted to mono with no loss

**Performance**
- Loading time improved
- Map tile file size reduced

### Fixed

**Worlds and enemies**
- Bird behavior on collide
- Swamp stage5 Bee invalid patrol proximity
- Spider ground fall
- AncientTown level rip 7 and 8 black color

**Gameplay**
- Life lost even with cheats enabled
- No credits on last life lost when bitten
- Player camera limit lock
- Liana and Grip soar hurt invalid jump

**Picture and sound**
- Widescreen support
- Sfx not correctly cached
- Music on Windows 32bits

**Intro and ending**
- Intro and Credits English texts
- Intro not working without music

## [1.0.0] - 2021-06-30

### First final release

- Original game 99.9% cloned

[2.0.0]: https://github.com/b3dgs/lionheart-remake/tree/main
[1.3.0]: https://github.com/b3dgs/lionheart-remake/releases/tag/v1.3.0
[1.2.0]: https://github.com/b3dgs/lionheart-remake/releases/tag/v1.2.0
[1.1.0]: https://github.com/b3dgs/lionheart-remake/releases/tag/v1.1.0
[1.0.0]: https://github.com/b3dgs/lionheart-remake/releases/tag/v1.0.0
