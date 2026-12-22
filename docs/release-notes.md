# Release notes

## 2.0.0, release candidate

The remake written again from nothing on LionEngine 11 (the previous remake, up to 1.3.0, stays on the branch `old`). The release is
the decision of the owner, after playing the whole game ([review of G24](batches/review-g24.md)).

### What is in it

- The whole story of the original: 14 stages in 8 worlds with their five boss fights, the secret stage and its amulet, both
  endings, the intro and the extro on their music points, the menu, the options, the continue and the game over of the original.
- Four difficulties: Normal, Hard and Lionhard as the original, with their own levels, and Beginner (one more heart and one more
  try than Normal, strokes twice as strong).
- The progress is saved at each stage and each checkpoint; a continue goes on from it, Start game starts a new game.
- The picture of the original line by line (colours, layers, water, moon), in three views: 320 x 240, as wide as the screen up to
  426 x 240, and the original 280 x 208 on its screen of 320 x 240 (`--original`, 50 pictures per second in a window).
- The music of the original modules played by their own replay program, the effects with the priorities of the original.
- Six languages: English, French, German, Spanish, Portuguese, Italian.
- The cheat mode of the original, with its keys.
- F12 saves a screenshot of the unscaled picture.

### Packages

Made by the long build of [build.yml](../.github/workflows/build.yml), as artifacts of the run:

| Artifact | Content |
|---|---|
| `LionheartRemake-Windows`, `LionheartRemake-Linux` | The application with its own Java runtime |
| `LionheartRemake-Android` | The debug APK, for testing, and the unsigned release bundle (Android 8 and later) |

From the sources: [README.md](../README.md), "Quick start" and "Android".

### Controls

| Action | Keyboard | Gamepad (Android) | Touch |
|---|---|---|---|
| Move, kneel, climb | Arrows | Pad | Pad on the left |
| Jump | Space, or Up with the option "1 button" | A | Button |
| Stroke | Left Control | X | Button |
| Pause | P | Start | |
| Back to the menu | Escape | Back | |
| Screenshot | F12 | | |

The options of the remake that the menu does not show yet (view, filter, original flicker, 25 pictures in the flight, assisted jump,
volumes, language, key bindings, touch sizes, dynamic effects of the cinematics) are members of `options.json` in the user data
folder (`~/.local/share/lionheart-remake/` on Linux, `%APPDATA%\lionheart-remake\` on Windows).

### What differs from the original, on purpose

The list is in [requirements.md](requirements.md): "Bugs of the original" (13 fixed, 4 kept), the restart at the farthest
checkpoint, the new picture of the hero shown at once, no flicker by default, the effects of the fast Amiga everywhere.

### Known gaps

- No gamepad on the desktop yet (keyboard only); the gamepad works on Android.
- No route is recorded for the hard levels: they are loaded and played by the tests, not played to their end.
- The sword level is not shown in the panel (option without effect), the effects do not overlap, and the texts of the intro, of
  the credits and of the info page of the options are in English only.
- The debug view of the development build shows the state of the hero and the hit points only.
- The open points for the owner are in [game.md](game.md), "Open points", and in the review of G24, "For the owner".
