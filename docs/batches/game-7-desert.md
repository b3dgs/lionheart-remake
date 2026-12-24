# G37 to G39: the Desert

A new world, drawn and composed for the remake (requirement W5): two stages, the place of its boss, three themes over one set of pictures,
quicksand, four monsters, a giant of bones, its own music. Everything is in `original/desert/` and `original/music/desert.*`. Nothing of it
comes from the original game nor from the old remake, and nothing of it was played: every rule is a proposal.

One session, the three batches in this order.

| Batch | Subject | Model, effort | Waits for | Can run with |
|---|---|---|---|---|
| G37 | The world: spec, converter, tiles, stages, themes, quicksand, music, story set | Opus, high | | G31 |
| G38 | The four monsters | Opus, high | G37 | G31 |
| G39 | The boss | Opus, high | G37 | G31 |

## What to read

| For | Read |
|---|---|
| Pictures, lists of colours, layers, quicksand, tiles, rules of a stage, monsters, objects | [original/desert/README.md](../../original/desert/README.md), 271 lines: the section you need |
| Boss | [original/desert/BOSS.md](../../original/desert/BOSS.md), 183 lines |
| The rule of the fight as code | `original/desert/Desert.java`: `class Fight`, lines 4310 to 4500, and `rehearsed` and `strikes`, lines 3340 to 3366. Nothing else of this file: it is the program that drew the folder in another repository. It is not built here and not ported |
| How a world of the remake alone is made | `docs/remake/underworld.md`: "Scope", "Files", "Story set", "Tests"; its converter `convert.underworld` |

Rules for the three batches:

- `original/desert/` is never edited. A number that does not work in the play is changed in the data of the game and written in
  `docs/remake/desert.md` with its reason.
- No class of another world changes (W1, W5). What the game lacks for this world is an optional member of a data file, as `tide` and
  `ending` for Underworld.
- No name of this world in the code (G1): a type says what it does.
- The two videos that the documents name, `preview.mp4` and `boss.mp4`, are not in the repository.

## Questions for the owner

One round, at the start of the session. Without an answer the default is taken and written in `docs/remake/desert.md`, "Decisions".

| Question | Default |
|---|---|
| Theme of each stage | `d-1` dawn, `d-2` day, `d-e` dusk: one day of walk |
| Sword of the hero at the start of the story set | 3, the one he has before the lava (BOSS.md, "Decided by the owner") |
| Licence of the pictures and of the music | The one of the code of the remake; `original/provenance.json` says "to be confirmed" |
| Place in the launcher | A story set of its own, after Underworld |

## G37: the world

Model: Opus. Effort: high (a new converter, layers of another period, nine themes). Depends on: nothing.
Files you may edit: `convert/**`, `game/src/main/java/**` (an optional member only), `game/src/test/**`, `game/src/main/resources/worlds/desert/**`, `game/src/main/resources/stories/**`, `game/src/main/resources/music/**`, `game/src/main/resources/gallery/**`, `game/src/main/resources/strings/**`, `game/src/main/resources/playtests/**`, `docs/remake/**`, `docs/architecture.md`, `docs/game.md`, `docs/pictures/desert/**`.

- First the spec, `docs/remake/desert.md`, built as `underworld.md`: scope, stages, files and what each becomes, themes, quicksand, actors,
  boss, music, story set, tests, to be defined, decisions. It points to the two documents of `original/desert/` for the pictures and holds
  every number that the remake chooses. Its row in `docs/remake/README.md`.
- Converter `desert` (`convert.desert`): reads `original/desert/`, writes `worlds/desert/`, the same bytes at each run, its list in `gallery/`.

| In `original/desert/` | Becomes |
|---|---|
| `tiles.png`, `tiles.tsv` | `tilesets/desert.png` and `.json`: 1,186 tiles of 16 x 16, 20 per row, the tile 0 empty. Collision of a tile from its column `ground`: the ground byte of a `.MAP`, read as for the worlds of the original; a third digit `4` is "damaging" |
| `stage-1.tsv`, `stage-2.tsv`, `stage-boss.tsv` | Tile layer of `levels/d-1`, `d-2` and `d-e`: 112 x 20, 128 x 28 and 36 x 16 cells |
| `stage-*-ground.tsv` | Nothing: the test compares the collision of each cell with it. The walls of the first and of the last column, `04` and `08`, are the only cells that differ from their tile |
| `stage-*-objects.tsv` | Entry, checkpoints and exits of `level.json`, `placement.json` (README, "Objects of the stages") |
| `pieces.tsv`, `catalogue.tsv` | Blocks of the editor and the pairs of tiles of its brush, so that a new stage of this world is drawn there (README, "Building a stage") |
| `dusk/`, `day/`, `dawn/`: `lists.tsv`, `sky.tsv`, `theme.tsv`; `layers/*.png` | `theme/<stage>-<theme>.json` and its pictures: nine files, a list `FOR` per stage and theme. `stage.json` names one, the editor can name another |
| `loading.png` | `theme/loading.png`, 320 x 169 with the frame of the six worlds of the original: copied as it is |
| `monsters/`, `boss/` | `sprites/`: G38, G39 |
| `pieces/*.png`, `catalogue.png`, `themes.png`, `<theme>/*.png`, `boss/moves.png` | Nothing: pictures to look at and to compare with |

- Themes (README, "Three themes, one set of pictures" and "Layers"): layers that repeat every 256 pixels in pictures of 768; clouds in six
  bands with the speeds of world 1; far and near mountains as world 4; the plain of 128 lines that slides line by line as the marsh;
  sun or moon as the moon of world 1 with the distances of `theme.tsv`; `BCK` and `SKY` 32 entries longer than in world 1.
- Quicksand (README, "Quicksand"): the water of a theme with the values of world 4: line, rise and fall, fade `7233`, waves. The hero who
  sinks dies, effect 9. The bubbles are an extra, done last.
- Music: `original/music/desert.mus`, song 0, 108.5 s, loops from its start, no sound effect in it. Through the same converter and player
  as `underworld.mus`: it comes from the same compiler and has the same table of 32 bytes. `rules.music` of `d-1` and `d-2`, the song goes
  on between them. If it cannot be played: the music of the secret stage, and tell the owner.
- Story set `desert`, after `underworld` in `stories.json`: `d-1`, `d-2`, `d-e`, the four difficulties, `"ending": false`, the cheat keys F1
  to F3, its save. Title of the set and of the world in the six languages. `rules.world`: the next free number.
- Provenance of every file written, in the `provenance.json` of its folder as for Underworld: author and licence of the entries of
  `original/provenance.json` for `original/desert/**` and for `original/music/desert.mus`.

Owns across systems: the hero in the quicksand (death, sound, colours under the surface); the hero on the thorns (tiles `thorn`); the song
that goes on from `d-1` to `d-2`.

Acceptance: `convert.desert.DesertConverterTest`: each stage against its `-ground.tsv`, each tile against `tiles.tsv`, for each of the nine
themes the sky and the tiles of one column of a frame against the lists, line by line; same bytes. A test of the three stages as
`scene.UnderworldStageTest`: load, objects by kind, exits, story set, frames in the three themes. Playtests of `d-1` and `d-2` from the start
to the exit, with what they expect. `StageChecks` and `ReachCheck` of the three stages: a place that cannot be passed is changed with the
rules of "Building a stage" and named in the report. The diff touches no class of another world. Frames of the start of `d-1` in the three
themes and each display mode in `docs/pictures/desert/`, next to `original/desert/<theme>/preview.png`.

## G38: the monsters

Model: Opus. Effort: high (behaviours to choose, nothing played). Depends on: G37.
Files you may edit: `game/src/main/java/**` (package `actor`), `game/src/test/**`, `game/src/main/resources/worlds/desert/**`, `game/src/main/resources/playtests/**`, `convert/**`, `docs/remake/desert.md`, `docs/architecture.md`.

- Pictures: `original/desert/monsters/<monster>-<animation>.png`, one strip per animation, looking left. Sizes, line of the feet, pictures
  and steps per picture: README, "Monsters". They have the 7 colours of the tiles and take the colours of their line, as the monsters of world 1.
- Places and walks: `stage-*-objects.tsv`.
- For each monster an existing type with its own type file when its rule fits, a new type after 104 only for a new behaviour. Proposals
  of the README: the scorpion walks between `from` and `to` and strikes with its tail when the hero is in front, the hit on the picture 4
  of `strike`; the worm is hidden in the sand, rises when the hero comes near, sways, goes back with `rise` reversed; the scarab is small
  and quick, one hit; the vulture flies in waves around its line and dives.
- Numbers nobody chose (speeds, distances, hit points, damage, score): those of the nearest monster of world 1, each one in `desert.md`
  with "(default)".
- No picture of a hurt nor of a dead monster: the flash and the explosions of the game. Sounds: effects of the common set only.

Owns across systems: the hero hit by each monster, each monster hit by each stroke; a monster never leaves its walk for the thorns or the
quicksand.

Acceptance: a test per rule of each type. The playtests of `d-1` and `d-2` meet each kind at least once: a hit given, a hit taken.

## G39: the boss

Model: Opus. Effort: high (9 moves, 14 parts, a fight to balance). Depends on: G37.
Files you may edit: `game/src/main/java/**` (package `actor.boss`), `game/src/test/**`, `game/src/main/resources/worlds/desert/**`, `game/src/main/resources/playtests/**`, `convert/**`, `docs/remake/desert.md`, `docs/architecture.md`.

- BOSS.md is the spec: the parts and their order, `boss/parts.tsv`, `boss/animations.tsv` (picture and place of each part at each frame of
  each move; looking right is the mirror), "Numbers", "Each frame", "Boxes", "The place", "Music and sounds".
- Start from the boss of world 4 (`actor.boss.segmented`): a head with the hit points, parts created with it, the rise cut at the ground
  line, the flash of 21, the death of the parts. New here: the fall to pieces at each third, the next attack chosen by the distance, the
  ends of the walk, the thrown bone, which flies as an egg of the boss of world 1, and a skull too high for a stroke from the ground.
- Hit points: 360 with the sword 3. With another sword at the start of the set, 120 per level of the sword, the falls at two thirds and
  one third.
- `d-e`: music `1-e` song 0, victory with its song 2 and 200 steps of celebration, then the end of the story set. Sounds: the table of
  BOSS.md, only effects of the module `1-e` and of the common set. The quake of the slam is 16, as the landing of the statue of the last stage.

Owns across systems: each stroke of the hero against the skull, standing and bent (table of BOSS.md, "Which kind of boss"); the hero hurt
by the skull, the hands, the feet and the bones; hero and boss at the two pits; the effects in the module of the boss music.

Acceptance: a test of each row of "Each frame", of the boxes, of the strokes that reach the skull and of those that do not. The feet of the
boss stay between 98 and 478 during 20,000 steps in each third, with a hero who runs anywhere. The fight of reference: boss at 400, hero at
150 and moved by `rehearsed`, a stroke of strength 60 when `strikes` says so; the 300 steps of its death end after 1,672 steps. A playtest
of `d-e` that beats the boss. Frames of each move next to `original/desert/boss/moves.png`.

## What the owner judges

**You play** the three stages, each in the three themes, and the fight. Never heard nor played before this session: the music of the
stages, the sounds of the boss, the speeds and the hits of the monsters, the hit points and the boxes of the boss.
