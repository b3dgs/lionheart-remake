---
name: graphics-improvement
description: Change what the game draws - frame composition, scaling, sprites, effects, menus, the first scene - and prove it with captures before and after on a virtual display and, for shared code, on the Android emulator. Gives the capture commands and what to look at.
---

# Graphics changes

## Look at it

- [ ] Build the JAR: `mvn -B -q -DskipTests package`.
- [ ] One capture on a virtual display (no window manager: focus the window first):

  ```sh
  xvfb-run -a -s "-screen 0 1280x800x24" bash -c '
    java -jar desktop/target/lionheart-remake.jar & game=$!
    sleep 8
    xdotool search --name . | tail -1 | xargs -r xdotool windowfocus
    xdotool key Return; sleep 2
    import -window root before.png
    kill $game'
  ```

  Keys: `xdotool key Return`, `keydown Right`, `keyup Right`. Then read the PNG. A game that ended before the capture
  is a failure, not a black picture: check that `$game` is alive before `import`.
- [ ] The launcher takes `--debug`, `--development` (the gallery and the test level) and `--original` (320 x 240):
  capture each scene (loading, play, menu) in each display mode (wide, base, `--original`) for a display change.
- [ ] The same keys and waits after the change: the two pictures are compared side by side, and the difference is
  said in words in the report. For a motion, several frames.
- [ ] OpenGL here is software (llvmpipe): a frame time measured here says nothing of a GPU.

## Check

- [ ] The first scene check `game/src/test/resources/first-scene-check.json` is read by the screen test
  (`xvfb-run -a mvn -B -q -DscreenTest=true verify`) and by `scripts/check-android.py`: a change of the first
  scene changes it, for both.
- [ ] Logical coordinates everywhere, pixels only when drawing; the frame keeps its aspect on a screen of another
  ratio (bars, never a stretch): capture at two ratios.
- [ ] Nothing allocated per frame (game-batch, section 3); a resource is created once and released with its scene.
- [ ] A picture that changes: its `provenance.json` entry (author, source, SPDX license, tools), a lowercase
  hyphenated name, `python3 -I scripts/check-assets.py`.
- [ ] A converted picture is changed in its converter (`convert/`), never by hand:
  `java -jar convert/target/lionheart-remake-convert.jar all --check` compares every converted file.
- [ ] Texts: the longest of the six languages fits its place; the font draws every character.
- [ ] Android, for shared drawing code: `assembleDebug`, install on the emulator, capture at launch and after Home
  (`adb exec-out screencap -p > shot.png`), edges and transparency included.
- [ ] An effect the engine already has (flash, fade, shake, particles, precipitation, parallax) is used, not
  written again ([engine-batch](../engine-batch/SKILL.md)).
