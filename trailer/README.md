# Lionheart Remake: trailer project

The trailer is drawn from an edit list. A fix is a change of `edit.json` and one command; no video editor is involved.

```bash
python3 -I ../../lionengine/scripts/trailer.py edit.json out/lionheart-remake-trailer.mp4 --preset slow --crf 20          # 1920x1080
python3 -I ../../lionengine/scripts/trailer.py edit.json out/native-lossless.mp4 --profile native --pix rgb             # 426x240, lossless
tools/encode-native.sh out/native-lossless.mp4 out 49                                            # the two 240p files
```

The renderer is the shared script of the engine, `scripts/trailer.py` of the checkout of the pinned revision
(`../lionengine` next to this repository, installed by `bash scripts/install-engine.sh` of the game). The edit list declares what the
script does not know: `"frame"` (1920x1080, layout 1920, 50 steps a second, the ffmpeg chain of each kind of clip),
`"fonts"` (the two fonts of the game) and under `"profiles"` the size and the chains of `native` (426x240). Without
`--profile` the picture is 1920x1080. The former renderer is kept as `out/render-v1.py`; both gave the same pixels and
the same sound for this edit list.

About 11 minutes for the first, 2 for the second and 3 for the third on 4 cores (the third makes the 4:4:4 file; with `x2`
as a fourth argument, the doubled file too). Needs Python 3 with numpy and Pillow, and
ffmpeg with libx264.

## The three files

| File | Picture | For |
|---|---|---|
| `out/lionheart-remake-trailer.mp4` | 1920 x 1080, 60 frames per second, H.264 High 4:2:0 | Everywhere. A pixel of the game is 4.5 pixels: drawn at x 5, then a mean down to the frame |
| `out/lionheart-remake-trailer-240p.mp4` | 426 x 240, the wide view of the game, one pixel for one pixel, H.264 High 4:4:4 | To scale by a whole number with the nearest pixel (ffmpeg, mpv, VLC, Chromium). A colour for each pixel. Safari and hardware decoders do not read 4:4:4 |
| `out/lionheart-remake-trailer-240p-x2.mp4` | 852 x 480, each pixel of the game doubled, H.264 High 4:2:0 | Plays everywhere, and still holds one colour sample per pixel of the game: before the compression it has the same samples as the 4:4:4 file |

The 240p picture is drawn at that size, it is not the 1080p file made smaller: the takes are 426 x 240 and go in untouched,
the original mode stays a window of 280 x 208 in the middle, the texts use the fonts of the game at their own size. Three
parts are not pixels of the game at 240p: the zoom take (recorded on a 1920 x 1080 window, a mean of its pixels), the
launcher menu (drawn by the game at 852 x 480) and the blurred picture behind the end card.

Scaling the 240p file, here by 4 to 1704 x 960, sharp:

```bash
ffmpeg -i out/lionheart-remake-trailer-240p.mp4 -vf "scale=iw*4:ih*4:flags=neighbor,format=yuv420p" -c:v libx264 -crf 16 -c:a copy out/x4.mp4
```

## What is committed

The edit list, the tools, the recorders, the inputs of the takes, the overlay data, the routes, the cues of the music and
the marks of the takes recorded by the `TakeRecorder` of the engine (`clips/**/*.tsv`). The takes themselves and the
trailer are not: `.gitignore` keeps them out, and the tools make them again. No build compiles this folder.

The music of the trailer is committed as `music/trailer.flac`, lossless: the arrangement made by
`tools/make_music.py --opening stab` from the sketch
["Lionheart Turmlevel (first Sketch)"](https://soundcloud.com/audiotexturat/lionheart-turmlevel-first-sketch?in=audiotexturat/sets/work-in-progress)
of Matthias Steinwachs, the composer of the original game. The edit list reads a WAV file, made from it by
`ffmpeg -i music/trailer.flac music/trailer.wav`. The sketch itself is not in the repository: to arrange the music again, get it
from that page and put it at `music/src.mp3`.

## What is where

| Path | Content |
|---|---|
| `edit.json` | The edit list: music, clips, shots, texts, flashes, fades. The only file to change for a fix |
| `music/trailer.wav` | The music of the trailer, made by `tools/make_music.py` from the MP3 of the sketch |
| `music/cues.json` | The bars of the music and its sections |
| `clips/full/` | Every stage played by its playtest, lossless, at the size of the game (426 x 240), with the log of each step (`.csv`) |
| `clips/special/` | Original mode, colour themes, effects off, zoom, launcher menu, modes, random levels, the two big spiders fought from the front, intro with and without its effects |
| `scripts/` | Own inputs of the takes that follow no playtest of the game: the two spider fights |
| `probes/` | The log of every stage without pictures (pose of the hero, effects heard), to find the action |
| `data/` | Overlay folders: the stage file of 1-1 with the theme of 1-2, of 1-3 and each custom theme, those of the desert with each of their themes |
| `routes/` | The routes of the random levels recorded, written by the game's own proof |
| `tools/` | Recorders (Java, on the test classes of the game), music arrangement, contact sheets, the encoder of the 426 x 240 file |
| `out/` | The trailer and the proofs |

## Changing the trailer

Times are seconds, or bars of the music: `"b83"` is the start of bar 83 of the source, `"b83+4"` four eighth notes later
(half a bar), `"b83+4+0.05"` 0.05 second after that. A bar is 2.727 s, an eighth 0.341 s. The trailer starts on the first
chord struck at bar 75 (3 min 24.9 s of the sketch), 1.76 s before the first big hit: `"start_bar": 74.9814`.
Steps are steps of the game, 50 per second, counted from the start of the take.

| To do | Change |
|---|---|
| Another moment of a shot | `step` of the shot |
| Another take (theme, mode, seed) | `clip` of the shot, a name of `clips` |
| Move a cut | `at` of the shot; a shot lasts until the next one |
| A text | `texts`: `from`, `to`, `lines` (text and style), `pos` |
| The word at the bottom right of a shot | `label` of the shot |
| Colours of a shot | `grade` of the shot, a name of `grades` (an ffmpeg filter); none by default: the pixels of the game are kept |
| The view of a 320 x 240 clip | `crop_y` of the shot, the first of the 180 lines kept (0 to 60) |
| Something else at 426 x 240 only | a key `"native"` in the shot or the text, with the values that replace its own (lines of a text too long, `pos`, `crop`); the styles of the texts at that size are in `profiles.native` |
| Part of a picture on the whole frame | `crop` of the shot: `[width, height, x, y]` |
| Several takes of the same run side by side | a shot of `"type": "bands"`: `clips`, `appear` (when each band comes) or `bounds` (keys of a boundary) |
| A flash on a hit, a fade | `flashes`, `fades` |
| The link, the credits | the last entries of `texts` |

Places and sizes in the edit list are always in units of the 1920 x 1080 layout, for both sizes.

Check before a full render (add `--profile native` for the 426 x 240 picture):

```bash
python3 -I ../../lionengine/scripts/trailer.py edit.json out/proof.png --proof --from 30 --to 55 --at 0.2,0.8   # two pictures per shot
python3 -I ../../lionengine/scripts/trailer.py edit.json out/stills --stills 9.9,10.1,b83                        # pictures at given times
python3 -I ../../lionengine/scripts/trailer.py edit.json out/part.mp4 --from 28 --to 40 --preset veryfast       # a part, with its music
tools/strip.sh out/lionheart-remake-trailer.mp4 out/strip.png 5 512 9.9 10.0 10.1        # pictures of the rendered file
```

## Recording the takes again

The takes are deterministic replays of the playtests of the game, drawn headless (no window) and written by the
`TakeRecorder` of the engine (`lionengine-test-support`, through `Take.java`): `<take>.mkv` lossless, `<take>.wav` (silence:
the mixer of the game is not run) and `<take>.tsv`, the marks of the stage takes (each effect heard and each change of the
pose of the hero, with its step). Takes recorded before that switch are `.mp4` with the same frames (checked on 1-2: 840
frames, no byte differs); `record-all.sh` writes them all as `.mkv`, and the edit list then needs their new names.
The same game gives the same frames; after a change of the game, record again and the edit list still points at the same
steps, unless the change moves the route.

```bash
REPO=/path/to/lionheart-remake tools/build.sh        # game, tests and recorders (MAVEN_OFFLINE=1 for mvn -o)
REPO=/path/to/lionheart-remake tools/record-all.sh   # every take, about 40 minutes, 4.5 GB
```

One take after a fix of the game, here the training once its map is fixed, then the trailer:

```bash
REPO=/path/to/lionheart-remake tools/build.sh
tools/rec2.sh "$PWD/clips/special/training.mp4" 426x240 60 size=426x240 playtest=stage-training.json \
  options='"dynamicEffects": true, "swordLevel": true, "mode": "training", "difficulty": "normal"'
tools/sheet.sh clips/special/training.mp4 out/training.png 0 2 6 5 426   # choose the step
python3 -I ../../lionengine/scripts/trailer.py edit.json out/lionheart-remake-trailer.mp4 --preset slow --crf 20
```

The shot is the one with `"clip": "training"` in `edit.json`; its `step` chooses the moment.

`tools/record-all.sh` holds the command of every take. One take alone is one line of it. `tools/sheet.sh` makes a contact
sheet of a take with the step under each picture, to choose a moment.

## Choosing a moment with action

The rule of the cut: the hero strikes, jumps, slides or rides in every shot, and is never shown hurt, standing still, or
inside an enemy. The tools read the log of a stage instead of the pictures:

```bash
tools/probe.sh "$PWD/probes/2-1.csv" 426x240 playtest=stage-2-1.json     # the log alone, no picture: a few seconds
python3 tools/best.py probes/2-1.csv 68 8                                # the 8 best windows of 68 steps: hits, explosions, moves; none with a hurt
python3 tools/action.py probes/2-1.csv                                   # every stroke and kill, with its step
python3 tools/verify.py sheets/check 2-1:835:68 4-1:6947:68              # six pictures of each window, to look before choosing
python3 tools/steps.py clips/full/2-1-wide.mp4 sheets/s.png 800 920 10   # a contact sheet between two steps
python3 tools/diffclips.py clips/special/intro.mp4 clips/special/intro-off.mp4 150   # where two takes of a run differ
```

A fight the playtests do not hold is played with own inputs: `tools/mkscript.py` writes a playtest from a list of
`step:action:down`, `tools/trial.py` prints the hero and the enemies step by step, `tools/fight.py` measures a fight (hits,
hurts, distance to the head) and `tools/cave3_search.py` is the search that found the fight of the third cave. `tools/deck.py`
plays the metal dragon up to a step and then own inputs.

Two recorders, both in the package `com.b3dgs.lionheart.scene` so that they reach what the tests reach:

- `Rec.java`: a stage alone played by its playtest, with options and an overlay of data. `probe=1` writes the log alone,
  `actors=<file>` every actor of each step, `hold=320` holds the hero by the edges of the 320 view in a wider picture.
- `Rec2.java`: the real flow of the game, from the launcher menu to a mode: speedrun, battle, training, co-op (shared and
  split), versus (two scripted fighters, `Duel.java`), random levels, the zoom on a 1920 x 1080 window, the menu itself, the intro.
  The intro needs the effects of the cinematics registered on the renderer, as `scene.Startup` does
  (`EffectFilter.register`): without it the take is the intro without effects, pixel for pixel.

## The music

`tools/make_music.py --opening stab` cuts the sketch 20 ms before the chord struck at bar 75 (3 min 24.9 s) to its end,
and nothing is rearranged inside: the trailer follows the piece. The MP3 is 128 kb/s and stops at
16 kHz. The script copies the band 12 to 16 kHz up to 16 to 20 kHz at the level the spectrum falls to, and sets the loudness
to -14 LUFS. It adds air, it does not bring back what the compression removed.

The other openings of the script (`cut`, `hit`, `drone`, `first`) start at bar 72, 8.131 s earlier, on the held chord
that comes before the hit; they need the edit list of `out/edit-v2.json` (`"start_bar": 72`).

```bash
python3 tools/make_music.py --opening stab                               # music/trailer.wav and its cues
python3 tools/structure.py                                               # level, bands, bass note and chord of every bar of the source
python3 tools/specbars.py music/src.wav out/s.png 180 208                # spectrogram with the bars
python3 tools/joins.py music/open/hit.wav 1.364                          # a click or a hole at a join?
```

| Section | Bars | Trailer time | In the trailer |
|---|---|---|---|
| Sparse hits | 75 to 78 | 0:00 | Original mode from the first chord, the first big hit at 1.76 s, the remake opens on the second (4.51 s), zoom to the closest then to the widest view |
| Build | 79 to 82 | 0:09 | The three palettes of the original swamp, the custom themes (from bar 80 + 3.2 eighths), dynamic effects (bar 82) |
| Full | 83 to 91 | 0:20 | The worlds, a shot every half bar |
| Melody | 92 to 99 | 0:45 | New worlds, new modes |
| Sparse hits | 100 to 105 | 1:06 | Bosses, a cut on each hit |
| Finale | 106 to 107 | 1:23 | Three boss endings on the three hits |
| Pad | 108 to the end | 1:30 | The whole story, clear for four bars: the landscape of the intro, the corridor with its pillars, the take-off, then the ending (the citadel explodes, the dragon flies home); from bar 112 the flight goes on blurred behind the end card |

## Moments noted in the takes

Steps of the take. Wide takes unless said.

| Take | Moments |
|---|---|
| 1-1 | 0 to 400 in step with the original mode; enemy 400 to 475; platforms over spikes 525 to 700; rope 1400 |
| 1-2 | fight on a ledge 2551; monsters 3060; rope slide 3400 to 3570; spiky balls 7140 to 7650 |
| 1-3 | purple sky 2295 to 2550; slide with strokes 2896; jump strokes, explosions 3807; flyers 7905; shooters 9435; rope 11474 |
| 1-e | boss rises 100 to 300 (the hero kneels on it: not for the trailer); jump stroke 470 to 556; three hits from its back, then it takes off 1250 to 1387; flies, fireballs 1300 to 1700; dies 2080 to 2200 |
| 2-1 | the hero walks through the big spider 0 to 300 (not for the trailer: `spider-front`); a nest struck 835; spider fight 1550 to 2400 |
| spider-front (2-1) | hits on the open head 154, 171, 193, it dies at 193; the hero stands over its remains from 228 |
| 2-2 | spider 0 to 300; fight 1049; fog and spider fight 3700 to 4300 |
| 3-1 | flyers exploding in the rain 787; rain, towers 800 to 2600 |
| 3-2 | 645; fire arcs 1785 to 2520 and 3885 to 4515 |
| 3-3 | swinging chains 1019 to 1870; duel with the brute and its end 9311 (at 505 the hero passes through it) |
| 4-1 | fire arcs 254 to 509; fireballs from the lava 2250; rolling fireballs 6947 (at 900 the hero leaves the picture); lava boss 10200 to 13514, struck four times 12490 to 12575, its end 13330 to 13480 |
| 5-1 | ride in the forest, whole take; 655 |
| 5-e | airship above the ride 300 to 6900, 619 and 1019; guards 8300 to 9200; helmsman 14235 to 16790, struck 15071 |
| 6-1 | dragon flight; fire circles 5580 to 6045; flyers exploding in rings 7771 |
| 6-e | thin beam 320 to 330, thick beam 340 to 360, fire ring 410; the hero over the deck on his own dragon 1000 to 1600 and under the deck 1613 to 1900 (not for the trailer); hurt 2141 to 2151; last hit and explosion of the neck 2152 to 2221 |
| 7-1 | 873; rising water 1200 to 1800 |
| 7-2 | statue 620; 5749; demon 16250 to 17100, struck 16571, 16618, 16670 |
| 8-1 | whole take; 4450 |
| u-1, u-2, u-e | u-1: pillars and a kill 335 to 471, kills 1758 and 1802, rising water 1200 to 1500; u-2: 1011; pit boss u-e 400 to 700 |
| d-1, d-2, d-e | scorpion killed d-1 120 to 190; d-2: 439, 1201; giant of bones d-e: the hero kneels 190 to 330 (not for the trailer), struck 429 to 525 and falls 551, falls apart 1150 to 1300, explodes 1327 to 1359 |
| cave3 (2-3) | the big spider has 70 hit points: hits on the open head 154, 171, 193, the hero leaves at 199 |
| battle | monsters 2640 to 3630 |
| versus-1, -2, -3 | hits about every 80 steps, the last at 1290, 1288, 1159 |
| random-7, -42, -1993 | no enemy in these seeds; jumps from island to island over spikes random-7 2750 to 2890 |
| extro (ending with the amulet) | the citadel 200 to 760, it explodes 780 to 940; the dragon over the red land 1240 to 1700; pages of text from 2200 |
| intro | effects of the cinematics: rays and glowing clouds 30 to 1900 (no text of the original from 30 to 125), dust of the gate 2050, candle, haze and dust of the corridor 2650 to 3550, wind and dust of the take-off 5200 to 5240 and 5260 to 5320; title 300 to 700; transformation 3700 to 4300; dragon 4750 to 5330 |

## Limits

- The forced scrolls (5-1, 5-e, 6-1, 6-e) keep their route in the 320 x 240 view only, where the hero is held by the edges
  of the view drawn. The takes are 426 wide all the same: the recorders compile a copy of `view/StageCamera.java` with one
  line changed (`tools/patch_camera.py`, it fails if that line of the game changes), which holds the hero by the edges of
  the 320 view when `hold=320` is given. Checked: x, y, hearts, actors, restarts and boss of every step equal to the
  320 x 240 take, for the four stages. The game itself is not changed and still plays these routes in 320 x 240 only.
- Metal dragon (6-e): in the route of the game and in every try with own inputs, the hero lands on the saddle of his own
  dragon, which hovers over the deck; he never stands on the deck. The trailer shows the beam and the end, no shot on the
  deck. After a fix of the game, record `6-e` again and choose the step of the shot at 83.88.
- The original mode and the wide view of 1-1 run in step until step 402, where an enemy wakes earlier in the wider view.
- No sound of the game: the takes are silent, the trailer has the music only.
- The training shot shows the training map of the game as it is; a fixed map needs its take recorded again (above).
- The launcher menu shows "The network cannot be used" on the row Network when recorded headless: the menu shot stops before it.
