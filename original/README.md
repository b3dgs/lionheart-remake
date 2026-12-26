# Material of the original game

Decoded from the Amiga game. Never edited: the converters read it, the game never does. The fields are explained in [formats/](../docs/reference/formats/README.md).

| Place | Content |
|---|---|
| `levels/` | Tiles and ground of each stage, `.HMA` for the hard version. 1_1 is the version of 1993, before a later test changed it. `7_e` is the map of 7_2 |
| `stages.tsv`, `entities.tsv`, `enemies.tsv`, `objects.tsv`, `animations.tsv` | Stages, placed objects, types of each world, pictures and animations |
| `tiles/`, `objects/`, `hero/`, `sprites/`, `pictures/` | Pictures. `objects/5_x` has the colours of the airship, `objects/5_x-as-5_1` those of the ride, same for `2_x`: `object-colors.tsv` and `docs/reference/formats/obj.md` |
| `backgrounds/`, `colors/`, `tables/` | Parallax layers, colour lists line by line, tables of the 2.5D ground |
| `screens/` | First screen of 12 stages, built line by line from all this. Good to check a theme. None for 5_1, 7_2, 1_e, 5_e and 6_e: see `screenshots/stage10_start.png`, `stage13_start.png` and `frames/stage5_boss_00400.png`, `stage10_boss_00060.png`, `stage11_boss_00400.png` |
| `programs/` | Pictures and texts of the intro, the extro and the menu |
| `sounds/` | Sound effects as `.wav`, `songs.tsv` and tables of the instruments |
| `music/` | Sonic Arranger modules, and their replay program `replay.bin` |
| `music/underworld.*` | **Not original**: new module for Underworld, and its score as text |
| `music/desert.*` | **Not original**: new module for the Desert, and its score as text |
| `desert/` | **Not original**: the Desert, a new world drawn for the remake. Tiles, pieces, two stages and the place of the boss, three themes, layers, monsters, boss, loading picture: [desert/README.md](desert/README.md), [desert/BOSS.md](desert/BOSS.md). `Desert.java` is the program that drew it, in another repository where it is `tools/Desert.java`: kept as the reference of the rules, not built here. The two videos that the documents name are not here. Batches G37 to G39 |
| `screenshots/`, `frames/` | Pictures of an emulator, PAL screen with borders: 720 x 568 for the screenshots |
| `timelines/` | Measured times of the intro and the extro |
| `unused/` | What the game never shows. Elements of the options screen that the game never shows, given by the owner (2026-12-21): a corner, a crown, a side ornament and a small logo (`options.png`), and a larger frame assembled from them (`options_test.png`). Nothing uses them: the frame of the launcher menu comes from `programs/x_3_ext/hall.png`. Also `score.bmp`, the picture of the panel of the original as the owner gave it (2026-12-26, 320 x 256, 16 colours), never edited: its four swords and their levels, which the game never shows, are cut for the sword of the panel of the remake |

`replay.bin`: 6,530 bytes, taken from a music file of the old remake. It starts with the seven jumps that `SonicArrangerDecoder` asks for.
Not played yet with the decoder of LionEngine 11: batch G03 does it.
