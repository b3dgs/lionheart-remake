# Run: review of the effects of the cinematics and of the ambience of the worlds

Mode: sequential (owner, 2026-12-26): C1, W1, W2, W3, W4, W5, then D1, each on the run branch with the batch before it committed.
Branch: `claude/festive-darwin-ohoxju`. Source: the owner's notes of 2026-12-26 on the effects of the fourth playtest round
(requirements S8 and S10). Each item quotes one note.

Orchestrator: when every batch passes its checks, run `mvn -B verify`, the converter with `all --check`, the Android build and
lint, `python3 -I scripts/check-docs.py` and `python3 -I scripts/check-sonar.py`, fix what they report, then push the branch and
open one pull request, ready for review. The orchestrator looks at the pictures of each batch before the next one starts.

Subagent header: You are a subagent of this run. You work unattended on the run branch, in the checkout given: the batches before
yours are committed on it, build on them. AGENTS.md is binding, and docs/game.md "Rules of the code". For the engine, use the
lionengine skill only. Read only the files you need, edit only "Files you may edit" (a need outside of them is reported with the
exact change wanted), run the stated checks and the build of the changed modules (`mvn -B -q verify`), send long output to a file
and read only the failing lines, commit in English, one signed Conventional Commit with the trailers given; subagents never push,
the orchestrator does. Never skip or disable a test. A capability the engine lacks: stop this part and report the need, no
workaround. A choice nobody made: take the simplest, write it in the "To be defined" table of the document of the effect, continue.
Report in at most 30 lines: per item done, partial or gap, commands with results, pictures written, commit hash.

## Rules of the run (every batch)

- The owner: "For all effects, ensures the design is compatible with the associated world, copper rendering is correct and in
  line with the map tile."
- **Copper.** What the Amiga draws with the blitter (tiles, enemies, objects) has the colours of the palette of the tiles, graded
  by its line on the screen through the list `.FOR` (copper.md, "Colours: `ShowColors`"). An effect of the ambience is drawn the
  same way: its pictures are index maps on the colours of the tiles of the stage, drawn through the line palette of the tiles of
  the view (`StagePicture.getForegroundPalette()`, as `ActorSprites` and `renderTiles` do). No effect computes a colour of its
  own. So the gradation, the colours under the water, the tint of the foreground, a slide to another theme and `colorDepth` change
  an effect as they change the tile beside it. W1 builds this; W2 to W5 use it.
- **World.** Look at the tiles of the world before any choice (`game/src/main/resources/worlds/<world>/tilesets/`, a picture of the
  stage): shapes, sizes of the details, the colours the artist used. An effect looks as if it had been drawn with the stage.
- **Random.** An effect comes and goes at random, in time and in place; none is the same all over the view all the time. Its source
  is the `RandomSource` of the drawing (`AmbienceDrawing.SEED`); the play reads nothing of it.
- **Kept.** The option "Ambience" and "Dynamic effects", nothing in the original game (`--original`), no effect over an actor, a
  shot or the hero, no change of the play (the playtests stay as they are), nothing created in a step or a picture once started.
- **Pictures.** Each batch writes PNG files of the logical frame in `/tmp/claude-0/s/309685885523/scratchpad/run/<batch id>/`:
  the state before its change and after it, in the wide view (426 x 240) and in the base view, at the places its block names,
  several steps apart when the effect moves (a strip of 4 to 6 frames is fine). It looks at them itself (Read tool) and
  corrects what is ugly, too strong or not in the style of the world before it reports. One or two of them go to
  `docs/pictures/ambience/` (or the folder its block names) with a row in the README of the folder, for the review of the owner.
- **Documents.** The batch brings the page of its effect to the present state in the same commit (`docs/remake/themes.md` or
  `docs/remake/cinematic-effects.md`, and the page of the world): numbers, tables, tests, "To be defined". No name of a batch, no
  date but beside a decision of the owner. D1 does `docs/requirements.md`, `docs/game.md` and the other pages.

## C1: flight of the intro, plain of the extro

Model: Opus. Effort: high (rendering, a shader and its CPU version, docs/agent-workflow.md "Model routing"). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/cinematic/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/**`, `game/src/main/resources/cinematics/**`, `game/src/main/java/com/b3dgs/lionheart/scene/Startup.java`, `game/src/test/java/com/b3dgs/lionheart/scene/CinematicSceneTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/GameTest.java`, `desktop/src/test/java/com/b3dgs/lionheart/desktop/EffectsParityTest.java`, `docs/remake/cinematic-effects.md`, `docs/pictures/intro/**`, `docs/pictures/extro/**`.

Read `docs/remake/cinematic-effects.md` ("wind and gusts", "Placement", "The two versions"), `cinematic.SceneEffects`,
`cinematic.FlightScript`, `cinematic.effect.WindCpu` with `cinematics/effects/wind.frag`, the scene `flight` of `intro.json` and the
scene `plain` of `extro.json`; for the extro, cinematics.md "10. Extro part 2" by its lines of `docs/reference/INDEX.tsv`. For the
look of the wind of world 6: `view.ambience.WindDrawing` and `docs/remake/themes.md`, "Other kinds".

- "Intro: 3rd part (hero on dragon to fly): lower first wind blown effect, increase second one (when the dragon wing movement is
  stronger, as the first takeoff is done with dragon leg push)." The gusts are `effects.gusts` of the scene `flight` (100 % then
  60 %). Look at the pictures of the ride pass by pass (the rows of the flight): the first gust goes with the push of the legs,
  light; the second with the strong beat of the wings, the strongest of the scene. Set first pass, length and strength of each
  from what the pictures show.
- "Add small dust behind to increase the blown effect (from right to left, opposed dragon movement direction)." Small motes of
  dust and of earth raised from the ground behind the ride, carried from the right to the left by the same gusts, more with the
  strong one; in the colours of the ground of the picture `castle`; under the picture of the ride as the wind is.
- "Extro: add same wind effect as world-6 (2nd extro part)." The scene `plain` (flight over the plain) gets the breaths of wind of
  world 6: the same look and numbers as `WindDrawing` (thin long lines that follow a wave, ends that fade, random lives and
  pauses), against the flight (the plain scrolls to the left, so do the lines), behind the dragon and the hero, over the plain
  and the clouds; with the fades of the scene; only with the option "Dynamic effects", never on the original display.
  `extro.json` gets its member `effects`. Each effect keeps a shader and a CPU version, with the parity test.

Owns across systems: none.

Acceptance: `IntroEffectsTest` with the new gusts and the dust, a test of the effects of the extro (none without the option, the
same pictures and frames with it, place and strength over the fades); `xvfb-run -a mvn -B -q -pl desktop -am verify
-DshaderTest=true` passes with the new cases; `mvn -B -q verify` on game and desktop. Pictures: the flight at the top of each gust
before and after, a strip of the plain of the extro, wide and base; `docs/pictures/intro/effects.png` redone, one picture of the
plain in `docs/pictures/extro/`.

## W1: copper of the ambience, leaves of the swamp

Model: Opus. Effort: high (rendering, the contract of the colours that W2 to W5 follow). Depends on: C1.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/cave/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/desert/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/underworld/**`, `convert/src/test/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/theme/**`, `editor/src/test/java/com/b3dgs/lionheart/editor/theme/**`, `game/src/main/resources/worlds/**`, `docs/remake/themes.md`, `docs/remake/desert.md`, `docs/remake/underworld.md`, `docs/editor.md`, `docs/pictures/ambience/**`.

Read `docs/remake/themes.md` (the ambience: "Constants and tables", "Placement", "Each step", "Tests"), copper.md "Colours:
`ShowColors`" by its lines of `docs/reference/INDEX.tsv`, `view.ambience` (`AmbienceDrawing`, `AmbienceSetup`, `Air`, `LeafDrawing`,
`LeafField`, `LeafPictures`, `Pieces`), `view.ThemeScenery` (where the ambience is made), `view.StagePicture.renderTiles`,
`view.ActorSprites` (how an actor takes the line palette of the tiles).

- "Swamp (world-1) tree leaf: copper incorrect (not aligned on leaf Y, but seems to be on hero Y), copper rendering must be same
  as map tile." Cause to confirm: a leaf takes the colour of the sky at its line (`LeafDrawing.fill`, `AmbienceSetup.sky`); the sky
  follows `bergePos`, the tiles follow `.FOR` at `fakeY + 32 + L`, so the colours slide on the leaves when the camera moves on y.
  Build the rule "Copper" of the run for every kind: what `AmbienceSetup` gives (the palette of the tiles, their line palette),
  how the theme names the colours of an effect (indexes of the palette of the tiles is the simplest; say what `color` becomes),
  one helper that every effect uses for its pictures. The leaves, and every other kind as far as it costs little (their own
  review is in W2 to W5; snow and embers, which no world uses, at least keep working). The converter (`convert.theme.Ambience`),
  the theme files it writes, the custom themes and the generator of the editor (`editor.theme.ThemeAmbiences`) follow.
- "Review texture (make it closer to stage design)." Look at the trees of the tileset of 1-1: the shapes of their leaves, their
  size, their tones and their dark edge. The falling leaf is a small picture of that foliage, in the same indexes: a few shapes
  and sizes, the pictures of its tilt, drawn by the code as now or stored as indexes; no flat oval.
- "Fall everywhere: make spawn random and less frequent." No constant crowd of leaves all over the view. A leaf is born at a
  random time, out of the view (above it, or at the side the wind comes from), falls through with its swing and ends on the
  water, on the ground or out of the view; long random pauses, now and then two or three with a gust; few at once. Say what
  `density` means now.

Owns across systems: colours of the ambience and the line palette of the tiles; ambience and a slide between two themes; ambience
and the water.

Acceptance: `AmbienceDrawingTest` and `StageAmbienceTest`: a pixel of a leaf has the colour of a pixel of a tile of the same index
on the same line, at several heights of the camera, under the water and in a slide; leaves are born out of the view, at random
times, fewer than now (bounds from the seed); the other kinds still draw. `mvn -B -q verify` on game, convert, editor; the
converter with `all --check` has no difference. Pictures: 1-1 at two heights of the camera, 1-2 or 1-3, before and after, wide
and base, with an enlarged part where leaves pass before tiles of trees.

## W2: fog of the spider cave

Model: Opus. Effort: high (rendering). Depends on: W1.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/cave/**`, `convert/src/test/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/theme/**`, `editor/src/test/java/com/b3dgs/lionheart/editor/theme/**`, `game/src/main/resources/worlds/**`, `docs/remake/themes.md`, `docs/remake/third-cave.md`, `docs/editor.md`, `docs/pictures/ambience/**`.

Read `view.ambience.FogDrawing`, `FogBanks`, `Swell`, `Air`, and what W1 wrote in `docs/remake/themes.md`.

- "Spidercave (world-2) fog: make movement smoother." Find what makes it rough (places rounded to whole pixels at 50 steps per
  second, two sheets at different speeds, steps of the opacity, the drawing between two steps) and correct it: a slow, even
  drift, drawn between its two last places, no jump when a sheet repeats or when the camera moves.
- "And presence not everywhere (only randomly)." No sheet over the whole view. Banks of fog at random places of the cave, in the
  coordinates of the level: here a bank low on the ground, there clear air; each bank comes, stays and goes in its own random
  time, and drifts slowly. A walk through 2-1 meets fog now and then, and the whole view is never covered evenly.
- The colours are those of the stones of the cave by the rule "Copper"; the dust of world 4 uses the clouds of the fog: it keeps
  working (W4 reviews it).

Owns across systems: fog and the camera (a cut, a zoom of the wheel, the wide view).

Acceptance: tests of the fog: places between two steps differ by less than a pixel at the speed of the drift, no jump at a
repeat nor at a cut of the camera, a part of the view is clear at any step and a place of the level is clear at some time, the
same fog from the same seed. `mvn -B -q verify` on the changed modules; the converter with `all --check`. Pictures: 2-1 and 2-2 at
three places and several steps apart, before and after, wide and base.

## W3: rain and storms of the ancient town

Model: Opus. Effort: high (rendering, layers, the flash on the colours by line). Depends on: W2.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/test/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/theme/**`, `editor/src/test/java/com/b3dgs/lionheart/editor/theme/**`, `game/src/main/resources/worlds/**`, `docs/remake/themes.md`, `docs/editor.md`, `docs/pictures/ambience/**`.

Read `view.ambience.RainDrawing`, `RainField`, `Swell`, and what W1 and W2 wrote in `docs/remake/themes.md`.

- "Rain is in front of tile map, and depending on player Y seems to be behind tile map. Make it simple: always in front of tile
  map, so splash are always visible." Cause to confirm: 0.6 of the drops are behind the tiles, and the roof rule (no drop under a
  ground within 18 tiles upwards) removes the drops before the tiles in most of the town, so a hero low in the stage sees only
  the drops behind. One layer: every drop is before the tiles (between the tiles and the actors), falls to the first ground, slope
  or water under it and ends there in a splash that is seen. Decide what is dry: a closed hall of 3-3 only if it is told simply
  and never hides the rain of a street; write the choice in "To be defined".
- "Make rain random, with random duration (and variable intensity)." Showers: dry times and showers, each of a random length;
  inside a shower the strength changes, from a drizzle to a downpour; a shower comes and goes progressively.
- "Add also few thunderstorm with flashlight and thunder touching ground." In the heavy part of some showers, a few lightnings:
  a jagged bolt with a branch or two from the top of the picture down to a ground of the stage, seen for some steps, and a short
  flash of the sky, the layers and the tiles, by their colours by line (as the flash of the lantern, `Copper.setWritten`, or
  simpler). For the eyes of the player: a flash is short and never full white, at most three in any second, and rare. No sound
  here: the thunder belongs to the sound of the remake; write it in "To be defined".
- The colours of the drops, the splashes and the bolt by the rule "Copper".

Owns across systems: rain and the tiles (ground, slope, roof); rain and the water; the flash and the colours of the tiles, the
actors and the hero.

Acceptance: tests of the rain: no drop behind the tiles, every drop that meets a ground or the water ends in a splash drawn
before the tiles, dry times and showers from the seed with their bounds, strength inside its bounds, a bolt ends on a ground, the
flash inside its limits (length, strength, three in a second at most), the picture after a flash is the one without it.
`mvn -B -q verify` on the changed modules; the converter with `all --check`. Pictures: 3-1 with the hero low and high, 3-2, a hall
of 3-3, in a drizzle, a downpour and a dry time, a strip of a lightning, before and after, wide and base.

## W4: dust of the lava, sand and wind of the desert

Model: Opus. Effort: high (rendering, a new kind of the theme file). Depends on: W3.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/desert/**`, `convert/src/test/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/theme/**`, `editor/src/test/java/com/b3dgs/lionheart/editor/theme/**`, `game/src/main/resources/worlds/**`, `docs/remake/themes.md`, `docs/remake/desert.md`, `docs/editor.md`, `docs/pictures/ambience/**`.

Read `view.ambience.DustDrawing`, `ParticleDrawing`, `DriftField`, `WindDrawing`, `convert.desert.ThemeFiles`, and what W1 to W3
wrote in `docs/remake/themes.md`.

- "Lava (world-4): reduce dust density on high Y, and make density variable." The dust belongs to the lava: thick just over it,
  thinner with the height in the level, almost none at the top of the stage (the height in the level, y upwards, not the line on
  the screen; say from which line it is counted). And it changes: puffs that come and go in time and in place, with the gusts.
- "Desert: same dust effect as Lava (world-4), combined with windblown effect." The nine themes of the desert (`d-1`, `d-2`, `d-e`
  at dawn, day and dusk, written by `convert.desert.ThemeFiles`) get the dust of the lava in the colours of their sand, with the
  lines of wind of world 6 (`WindDrawing`): grains low over the ground carried aside, breaths of wind now and then. Decide how a
  theme names both (a kind that joins them is the simplest) and write it in the table of the kinds. By the rule "Copper" the
  three hours of the day have the right colours without a number of their own.

Owns across systems: dust and the water or the lava (its line); dust and the height in the level.

Acceptance: tests of the dust: fewer grains per square meter with the height, inside stated bounds at three heights, a density
that changes in time inside its bounds, the same from the same seed; the desert draws grains and lines of wind in its three
hours; `StageAmbienceTest` has `d-1` among the worlds with an ambience. `mvn -B -q verify` on the changed modules; the converter
with `all --check`. Pictures: 4-1 near the lava and high in the stage, `d-1` at dawn, day and dusk, `d-2`, before and after, wide
and base.

## W5: drops of Underworld

Model: Opus. Effort: high (rendering, a new kind of the theme file). Depends on: W4.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/underworld/**`, `convert/src/test/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/theme/**`, `editor/src/test/java/com/b3dgs/lionheart/editor/theme/**`, `game/src/main/resources/worlds/**`, `docs/remake/themes.md`, `docs/remake/underworld.md`, `docs/editor.md`, `docs/pictures/ambience/**`.

Read `view.ambience.RainField` (how a drop finds the ground), `convert.underworld.ThemeFiles`, `docs/remake/underworld.md` by its
headings, and what W1 to W4 wrote in `docs/remake/themes.md`.

- "Underworld: add nice water drops falling from ceil, randomly at variable size." A new kind for the themes of Underworld
  (`u-1`, `u-2`, `u-e` and their small versions): a drop of water forms under a ceiling of the tiles (a solid tile over air) at a
  random time and place in or near the view, swells there for a moment, falls faster and faster, and ends on the ground or on
  the water in a small splash of its size. Sizes from a point to a heavy drop, random; some places drip again and again, as a
  real ceiling does; rare enough to stay an ambience. In the colours of the water of the tileset of Underworld by the rule
  "Copper"; none under the surface of the water, none over an actor.

Owns across systems: drops and the tiles (ceiling, ground); drops and the water.

Acceptance: tests of the drops: each one starts under a ceiling and ends on a ground or the water under it, sizes and pauses
inside their bounds from the seed, none under the surface; `StageAmbienceTest` has `u-1` among the worlds with an ambience.
`mvn -B -q verify` on the changed modules; the converter with `all --check`. Pictures: `u-1` in a cave and over the water, `u-2`, a
strip of one drop from the ceiling to its splash, before and after, wide and base.

## D1: requirements, open points, proposal for world 8

Model: Sonnet. Effort: medium (documents on a decided state). Depends on: W5.
Files you may edit: `docs/requirements.md`, `docs/game.md`, `docs/architecture.md`, `docs/release-notes.md`, `docs/remake/README.md`, `docs/remake/launcher.md`, `docs/batches/**`, `game/src/main/resources/strings/**`, `website/**`.

- Requirements S8 and S10 say what the owner decided on 2026-12-26; the open points of `docs/game.md` on the ambience and on the
  dynamic effects are in the present state; `docs/architecture.md` names the kinds of `view.ambience` as they are.
- "Secret stage (world-8): what effect will best suit ? Make proposal." The proposal of the orchestrator goes to
  `docs/game.md`, "Waiting for the owner": nothing of it is built.
- The hint of the row "Ambience" of the launcher menu, in the six languages, if the kinds it names changed.
- `python3 -I scripts/check-docs.py` and `python3 -I scripts/check-website.py` pass. The last commit removes this file.

Acceptance: both checks end OK.

## W6: wisps of the secret stage

Model: Opus. Effort: high (rendering, a new kind of the theme file). Depends on: D1.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/theme/**`, `game/src/test/java/com/b3dgs/lionheart/scene/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/test/**`, `editor/src/main/java/com/b3dgs/lionheart/editor/theme/**`, `editor/src/test/java/com/b3dgs/lionheart/editor/theme/**`, `game/src/main/resources/worlds/**`, `docs/remake/themes.md`, `docs/editor.md`, `docs/pictures/ambience/**`.

Read what W1 to W5 wrote in `docs/remake/themes.md` (the ambience: "Colours of the ambience", the table of the kinds, "Drops" as the
last kind added), `view.ambience` (`TilePictures`, `DropDrawing`, `DropField` as the pattern of a kind made of few pictures).

- The owner, 2026-12-26, on the proposal of the orchestrator for the secret stage: "build the wisps for world 8". The proposal:
  two to four small lights at once in the wide view, sometimes none, each born at a random place between the trees or over the
  water, wandering on a slow curve, pulsing in 2 to 4 s and fading after 6 to 15 s; drawn between the tiles and the actors in the
  pale blue of the roots and the green of the plants, through the colours by line of the tiles as the other kinds. The stage is
  dark and still, so a few lights are seen without hiding anything, and they suit a hidden, haunted garden.
- A new kind for the theme of 8-1 (`convert.theme.Ambience`, world 8): a wisp is a small core in the lightest register of its
  tone with a soft halo around it (opacity per pixel), some blue and some green, chosen in the tileset of 8-1. It comes and goes
  by its opacity, slowly; its pulse is slow (no blink); it wanders in the air, not inside a wall, and stays over the surface of
  the water. Say what `density` means for it.

Owns across systems: wisps and the tiles (air, wall); wisps and the water.

Acceptance: tests of the wisps: the number at once and the lives inside their bounds from the seed, a place between two steps
differs by less than a pixel, the pulse and the fades inside their bounds, none under the surface, colours of the registers on
the lines of the tiles; `StageAmbienceTest` has `8-1` among the worlds with an ambience. `mvn -B -q verify` on the changed modules;
the converter with `all --check`. Pictures: 8-1 at its start, over its water and high in the stage, a strip of one wisp from its
birth to its end, before and after, wide and base; one for the owner in `docs/pictures/ambience/`.

## W7: gradation of the tiles of Underworld

Model: Opus. Effort: high (a design choice, the colours by line of a world). Depends on: W6.
Files you may edit: `convert/src/main/java/com/b3dgs/lionheart/convert/underworld/**`, `convert/src/test/**`, `game/src/main/resources/worlds/underworld/**`, `game/src/main/java/com/b3dgs/lionheart/theme/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/**`, `docs/remake/underworld.md`, `docs/remake/themes.md`, `docs/pictures/underworld/**`, `docs/pictures/ambience/**`.

Read `docs/remake/underworld.md` ("Colours", "Tests", "To be defined"), copper.md "Copper list" and "Colours: `ShowColors`" and
colors.md (the gradation: "the colours change one after the other, not all on the same line") by their lines of
`docs/reference/INDEX.tsv`, the member `gradation` of `worlds/world-1/theme/1-1.json` as the example to follow (`foreground`: the
registers 1 to 6 of the tiles, each with its list of colours by line of the level, the lists one line apart, small steps of 12
bits, the hue wandering along the height of the stage), `theme.ThemeParts` and `theme.ThemeList` (how the lists are read),
`convert.underworld.ThemeFiles`.

- The owner, 2026-12-26: "generate a nice copper bar for Underworld (as i don't have one)", then: "by copper bar for Underworld
  I mean add a gradation of the tile colours for Underworld (as Swamp)", "but using adapted color for this theme". The way of
  the swamp, never its tones: every colour of the lists comes from the palette of Underworld and from what each stage shows.
  The six themes of Underworld have no `gradation`: the
  tiles have the same colours at every height. Generate one for each stage (`u-1`, `u-2`, `u-e`, and the small versions with
  their own heights): the member `gradation.foreground`, as the swamp has it, written by the converter from a few key colours (a
  small generator beside `ThemeFiles`). The sky stays black.
- Design it from the pictures and the tilesets of the stages: which registers of the 32 the tiles of each stage use most (the
  plants and the webs of `u-1`, the rock of `u-2`, the room of the boss), which ones the actors share (on the Amiga an object
  drawn with a graded register is graded with the tiles: right, as long as it stays readable), which ones must not move (the
  register of the hit flash, `flash` 22; say what happens to the registers of the drops). Grade the main tones of the tiles
  along the height of the stage as the swamp does: one change on one line (the lists are one line apart, the limit of the Amiga:
  one colour change per line), steps of one on a component, the hue wandering slowly (for instance colder at the top, a green
  glow down by the water whose waves are `486`, `063`, `053`, warmer in the rock), each register near its colour of the palette
  so that the stage stays the one the artist drew. Under the surface the fade of the water applies after, as everywhere.
- The lists follow the level on y as `.FOR` does (`fakeY + 32 + L`): check with the view at the top, the middle and the bottom
  that a tile keeps its colours while the camera moves. If the lists cannot hold a register of Underworld (its palette has 32),
  extend the reading in `theme` or `view`, with its test; else change nothing there.
- The pictures of `docs/pictures/underworld/` are written again with the command of their README; the tests of the game that
  hold a picture or a count of colours of Underworld follow, with the reason in their Javadoc.

Owns across systems: gradation of Underworld and its water; gradation and the actors that share a register; gradation and the
drops.

Acceptance: a test of the generator (the lists of each stage: colours of 12 bits, steps of one on a component, one change per
line over all the lists, each colour within a stated distance of its colour of the palette, the registers kept untouched), a test
that a tile has the same colours on its lines at three heights of the camera and that two heights of the stage differ; the tests
of the themes and of the pictures of Underworld pass; `mvn -B -q verify` on the changed modules; the converter with `all
--check`. Pictures: each stage at three heights, before and after, wide, base and the view of the original; an enlarged strip of
the same tile at the top and at the bottom of a stage.

## D2: documents after W6 and W7

Model: Haiku. Effort: low (rows on a decided state). Depends on: W7.
Files you may edit: `docs/requirements.md`, `docs/game.md`, `docs/architecture.md`, `docs/release-notes.md`, `docs/remake/README.md`, `docs/batches/**`, `website/**`.

- Requirement S10 and the open point of the ambience name the wisps of world 8; the kinds of `view.ambience` in
  `docs/architecture.md`; the release notes and the website name the wisps and the gradation of the tiles of Underworld where they list what the
  remake adds. Done by the orchestrator while joining. The last commit removes this file.

Acceptance: `python3 -I scripts/check-docs.py` and `python3 -I scripts/check-website.py` end OK.
