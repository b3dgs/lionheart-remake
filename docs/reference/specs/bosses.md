# Bosses

## Scope

- The switch to a boss stage: first boss at the end of 1_3, metal dragon, airship (3541-4127).
- Boss 1, the flying creature of 1_3, with its trunk, eggs, chicks, flutterer, platform and explosions (15139-16387).
- Boss 4, the lava creature of 4_1 (17028-17502).
- Boss 7, the last fight in 7_2: flyer, statue, demon, posts, shots, platforms, balls (19549-21307).

Elsewhere: object engine, hits, animation and sprite chains in [objects.md](objects.md); hit strength and hero damage in
[hero-fight.md](hero-fight.md); the objects of the dragon and airship fights in
[objects-castle-flight.md](objects-castle-flight.md); explosions and the homing shot in [objects-common.md](objects-common.md);
earthquake, lava line and colours in [camera-display.md](camera-display.md); restart and stage change in
[game-loop.md](game-loop.md).

Numbers alone in brackets are lines of `sources/lion.s`. The text gives the behaviour of the binary. It differs from the source in
three places, all in boss 1 (asm/binary/).

## State

### Shared

| Variable | Size | Meaning | Set |
|---|---|---|---|
| `monster` | byte flag | Boss stage asked for or running | By the restart point with parameter 7777 (9396-9413); cleared when a stage is loaded (3346) |
| `monster_init` | byte flag | The switch has been done | 3512; cleared when a stage is loaded (3345) |
| `enemyHitPoints` | word | Hit points kept when the hero dies, for bosses 1 and 4. Negative means "none kept" | -1 when a stage is loaded (3349) |
| `vulcanoMonster` | byte flag | Boss 4 display and music are on | 9364, 17086; cleared at load (3348) |
| `which_monster`, `curr_monster` | words | Wanted and shown pose of the body of boss 1: 0 flying, 1 trunk, 2 lying. -1 forces a redraw | 3851-3852 |
| `monsterOffX`, `monsterOffY` | words | Move of boss 1 in this frame, in pixels, **subtracted** from its position | Cleared each frame (15283) |
| `cageLeft`, `cageRight` | words | Limits of the hero's x | 0 and 32767 at load (3357-3358) |
| `happyRequest`, `loadAfterHappy` | words | End of stage: wait, and stage to load (1-based; -1 is the extro) | By the death of a boss |
| `old_random` | word | Seed of the repeatable generator | 17 in the program (20359), 37 at each ball phase (19900) |
| `boss7_state` | word | Step of the last fight | -1 when boss 7 is created (19639) |

An object moves by subtracting a 16.16 vector from its position (13165-13175). This document gives moves as seen: right and down
positive.

### Boss 1, fields of the object

| Field | Meaning | Start |
|---|---|---|
| hit points | `enemyHitPoints` if it is 0 or more, else 59 (15193-15196) | |
| phase | attack x 8 + step (15312-15315) | 0 |
| hover target x, y; hover x, y; last drawn hover x, y | Small random sway | 0 |
| dest y, speed, distance x | Goal of the normal movement. Speed 0 stops it | speed 0, distance 0 |
| delay, flight speed, eggs left, hits | Counters, see the attacks | |
| flag 0 | The hero stood on it during the lift | 0 |
| flag 1 | The current earthquake comes from a hit: flash | 0 |
| flag 2 | A trunk segment was hit | 0 |

### Boss 4

| Field | Meaning | Start |
|---|---|---|
| hit points | `enemyHitPoints` if it is 0 or more, else 400 (17067-17070) | |
| mode | 4 rise, 0 stand, 1 walk, 2 jump, 3 hurt, 5 die | 4 |
| delay | Frames left in the mode | 200, not used by the rise |
| jumps left | 6 to 0 | 0 |
| jump counter | Frames since the jump began | |
| height, vertical speed | 1/16 pixel, height positive upwards | -124 x 16, 0 |
| flag 0 | Next attack: 0 walk, 1 jump | 0 |

### Boss 7

| Field | Meaning | Start |
|---|---|---|
| hit points | 269 (19629). `enemyHitPoints` is not used | |
| flag 0 | First part of a step done | 0 |
| flag 1 | Animation at full rate, else one step each 4 frames (19669-19674) | 0 |
| flag 2 | Gravity on | 0 |
| flag 3 | Next attack: 0 platforms, 1 balls (bit changed at each use) | 0 |
| flag 4 | Walks to the left | 0 |
| y offset, vertical speed | 1/64 pixel, offset negative upwards | 0, 0 |
| lava counter | How far the lava rose, 0 to 116 | 0 |
| walk counter | Bit 1 gives the direction | 0 |
| sway | 0 to 31 | 0 |

## Constants and tables

Earthquake: a counter set to 16, lowered by 1 each frame ([camera-display.md](camera-display.md), 30595-30612).

`get_random` (20353-20359): p = seed x 53527, unsigned, 32 bits; seed = low 16 bits of p; result = (p >> 8, logical) and 32767.

`get_rvector` (17800-17834), aim at a point: d = whole square root of dx² + dy²; each component = ((delta x speed x 16) / d) / 256
pixels per frame. Speed is in 1/16 pixel per frame. It also gives d. It divides by d without a test: a distance of 0 stops the
program.

Sway table, one value for 4 frames, 32 frames in all (20061, 20708): 0, 1, 2, 1, 0, -1, -2, -1, added to the drawn y.

An animation of N pictures ends, or comes back to its first picture, N steps after it was chosen: choosing shows picture 1 (658),
and the first step shows picture 2.

### Colours of boss 1

Eight words go to colours 0 to 7, every frame (15244-15258). Index = 2 - (hit points / 20), division rounded towards 0.

| Hit points | Index | Colours 0 to 7 |
|---|---|---|
| 40 to 59 | 0 | 000 DCC C98 976 756 535 414 000 |
| 20 to 39 | 1 | 000 EB9 F85 B64 954 733 512 000 |
| -19 to 19 | 2 | 000 FC0 F80 F50 C32 922 613 300 |
| -20 to -39 | 3 | 000 FFF EFC CEA CCA BBA AAA 888 (the flash palette) |

Below -39 the game reads what follows its tables: four records of 26 bytes, the templates of the objects that the boss creates
(15929-15956). They are 0 in the file, except a flag word (2000 in hexadecimal) in the last three, and the game fills them. Only
the low 12 bits of a word are a colour.

| Hit points | Index | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 |
|---|---|---|---|---|---|---|---|---|---|
| -40 to -59 | 4 | 0 | 0 | P9 high | P9 low | trunk x | trunk y | 0 | 0 |
| -60 to -79 | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | P0 high |
| -80 to -99 | 6 | P0 low | egg x | egg y | 0 | 0 | 0 | 0 | 0 |
| -100 to -119 | 7 | 0 | 0 | 0 | 0 | P4 high | P4 low | flutterer x | flutterer y |
| -120 to -139 | 8 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| -140 to -159 | 9 | 0 | P7 high | P7 low | explosion x | explosion y | 0 | 0 | 0 |
| -160 to -179 | 10 | 0 | 0 | 0 | 0 | 43C | 002 | EB9 | high word of a code address |

- trunk x, y = boss x + 47, boss y + 128 when the **last** of the five segments was created (15893-15898).
- egg x, y = boss x + 120, boss y at the last egg (15448-15451). flutterer x, y = boss x - 30, boss y at the last one
  (15577-15580).
- explosion x, y = the last explosion, with its random shift, which is added inside the record (15703-15707, 16355, 16364).
- P0, P4, P7, P9 = memory address of the description of enemies 0, 4, 7 and 9 of set 1_e, written at each creation (6731-6736).
- The values stay from one fight to the next, until the program is loaded again: nothing clears them.
- Colour 0 is then replaced line by line by the sky list ([camera-display.md](camera-display.md)).
- These eight colours are not those of the boss alone. Its eggs, chicks, flutterers and explosions are pictures of 3 bitplanes
  (`original/objects.tsv`, 1_e) drawn in the same colours, so they change with the hit points of the boss, bands of
  memory words included. Seen in `media/videos/play/1_e.mp4`: a chick is pink like the boss at frame 1000, chicks are blue-green
  at 1750. The ground picture keeps its own colours during the whole fight (frames 300, 1000).

The bytes were read in the unpacked game (`decoded/game/Game`, table at 0xAF26, records from 0xAF66).

**Portable rule.** Keep the four records as variables, 0 at the start of the program, and fill x and y as above (value and FFF).
Replace the pointer words by constants. They depend on the memory of the machine, so no value is "the" right one: 0 for all is the
neutral choice. An address below 16 MB has a high word of 0000 to 00FF, so the colour of a high word never has red.

### Colours of boss 7

Sixteen colours, written at three moments only (19794-19797, 19830, 19703). Colours 0 to 6 are always 000 DDC 8A9 665 543 433 222
(19569-19581).

| Palette | 7 | 8 | 9 | 10 | 11 | 12 | 13 | 14 | 15 | Used |
|---|---|---|---|---|---|---|---|---|---|---|
| 0 | 669 | 447 | 335 | E42 | 300 | 572 | 252 | 821 | 000 | When the statue appears |
| 1 | 880 | 861 | 640 | 420 | 300 | 572 | 252 | 821 | 000 | Demon at the front; after a hit, 217 to 268 points |
| 2 | 980 | A60 | 840 | 520 | 400 | 572 | 252 | 811 | 000 | 164 to 216 |
| 3 | B80 | B50 | 940 | 720 | 400 | 572 | 252 | 811 | 000 | 111 to 163 |
| 4 | C80 | C40 | A30 | 810 | 400 | 572 | 252 | 811 | 000 | 58 to 110 |
| 5 | F80 | F30 | C00 | 900 | 400 | 572 | 252 | 811 | 000 | 5 to 57 |

Palette after a hit = (269 - hit points) / 53 + 1 (19697-19703). See "Edge cases" for 1 to 4 points.

### Horizontal speeds of the 17 balls of boss 7

Always the same series, because the seed is set to 37 before each ball phase (19900) and nothing else uses `get_random` in 7_2. In
1/256 pixel per frame, right positive:

-145, 398, 524, 179, -579, 309, 0, 263, -259, -522, 0, -434, 345, -525, -340, 322, -468

Rule (21256-21273): r = `get_random`. If r mod 16 is 0 the speed is 0. Else v = r mod 1025 - 512, then 96 is added if v >= 0 and
taken away if v < 0. The ball goes left for a positive v.

## Each frame

Bosses are objects: their routine runs in the object pass, before the hero moves and before collisions. So:

- a sword hit found in frame n is seen by the boss in frame n + 1 (28401), and forgotten at the end of that frame (28243);
- positions of the hero used by a boss are those of the end of the frame before;
- an object created by a boss moves from the next frame, and is drawn and can be hit only when its creation counter, -2, reaches 0
  (6828, 13135-13136, 28385).

### Start of the fight of boss 1

1. The restart point at 9328, 1056 of 1_3 has the parameter 7777 (`original/entities.tsv`). When the hero touches it and
   both screen buffers show the same map line, it stores the restart position: screen x 9178, y 906 (9290-9359). If the hero is in
   the air, it stops there and tries again the next frame (9410-9411). Else it sets `monster` and disappears.
2. At the start of the next frame the switch runs once (3493-3512), with the world giving the routine: 1 swamp, 5 airship, 6 metal
   dragon.
3. Swamp switch (3789-3867), during which the game loads files and does not run:
   - the map cells x 572 to 609, y 70 to 74, are copied to a separate picture of 38 x 5 tiles that hides the ground of the new
     map. This picture is made and shown first (3805, 3824-3827), before the files are read (3836): during the load the screen
     keeps its last picture, hero included, with the ground picture already on it. Seen in `media/videos/play/1_3.mp4`, frames
     12425 to 12465. A port without a loading time shows it together with the new stage;
   - `cageLeft` = 9152, `cageRight` = (map width - 2) x 16 = 9728, left scroll limit 9136, ground line 1120, top of the picture
     1103;
   - water effect off (3825), music stopped, the set 1_e and its music are loaded, then the special effects of the bosses;
   - the moon and the second playfield (clouds, mountains, marsh) **stay**: the switch changes neither `moon`, the two moon
     sprites nor `dualPlayfield`. The load goes to `LoadMonster` (2323-2324), which does not read the stage flags again
     (2355-2362), and `InitCopper` is not called. Unlike the boss part of 4_1, which clears all three (9379-9383). Seen in
     `media/videos/stage5_boss.avi` at 20 s: clouds, mountains and marsh are shown, and the moon is behind the clouds at x 169;
   - the map of the boss is drawn with the screen shifted by -8512 in x and -848 in y. Coordinates of objects do not change;
   - both explosions become enemy 3 of the set (3857-3858);
   - the boss, enemy 1, is created at 9276, 1238, below the screen, in pose 1.
4. From then on the hero's centre on the screen goes from 152 to 176, 1 pixel per frame (26911-26913). The hero is kept between
   `cageLeft` and `cageRight`, limits included; when outside he is put on the limit with speed 0 (26916-26925). The cage stays
   until the next load.

### Body of boss 1

The body is made of map tiles, copied each time the pose changes (3942-3969). The object only carries a hit box of 16 x 10 at its
position (objects 2 and 3 of `original/objects.tsv`).

1. If the wanted pose is not the shown one: if one of the two is 2 (lying), an earthquake of 16 starts and everything is redrawn.
   The 16 x 13 tiles of the pose replace the body.
2. Each second frame, except in pose 2, the wing tiles (12 x 7) change between two pictures (4068-4091). So a wing picture lasts 2
   frames.

### Boss 1

1. Colours from the hit points. If flag 1 is set and the earthquake counter is odd, the flash palette instead (15260-15274).
2. Move = 0. Dest x = hero x - distance x. If speed is not 0: x goes 1 pixel towards dest x, y goes `speed` pixels towards dest y,
   nothing on an axis that is equal (15285-15308). Dest y is not clamped: it is always reached exactly with the values below.
3. The step of the current attack. "Arrived" below means that step 2 made no move in y. A new dest set here acts in the next
   frame.
4. Hit test, only if the earthquake counter is 0: flag 1 is cleared; if the boss was hit: effect 21, earthquake 16, flag 1 set,
   hit points - hit strength, `enemyHitPoints` = hit points, hits - 1, and if hits <= 0 the platform can no longer be stood on
   (15729-15755).
5. Sway: each axis moves 1 unit per frame towards a random target. When it is reached a new one is drawn, until it differs: x -32
   to 31, y -16 to 15 (15757-15788). The drawn shift is the sway >> 2.
6. The move and the shift are given to the whole chain: platform, hit box, trunk segments (15814-15819).

Attack 0, trunk:

| Step | Entry and work | Exit |
|---|---|---|
| 0 | Pose 1, cannot be hit, dest y 920, speed 1, distance 30 | At once |
| 1 | Moves | Arrived: delay 20, segment offset 0 |
| 2 | Trunk routine, below. It goes on following the hero in x | No segment left: dest y 760, speed 4 |
| 3 | Moves up | Arrived: attack 1 |

Attack 1, eggs:

| Step | Entry and work | Exit |
|---|---|---|
| 0 | Pose 0, can be hit, dest y 940, speed 2, distance -50 (it stays to the right of the hero) | At once |
| 1 | Moves | Arrived, and distance to dest x at most 10: delay 20 |
| 2 | Still moves | After 21 frames: speed 0, flight speed 64, delay 10, 4 eggs |
| 3 | x - 5 each frame. Flight speed - 2, then y + (flight speed >> 4). An egg on flight frames 11, 27, 43, 59 | The frame that begins with y <= 760. It still moves |
| 4 | x + 2 each frame | When x >= hero x at the start of the frame (it still moves): attack 2 |

From y 940 the flight lasts 90 frames and covers 450 pixels: it dives to y 988, climbs and ends at 748.

Attack 2, ground:

| Step | Entry and work | Exit |
|---|---|---|
| 0 | Pose 0, can be hit, the hit box under it hurts, dest y 942, speed 2, distance -70 | At once |
| 1 | Moves | Arrived, and distance to dest x at most 10: delay 20 |
| 2 | Still moves | After 21 frames: speed 0 |
| 3 | x + 2, y + 5 each frame | The frame that begins with y = 1032 (it still moves, to 1037): effect 12, pose 2 (so an earthquake), cannot be hit, its platform can be stood on, delay 256 |
| 4 | Lies still, no sway, no hit test. A flutterer at delay 256 and 128 | Delay -100, so after 356 frames: pose 0, can be hit, the hit box no longer hurts, dest y 944, speed 3, distance -50, flag 0 cleared, hits 2 |
| 5 | **Hit points <= 0: death**, tested first, each frame. Else moves up. Once arrived, speed 0 | The hero stands on it: flag 0 set, stays here. Else the platform is closed; flag 0 set: attack 1; else Random bit 0: 1 step 6, 0 attack 1 |
| 6 | Dest y 760, speed 4, distance 0 | Arrived: attack 0 |
| 7 | Death, below | |

Trunk routine (15828-15921), called each frame of step 2 until the last segment is gone:

1. If a segment was hit and the flash counter is 0: flash 30, delay = -10000. The flash counter goes down by 1 each frame and is
   copied to all segments.
2. Delay - 1. While it is 0 or more: when it is a multiple of 4 (16, 12, 8, 4, 0) one segment is created, with effect 8, at boss x
   + 47, boss y + 80 + k, where k = 0, 12, 24, 36, 48.
3. When it is negative: nothing for 10,000 frames after the last segment, then one segment is removed every 4 frames, from the
   lowest. A hit jumps over the 10,000 frames. So the trunk stays 200 seconds if it is not hit, and leaves in 20 frames after a
   hit.

A segment (11762-11789) hurts, can be hit and gives no damage to the boss: effect 7, flag 2 of the boss. It swings in x by
sine(angle) >> s. The angle starts at -4k and grows by 8 per frame on a circle of 512; the sine is a signed byte; s = 6, 6, 5, 4,
3 for the five segments, so the lowest one swings most.

### Objects of boss 1

| Object | Rules |
|---|---|
| Platform, enemy 6 | Invisible, 48 x 9, at boss x + 10, y + 8. Follows the boss. Open to stand on from the landing to the end of step 5, or to the second hit after the lift (15209-15218, 16305-16308) |
| Hit box, enemy 8 | Invisible, 160 x 40, at boss x - 20, y + 9. Hurts the hero only from step 0 to step 4 of attack 2 |
| Egg, enemy 0 | Hurts, cannot be hit. Starts upwards at 1.75 pixels per frame, then gains 0.25 downwards each frame. At y >= 1104: effect 2 once, y = 1104, second animation. 52 frames later it explodes and creates a chick at its x, y - 19 (15997-16037) |
| Chick, enemy 2 | Hurts, 10 hit points, no push when hit ([objects.md](objects.md)). Looks at the hero once, when created. Same jump as the egg; at y >= 1088 it stays at 1088 and walks 1 pixel per frame in its direction. Erased when x < 9100 or x > 9800 (16081-16126) |
| Flutterer, enemy 4 | Hurts, can be hit. Speed fixed at creation: 1 pixel per frame to the left in x whatever the side of the hero, (hero y - 50 - y) / 100 in y (16162-16196; the owner's recording of 1_e, which comes first: left with the hero on its left, frames 962-996, and with the hero on its right, 1120-1190 and 2288-2352). By the code the side is chosen once, at creation: left if hero x is below the x of creation, which is boss x - 30, right if not (16162-16167). Why the recording never shows the right is not established: see "Not established". With it an overlay, enemy 5, in front of the hero at the same place: its tuft stands still (picture 0) from the creation (frame 962) |
| Explosion, enemy 7 | 34 of them close together, see "Death of boss 1". Rises 1 pixel per frame, erased at the end of its 52 pictures (16373-16386) |

A flutterer that is hit (16210-16259): effect 7, flash 20, it can no longer be hit nor hurt, the hero can stand on it, and it
stops for 200 frames. Then it hurts again, cannot be stood on, can never be hit again, and leaves upwards at 2 pixels per frame
with the same x speed. The recording of 1_e shows it: hit at frame 997; the flutterer and its overlay flash in turn, one frame
each, the flutterer on 997, 999 ... 1015, the overlay on 998 ... 1016 (20 frames); the tuft of the overlay shrinks away (move
part 1, pictures 0 to 4, the last one empty, 997-1017); stopped from 997 to 1196, the hero stands on it 1036-1084; it leaves
at 1197, about 1 pixel per frame left and 2 up, out by the top at 1244, and its tuft grows back (move part 2, pictures 3, 2, 1,
1197-1205). A second hit is not shown.

### Boss 4

Start: fourteen restart points with parameter 5555 stand side by side at x 13856 to 14272, y 464. The first one touched, or the
boss itself when it is created (17086-17113), does this once, as long as the second playfield is on: music stopped and replaced by
the second music of the stage, special effects of the bosses, second playfield, water effect and moon off, the 17 sky entries
black (9361-9391). There is no cage and no scroll limit. The boss is the map object enemy 9 at 13760, 624.

Each frame (17125-17443):

1. Mode 5: only the death. Else: if the flash counter is not 0, it goes down by 1 and a hit is ignored. If it is 0 and the head
   was hit: effect 46, flash 21 on the head and the four first parts, hit points - strength, `enemyHitPoints` = hit points. At 0
   or less: death. Else, in mode 0 only: delay - 15, and if it is still more than 0, mode 3.
2. The mode, below.
3. The x move and the height are given to the twelve parts (17436-17441).

| Mode | Entry | Work | Exit |
|---|---|---|---|
| 4 rise | Creation, 124 pixels under its place, cut at the ground line | Up 1 pixel per frame. At frame 124 the 12 parts are created and the animation of 30 pictures starts | Frame 153: stand, delay 100 |
| 0 stand | Animation of 20 pictures, in a loop | Delay - 1 | Delay < 0 and end of a loop. Flag 0 = 0: walk, delay 200. Flag 0 = 1: jump; if no jump is left, 6 jumps |
| 1 walk | Animation of 30, in a loop | x + 2 each frame | Delay < 0 and end of a loop. Flag 0 = 1, stand, delay 350; delay 1 if hero x <= boss x - 40 |
| 2 jump | Animation of 60, one step each 2 frames | Below | Frame 120: stand, jumps left - 1 |
| 3 hurt | Animation of 20 | The delay of the stand does not move | Frame 20: stand, with the rest of the delay |
| 5 die | Below | | |

So a stand with delay 1, 100, 150 or 350 lasts 20, 120, 160 or 360 frames, and the walk lasts 210 frames, 420 pixels.

Jump (17210-17264). On frame 30: vertical speed 104, effect 22. From that frame on, height + speed, then speed - 3. The frame that
makes the height negative ends the flight: 71 frames, highest point 115.9 pixels. x - 1 in each frame that starts in the air: 70
pixels per jump, 420 for six. After a jump the stand has delay 150 if |boss x + 16 - hero x| < 56, else 1. After the sixth: flag 0
= 0, x set to the x of the map record, delay 150.

**When the jump comes.** Only after the rise, the first stand, one whole walk and the stand after it: 153 + 120 + 210 + 360 = 843
frames, 17 seconds, after its creation, or 503 frames if the hero is at least 40 pixels left of the boss at the end of the walk. A
hit during a stand does not make it come sooner: it takes 15 frames from the delay but adds the 20 frames of mode 3 and starts the
loop again. A hit is possible every 22 frames, so 400 hit points can be gone before: 20 hits of 20 points take 440 frames. Then
the jump never appears.

Parts: enemies 10 to 21, created together at the place of the head, each with its own animation of the same name and length, which
holds its path. Parts 10 to 13 (hands and feet, 16 x 32) hurt the hero; parts 14 to 21 only show. No part can be hit. The head is
48 x 64, hurts and can be hit from its creation, also during the rise.

### Boss 7: before the demon

7_2 is entered as a stage of its own, with no cage. Its set is loaded like any other. At the start of the stage and after each
death of the hero, the objects are forgotten, the map shows the stone statue above the throne and the lava line is at map height x 16 (3426-3448).
Nothing is kept: the whole fight starts again.

Map objects: the boss, enemy 0, at 216, 368, moved 8 pixels left in its first frame, and four posts, enemy 12, at x 96, 176, 256,
336, y 441.

| State | Work | Exit |
|---|---|---|
| -1 | The figure in the back sleeps 151 frames, changes animation, waits 151 frames | Creates the flyer: 0 |
| 0 | The lava line rises 1 pixel each 2 frames, 116 pixels at most (19769-19777) | The flyer dies: 1 |
| 1 | The lava line goes down 4 pixels per frame, and the lava counter with it. Posts go down 2 pixels per frame and are erased | Counter < 0: the statue is taken out of the map, the statue object is created at the same place, palette 0: 2 |
| 2 | Waits | The statue dies: 3 |
| 3 | Stands up (26 pictures of 4 frames), then 25 more steps of 4 frames | 4 |
| 4 | Comes to the front: y + 0.25 for 116 frames, 29 pixels | Palette 1: 5 |
| 5 | Changes shape: 69 pictures of 4 frames, 276 frames | x - 11, y - 72, animation at full rate. From now on it hurts and can be hit: 6 |

Post (20399-20444). Height h starts at 5 pixels, y = 441 - h, cut at line 442. It waits, rises 0.5 pixel per frame to 95, waits 20
frames, goes down to 5, waits 20 frames: a cycle of 400 frames. The hero can stand on it. The four posts start 0, 67, 133 and 200
frames apart.

Flyer, enemy 9, 120 hit points, created at 208, 28 (20243-20258):

| Mode | Work | Exit |
|---|---|---|
| 0 arrive | Down 4 pixels per frame to y 278 | 2 slides to do: 2 |
| 2 wait in the back | 76 frames | Slides left: 1. Else 3 |
| 1 slide | 6 pixels per frame to dest x, then exactly on it | 2 |
| 3 come | 20 frames | 4. From now on it hurts and can be hit |
| 4 stand | 71 frames. On frame 30 it turns to the hero and screams, effect 64 | Turns to the hero, aims at hero x, hero y - 55 at 4 pixels per frame: 5 |
| 5 attack | Straight line for distance / 4 + 6 frames, so 24 pixels too far | 6, delay 40 |
| 6 go back | Waits 40 frames where it is, and can still be hit. Then it cannot hurt or be hit, and goes to y 278 at 4 pixels per frame | Arrived (from below, also the end of its animation of 20): 3 slides to do: 2 |
| 7 hurt | Down 0.5 pixel per frame for 50 frames, cannot hurt or be hit | 6, without the wait |

Dest x = 208 + 90 x p. The values of p, in the order they are used, then again from the first: -1, 0, -1, 0, 1, 0, 1, -1, 1. So
its first slide goes to the left and the second one back to the middle, as in `media/videos/play/7_2.mp4`, frames 435 to 540,
which then shows -1, 0, 1 (about 860, 952, 1040) and 0, 1, -1 (about 1310, 1390, 1515).
(20744-20761: the list of the file begins with the last of these values, and the index moves before the read.) A hit: effect 7, hit points - strength; more than 0: flash 9 and mode 7 (20502-20522). It is
drawn with the sway table. Its damage throws the hero upwards only, without a push aside, except when he has one hit point left
(28318-28331).

Statue, enemy 10, 7 hit points. The sword does nothing to it: only its own shots, sent back. It hurts from its creation.

| Mode | Work | Exit |
|---|---|---|
| -1 wake | 38 frames, shakes in y by 1 to 3 pixels, 96 pixels above the ground | 0 |
| 0 fall | Gravity 1/8 pixel per frame per frame: 40 frames | On the ground: effect 65, no earthquake (added in the modern routine, D4 in DEVIATIONS.md), turns to the hero: 1 |
| 1 turn | 16 frames the first time, 28 later | Attack choice |
| 2 jump | Speed 4 pixels per frame up, gravity 1/8, 1 pixel per frame in x: 64 pixels, 66 high. On landing earthquake 16 and effect 65, then it waits 21 frames | The hero is on the other side: 1. Else attack choice |
| 3 shoot | 35 frames, a shot with effect 67, 10 frames, then 30 | Attack choice |

Pictures (object 26): `SLID` holds the pictures of the first turn, front (3) to a side in 16 frames; `TURN` the later turns; a
jump shows the picture of its side, 6 or 0, from its start to its landing, with no turn: the recording of 7_2 shows the front from
the landing (video frame about 1752) to 1764, then 2, 1 and the left picture 0 from 1774, kept through the jump (1778 to 1830).

Attack choice (20987-21013): d = |statue x + 8 - hero x|. If d > 128 or d < 50: jump, and the next choice in range will be a shot.
Else a jump and a shot in turn. The side is chosen with hero x against statue x + 16; it is not looked at again after a shot.

Statue shot, enemy 11, at statue x + 16, statue y (21032-21163): straight line at 2.5 pixels per frame towards hero x and, in
turn, hero y - 32 and hero y - 55, the first time 32. Hit by the sword: effect 7, x speed reversed, y speed 0, cannot be hit
again. It still hurts the hero. Sent back, it explodes when it touches the box of the statue reduced by 16 on the left and right
and 6 above and below, and the statue takes one point in its next routine: effect 66, flash 19, during which the statue does not
hurt. Any shot explodes on the ground.

### Boss 7: the demon

Each frame (19667-20058): animation; flash counter, and at 0 the demon hurts and can be hit again; hit test; state; gravity if
flag 2; sway; the x move and y offset are given to the eight parts.

Hit (19684-19703): only the downward stroke of a jump counts (fight type 24). Other strokes do nothing, without a sound. Effect
68, flash 39, during which it cannot be hit and does not hurt, hit points - strength, colours. The stroke also throws the hero up
again ([hero-fight.md](hero-fight.md)). With a strength of 15 x sword level, 269 points need 18, 9, 6 or 5 hits for levels 1 to 4.
In Lionhard the strength is halved, rounded down: 39, 18, 13 or 9 hits.

**When the fight type is read.** The demon reads it one step after the hit test, as every object reads its mark "hit" and the
strength ([collisions.md](collisions.md), "Each frame"). In the step n of the hero: the landing clears the type (26859), then the
box computed in the step n - 1 is tested (28370-28401), then the stroke goes on and can change the type (27339-27378). In the
step n + 1 the objects move first: the demon finds its mark and the type left by the step n (19684-19687). So:

- a jump stroke whose box touched the demon counts **if the hero turned it into the downward stroke in that same step n** (down
  and fire while he falls). The change sets the counter to 6 at most, which is inside the hitting steps 2 to 7 of the downward
  stroke (27358-27363, 27605), so the strength is computed again: the hit takes 15 x sword, not 10. The hero does not bounce,
  since the test of the step n still saw the jump stroke (28403);
- a downward stroke whose box touched it in the step where he lands does not count: the type is already 0;
- after a bounce the type stays the downward stroke (the counter is cleared, not the type), so the hit counts.

| State | Work | Exit |
|---|---|---|
| 6 stand up | Eight parts (enemies 1 to 8) are created. 48 frames | 11 |
| 11 walk | Walk counter + 1; bit 1 = 0: right, 1: left. 96 frames, 1 pixel each | 7 |
| 7 jump | Animation of 48 frames. At frame 30 gravity starts with speed 192. At frame 48 the parts are erased, the demon keeps only its upper body, and its offset jumps by -70 pixels with a picture that is as much lower | Frame 54, at the top, 107.5 pixels up: gravity off; flag 3 changes: 8 or 10 |
| 8 platforms | Below | Third shot + 201 frames, or at once when the flash counter is not 0: 9 |
| 10 balls | A ball on frames 1, 14, 27 and so on: 17. Hits do not stop it | Frame 248: 9 |
| 9 fall | Gravity on, 42 frames. On the ground effect 65, earthquake 16, 71 frames | 6 |

Gravity (20031-20041): offset - speed, then speed - 8, in 1/64 pixel. An offset of 0 or more is the ground: offset 0, speed 0.

The walk goes right, left, left, right, right, left, left and so on. From x 197 the demon stops at 293, 197, 101, 197 and again.
A walk to the left plays the animation backwards, so the feet stay on the ground: in the owner's recording of 7_2, a foot of the
walk to the right rises in 16 frames and comes down in 8 (video frames 4565 to 4589), a foot of the walk to the left rises in 8 and
comes down in 17 (5162 to 5186).
The first attack is the platforms, the second the balls, then in turn.

Platforms (19909-19978). On frames 1, 12 and 23 a platform leaves the demon with effect 69, from demon x + 20, y 309. Goals from
there: 50 pixels aside and 80 down, 110 and 38 down, 70 and 8 up; on the left if the last walk was to the right, else on the
right. It flies at 4 pixels per frame for distance / 4 frames and stops. The hero can stand on it. Every platform explodes as soon
as the state is not 8 (21207-21212). On frames 34, 235 and 436 a homing shot leaves, effect 70, at demon x + 30, y of the demon
without its offset. It is enemy 15, the common homing shot ([objects-common.md](objects-common.md)): first speed 2 down, homing 5,
speed limit 100 (1 pixel per frame on each axis), a hit destroys it, and it does not push aside, like the flyer. At frame 637 the
attack ends.

Ball, enemy 14 (21255-21306), at demon x + 22, y - 8 without the offset. The x speed is in the table above. Each frame the y speed
gains 5/64 pixel downwards. At y >= 432, once: y speed = -(y speed / 2), effect 2. Then it falls through the ground and leaves the
screen. It hurts. A hit by the sword while it falls: effect 7, y speed reversed, x speed 3 pixels per frame in the direction the
hero looks. A hit while it rises does nothing. A ball sent back does no harm to the demon.

### Metal dragon and airship

| | Metal dragon (3543-3612) | Airship (3618-3701) |
|---|---|---|
| Loads | The boss set, then its effects | Nothing: map, objects and tiles were loaded with the stage |
| Screen | x mod 16, y from before | x mod 16, plus 16; corrected so that the new tiles fall on the old ones |
| Hero | x lowered by the part of the screen x removed | The same, plus 16 |
| Cage | 16 to (map width - 2) x 16 | 16 to (map width - 3) x 16 |
| Forced scroll | 1 pixel per frame | 0.5 pixel per frame |
| Other | Hero starts flying; the dragon is created, then four hero frames run before the first picture | |

During the dragon fight, each frame, 11 pairs of the neck table become the mean of themselves and the next pair, from the first to
the last, with a logical shift (3920-3931).

## Events

### Death of boss 1

The hit points can be 0 or less for a long time: the fatal hit has no effect of its own, and the boss goes on with its attacks,
can be hit and goes further below 0. It dies at step 5 of attack 2 (15616-15640): platform closed, cannot be hit, dest y 2000,
speed 1, distance 30, delay 20140, `happyRequest` 200, `loadAfterHappy` 6, song 2 ([audio.md](audio.md)).

Then each frame it sinks 1 pixel and goes on following the hero. Delay - 1. Above 20000, an explosion when it is a multiple of 4:
34 of them in 139 frames. From 20000 on, one when it is a multiple of 32 (15690-15710). Place: boss x - 70, y - 20, plus a shift:
r = `get_random`, bit 0 chooses one of two sizes, x = r and 255, and if this is 200 or more, x = x and 127; y = `get_random` and
63. Effect 12.

The stage ends when the hero stands on the ground: `happyRequest` becomes the countdown, 200 frames, and stage 6 is loaded
([game-loop.md](game-loop.md), 26075-26109). Objects cannot hurt him from the death on (28312-28316).

### Death of boss 4

`enemyHitPoints` = -1. A big explosion on the head, no part hurts any more, the death animation of 150 pictures at one step for 2
frames, so about 300 frames, without any move of the boss itself: a boss killed in the air stays there. Then the 12 parts explode,
the head is erased, song 2, `happyRequest` 200, `loadAfterHappy` 10 (17152-17173, 17401-17423).

What it looks like: the head and the 12 parts all take their animation `ATCK`, which is the death animation
(`original/animations.tsv`, 4_x, enemies 9 to 21, 150 pictures each).

- The head is drawn 129 pixels lower by the offset of this animation, under the ground: it is not seen any more from the big
  explosion on.
- Each part follows the path of its own animation: the parts leave their places, fly in loops around the place of the death and
  cross each other, each with its five pictures in a loop. They touch nothing and cannot be hit.
- Seen in `media/videos/play/4_1.mp4`: head gone at frame 11811, parts in flight until about 12110, one new picture each 2
  frames, then the explosions: 300 frames.

### Death of boss 7

At once: state 12, `happyRequest` 400, `loadAfterHappy` -1 (the extro), song 3, the demon and its parts explode, platforms too
(19707-19720). Balls and shots in flight go on, but cannot hurt.

### The hero dies

| Fight | What comes back |
|---|---|
| Boss 1 | Restart at the fight, without loading. A new boss at 9276, 1238, attack 0 (3883-3904). Hit points as they were, if they were 0 or more. **If they were negative it has 59 again** (15193-15195), because negative means "none kept". With exactly 0 it starts with 0 and dies at the end of its first ground attack |
| Boss 4 | Restart at the last restart point. A new boss rises, with the hit points it had |
| Boss 7 | Everything starts again, flyer first |

If the hero is dying while boss 1 is in its death, stage 6 is loaded when the death counter of the hero is 2. The fight is won,
the life is lost (15712-15718).

Boss 1 between its fatal hit and its death: each hit copies the hit points, negative ones too (15745-15747), and nothing writes
0 there. A death of the hero in that time therefore gives the boss its 59 points back, unless they are exactly 0. A stroke takes
10 or 15 x sword, so 59 never ends at 0 in Normal and Hard; in Lionhard the halved strengths (5 and 7 with the first sword) can.
Keeping them at 0 after such a death is not what the game does.

## Edge cases

- Boss 1 cannot be hit while any earthquake runs, also the one of its landing. Two hits are at least 16 frames apart.
- Boss 1, step 5: the test of death comes before everything, so it dies at the first frame after its 356 frames on the ground. Hit
  points that become 0 during the lift kill it in the next frame.
- Boss 1, step 5: as long as the hero stands on it, it waits at y 944. The second hit closes the platform.
- Boss 4 killed while it rises: it has no parts yet, and the end of its death follows a chain that does not exist (17409-17410),
  from address 0. What happens then depends on the memory. It needs few hit points kept from a try before. A port should skip the
  parts.
- Boss 4: the flag that would end a stand at once after mode 3 (17313) is never set.
- Boss 7 with 1 to 4 hit points left: the palette number is 6, and there are only six, 0 to 5. The game reads its own code for
  colours 0 to 15: 43C 00C EB9 a b 17C a b 008 228 002 17C 000 000 8E9 00C, where a and b are halves of memory addresses. With the strengths
  above it happens only in Lionhard with sword level 1 (269 - 38 x 7 = 3), for one hit.
- The statue that takes its last point still does its mode in that frame: it can shoot, or shake the ground, once after its end
  (20849-20856).
- A post or platform moves the hero with it ([objects.md](objects.md)).

### The statue in colours 3, 4, 5

The statue of 7_2 is not an object at first: it is in the map. `SetupBoss7` writes 4 x 5 tiles at map cells x 12 to 15, y 17
to 21: the tiles 563 to 582 at each start of the stage (statue), and 199-202, 225-228, 251-254, 277-280, 303-306 (empty place) when
the statue object replaces it (20290-20349, 3432-3434, 19793-19795). These tiles hold the picture 3 of object 26 drawn in colours
3, 4, 5 instead of 7, 8, 9: 2626 of its 2635 pixels agree, at the place where the object appears, 200, 287. Nothing in the drawing
changes a colour. Before state 2, colours 7 to 9 are those of the stage (A87 955 734, `original/objects.tsv`), as
`SetBoss7Palette` has not run. When the object takes over, the statue goes from 665 543 433 to 669 447 335 in one frame: from
stone to blue. Seen in `media/videos/stage13_scene2.avi` between the video frames 97 and 98. The figure on the throne behind the
glass, the later demon, is the object enemy 0 from the start and does not change then.

## Hardware

- Pointer words in the colours of boss 1, and code words in the colours of boss 7: see the rules above.
- Random is the beam position: sway of boss 1, choice at its step 5, homing shot. The balls and the explosions use `get_random`
  and can be replayed, if the calls before them are the same.
- The switch to a boss reads the disk. Its length is not part of the game.
- The body of boss 1 is drawn in the playfield, behind the objects, and moves with the scroll registers. A port can draw it as one
  picture at boss position + sway.

## Display between steps

| Can be drawn between two steps | Must not |
|---|---|
| Positions of bosses, parts, eggs, balls, shots, platforms, posts; sway of boss 1; lava line | Creation and end of an object, the change from map to object of the statue |
| | Change of pose of boss 1, wings, any animation picture |
| | Parts of a chain against each other: one factor for the whole chain |
| | Jump of 70 pixels of the offset of boss 7 at frame 48 of state 7, with its change of picture; shift of 11 and 72 at the end of state 5 |
| | x of boss 4 set back after the sixth jump, y set on the ground line (egg 1104, chick 1088), flyer set on its goal |
| | Colours: flash palette of boss 1 each second frame, flash of objects, palettes of boss 7, earthquake |

See DEVIATIONS.md.

## Not established

| Point | What would settle it |
|---|---|
| The pointer words P0, P4, P7, P9 that the owner's machine gives | The colours 2 and 3 of the boss between -40 and -59 in `media/videos/stage5_boss.avi`, or a memory dump of an emulator with the same setup |
| How low the hit points of boss 1 go in practice. The code gives no lower limit; below -179 the colours are code words | A play test that hits as often as possible |
| What the game does when boss 4 dies during its rise | A trace with `enemyHitPoints` set to a small value |
| Side of the flutterers of boss 1. The code sends one to the right when hero x is not below boss x - 30 at its creation (16162-16167, and a speed is subtracted from x: 13174). In `media/videos/play/1_e.mp4` the flutterers created at about 1122 and 2288 go left while the hero is seen on their right. The remake goes left always, as recorded | A trace of hero x and of the x of the boss when a flutterer is created |

## Checked on the recording of boss 7

`media/videos/stage13_scene2.avi`, video frames from 0. It starts at the death of the flyer and ends after the victory.

| Seen | Frames | Rule |
|---|---|---|
| Statue hit 7 times, each time blinking every second frame for 19 frames | 351, 518, 706, 858, 1179, 1501, 1692 | 7 hit points, flash 19 |
| Demon starts to walk, 1 pixel per frame | About 2337 | 1692 + 204 + 116 + 276 + 48 = 2336 |
| Hits on the demon, one palette further each time, 2 to 5 | 2777, 2824, 2878, 3444 | Bands of 53 points with strokes of 60, sword 4 |
| Fifth hit kills | About 3843 | 269 points, 5 hits |
| Screen black | 4309 | 400 frames of celebration after the landing, then the fade |

The start of the walk was read on one picture each 25 frames, the hits on the colours of every frame.
