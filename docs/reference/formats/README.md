# File formats

| File | Document | Decoded in `original/` |
|---|---|---|
| Any, packed | imp.md | `decoded/unpacked/` |
| `Game` | game-executable.md | `decoded/game/` |
| `.MAC`, stage script | [stage.md](stage.md) | `stages.tsv` |
| `.MAP`, `.HMA` | [map.md](map.md): tiles, collisions | `maps/` |
| `.MOB` | [mob.md](mob.md) | `tiles/` |
| `.GEG`, `.HGE` | [geg.md](geg.md) | `entities.tsv` |
| `.NMY` | [nmy.md](nmy.md) | `enemies.tsv`, `animations.tsv` |
| `.OBJ` | [obj.md](obj.md) | `objects/`, `objects.tsv` |
| `.SKY`, `.BCK`, `.FOR`, `.COL` | [colors.md](colors.md) | `colors/` |
| `.PLF` | [plf.md](plf.md) | `backgrounds/` |
| `.PIC`, fonts, panel, small graphics | [pictures.md](pictures.md) | `pictures/`, `sprites/` |
| Hero, sword trails | [hero.md](hero.md) | `hero/` |
| `.MUS`, effects | [mus.md](mus.md) | `sounds/` |
| `.INT`, `.EXT`, `.OPT` | asm/programs | `programs/` |

[copper.md](copper.md) explains how colour lists, parallax and water reach the screen, line by line.
`original/screens/` applies it to the start of 12 stages.

remake.md compares all this with the resources of the remake.

`java tools/Decode.java build` writes everything, `verify` decodes again and compares. The decoder stops on a byte it
cannot explain, so a file that decodes is understood to its end.
