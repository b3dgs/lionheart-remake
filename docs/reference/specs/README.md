# Behaviour specs

What the game does, for a port written without reading the assembly. One document per subsystem. The reference is the shipped
binary: where `sources/lion.s` differs (asm/binary/), the spec gives the behaviour of the binary and says so.

## Documents

| Document | Subject | Parts of `asm/split/` |
|---|---|---|
| [game-loop.md](game-loop.md) | Order of a frame, timers, pause, stages, checkpoints, death, credits, difficulty | 020, 080, 090, 140, 150, 500 |
| [hero.md](hero.md) | States, joystick, moves, jump, fall, ropes, edges, ride, flight | 350, part of 360, 420, 510 |
| [hero-fight.md](hero-fight.md) | Attacks, sword levels, hit strength, damage, invincibility, death | 110, part of 360 |
| [objects.md](objects.md) | Object engine: life cycle, animation, draw order, hits, sprite chains | 030, 160, 230, 320, 330, 340 |
| [collisions.md](collisions.md) | Ground, slopes, walls, ceilings, ropes, hero against objects | 370 |
| [objects-common.md](objects-common.md) | Platforms, pickups, generators, explosions, Jabberwalky, moon bug, Godzilla | 170 to 210 |
| [objects-swamp-tower.md](objects-swamp-tower.md) | Enemies and hazards of the swamp, caves, spiders, tower, fire | 220, 225, 240, 260 |
| [objects-castle-flight.md](objects-castle-flight.md) | Ship, castle, metal dragon, ride and flight | 280, 300, 310 |
| [bosses.md](bosses.md) | Boss stages and bosses 1, 4 and 7 | 100, 250, 270, 290 |
| [camera-display.md](camera-display.md) | Camera, scrolling, layers, colours, water, earthquake | 120, 130, 380 to 430, 470 |
| [audio.md](audio.md) | Music player, sound effects, priorities, timing | 440, 450, recovered player |
| [hud-text.md](hud-text.md) | Panel, fades, loading pictures, text | 050, 070, 460, 480 |
| [cinematics.md](cinematics.md) | Intro and extro, frame by frame | 040, `asm/programs/` |
| [menu.md](menu.md) | Options, continue, sound test | 040, `asm/programs/x_x_opt.s` |

The data that feeds these rules is described in [formats/](../formats/README.md).

## Rules of writing

1. Own structure and words. No assembly, no quoted line or comment of the source. Names of labels and variables are allowed, with a
   citation: a line of `sources/lion.s`, or an address of a program or a recovered file.
2. A spec stands alone: every constant and small table it needs is written in it, in decimal unless the value is a mask. Level data,
   graphics and music are referred to by file and field, never copied.
3. Only what is established. What is not goes in the section "Not established", with what would settle it.
4. The specs may go to the public repository, as they hold no assembly (O3, O14).

## Structure of a document

| Section | Content |
|---|---|
| Scope | What is covered, where the rest is |
| State | Variables: name, size, sign, unit, initial value, when it is reset |
| Constants and tables | Values with their citation |
| Each frame | Numbered steps, in the order of the code |
| Events | What happens on a hit, a death, a pickup, a change of state |
| Edge cases | Seen in the code: order, overflow, bugs of the original that can be noticed. A bug is described as it is, not repaired |
| Hardware | What depends on the machine, and a portable equivalent |
| Display between steps | Which values can be drawn between two steps, which events must not (DEVIATIONS.md) |
| Not established | Open points |

## Conventions

- **Frame**: one pass of the main loop, 1/50 second. In world 6, 1/25 second.
- **Step**: one run of the hero and of the objects. One per frame, two per frame in world 6 (404-420), so always 1/50 second.
- **Word**: 16 bits, signed unless stated. **Long**: 32 bits. **16.16**: a long whose high word is the whole part.
- Additions and subtractions wrap around at the size of the variable.
- `>>` on a signed value is an arithmetic shift: it rounds down, so -1 >> 1 is -1. A logical shift is named as such.
- `/` is the division of the 68000: it rounds towards 0. The remainder has the sign of the dividend.
- `x mod n` is never negative, and is used where the code masks with n - 1.
- x grows to the right, y downwards, in pixels of the map. A tile is 16 x 16.
- "Random" is the generator of the game ([game-loop.md](game-loop.md)): it reads the beam position and a clock, so its values cannot be
  replayed from a seed.
