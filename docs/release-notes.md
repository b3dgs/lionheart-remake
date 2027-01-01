# Release notes

## 2.0.0, release candidate

The remake written again from nothing on LionEngine 11 (the previous remake, up to 1.3.0, stays on the branch `old`). The release is
the decision of the owner, after playing the whole game ([game.md](game.md), "Waiting for the owner").

### What is in it

- The whole story of the original: 14 stages in 8 worlds with their five boss fights, the secret stage and its amulet, both
  endings, the intro and the extro on their music points, the menu, the options, the continue and the game over of the original.
- A launcher menu before them: the mode (story, training, random levels, a stage alone against the
  clock, a battle against waves of enemies, two players against each other on one keyboard or a gamepad each, the story for two on one screen or a split one, or either of these two on two machines), the story set, the difficulty and every option of the remake: language, "Original game" (the view, the rules, the flicker and the flight of the
  original), view, filter, vsync, dynamic effects, volumes, joystick, assisted jump, keys, touch controls.
- More to play than the original story: a training level that teaches each move, levels made from a number, a best time by stage and
  difficulty in the speedrun, an arena where to stay alive until the last of 84 waves, a versus for two in the same arena, the whole story for two heroes on one screen or a split one,
  the versus and the story for two over the network (one player hosts, no server, nothing is opened before he asks), and four story sets besides the original: Underworld (a world of the previous remake),
  the Desert (a world drawn for the remake), the third spider cave, and a sample set whose last two stages follow each other without interruption ([what the remake adds](remake/README.md)).
- Dynamic effects, one option, on by default and never in the original game: an ambience in every world (leaves from the
  trees, fog, rain and lightnings, dust, fireflies, sand and wind, drops of water, embers over the lava of the last boss,
  wisps) in the colours of the tiles, and effects in the intro (light, dust, fog and wind) and in the flight of the extro
  (wind). The thunder and the drops are heard, made from the music as the other effects, and the rain, that swells with the showers.
- An option "Vsync", on by default on the desktop with OpenGL, shows each picture whole; off, a picture may tear. Android always has
  it and the AWT window never, so neither shows the option.
- An option, on by default, shows the sword level in the panel, with the swords of a picture of the panel of the original
  that the game never showed.
- Four difficulties: Normal, Hard and Lionhard as the original, with their own levels, and Beginner (one more heart and one more
  try than Normal, strokes twice as strong) with a shorter story, one stage by world, on the levels of the previous remake.
- A continue goes on in the stage as it was. The progress is saved at each stage and each checkpoint: "Continue" of the
  launcher menu resumes it, "Start game" starts a new game.
- The picture of the original line by line (colours, layers, water, moon), in three views: 320 x 240, as wide as the screen up to
  426 x 240, and the original 280 x 208 on its screen of 320 x 240 (`--original`, 50 pictures per second in a window).
- The music of the original modules played by their own replay program, the effects with the priorities of the original.
  One at a time, each on its side of the picture ([sound](remake/sound.md)). The spikes are heard when they rise in the
  worlds 1, 5, 7 and 8.
- The red behind the hall of the last boss pulses, as in the original.
- Six languages: English, French, German, Spanish, Portuguese, Italian.
- In the story for two, a boss fight and the exit of a stage start once both heroes are there; a pennant shows the one who waits.
- The cheat mode of the original, with its keys, in the story for one player, the training and the random levels.
- Mods without a build: the files of a folder `data` beside the game replace its own or add to them ([modding.md](modding.md)).
- F12 saves a screenshot of the unscaled picture.
- A [website](https://b3dgs.github.io/lionheart-remake/) on the game, the downloads, the remake, modding and the original.

### Packages

Made by [release-all.yml](../.github/workflows/release-all.yml), started by hand, in one artifact with the checksums (`SHA256SUMS`):

| File | Content |
|---|---|
| `windows-x64.zip`, `windows-arm64.zip`, `linux-x64.tar.gz`, `linux-arm64.tar.gz` | The application with its own Java 25 runtime |
| `windows-x86.zip`, `linux-x86.tar.gz` | The same for a 32-bit system, with Java 21, the last one there. On Linux x86 the processor draws the game, and no gamepad is read: no OpenGL nor SDL library is published for it |
| `macos-arm64.dmg`, `macos-x64.dmg` | The disk image for Apple silicon and for Intel, with Java 25, not signed |
| `android.apk`, `android-google-play.aab` | The signed release (Android 8 and later), and the bundle for Google Play |
| `ios-unsigned.ipa` | The application for iOS 15 and later. iOS installs it only once it is signed with an Apple account. No network play |
| `web.zip` | The page, for any static server |

What a machine needs, 1 GB of memory at least on the desktop and on Android, 2 GB for the page: [memory.md](memory.md).

From the sources: [README.md](../README.md), "Quick start" and "Android".

### Controls

| Action | Keyboard | Gamepad | Touch |
|---|---|---|---|
| Move, kneel, climb | Arrows | Direction pad, left stick | Pad on the left |
| Jump | Space, or Up with the option "1 button" | A | Button |
| Stroke | Right Control | X | Button |
| Pause | P | Start | Button at the top right |
| Back to the menu | Escape | Back | |
| Zoom in, out, own size (one player, not in the "Original game") | Mouse wheel up, down, pressed | | |
| Cheat menu, in a pause (one player) | Page Down; a button in a browser | | Button |
| Screenshot | F12 | | |

The keys of the first player are set in the launcher menu (Options, Controls, Keys). The options are kept in `options.json` in the
user data folder (`~/.local/share/lionheart-remake/` on Linux, `%APPDATA%\lionheart-remake\` on Windows).

### What differs from the original, on purpose

The list is in [requirements.md](requirements.md): "Bugs of the original" (13 fixed, 4 kept), the restart at the farthest
checkpoint, the new picture of the hero shown at once, no flicker by default, the effects of the fast Amiga everywhere.

### Known gaps

- No route is recorded for Lionhard: its levels are those of Hard, which the tests play to their end with the strokes of Hard only.
- The effects do not overlap, and the texts of the intro, of the credits and of the info page of the options are in English only.
- The decisions that wait for the owner are in [game.md](game.md), "Waiting for the owner", the smaller ones in its "Open points".
