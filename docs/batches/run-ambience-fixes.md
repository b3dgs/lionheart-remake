# Run: fixes of the ambience, its sounds, the spikes, the red pulse of 7-2, the one option of the effects, the sword of the panel

Mode: sequential (owner, 2026-12-26): A1, A2, P1, S2, M1, H1, then the documents and the checks by the orchestrator. Branch:
`claude/festive-darwin-ohoxju`, started again from main. Source: the owner's note of 2026-12-26 on the merged review of the
effects (requirement S10, S6 for the sounds), and his capture of the original, stage 13 (7-2), 50 pictures a second.

Orchestrator: when a batch passes its checks, start the next one. At the end bring the requirements, the open points, the release
notes and the website to the present state, run `mvn -B verify` with the display tests, the converter with `all --check`, the
Android build, lint and launch, `python3 -I scripts/check-docs.py` and `python3 -I scripts/check-sonar.py`, fix what they report,
remove this file in the last commit, then push the branch and open one pull request, ready for review.

Subagent header: You are a subagent of this run. You work unattended on the run branch, in the checkout given: the work before
yours is committed on it, build on it. AGENTS.md is binding, and docs/game.md "Rules of the code". For the engine, use the
lionengine skill only. Read only the files you need, edit only "Files you may edit" (a need outside of them is reported with the
exact change wanted), run the stated checks and the build of the changed modules (`mvn -B -q verify`), send long output to a file
and read only the failing lines, commit in English, one signed Conventional Commit with the trailers given; subagents never push,
the orchestrator does. Never skip or disable a test; a test whose number changes takes the new number with its reason, a rule that
the owner changed takes the new rule. A capability the engine lacks: stop this part and report the need, no workaround. A choice
nobody made: take the simplest, write it in the "To be defined" table of the document of the subject, continue. Keep to the habits
that Sonar asks of the code of this repository: no assertion that compares a value with itself, an assertion in every test, no
method over the limit of complexity (extract), no unused member, constants named. Report in at most 30 lines: per item done,
partial or gap, commands with results, pictures written, commit hash.

## A1: more leaves from the trees, more fog, higher dust, more wind, more wisps

Model: Opus. Effort: high (the birth of a leaf changes its design and its tests). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/ambience/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/theme/**`, `game/src/main/resources/worlds/**/theme/*.json`, `docs/remake/themes.md`, `docs/pictures/ambience/**`

Read `docs/remake/themes.md` "Ambience of the worlds" (the tables of the worlds and of the kinds, "Leaves", "Fog", "Dust and
sand", "Wisps", the wind of the table of the kinds) and its "To be defined"; `convert.theme.Ambience` (the values by world, which
the converter writes in the themes); the classes of `view.ambience` of each kind touched.

The owner, 2026-12-26, after playing the merged ambience. Each line is his, the numbers are to be met as written:

- **Swamp (world 1), leaves.** "5% more tree leaf, and if possible: can fall only from tile map (not anywhere in the sky)".
  The density goes from 0.006 to 0.0063. Today a leaf is born 8 px out of the view by an edge that the air goes through, so most
  come from the sky. From now on a leaf is born on the trees: at a place where a tile of the stage draws foliage, never in the
  open sky. Find the foliage as the drops find their ceilings (`Ceilings`, `CeilingFinder`: read in the pictures of the tiles
  when the stage is set, nothing in a step): a pixel drawn by a tile in one of the registers of the leaves, or the simplest rule
  that names the crowns, the bushes and the palms of the swamp and not its ground, its stones nor its water. A leaf may be born in
  the view, since it leaves a tree: the small ones behind the tiles come out from behind their tree; one before the tiles comes
  in by its opacity in a short time over the foliage, never as a picture that appears at once. It may also be born on a tree out
  of the view, so that the wind brings some in. A view without any tree has no new leaf: say what the stages 1-1, 1-2, 1-3 and
  1-e, the training and the random levels get (leaves by minute at five places each, before and after). The gusts, the swing, the
  end on the ground and in the water, the times without any leaf stay.
- **Spider cave (world 2), fog.** "10% more moving and spreading fog": 10 % more of each. The density from 0.4 to 0.44 (a view
  has fog 10 % more often), the drift of the clouds 10 % faster (2.5 to 7.5 px by second becomes 2.75 to 8.25), and a bank 10 %
  wider (its clouds within 70 px of its middle instead of 64). Still never half of the view covered more than the test allows:
  if a bound of `FogFieldTest` moves, it moves by the same 10 %, said in its Javadoc.
- **Lava (world 4), dust.** "particles should be visible in higher level height (20% more for top Y)": the mean heights of the
  grains of `dust` go up by 20 % (64 px behind the tiles becomes 76.8, 48 px before them 57.6), so the dust reaches 20 % higher
  (none over six times the mean, as today). The number of grains just over the lava stays; give the grains by square meter at 32,
  100, 200 and 300 lines over the lava before and after. The sand of the desert keeps its heights.
- **Dragonfly (world 6), wind.** "10% more wind effect": the density of the lines from 0.03 to 0.033 and the wind from -7 to
  -7.7 (the flight of the intro and the plain of the extro have their own values: unchanged).
- **Secret stage (world 8), wisps.** "10% more effect": the density from 0.0075 to 0.00825.

Owns across systems: the birth of a leaf and the camera that moves, zooms or cuts; the leaves and two views (each its own, the
same weather); the leaves of the custom themes and of the random levels.

Acceptance: the tests of each kind with the new numbers; for the leaves, a test that every leaf born in an hour at five places
of 1-1, 1-2 and 1-3 is born on a pixel of foliage, none in the sky, none that appears at once at full opacity before the tiles,
and their number by minute inside bounds; `AmbienceDrawingTest`, `StageAmbienceTest` and the playtests green; the converter with
`all --check` (the themes are written by it, never by hand); `mvn -B -q verify` on game and convert;
`python3 -I scripts/check-docs.py`. `docs/remake/themes.md` in the present state (tables, "Leaves", "Fog", "Dust and sand", "To
be defined": the choice of the foliage). Pictures with `view.AmbiencePictures`, to
`/tmp/claude-0/s/309685885523/scratchpad/run2/A1/`: for the leaves, six steps of a leaf leaving a tree in 1-1 side by side;
look at them. Write `docs/pictures/ambience/leaves.png` again with the same layout as today, its README row true.

## A2: fireflies of world 5, drops of the citadel, embers of the hall of Norka

Model: Opus. Effort: high (two new looks, three stages with a water or a lava that moves). Depends on: A1.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/ambience/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/theme/**`, `game/src/main/resources/worlds/**/theme/*.json`, `editor/src/main/java/**`, `editor/src/test/java/**`, `game/src/main/resources/strings/**`, `docs/remake/themes.md`, `docs/pictures/ambience/**`

Read `docs/remake/themes.md` "Ambience of the worlds" whole (the rule of the colours of the tiles and of the registers, each
kind, "Drops", "Wisps", "Dust and sand", the placement), `convert.theme.Ambience`, the pictures `docs/pictures/5-1/`,
`docs/pictures/5-e/`, `docs/pictures/7-1/`, `docs/pictures/7-2/` and the tiles of these stages.

The owner, 2026-12-26: world 5, 7-1 and 7-2 have no ambience, "choose what will best fit this world, as none were defined yet".
The orchestrator chose; each is subtle, slow, random, in the colours of the tiles of its stage through their line palette, as the
others, and has nothing of the play (drawing only, the seed of the ambience, the option, never in the original game).

- **World 5 (5-1 the ride, 5-e the airship): fireflies.** A forest at dusk: a few small warm lights among the trees, each a
  heart of 1 or 2 px with a faint glow of 3 to 5 px around it, that blinks (lit 0.4 to 1.2 s, dark 1 to 4 s, in and out by its
  opacity, never at once), wanders slowly on a curve of its own (a few pixels by second) and lives 6 to 20 s. Some behind the
  tiles, some before. Registers: the lightest warm tones of the tiles of 5-1 (the yellow of its plants, the pale of its stones),
  chosen in the palette, the same picture in 5-e. They are fixed in the level, so the ride passes them: about 3 to 6 lit in a
  view on average, none at times, never a row nor a swarm. None in the ground, none under 16 px over it, none over the panel.
  A new kind `fireflies` of the theme, or the look of the wisps with other numbers if `WispField` gives it without a second copy
  of its code: say which. The editor of the themes lists the kind as it lists the others.
- **7-1, the citadel that floods: drops.** The kind `drops` of Underworld as it is (from the ceilings and the beams, a splash
  on the stone, rings on the water that rises), with the registers of the water and of the wet stone of 7-1 and a density chosen
  by eye, lower than in Underworld (a hall, not a cave). The drops find their ceilings in the tiles of 7-1 by the rule they have;
  where that rule gives none or too many (a wall of bricks is no ceiling), say it with the numbers and correct the rule for both
  worlds, the six stages of Underworld keeping what `DropFieldTest` asserts. The water that rises takes the drops and the rings
  with it as the tide of Underworld does.
- **7-2, the hall of Norka over the lava: embers.** Sparks that the lava throws: born on the surface of the lava (the water
  of the stage, as the dust of 4-1 takes it; under the view when the lava is lower), they rise at 20 to 60 px by second, sway
  by a few pixels, flicker, cool from the light tone to the dark one of the lava and go out in 1.5 to 4 s, so most end within
  150 px over the lava and a few reach the top of the view. More when the lava is near, random in time (puffs: a burst of 3 to 8
  from one place of the surface now and then, seconds with very few). 1 px, some 2 px before the tiles. Registers: the yellow,
  the orange and the red of the lava of 7-2 as its tiles have them. The lava rises: the embers follow its surface from step to
  step; none is ever drawn under it. The kind `embers` exists (a plain particle, used by no stage): make it this, or a kind of
  its own if a custom theme needs the old one; say which. The fight with Norka is in this stage: nothing over the hero nor the
  boss that hides a move (the opacity of an ember 0.9 at most, none larger than 2 px).
- The three follow the rules of every kind: the same ambience from the same seed, each view of a split screen its own with the
  same weather, no jump when the camera cuts or zooms, nothing created in a step once the stage started, the stages of the
  original unchanged without the option. In 5-1 the camera is fast: no firefly that pops in at an edge lit, none that stretches.

Owns across systems: the new looks and the water or the lava that moves; the new looks and two views; the kinds and the editor
of the themes; the kinds and the custom themes.

Acceptance: a test of each look (bounds of the number in a view over an hour at five places, each life, each blink and each
place continuous from step to step and between two steps, nothing in a ground nor under the surface, the registers, the same
from the same seed, two views, a cut); `StageAmbienceTest` extended to 5-1, 5-e, 7-1 and 7-2 (each pixel in the colour of a
tile on its line or a blend of two); `DropFieldTest` green with 7-1 added; `ThemeAmbienceTest` and the editor tests for the
kinds; the playtests of 5-1, 5-e, 7-1 and 7-2 unchanged; the converter with `all --check`; `mvn -B -q verify` on game, editor and
convert; `python3 -I scripts/check-docs.py`. `docs/remake/themes.md` in the present state: the rows of the three worlds in the
table of the worlds, a part "Fireflies" and a part "Embers" as the other kinds have, the drops of 7-1 in "Drops", the tests,
"To be defined" for each value chosen by eye. Pictures with `view.AmbiencePictures`, to
`/tmp/claude-0/s/309685885523/scratchpad/run2/A2/`, looked at: per stage two places, a still and four steps side by side at
twice the size. In the repository: `docs/pictures/ambience/fireflies.png`, `embers.png` and `citadel.png`, each with its row in
the README of that folder.

## P1: red pulse of the tiles of 7-2, as the original has it

Model: Opus. Effort: high (a colour of the palette that changes in time, for the tiles and the objects, in every display). Depends on: A2.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/main/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/stage/**`, `game/src/test/java/com/b3dgs/lionheart/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/**`, `game/src/main/resources/worlds/world-7/**`, `editor/src/main/java/**`, `editor/src/test/java/**`, `docs/remake/themes.md`, `docs/architecture.md`, `docs/game.md`, `docs/requirements.md`, `docs/pictures/7-2/**`

Read `docs/reference/specs/camera-display.md` lines 105 to 140 (the order of the display in a step) and 315 to 322 ("Red pulse
of 7_2"), `docs/reference/formats/copper.md` lines 67 to 95 (`ShowColors`) and 250 to 262 (the list under the surface),
`docs/reference/formats/colors.md` lines 1 to 28, the row "Colour 11 of 7-2" of `docs/game.md`, and how the remake colours the
tiles and the objects of a stage by line (`docs/remake/themes.md` "Each step", the classes it names).

- The owner, 2026-12-26: "don't forget to vari red background (check video). Not related to remake effect, it just was in
  original, tile red luminance variation". The original does it, the remake does not: in 7-2 the colour 11 of the tiles and of
  the objects is a fixed `300` today, and the open point "Colour 11 of 7-2" of `docs/game.md` asks why the screenshot of the
  start shows `100`. This is the answer: the reference has the rule, "Red pulse of 7_2".
- **The rule.** A counter grows by 1.25 by step of the game and is never reset; with `c` its whole part modulo 128, the red of
  colour 11 is 1 for `c` 0 to 71, 2 for 72 to 79, 3 for 80 to 87, 4 for 88 to 103, 3 for 104 to 111, 2 for 112 to 119, 1 for
  120 to 127; green and blue 0. Period 102.4 steps. Above the surface of the lava only: under it the colours are the faded
  list of the stage, without the pulse. The counter grows before the colours are shown.
- **The capture** agrees: `/mnt/user-data/uploads/ec50ddbd-b438-44b6-9d9a-1c5043008d45/stage13_scene.avi` (919 pictures of
  720 x 568, 50 a second, lossless; `ffmpeg` is installed; this file is not in the repository and is not to be added to it).
  The dark red behind the columns rests at its lowest for 64 pictures, then goes up in three levels of 6 or 7 pictures, stays 13
  at the highest, comes down in two levels of 6 or 7: 102.4 pictures a cycle, measured over nine cycles (first rise at the
  pictures 12, 115, 217, 319, 422, 524, 627, 729, 831). Its picture shows lines darkened one of two and its own tones (red 14,
  29, 45, 60 of 255 for the levels 1 to 4), so compare the times and the order, never the values.
- **In the remake.** For every display and every option, the original game too: this is the original. Rule 2 of the code: no
  rule by the number of a world; the pulse is a member of the data of 7-2 (its theme or its stage file, with the register, the
  table and the pace), written by the converter, read by the game, listed by the editor as the other members. It changes the
  colour of the tiles and of the objects that have this colour, above the lava, on every line; what the remake adds on these
  colours (a tint of a theme, the gradation, a slide, the ambience in the colours of the tiles) takes the colour of the step,
  as it takes any colour of the line palette. Find how the objects of 7-2 get their colours (the same registers as the tiles, or
  pictures already coloured): if their colour 11 cannot follow without a change of the pictures of the converter, do the tiles,
  measure which objects of 7-2 hold colour 11 and on how many pixels, and report it as a gap with the change wanted.
- **The counter.** In steps of the game, in the shared update or derived from the count of its steps, so that two machines of
  a network game and a replay show the same; it stands still in the pause as the game does; it starts with the stage at `c` 0
  (the original never resets it, so its phase at the start of a stage is whatever the time played gives: nothing to match).
  Between two steps the colour does not blend: a level holds until the next.
- **The frames of the original.** `World7BossFramesTest#testScreenshot` leaves colour 11 out of its comparison today: with the
  pulse at rest the start of 7-2 has `100` as the screenshot has; the test compares it from now on.

Owns across systems: the pulse and the line palette (gradation, tints, slide of two themes, colour depth 4 or 8); the pulse and
the lava that rises; the pulse and the ambience of 7-2; the pulse, the pause and the network game; the pulse and the editor.

Acceptance: a test of the table (each `c` of 0 to 127, the period of 512 steps for 5 cycles, the counter of 1.25); a test of the
stage: the tiles of 7-2 above the lava have colour 11 at the level of the step during two cycles, the lines under the lava do
not change, the other colours never change, the other stages never pulse; the pause; `World7BossFramesTest` with colour 11
compared; the display tests of 7-2 (`-DscreenTest=true` under `xvfb-run`) with their pictures renewed if they hold a step where
the level is not 1, said in the report; the playtests green; the converter with `all --check`; `mvn -B -q verify` on game,
editor and convert; `python3 -I scripts/check-docs.py`. Documents: the rule where the remake describes the colours of a stage
(`docs/remake/themes.md` for a member of the theme, `docs/architecture.md` for the class that holds it, with the member, its
values and its tests), the row "Colour 11 of 7-2" of
`docs/game.md` answered and removed from the open points, the requirement of `docs/requirements.md` that covers the colours of the
stages if one names what is missing. Pictures to `/tmp/claude-0/s/309685885523/scratchpad/run2/P1/`: the same view of 7-2 at
the four levels side by side, beside the four pictures of the capture at the same levels; in the repository
`docs/pictures/7-2/pulse.png` (the four levels of the remake only) with its row in the README.

## S2: splashes of the rain, a louder thunder, the spikes of worlds 5, 7 and 8

Model: Opus. Effort: high (the one voice of the effects, a sound for a rain, an effect in modules that do not hold it). Depends on: P1.
Files you may edit: `convert/src/main/java/com/b3dgs/lionheart/convert/sound/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/**`, `game/src/main/resources/sounds/**`, `game/src/main/resources/gallery/**`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/**`, `game/src/main/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/actor/**`, `game/src/main/resources/worlds/**/sprites/*-type.json`, `game/src/main/resources/worlds/**/sprites/provenance-override.json`, `game/src/test/java/com/b3dgs/lionheart/**`, `docs/remake/sound.md`, `docs/remake/themes.md`, `docs/game.md`, `docs/pictures/ambience/**`

Read `docs/remake/sound.md` whole (the one voice, the arbiter, "Sounds of the ambience", "The three effects"),
`convert.sound.AmbienceEffects` and its tests, `sound.AmbientSound`, `sound.AmbientSounds`, `view.ambience.AmbienceEar`,
`scene.PlayAmbience`, `actor.ground.Spike`, `docs/reference/specs/objects-swamp-tower.md` lines 145 to 175 (the spike),
`original/sounds/effects.tsv` and `instruments.tsv` for the modules named below.

The owner, 2026-12-26, after hearing the merged sounds:

- **Rain (world 3).** "I can't ear splash sound": the splashes of the rain are silent, only the thunder and the drops of
  Underworld have a sound. Give the rain its sound: a short soft tick with a splash of the rain that is in the view (the place of
  the splash gives the side), made as the two others are, by an instrument that the module `3_x` holds or a synthetic one made
  from its waves for the same player, rendered by the converter; no recording, no noise of our own. A rain is many splashes and
  one voice: hold the most there can be in a second by the strength of the shower (about 2 in a drizzle, 7 in a downpour), with a
  least time between two that changes a little from one to the next (from a value the splash already has: no new draw of the
  random source, the weather of a stage stays the one it is) and two or three notes by the size of the splash, so that it is a
  patter and never a beat. Low, since there are many (owner, same day, on the drops): its loudest 50 ms about 12 dB under the
  quietest effect of the play that is heard, 0.06 to 0.12 s long. The rules of the voice of the ambience hold: never over an
  effect of the play, cut by any of them, no lock, the priority kept; the thunder cuts a splash, a splash never cuts a thunder.
  Dry times are silent, a shower that grows is heard to grow by the number of ticks.
- **Thunder.** "thunder sound too low (increase by 30% perhaps)": its volume from 38 to 49 of 64. It is then louder than the
  explosion of the same module: the test that held it at the level of the explosion takes the new bound (1.3 times), with the
  reason.
- **Drops of 7-1.** The batch A2 gave the drops of Underworld to 7-1, where the effects come from the module of that stage:
  the effect of the drop exists there as well, the same instrument at the same level (6 of 64), so a drop sounds the same in
  both worlds. If 7-1 has no drops when you start, leave this item and say so.
- **Spikes.** "fix spike spike-2 raising sound (world-1, world-5, world-7, world-8 sound was in original game)". Today only
  the spike of world 1 asks its sound (the value `peepSound` 17 of its type file: the effect 17 of `1_x`, instrument 28 `Fx4`,
  note 55, period 604, lock 15, priority 0, when it starts to rise after its peep, if it is seen). The types `spike` of worlds
  5, 7 and 8 and `spike-2` of worlds 7 and 8 ask nothing, and their modules do not hold the effect. The reference says that the
  original asks it in world 1 only; the owner says that the original has it in the four worlds: the owner decides. Make it so:
  the same sound at the same moment and under the same condition for every `spike` and `spike-2` of the worlds 1, 5, 7 and 8,
  in the original game too. The effect 17 is added by the converter to each module that a stage with spikes plays and that lacks
  it (find these modules from the stages that hold a spike and the music they play; the bank of the effects is the module of
  the music), from the instrument of `1_x` with its sample, at the same note, lock and priority: the same bytes as the file of
  `1_x`. An effect of the play like the others (the arbiter, the event of the play, the network, the playtests that expect to
  hear it). First check that world 1 is right: at a spike of 1-2 or 1-3 in the view, the effect is asked at the step the
  reference gives and the arbiter accepts it when nothing with a lock sounds; if it is not, that is the fix, say what was wrong.
- **To hear them.** Say in the report where each is heard the fastest (stage, place, seconds after its start).
- No sound device here: judge by the numbers, as for the thunder and the drop. For the tick of the rain: its length, peak, RMS,
  loudest 50 ms, beside the drop and the quietest effect of the play, and the picture of its wave and spectrogram.

Owns across systems: the rain and the one voice; the rain and two views (one sound for both); the spikes and the playtests of
their stages; the spikes and the network game; the sounds of the ambience and the option, the original game, the volume.

Acceptance: tests of the converter (the tick, the louder thunder, the effect 17 in each module added, the same bytes at each
run); a test that a splash asks its tick with its side, never with the ambience off nor in the original game, the most in a
second in a drizzle and in a downpour, none in a dry time; the tests of the voice with the new sound (never over an effect of
the play, thunder over tick, tick over drop or the reverse, said); a test by world that a spike in the view asks the effect 17
at the step of its rise and none when it is out of the view; the playtests of the stages with spikes, their expectations of
effects brought to what is now heard; `mvn -B -q verify` on game and convert; the converter with `all --check`;
`python3 -I scripts/check-assets.py`; `python3 -I scripts/check-docs.py`. Documents: `docs/remake/sound.md` ("Sounds of the
ambience" with the tick and the new level of the thunder; the sound of the spikes where the effects of the objects are, with the
word of the owner against the reference; "To be defined" for each choice), the row of the thunder and a row for the rain in
`docs/remake/themes.md`, an open point in `docs/game.md` for the difference with the reference. Pictures to
`/tmp/claude-0/s/309685885523/scratchpad/run2/S2/`; `docs/pictures/ambience/sounds.png` again with the three sounds, its
README row true.

## M1: one option "Dynamic effects" for the cinematics and the play

Model: Sonnet. Effort: medium (two flags merged into one, with its members, its strings, its tests and its documents; no new rule). Depends on: S2.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/**`, `game/src/test/java/com/b3dgs/lionheart/**`, `game/src/main/resources/strings/**`, `desktop/src/**`, `android/**`, `editor/src/**`, `docs/remake/**`, `docs/requirements.md`, `docs/game.md`, `docs/architecture.md`, `docs/release-notes.md`, `docs/pictures/**`, `website/**`, `README.md`

Read `save.Options` and `save.OptionsFile` (the members `cinematicEffects` and `ambience`), every reader of both (search
`cinematicEffects`, `ambience()` and their strings), the panels of the launcher and the menu of the options of the game with
their tests, the rows S8 and S10 of `docs/requirements.md`.

- The owner, 2026-12-26: "update new menu option: merge two options (dynamic effect, ambiance) into a single one (dynamic
  effect). So enabled with add effect everywhere (intro extro and game), and off will simply disable them all."
- **One option, "Dynamic effects"**, wherever the two are shown or read today (launcher of the desktop, of Android, menu of the
  options in the game, command line or system property if one names either). On: the dynamic effects of every cinematic
  (intro, extro, the others) and the ambience of the play with its sounds. Off: none of them, anywhere. The original game and
  the original display have none whatever it says, as today. On by default; if the two had different defaults, say it.
- **Code.** One boolean in `Options`, one member in the options file with a name that fits both (`dynamicEffects`); every
  reader takes it; no member, string, getter nor test of the removed one is left, and no class keeps a name that says less
  than what it now holds where the name is shown to the player or written in a file.
- **Old options file.** A file written before, with the two members, is read without error: the value of the old member of the
  cinematics gives the option, the old member of the ambience is dropped; the next save writes the new member only. If the file
  has a version, follow its rule for a change of the members.
- **Strings.** The label and its hint in every language of the strings files, the keys of the removed option removed in each;
  the test of the matching keys green. The hint says both: the cinematics and the play.
- **Network game, two players.** Each machine keeps its own option, as today.

Owns across systems: the option and the old files; the option and the original game; the option in the launchers of both
platforms and in the menu of the game; the option and the pictures of the documents that show the menus.

Acceptance: tests of the options file (default, there and back, an old file in each of the four combinations of its two
members), of the panels of the launcher and of the menu of the game (one line, its hint), `scene.OptionsPictureTest` on, off and
in the original game for a cinematic and for a stage; `mvn -B -q verify` on every module, the display tests
(`xvfb-run -a -s "-screen 0 1280x800x24" mvn -B -q verify -DshaderTest=true -DscreenTest=true`); the Android build and lint
(`./android/gradlew -q -p android assembleDebug lintDebug`); `python3 -I scripts/check-docs.py`;
`python3 -I scripts/check-website.py`. Documents in the present state, without the name of the removed option: the rows S8 and
S10 of `docs/requirements.md`, `docs/remake/themes.md`, `cinematic-effects.md`, `launcher.md`, `sound.md` and each page of
`docs/remake` that names either, `docs/game.md`, `docs/architecture.md`, `docs/release-notes.md`, the website in its six
languages, the pictures of the launcher and of the menu of the options in `docs/pictures` if they show the two lines (written
again with the tool that wrote them). Pictures to `/tmp/claude-0/s/309685885523/scratchpad/run2/M1/`: the launcher and the menu
of the options with the one line, looked at.

## H1: the sword level of the panel in the picture of the original, at its place

Model: Sonnet. Effort: medium (a picture and a place that the owner gave; the converter, the layout of the panel and their tests follow). Depends on: M1.
Files you may edit: `original/unused/**`, `original/sprites/**`, `original/provenance.json`, `original/README.md`, `convert/src/main/java/com/b3dgs/lionheart/convert/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/**`, `game/src/main/resources/panel/**`, `game/src/main/java/com/b3dgs/lionheart/panel/**`, `game/src/test/java/com/b3dgs/lionheart/**`, `game/src/main/resources/strings/**`, `docs/requirements.md`, `docs/game.md`, `docs/architecture.md`, `docs/remake/**`, `docs/pictures/**`

Read the row S1 of `docs/requirements.md`, the row "Sword level in the panel (S1)" of `docs/game.md`, `panel.Panel`,
`panel.PanelLayout`, `panel.PanelView` with their tests, how the converter writes `panel/sword.png` today (search
`panel/sword` in `convert`), and how a file taken from the old remake is kept (`original/provenance.json`, the entries of the
old remake; docs/reference/README.md "What is taken from the old remake").

- The owner, 2026-12-26: "I did not noticed you used a custom sword level (HUD); an original one should exists, but was never
  used in the game. Mine was there: [`sprite/hud.png` of the branch `old`] (remove the other parts you already have).
  Location: [`website/static/screenshots/swamp2.png` of the branch `old`]", then, with a file: "the original file was this
  one". That file is `/tmp/claude-0/s/309685885523/scratchpad/run2/H1/score.bmp` (320 x 256, 16 colours): the picture of the
  panel of the original, with its hearts, its crystal, its digits, its amulet, its face, and four swords each with its level 1
  to 4, which the game never shows. The sword of the panel is taken from it, not from the old remake.
- **The picture.** `score.bmp` goes as it is, never edited, where the material that the owner gave is kept (`original/unused/`
  holds what the game never shows; follow `original/README.md` and add its row), with its entry in `original/provenance.json`
  (Thalion, given by the owner on 2026-12-26, the licence of the other files of the original). The four swords are in cells of
  16 x 16 whose left is the column 155 and whose tops are the lines 14, 34, 55 and 77 (drawn: 156,17 to 170,29; 155,35 to
  170,49; 155,55 to 170,70; 155,77 to 170,92); the ground is the colour 0 of the file. The converter cuts the four cells, makes
  the ground transparent and writes `panel/sword.png` with its sheet file: the picture of the game is never edited by hand.
  The sword of the pickup recoloured by level is no longer used for the panel: its code and its tests go, the pickup itself
  keeps its picture.
- **The level.** The cell of the level of the sword of the player, 1 to 4, as it is drawn: no colour of the trail any more.
- **The place.** The old picture of the play (`old-swamp2.png` in the same folder, 1280 x 720, a view of 426 x 240 drawn
  three times as large) gives it. From the left of that view: hearts 2 to 32, crystal 77 to 89, its number 93 to 107, the sword
  184 to 201, the amulet 267 to 279, the face 393 to 405, the lives 409 to 425; measure them again, and the top of each. The
  sword is no longer just after the number of the crystals: it stands between the number of the crystals and the amulet, its
  left at the part of that way which the old picture has (about 0.48 from the right of the number to the left of the amulet),
  in every view (the original display, 426, the wide ones). Say where it lands in a view of 426 of the remake beside the 184
  of the old picture, and where the other parts of the panel of the remake are beside those of the old picture; they do not
  move. No place of the original exists: its panel is eight hardware sprites, all taken, and the reference says that the
  sword has no place in it (hud-text.md, "The sword"); `score.bmp` is a sheet whose parts are not at their places of the
  game (crystal 44 for 57, amulet 111 for 201, face 276 for 245), with the sword drawn after the amulet. The owner,
  2026-12-26: "if you have the true original location take it, but i don't think so": so the old picture gives the place.
- **Kept.** The option of S1 and its default, its row in the menus; nothing in the original game nor in the original display;
  the panel of a player who shares a view (its width goes up to the right of the sword today: say what it becomes and keep
  the two panels apart), the panel of a guest of a network game, the prompt in place of the hearts.

Owns across systems: the sword of the panel and the views of every width; the sword and the shared view of two players; the
sword and the options; the picture and the converter.

Acceptance: a test of the converter (the four cells, their size, the transparent ground, the same bytes at each run, the entry
of provenance); tests of the layout (the place in views of 320, 426 and a wide one, in a shared view, never over the crystals
nor the amulet whatever the number of crystals) and of the panel (the cell of each level, none with the option off nor in the
original game); the pictures of the tests that show the panel renewed where they hold the sword, said in the report;
`mvn -B -q verify` on every module with the display tests (`xvfb-run -a -s "-screen 0 1280x800x24" mvn -B -q verify
-DshaderTest=true -DscreenTest=true`); the converter with `all --check`; `python3 -I scripts/check-assets.py`;
`python3 -I scripts/check-docs.py`. Documents in the present state: the row S1 of `docs/requirements.md` and the row of
`docs/game.md` (the picture of the owner, its place), `docs/architecture.md` and the pages of `docs/remake` that name the
sword of the panel, the pictures of `docs/pictures` that show it. Pictures to
`/tmp/claude-0/s/309685885523/scratchpad/run2/H1/`: the panel of the remake at the four levels in a view of 426, three times
as large, over the top of the old picture, looked at.
