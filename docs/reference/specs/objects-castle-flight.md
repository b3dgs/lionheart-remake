# Objects of the ship, the castle, the ride and the dragon flight

Numbers in parentheses are lines of `sources/lion.s`. No difference between the source and the shipped binary falls in this area
(asm/binary/).

## Scope

| Part of `asm/split/` | Lines | Object types |
|---|---|---|
| 280 | 17503-19548 | 59, 61 to 76 |
| 300 | 21308-22478 | 82, 86, 89, 98 to 101. The body of dragon and the neck of the boss are type 25 (11734-11920), given here too |
| 310 | 22479-23906 | 83 to 85, 90 to 97 |

| Elsewhere | Rule |
|---|---|
| [objects.md](objects.md) | Slots, creation and removal, initial delay, animation advance, hit check with push and death, flash, explosion start |
| [bosses.md](bosses.md) | Switch from 5_1 to 5_e and from 6_1 to 6_e, boss explosion (type 53), bosses 1, 4 and 7 |
| [objects-swamp-tower.md](objects-swamp-tower.md) | Shot (type 19), used by most enemies of this document |
| [objects-common.md](objects-common.md) | Generator (type 13), explosions (types 10 and 11) |
| [collisions.md](collisions.md) | Boxes of the hero and of the objects, fire balls against enemies, ground search of an enemy |
| [hero-fight.md](hero-fight.md) | Strength of a stroke, loss of a heart, end of stage seen from the hero |
| [camera-display.md](camera-display.md) | Forced scrolling, hover of the ship, earthquake |

## Where each type is used

From `original/entities.tsv` and `enemies.tsv`. "Enemy" is the number in the `.NMY` of the set.

| Type | Name in the source | Stage, number placed | Enemy | Hit points | Hurts by contact |
|---|---|---|---|---|---|
| 59 | MovingStone | 4_1: 6 | 4_x 24 | none | no, can be stood on |
| 61 | SecretGhost | 8_1: 7, hard 8 | 8_x 20 | 50 | yes |
| 62 | WaterSpeed | 7_1: 36. 7_2: 1. 6_e: 1 | 7_x 0, 6_e 8 | | no |
| 63 | StoneHead | 7_1: 7 | 7_x 8 | 100 | no, can be stood on |
| 64 | SuperFish | 7_1: 3, by generators | 7_x 10 | 40 | yes |
| 65 | ShipHead | 5_e: 3 | 5_x 0 | none | no, can be stood on |
| 66 | Katapult | 5_e: 3 | 5_x 4 | none | no |
| 67 | KataStone | created by 66 | 5_x 5 | | no, can be stood on |
| 68 | FasslSepp | 5_e: 3 | 5_x 17 | 30 | no |
| 69 | FasslBomb | created by 68 | 5_x 18 | one hit | no |
| 70 | FBExplo | created by 69, 85, 100 | 5_x 19, 6_e 15 | | yes, in its steps 2 to 20 |
| 71 | Laser | 5_e: 5 | 5_x 20 | 65 | yes |
| 72, 73 | LaserFlash | created by 71 | 5_x 21, 22 | | 73 only |
| 74 | LaserDust | created by 71 | 5_x 23 | | no |
| 75 | ShipFlugi | 5_e: 7, by generators | 5_x 24 | 1 | yes |
| 76 | Killer | 5_e: 3, one is the boss | 5_x 25 | parameter | yes |
| 82 | Flugdrache | created at each start of 6_1 and by the switch to 6_e | 6_x 0, 6_e 0 | none | no |
| 83 | ReitFlugi1 | 5_1: 4, by generators | 5_x 31 | 35 | yes |
| 84 | ReitFlugi2 | 5_1: 9 | 5_x 32 | 10 | yes |
| 85 | DragonBall | created by 83 | 5_x 33 | one hit | no |
| 86 | FireBall | created by 82 | 6_x 4 | | no |
| 89 | DracheHead | 6_e: 1, boss | 6_e 6 | see type 101 | yes |
| 90 | FlyShadow | 6_1: 192 | 6_x 15 | 10 | yes |
| 91 | ShadowBoss | 6_1: 10 | 6_x 16 | 150 | yes |
| 92 | FeuerKotzer1 | 6_1: 22 | 6_x 14 | 150 | yes |
| 93 | FeuerKotzer2 | 6_1: 14 | 6_x 13 | 150 | yes |
| 94 | QuerDurch | 6_1: 75 | 6_x 12 | 10 | yes |
| 95 | FlyingMine | 6_1: 146 | 6_x 11 | 115 | yes |
| 96 | BadExplo | created by 95. Also in the set 6_e, where nothing creates it | 6_x 18, 6_e 11 | | yes |
| 97 | MagicFire | created by 91 | 6_x 17 | | yes |
| 98 | DracheBeam | created by 89 | 6_e 12 | | yes, for 18 steps |
| 99 | GranatenSchmeissa | 6_e: 1 | 6_e 13 | 100 | yes |
| 100 | Granate | created by 99 | 6_e 14 | | no |
| 101 | Laterne | 6_e: 1, carries the hit points of the boss | 6_e 16 | 4 hits | no |

The records of 5_1 and 6_1 are the same in both difficulties. 5_e and 6_e exist once.

## State

| Variable | Size | Meaning |
|---|---|---|
| `forceX` | 16.16 | Forced scrolling asked for, pixels per step: 3 in 5_1 (3363), 1 in 6_1 (3376) and 6_e (3611), 0.5 in 5_e (3700). In world 5 it acts only while `dir_flag` is set, that is while the hero sits on his mount or jumps from it (27047-27063): on the deck of the airship nothing scrolls by itself. Seen in `media/videos/play/5.mp4`, frames 12125 to 12350 |
| `dontFlash` | byte | Set during the second step of a frame of world 6 (416-418) |
| `enemyHitPoints` | signed word | Hit points of the boss of the stage. -1 when a stage is loaded (3349): not set yet |
| `monster` | byte | Set in the boss sets 5_e and 6_e |
| `realWaterLine` | word | y of the water surface with its wave (29013) |
| `realFakeGround` | word | y under which there is nothing in 5_1 and 5_e: `fakeGround` + 16, plus the hover in 5_e (25932-25961) |
| `realSchweben` | word | Hover of the ship or of the dragon, 0 to 7 pixels (25943-25961) |
| `whatFireball` | word | 0, 1, 2, 0...: which fire ball is tested in this step (21398-21402) |
| `flying_up`, `flying_down` | bytes | Vertical order of the joystick. Written after the objects have moved (26162-26207), so used one step later |
| `drachenTable` | 15 pairs of words | Points of the neck of the metal dragon, x then y (11919) |
| `specialHeroY` | word | Height the metal dragon watches, refreshed once per frame (3933-3938) |

The private variables of the objects (`var1` to `var15`, words) are named in each section only where the order matters.

## Constants and tables

### Units

- A **step** is one pass over the objects (`MoveGegner`, 13068). An object sees a hit or a contact one step after it happens:
  the collisions are computed after the objects have moved (25969, 26987).
- Outside world 6, one step per frame, 1/50 second.
- In world 6 a frame lasts 1/25 second and has **two steps**: the first with `forceX`, the second with `forceX` = 0 and
  `dontFlash` set (383, 404-419, 430-437). Nothing is drawn between them. So n steps are n/2 frames of the game. Both are given
  below.
- Speeds in "1/16" are parameters p that give p / 16 pixel per step, exactly: p x 4096 in 16.16.
- Positions are 16.16. An object moves by subtracting its speed (13165-13175). The directions below are already the visible
  ones.
- An order "after n steps" counts the step where the count is set as 0.

### Aimed speed

`get_rvector` (17800-17834) gives the speed from the object to a target, for a speed p in 1/16 pixel:

1. `dx`, `dy` = target - object, words.
2. `dist` = whole part of the square root of `dx * dx + dy * dy` (24365-24379).
3. `vx` = ((`dx` * p * 16) / `dist`) * 256 in 16.16, and the same for `vy`. The division rounds towards 0, so a speed is a
   multiple of 1/256 pixel.

`dist` = 0 divides by 0: see Edge cases.

### Sine

`sinus` holds words of +-16384, 512 entries for a turn, 0 at entry 0, +16384 at entry 128.

### Hit rules

Three rules cover most types. "Strength" is `currHitStrength`.

| Rule | Types | Content |
|---|---|---|
| A | 63, 64, 68, 75 | `GegnerHitCheck` with -2: no push, 10 steps without any other action, sound 7 if visible. At 0 or less it drops to the ground or into the water, then explodes. Its record stays used even when it leaves the window (24015) |
| B | 83, 84 | `GegnerHitCheck` with -1: no push, 10 steps without any other action, sound 7 if visible. At 0 or less it explodes after 5 steps |
| C | 90 to 95 | Below |

Details of A and B: [objects.md](objects.md). While A or B holds the object, the rest of its step is skipped, even `forceX`.

Rule C, at the start of the step (for example 22904-22926):

1. If the flash counter is not 0: nothing when `forceX` is 0, which is the second step of each frame. Else it loses 1, and when
   it reaches 0 the object can be hit again.
2. Else, if it was hit: it cannot be hit any more, the flash counter is 7 (9 for types 94 and 95), the strength is taken from
   the hit points. **Below 0** it explodes and the step ends. With exactly 0 it lives.
3. There is no sound for the hit. The object goes on moving and shooting while it flashes.

So 7 or 9 frames of the game pass before the next hit can count. If the forced scrolling has stopped, the counter never moves
and the object can no longer be hit.

A fire ball of the dragon removes 35 points: it first adds (strength - 35), then the object takes the strength away
(28151-28153).

| Hit points | Fire balls to kill under rule C |
|---|---|
| 10 | 1 |
| 115 | 4 |
| 150 | 5 |

### Shots and other objects created

Position: added to x and y of the creator. Speeds in pixels per step, x to the right, y down. All shots of type 19 have homing 0
unless given. "Breakable": the hero can destroy it with a stroke.

| Creator | Creates | Position | Speed | Other | Sound | Lines |
|---|---|---|---|---|---|---|
| 63 StoneHead | 19, enemy 9 | floor(-p2 / 16) + 3, 17 | p2 / 16, 0 | Not breakable | 61 | 17995-18030 |
| 64 SuperFish | 19, enemy 11 | 8, 8 | 2, or -2 when it faces left, 0 | Breakable, homing 4, limit 200 | 63 | 18148-18182 |
| 65 ShipHead | 19, enemy 1 | 13, 28 | -2, 0 | Breakable, homing 5, limit 200 | 51 | 18237-18266 |
| 66 Katapult | 67, enemy 5 | 0 or 64, 22 | | Attached to it | | 18345-18372 |
| 68 FasslSepp | 69, enemy 18 | 13, 21 | | | | 18507-18530 |
| 69, 85 | 70, enemy 19 | -8, -16 | | | 12 | 18614-18640 |
| 83 ReitFlugi1 | 85, enemy 33 | 6, 12 | | | 49 | 22598-22623 |
| 84 ReitFlugi2 | 19, enemy 29 | 3, 3 | by angle | Breakable | 48 | 22731-22774 |
| 91 ShadowBoss | 5 x 97, enemy 17 | 16, -30 | table of type 91 | | 58 | 23096-23132 |
| 92 FeuerKotzer1 | 19, enemy 19 | 0, 22 + bob | -p3 / 16, 0 | Not breakable | 60 | 23261-23289 |
| 93 FeuerKotzer2 | 19, enemy 19 | 0, 24 | aimed, 2 | Not breakable | 60 | 23503-23535 |
| 95 FlyingMine | 5 x 96, enemy 18 | table of type 95 | | | 12 each | 23757-23792 |
| 99 GranatenSchmeissa | 100, enemy 14 | 0, 18 | | | | 22108-22133 |
| 100 Granate | 70, enemy 15 | -6, -10 | | | 12 | 22184-22212 |

These sounds are played only if the creator is visible, except the one of type 100. In 5_1 and 6_1 a shot of type 19 also
follows the forced scrolling, in 5_e and 6_e it does not (10503-10505).

An object created this way starts with an initial delay of -2 (6828): it moves from the next step on, but is neither drawn nor
tested before its second step.

## Each frame

[objects.md](objects.md) gives the order of the slots. The sections below give one step of each type, in the order of the code.
"Waits" means: no movement in this step.

### 59 MovingStone

Stage 4_1. The only parameter is not read. It can be hit and stood on, it hurts nobody and cannot be destroyed (17521-17534).

State, all 0 at the start: `vx`, `vy` (16.16), `bob` (word), and whether it floats.

1. **Hit** (17541-17562). If the flash counter is not 0, it loses 1 and hits are ignored. Else, if the hero does not stand on
   this stone and it was hit: sound 7 if visible, flash counter 15, and `vx` = +4 if its x >= `heroX`, else -4: away from the
   hero.
2. **Water** (17565-17576). `d` = `realWaterLine` - (y + 32 - 24), whole pixels. If `d` <= 1 it floats: the vertical move of
   this step is `d`, so y becomes `realWaterLine` - 8 at once. `vy` is kept. Go to 4.
3. **Ground** (17578-17607). Search at x + 16, from y + 16, over 2 tiles. `g` = (y + 32) - ground:
   - no ground, `g` < 0 or `g` > 10: `vy` += 0.125, move by `vy`;
   - `g` = 0: move by `vy`, without gravity;
   - `g` from 1 to 10: `vy` = 0, move by -`g`: it is put on the ground. It can so climb a step of 10 pixels.
4. **Friction** (17610-17625), if `vx` is not 0. `f` = `vx` >> 3, or (`vx` >> 1) >> 3 when it does not float and the vertical
   move is positive. If `f` is 0, `vx` becomes 0, else `vx` -= `f`.
5. A vertical move over 8 is cut to 8, and `vy` with it (17627-17631).
6. Move by the new `vx` and the vertical move. The first step after a hit is already reduced: 3.5 pixels. On the ground a hit
   moves the stone by about 28 pixels.
7. **Bob** (17637-17652), only when it floats: with the hero on it `bob` += 4 while it is under 96, else `bob` -= 8, not below
   0. The stone is drawn and stood on `bob` >> 4 pixels lower: it sinks by 6 pixels in 24 steps and rises in 12. Out of the
   water `bob` keeps its value.

No wall is tested: the stone passes through.

### 61 SecretGhost

Stage 8_1. Parameters: p1 pause in steps, p2 speed in 1/16, p3 how far it goes past its target, in pixels. 50 hit points.
Contact hurts. It starts in the mode "wait" with the counter at p1 (17674-17690).

1. The animation advances. If the flash counter is not 0 it loses 1 (17697-17706).
2. If it was hit and the flash counter is now 0: sound 7, mode "hurt", counter 40, flash counter 15,
   speed 8 to the left if `heroX` > x, else to the right: **away** from the hero. The strength is taken. At 0 or less it
   explodes at once (17707-17727).
3. Then, with the mode after point 2:

| Mode | Step | Next |
|---|---|---|
| Wait (17754-17778) | No movement. Wobble counter = (counter + 1) mod 32. Counter - 1 | Below 0: aims at (`heroX`, `heroY` - 40) with p2. Counter = ((`dist` + p3) * 16) / p2. Mode "fly", from the next step |
| Fly (17780-17786) | Moves by the aimed speed. Counter - 1 | Below 0: wait, counter p1. It so moves for counter + 1 steps |
| Hurt (17742-17752) | Moves by the speed, then speed -= speed >> 3. Counter - 1 | Below 0, after 41 steps: wait, counter p1 |

4. It is drawn and tested lower by 0, 1, 2, 1, 0, -1, -2, -1 pixels, entry (wobble counter / 4) (17789-17797). The counter moves
   only in "wait".

It ignores walls and ground. It aims at the place where the hero was when it left.

### 62 WaterSpeed

A marker without picture nor contact. One parameter p. What it does depends on the stage when it is created (17866-17878):

| Stage | Effect |
|---|---|
| World 5 | `forceX` = p x 656 / 65536, then passive. None is placed |
| World 6 | `forceX` = 0, then passive. One in 6_e at x = 576: the forced scrolling stops when it is created, thus when the screen is near the right end |
| Others | Active, below |

Active, each step (17885-17917):

- p < 0: once `heroY` <= y of the marker, the target is y - p. If `waterLine` is under it (greater), `waterLine` jumps up to it.
  Then the marker is removed.
- p >= 0: while y - 10 <= `waterLine` <= y, the speed of the water becomes p (`waterClimbSpeed`) and the marker is removed. If
  the water has already passed by more than 10 pixels, nothing happens any more.

The removal frees the record, so it can be created again (17912-17917).

The unit of p is 536 / 65536 pixel per step, so 100 gives 0.818 pixel and not 1 as the comment of the source says (28981-28984).
The speed is used in 7_1 only (28973), so the marker of 7_2, with p = 0, changes nothing.

### 63 StoneHead

Stage 7_1. Parameters: p1 pause in steps, p2 speed of the shot in 1/16, negative to the left. It can be stood on. 100 hit
points. p2 < 0 takes the third animation part instead of the first (17955-17959).

1. The animation advances, also while it flashes. Then hit rule A (17967-17970).
2. If `realWaterLine` - 16 < y it is under water: waits, its counter stands still (17972-17975).
3. Counter - 1. Below 0 (17977-17987):
   - every first time: counter 20, the mouth starts to open (animation of 42 steps);
   - every second time: counter p1, shot.

The first opening is in its first step. The shot comes 21 steps after the opening, the next opening p1 + 1 steps later: period
p1 + 22.

### 64 SuperFish

Stage 7_1, created by generators. Its parameter is not read. 40 hit points. Contact hurts. It faces right if `heroX` > x when it
is created, else left (18068-18074).

State: `vy` = 0, gravity `g` = -0.125 (up), `jumps` = 2, shot counter 0, phase "swim", `turn` = no (18061-18064).

1. Hit rule A, before the animation, so the picture stands still too (18083-18084). Then the animation advances.
2. **Swim** (18115-18128): when y + 48 < `realWaterLine`: phase "leap", `turn` = yes, shot counter -10, `g` = +0.125, `vy` =
   `vy` >> 1, next animation, sound 62.
3. **Leap** (18088-18113):
   1. Shot counter + 1. At 0, 10 steps after the leap started, it shoots.
   2. If `jumps` = 0: nothing more. It sinks for ever until it leaves its window.
   3. Else, if y >= `realWaterLine` and the animation is at its end (never in the step of the shot): `g` = -0.125, and
      - if `turn`: `turn` = no, next animation, sound 62;
      - else: phase "swim", `jumps` - 1.
4. `vy` += `g`, kept between -4 (up) and +3 (down), then y moves by `vy` (18130-18142).

So it leaps 3 times and shoots 3 times. It never moves in x.

### 65 ShipHead

Stage 5_e. Parameters: p1 pause. The second one is not read: the shot has a fixed speed. It can be stood on. Hits have no
effect: it does not look at them (18216-18235).

Same cycle as type 63 with a counter of 10: opening, shot 11 steps later, period p1 + 12. No water test.

### 66 Katapult

Stage 5_e. Parameters: p1 and p2, speed of the stone to the right and **upwards**, in 1/16. p1 < 0 takes the left animation
(18293-18297). Contact does not hurt.

1. First step: creates the stone at (x, y + 22), or (x + 64, y + 22) if p1 < 0, attached to the catapult (18303-18306,
   18345-18363).
2. Each step the animation advances.
3. When it is hit for the first time (18313-18333): sound 53 if visible, next animation, the stone is freed with the speed (p1 /
   16, -p2 / 16). Nothing after.

The stroke can have any strength.

### 67 KataStone

The stone of the catapult. It can be stood on and carries the hero. Contact does not hurt and it cannot be hit (18395). It does
nothing until it is freed, then (18406-18442):

1. If its vertical speed is >= 0: search of the ground at x + 16, from y + 16, over 2 tiles. If y + 32 >= ground: explosion,
   end.
2. Vertical speed += 0.125, at most 6. Moves by its two speeds.

On the way up it passes through everything.

### 68 FasslSepp

Stage 5_e, throws barrels. Parameter: p1 pause. A second one in the records is not read. 30 hit points. Contact does not hurt
(18470).

1. Hit rule A, then the animation advances (18481-18485).
2. If a throw is running: it waits until the animation is back at its start, 44 steps after the throw began. Then the barrel is
   created and the counter becomes p1, and point 3 follows in the same step.
3. Counter - 1. Below 0: the throw begins (18496-18499).

The first throw begins in its first step, then every p1 + 44 steps.

### 69 FasslBomb

The barrel. `vx` = `vy` = 0, `life` = 1 (18557-18559). Contact does nothing.

1. `life` >= 0: the animation advances. If it was hit: `life` = -18.
2. `life` < 0 (tested before 1, in the next steps): the flash counter grows by 1, which makes it blink, `life` - 1. At -20 or
   less: explosion (type 70), end (18567-18576).
3. **Bounce** (18584-18593), also while it blinks: if y > `realFakeGround` - 8: y = `realFakeGround` - 8 (whole part only), `vy`
   = -`vy`, `life` - 1, `vx` -= 0.5, sound 2 if visible.
4. `vy` += 0.125, at most 4. Moves by `vx`, `vy` (18598-18608).

It only knows the deck of the ship, not the tiles of the map. The second bounce lights it. It then explodes 19 steps later,
sooner if it bounces again. After a stroke it explodes 2 steps later.

### 70 FBExplo

Explosion that hurts. Each step (18674-18697): the counter, 20 at the start, loses 1. Below 0 the explosion loses all its
properties. An object is not tested before its second step, so it hurts in its steps 2 to 20. The animation advances: at its
end, after 32 steps, the object is removed.

It drifts by `forceX` - 2 pixels, or `forceX` - 4 in world 6:

| Stage | x per step |
|---|---|
| 5_1 | +1 in the map, so 2 to the left on the screen |
| 5_e | -1.5 |
| 6_e | -3 then -4, 7 per frame |

### 71 Laser

Stage 5_e. Parameters: p1 pause, p2 burning time, in steps. 65 hit points. Contact with the gun hurts. Its first step sets x =
(x rounded down to a multiple of 16) - 3 and goes on (18734-18737).

1. **Hit** (18740-18752): while the flash counter is not 0 it loses 1. Else a hit sets it to 15, without sound, and takes the
   strength. At 0 or less the gun and all its attached parts explode, each with its own explosion.
2. The animation advances.
3. By phase:

| Phase | Step | Next |
|---|---|---|
| Off (18761-18776) | Counter - 1 (p1 at the start) | Below 0: two flashes A and B are attached at ((x + 15) rounded down to 16, y + 16), counter 30, sound 52 if visible. Phase "warn" |
| Warn (18761-18762) | Counter - 1 | Below 0, 31 steps later: phase "lower", in the same step |
| Lower (18778-18821) | `b` = ground under (x, y + 16) - 10. A goes down by 8 pixels | When A is under `b`: A.y = `b`, the beam (type 73) is attached at ((x + 15) rounded down to 16, y + 24), cut at A.y + 8 for the drawing, counter p2. Phase "burn" |
| Burn (18823-18870) | If the ground is `realFakeGround`, A follows its hover. Counter - 1 | Below 0, after p2 + 1 steps: all attached parts are removed, counter p1. Phase "off" |

The ground is searched down to the bottom of the map. If it finds the value `realFakeGround`, the beam goes past the ship and A
hovers.

With a 68020 or better (`fastCPU`), "burn" also creates dust (type 74) at (A.x + 3, A.y + 3), every 4 to 7 steps at random
(18824-18844). The 68000 does not.

### 72, 73 LaserFlash

Same routine (18934-18953): the animation advances, no movement. The two flashes do not hurt: the laser removes their contact
(18907). The beam does, with the box of its whole picture, 16 x 128 pixels from its top, although the drawing is cut at the
ground.

### 74 LaserDust

Harmless. Moves by (-4, -1) per step. Removed at the end of its animation, 20 steps (18983-18994).

### 75 ShipFlugi

Stage 5_e, created by generators. Parameters: p1 speed in 1/16, positive to the **left**, p2 descent in pixels. 1 hit point.
Contact hurts. p1 < 0 takes the first animation, the others the second (19024-19027).

1. The animation advances, then hit rule A.
2. Its speed changes by 0.125 per step until it reaches or passes p1 / 16 (19042-19055), then x moves.
3. y moves down by 2 pixels per step, floor(p2 / 2) + 1 times, from the first step on (19057-19061).

### 76 Killer

Stage 5_e. Parameters: p1 hit points, p2 width of its area, which starts at the x of its record. Bit 0 of the flags of the
record: it is the helmsman, the **boss of the airship**. Contact hurts.

| | Two of them | Helmsman |
|---|---|---|
| Hit points | p1 = 90 | p1 = 210, or `enemyHitPoints` if it is >= 0 (19126-19130): damage is kept when the hero dies |
| Start | Standing, towards the hero | At the wheel: does nothing until he is hit (19193-19194), but contact hurts |
| End | Explosion | Explosion and end of the stage |

State: mode, `t` (mode counter, 50 at the start), `dir` (right or left), `jump` and `height` (8.8 pixels, 0), `lastHeroX`,
`still` (19112-19117).

#### Hit (19140-19188)

1. Flash counter not 0: it loses 1, no hit.
2. A hit is ignored in the modes "hurt" and "somersault".
3. Else: sound 55, the strength is taken, and for the helmsman written in `enemyHitPoints`.
4. **Below 0** (0 is alive): explosion, end. For the helmsman `happyRequest` = 150 and `loadAfterHappy` = 11: the hero
   celebrates for 150 frames, then stage 11 (6_1) is loaded.
5. Alive: contact does not hurt any more, flash counter 9, mode "hurt", it turns to the hero at once, and `jump` = 512 unless it
   is already in the air. The helmsman so leaves the wheel at the first hit and acts like the others.

#### Modes

| Mode | Each step | Transition |
|---|---|---|
| 0 Stand (19212-19232) | `t` - 1. Nothing while >= 0, then `t` = 0 and a decision in every step | By the decision. If it stays and looks away from the hero: turn |
| 1 Walk (19235-19256) | 1 pixel forward. `t` - 1, below 0 a decision in every step | At the end of the area: turn, without a decision. Else by the decision |
| 2 Somersault (19259-19278) | 1 or 2 pixels forward | Landed: sound 2, stand, `t` = 2. 65 steps after its start |
| 3 Hurt (19281-19309) | 0.5 pixel backward | Landed, 33 steps after the hit: contact hurts again, somersault with `jump` = 1024, 1 pixel per step |
| 4 Attack (19312-19330) | `t` - 1. When it passes below 0, 11 steps after 10 was set: sound 56, stroke of 20 steps | End of the stroke: somersault with `jump` = 1024, 1 pixel per step |
| 5 Turn (19333-19359) | 15 steps, no movement. `dir` has already changed | Back to the mode before, `t` = 20. If it was "attack": the stroke starts at once, without sound 56 |

The stroke has no test of its own: the hero is hurt by contact with the pictures of the stroke, whose boxes are longer.

**Area** (19381-19397). To the left it stops when x <= record x, to the right when x > record x + p2. x is then set to the limit
and the horizontal speed is 0. In a jump it goes on without horizontal movement.

**Jump** (19361-19375), at the end of every step: `height` -= `jump`. If it is < 0, `jump` -= 32, else both are 0. It is drawn
and tested `height` >> 8 lower, so higher. From 512: 33 steps, 17 pixels. From 1024: 65 steps, 66 pixels.

#### Decision (19400-19522)

In this order, `dist` = |`heroX` - x|:

| Test | Result |
|---|---|
| `heroY` > y + 75: the hero is lower | Nothing |
| `heroX` <= record x - 48, or `heroX` > record x + p2 + 80 | Nothing |
| `dist` < 56 | Attack |
| `heroX` = `lastHeroX` | `still` + 1. When it is exactly 20: walk. Else nothing |
| Else `still` = 0, `lastHeroX` = `heroX`, and: | |
| - the hero comes nearer, and the distance to the limit of the area it looks to is under half of p2 | Stand |
| - the hero comes nearer, otherwise | Walk |
| - the hero goes away, `dist` < 108 | Stand |
| - the hero goes away, `dist` >= 108 | Somersault, 2 pixels per step, `jump` = 1024 |

- **Attack**: if it looks away, turn first. Else the standing picture with `t` = 10.
- **Somersault**: if it looks away, mode "stand" and turn. The jump needs a new decision.
- **Stand** and **Walk**: nothing if it is already so. Else `t` = 10. Walk goes forward, wherever the hero is.
- The half of p2 is a logical shift, and the area for the hero is wider by 48 pixels on the left and 80 on the right.

There is no random choice. The behaviour follows the moves of the hero.

`media/videos/stage10_boss.avi` shows the whole fight with the helmsman. He stands at the wheel until the first hit, then goes back
and jumps over the hero. Hits at the video frames 66, 178, 287, 395 and 501, each with a flash of 9 frames, one on two. The sixth
kills him about frame 709, and the screen is black at 858: 150 frames later. The hits are 106 to 112 frames apart, more than the
98 frames of "hurt" and "somersault" (33 + 65), during which he ignores them.

### 82 Flugdrache

The dragon of the hero, in 6_1 and 6_e. Created at the start of 6_1 and after each death there (3485-3489), and once by the
switch to 6_e (3588-3590). It starts at (`heroX`, `heroY` - 72) (21345-21348).

**First step** (21359-21388): `fakeGround` = 16384, so no ground. It creates 3 attached parts, enemies 1, 2 and 3, at its place.
The last one is the saddle, the only part the hero can stand on. Then point 5.

**Next steps**:

1. `whatFireball` goes to the next of 0, 1, 2 (21398-21402).
2. In 6_e (21404-21446): limits near the metal dragon. `d` = x - 400. If `d` >= 0:
   - y < 170 and the joystick is not to the left: `speedX` of the hero = 0;
   - y >= 170: `m` = `d` + 170, at most 300. If y = `m`, going up is cancelled. If y < `m`, the dragon and its parts are put at
     y = `m`.

   There is no shot in 6_e.
3. In 6_1 (21448-21488): the shot counter, 10 at the start, loses 1. Below 0: it becomes 20 and a fire ball starts. So the first
   one comes 11 steps after the creation of the parts, then one every 21 steps, without any button. Fire ball: type 86, number
   0, 1, 2 in turn.

| Order of the joystick | Position added | Own vertical speed |
|---|---|---|
| None | 80, 47 | 0 |
| Up | 75, 42 | 1.5 up |
| Down | 75, 52 | 1.5 down |

4. y >= 324 cancels "down", y <= 83 cancels "up" (21490-21497). The animation advances every third step. x = whole part of
   (`heroX` + `speedX`) + whole part of `forceX` - 42 (21505-21510).
5. y moves by 2 up or down by the order. "Down" wins if both are set. The limit of point 2 replaces it. It is drawn
   `realSchweben` lower (21520-21542).

**Parts** (11832-11894). Each has the same vertical move, the same x, the same limit. Every third step the animation advances
and their counter `k` + 1. For the saddle only:

- in these steps, `flying` is set if the hero stands on the saddle, else cleared; `k` = 13 becomes 0; y moves also by
  `saddleY[k]` **upwards**;
- every step, `dracheOffset` = `offsets[k]`;
- `realSchweben` is not added.

| `k` | 0 | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 | 11 | 12 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `saddleY` | -1 | 1 | 1 | 1 | 1 | 1 | 1 | 0 | -1 | -1 | -1 | -1 | -1 |
| `offsets` | -1 | 0 | 1 | 2 | 3 | 4 | 5 | 5 | 4 | 3 | 2 | 1 | 0 |

The hero follows as on any platform ([collisions.md](collisions.md)).

### 89 DracheHead, the metal dragon

Boss of 6_e, at the record (460, 193). It has no hit points: the hero wins by striking the lantern (type 101). Contact with the
head hurts. The hero can only strike it during its attack, which makes it go back.

**Start** (21585-21602): the 15 points of the neck are set to (record x + 44, record y + 22). Wander = 0, heading = 0, pause =
0, beam counter `b` = 100. In its first step it creates 6 neck parts (type 25) and goes on (21609-21635).

**Each step**:

1. If `enemyHitPoints` = 0: explosion, end (21644-21646).
2. The flash counter loses 1, in the first step of a frame only (21649-21654).
3. State, see the table. It gives the ideal point (`ix`, `iy`).
4. **Wander** (21827-21863), for x and y apart: the value moves by 1 towards its target. When it is equal, a new target from -64
   to 63 is drawn at random and the value stays for this step. `ix`, `iy` += value >> 2.
5. **Move** (21869-21903): x by 1 pixel towards `ix`, 3 in the attack: it can pass it and come back. y by 1.5 towards `iy`,
   without passing it.
6. Point 0 of the neck = (x, y). The head is drawn and tested at (x - 36, y - 22) plus the offset of the picture (21909-21917).

| State | Enters when | Each step | Leaves when |
|---|---|---|---|
| Watch (21728-21819) | Start, end of the others | `iy` = `specialHeroY` - 30. `h` = \|`iy` - record y\| >> 1 (logical). `ix` = record x + `h` - 20. This point is remembered. Head turned, below | |
| Attack (21711-21726, 21749-21781) | Pause = 0, `ground` >= 0 and the hero neither jumps nor hangs: he stands on the ground, not on an object | `iy` = `heroY` - 30, `ix` = `heroX`. It can be hit | Hit: sound 7, flash counter 20. Or x > 600. Or \|`heroX` - x\| <= 20. Then: pause 150 steps (75 frames), cannot be hit |
| Beam (21660-21703) | Heading = 0 and `b`, less 1 per step, reaches 0. `b` stands still while the heading is not 0 | The ideal point is the remembered one. Opens the mouth for 24 steps, then creates the beam (type 98) and waits 65 steps more | 89 steps after its start: `b` = 50 + random 0 to 127 |

- The pause loses 1 per step, but not during the beam. During it the state is "watch".
- The beam has priority: its counter is tested first, even during an attack, and it stops the attack for 89 steps. The attack
  then goes on, but with the picture of "watch".

**Heading** (21789-21819), in "watch" only: wanted value = 48 if `heroX` > x, else 4 x ((`h` - 60) >> 3), or 0 if `h` < 60. The
heading moves by 1 per step. The picture is number (heading >> 2), 0 to 12.

**Neck** (3920-3931): once per frame, after both steps, for i from 1 to 11 in this order: point i = half of the
sum of its two neighbours, rounded down (logical shift), x and y apart. Point 12 stays at the start.
The 6 parts stand at the points 11, 9, 7, 5, 3, 1 (21614-21633,
11904-11916), without contact. They explode when `enemyHitPoints` = 0.

### 98 DracheBeam

Each step (21969-22001): the animation advances and the object is removed at its end, after 66 steps. x = the smaller, unsigned,
of (head x - 290) and (`screenX` + 16), y = head y, from the point 0 of the neck. It hurts from its 24th to its 41st step, 18
steps. The picture is 288 x 11 pixels.

The unsigned comparison makes a head at x < 290 give `screenX` + 16.

### 99 GranatenSchmeissa

Stage 6_e, at (528, 172). 100 hit points, counter `c` = 100. Contact hurts.

1. The animation advances (22046).
2. Flash counter not 0: it loses 1 in the first step of a frame. Else a hit: sound 7, flash counter 20, the strength is taken.
   At 0 or less it falls: animation "jump", no contact any more (22048-22068).
3. Falling: no movement. When `screenX` + 304 <= x, thus when it is right of the screen, it is removed and its record is free:
   **it comes back**, with 100 points (22072-22085).
4. Else `c` - 1 (22088-22120):
   - at 0: if `heroY` - 80 > y the throw begins, else `c` = 1 and it tries again in the next step;
   - at -36: the grenade is created, with the height `heroY` - 30 of this moment. `c` = 50.

A throw takes 36 steps and the next one begins 50 steps later if the hero is low enough. Flashing does not stop it.

### 100 Granate

Starts with 2 pixels per step down. Each step (22177-22206): the speed grows by 0.09375. If y >= the height received: explosion
(type 70) and sound 12, always, end. Else it moves by the speed and 1 pixel to the left.

It does not hurt itself, only its explosion.

### 101 Laterne

Stage 6_e, at (512, 192). It is the life of the boss: `enemyHitPoints` if it is >= 0, else 4 (22249-22253). So the hits stay
when the hero dies. It counts hits: the strength does not matter.

1. **Hanging** (22262-22279): when `heroY` is exactly 208 and the hero hangs on a rope, it takes the animation "warn" and cannot
   be hit. Else the normal one, and it can be hit.
2. **Last explosions** (22283-22306): the counter `e`, if not 0, loses 1. While `e` > 20000 an explosion every 4 steps, then
   every 32 steps: enemy 17 (type 53) at (x - 30, y + 10), to which that type adds a random offset.
3. **Retreat** (22311-22322): the counter `s`, if not 0: `forceX` = -4, `s` - 1. When it is then <= 0: `s` - 1 again, `forceX` =
   0, `noGround` = off. The speed of the screen does not jump to -4: it moves by 1/16 pixel per frame towards `forceX`
   ([camera-display.md](camera-display.md), case A). So the retreat starts slowly, is near 3.3 pixels per frame after 53 frames,
   and slows down as gently.
4. The animation advances.
5. **Flash** (22326-22342): if the counter is not 0 it loses 1 in the first step of a frame. Then the 16 colours of the map are
   replaced, if the counter is odd, by the table below, else by the normal ones. The whole scenery so blinks.
6. Else, **hit** (22347-22373): sound 25, earthquake 16, flash counter 20, hit points - 1, copied in `enemyHitPoints`.
   - Not 0: `s` = 106, `dir_flag` and `noGround` on: the hero has no ground and the screen is told to go back for 106 steps, 53 frames. The lantern can be hit again as soon as its flash is over: `s` starts again at 106.
     The contacts of the hero are off ([collisions.md](collisions.md)).
   - 0: `e` = 20140, `happyRequest` = 200, `loadAfterHappy` = 12, music 2 starts. Head and neck explode in the next step. Stage
     12 (7_1) is loaded after the celebration.

Flash colours, entries 0 to 15 (22382-22383): `000 cff 7ee 5cc 5aa 388 066 da0 b60 930 164 5ff 0df 09c 610 420`.

**From where it can be hit.** The lantern tests nothing but its mark "hit" (22347): any stroke whose box meets its box counts,
from the deck, in the air, during the fall of a retreat (the hit test still runs with `noGround`, 28254-28255) and from the
saddle. The stroke of the saddle is the type 11, with the box `heroX` + 16 to + 46, `heroY` - 65 to - 35, always to the right
([hero-fight.md](hero-fight.md)). Only the hanging hero at line 208 is refused. Whether the saddle can come close enough is
a matter of places: the limits of the dragon near the boss are in "82 Flugdrache", point 2. Not seen in a recording: in
`media/videos/stage11_boss.avi` the hits come from the deck and from the fall.

**Phases of the fight**

| Phase | Condition | Boss | Transition |
|---|---|---|---|
| Flight | The hero is on his dragon | Watch, beam | He jumps to the platform |
| Assault | He stands on the ground of the map | Attack at 3 pixels per step, pause of 75 frames after each. Grenades if he is low enough | He strikes the lantern |
| Retreat | `forceX` = -4 for 53 frames after the last hit, then slowing down | Watch, beam | Back to the flight, with one hit point less |
| End | 4th hit | Explosions | Stage 12 |

`media/videos/stage11_boss.avi` shows the first three phases. The hero jumps from his dragon to a claw, then to the deck, and
strikes with the downward stroke. One frame is 2 video frames there:

| Seen | Video frames | Rule |
|---|---|---|
| First hit on the lantern: the scenery blinks, 2 video frames on and 2 off | 745 to 782 | Flash 20 |
| The deck slides to the right, 2 pixels per frame after 32 frames | 745 to 817 | Speed + 1/16 per frame, so n x n / 32 pixels. Measured within 4 pixels, the earthquake included |
| Second hit, during the retreat | 819 | The lantern can be hit again |
| The hero falls through and lands on his dragon | About 893 | `noGround` |
| A beam alone on the screen | About 1061 to 1126 | 66 steps |

The video ends there, with 2 hits left. `media/videos/stage11_boss_destroyed.avi` shows the end:

| Seen | Video frames | Rule |
|---|---|---|
| Last hit but one | 467 to 504 | Flash 20 |
| Last hit: head and neck explode, then explosions go on until the load | 561 | `e` |
| The hero rides his dragon again, **without celebrating**, for more than 300 frames. The joystick works | About 650 to 980 | See below |
| Celebration, standing in the air beside the saddle | 985 to 1183 | 200 steps, 1 per video frame |
| Black, then the load | 1184 | |

**The victory waits.** The celebration needs `landed` = 0. A landing sets it to 10, and only a hero who stands, walks or kneels on
something brings it back to 0 (27242, 27286, 26483). The riding hero skips that code (27022-27043). So after a last hit given in
the air, the stage does not end while he just rides. "Down" ends the wait, since it clears `landed` (26483).
The modern routine does not wait: D5 in DEVIATIONS.md.

### 86 FireBall

Fire ball of the hero's dragon, 6_1 only. Animation part 1, 2 or 3 for straight, up, down (22425-22431).

Each step (22438-22475):

1. Removed if x > `screenX` + 280, or if it touched an enemy in the step before.
2. If its number is `whatFireball`, it is the one tested against the enemies after this step ([collisions.md](collisions.md)).
   Each fire ball so is tested in one step out of three.
3. The animation advances.
4. It moves by 6 + `forceX` to the right: 13 pixels per frame. Vertically by its own speed **plus** 2 up or down with the order
   of the joystick: it follows the dragon.

It is not stopped by walls. One fire ball can hit several enemies in the same step.

### 83 ReitFlugi1

Stage 5_1, created by generators. Parameters: p1 number of shots, p2 pause, p3 and p4 distance to fly. 35 hit points.

First step (22530-22542): aims at (x + p3, y + p4) at 4 pixels per step. `n` = `dist` >> 2. Goes on.

1. If x + 50 < `screenX`: removed (22544-22551). The animation advances, then hit rule B.
2. All speeds below are relative to the screen: `forceX` is added.

| Phase | Movement | End |
|---|---|---|
| Arrive (22563-22568) | Aimed speed | After `n` + 1 steps |
| Attack (22579-22590) | 1 to the left | One shot (type 85) at once, then one every p2 + 1 steps. Over after p1 shots |
| Leave (22572-22577) | 2 to the left, 2 up | Removed at the left of the screen |

While hit rule B holds it, it stands still in the map, so it slides by 3 pixels per step to the left of the screen.

### 84 ReitFlugi2

Stage 5_1. Parameters: p1 distance, p2 first angle (512 for a turn), p3 turn between two shots in 1/16 of an angle unit, p4
speed of the shots in 1/16, p5 pause, p6 number of shots. 10 hit points. It goes to the right if its record x < `heroX`, else to
the left with the second animation (22676-22680).

1. The animation advances, then hit rule B. Speeds are relative to the screen.
2. **Fly** (22696-22706): p1 - 2 per step. While it is >= 0: 2 pixels forward.
3. **Attack** (22708-22723), no movement: counter - 1. Below 0: counter p5, one shot, angle = (angle + p3) mod 8192, number - 1.
   The first shot is in the first step of the attack, the next ones every p5 + 1 steps.
4. After the last shot: 2 pixels forward per step, until it leaves its window.

Shot (22734-22749): `a` = angle >> 4. Speed (sin(`a`) x p4 / 16, -cos(`a`) x p4 / 16): 0 is up, 128 right, 256 down, 384 left.
In 16.16: (table value x p4) >> 2, with the sign of the sine changed before the product.

### 85 DragonBall

The falling shot of type 83. Contact does not hurt, only its explosion (22806).

1. The animation advances. If it was hit: normal explosion, end (22818-22822).
2. Ground at the middle of its box, from y + 16, over 2 tiles. If y + 16 > ground: explosion of type 70, end (22825-22839).
3. 2 pixels to the left, relative to the screen. Falls with 0.125 per step more, at most 4 (22842-22856).

### 90 FlyShadow

Stage 6_1. No parameter used. 10 hit points. The animation advances, then hit rule C. Then (22928-22942): angle + 4, starting
from 128, x moves by 2 to the left relative to the screen, and it is drawn and tested at y + 64 + (sin >> 8): from 0 to 128
under its record, a wave of 128 steps, 64 frames. It moves 4 pixels per frame on the screen.

### 91 ShadowBoss

Stage 6_1, 10 of them, at several places. In spite of its name it is no boss: it ends no stage and shares no hit points. 150 hit
points. The animation advances, then hit rule C. Movements relative to the screen.

| Mode | Each step | Next |
|---|---|---|
| Choose (23068-23090), not a mode of its own: done in the first step and at the end of each spell | Place number `i` = 0, 1, 2: target = (`heroX`, `heroY`) + table, aimed at 2 pixels per step, `n` = `dist` >> 1, then `i` + 1 | Move. With `i` = 3: flee |
| Move (23031-23040) | `n` steps of movement, then 29 steps of rest | At the 30th: spell, counter 25, animation "attack" |
| Spell (23042-23051) | No movement. 25 steps after the start: 5 magic fires and sound 58 | End of the animation, 40 steps after the start: choose |
| Flee (23053-23057) | 2 to the left | Leaves the screen |

| `i` | Place from the hero |
|---|---|
| 0 | 0, -120 |
| 1 | 130, -90 |
| 2 | 60, -105 |

The target is fixed when it is chosen. After three spells it leaves.

| Magic fire | x | y, per step |
|---|---|---|
| 1 | -1 | +3 |
| 2 | -0.25 | +3 |
| 3 | -1.75 | +3 |
| 4 | -1 | +4 |
| 5 | -1 | +2 |

### 92 FeuerKotzer1

Stage 6_1. Parameters: p1 pause, p2 number of shots, p3 speed of the shots in 1/16. 150 hit points. The animation advances, then
hit rule C. Movements relative to the screen (23212-23258).

| Phase | Each step | End |
|---|---|---|
| Arrive | 2 to the left | x <= `screenX` + 240 |
| Shoot | Angle + 4, no horizontal movement. Counter - 1, below 0: counter p1 and one shot to the left. The first at once, then every p1 + 1 steps | p1 + 1 steps after the last shot |
| Leave | 2 to the left | Leaves the screen |

It is drawn and tested at y + ((sin >> 8) >> 1), +-32 pixels. A shot starts from the height of the step before.

### 93 FeuerKotzer2

Stage 6_1. No parameter used. 150 hit points. It looks to the right at the start. The animation advances, then hit rule C.
Movements relative to the screen.

| Mode | Each step | Next |
|---|---|---|
| Choose (23458-23500), in the first step and after each attack | Place `i` = 0, 1, 2: target = (`screenX`, `screenY`) + table, aimed at 2 pixels per step, `n` = `dist` >> 1, `i` + 1 | Move. If the target is behind it: turn, then move. With `i` = 3: flee, after a turn if it looks to the right |
| Move (23381-23407) | `n` steps of movement, then rest | At the 10th step of rest: attack, after a turn if the hero is behind it |
| Attack (23409-23421) | Shots 10, 30 and 50 steps after the start, aimed at (`heroX`, `heroY` - 22) with 2 pixels per step | 60 steps after the start: choose |
| Turn (23429-23435) | 20 steps, no movement | The mode chosen before |
| Flee (23423-23427) | 2 to the left | Leaves the screen |

| `i` | Place on the screen |
|---|---|
| 0 | 30, 20 |
| 1 | 240, 160 |
| 2 | 250, 30 |

In the turn before the flight the direction is changed before the animation is chosen, in the others after (23396-23397,
23484-23485, 23492-23497). So this one plays the turn from left to right although it turns to the left.

### 94 QuerDurch

Stage 6_1. No parameter used. 10 hit points. The x of its record only says when it appears: its first step puts it at `screenX`
- 64 (23579-23583). Hit rule C with 9. Relative to the screen:

1. **Enter** (23611-23621): 2 to the right per step while x <= `screenX`. The step that finds it inside still moves, and sets
   the counter to 50. The animation does not advance.
2. **Rest** (23624-23625): 49 steps without movement nor animation.
3. **Charge** (23626-23632): sound 59 if visible in the first step, then 4 to the right per step with the animation, through the
   screen.

It so comes from behind the hero, at the height of its record.

### 95 FlyingMine

Stage 6_1. No parameter used, but some records have an initial delay. 115 hit points. It stands still in the map: it goes 1
pixel per frame to the left on the screen. Contact hurts.

1. The animation advances, then hit rule C with 9. When it dies it explodes as in 3.
2. **Not lit** (23715-23735), in the second step of a frame only: if |`heroX` - x| + |`heroY` - 22 - y| <= 70: lit, last
   picture, fuse 20, flash counter 7.
3. **Lit** (23709-23714): fuse - 1. Below 0, 21 steps after: five explosions (type 96) and end.
4. Angle + 8. Drawn and tested at y + (sin >> 12), +-4 pixels, 64 steps for a wave (23739-23748).

| Explosion | Offset from x, y + bob | Delay |
|---|---|---|
| 1 | -8, -8 | 1 |
| 2 | -26, -26 | 8 |
| 3 | 10, -26 | 16 |
| 4 | 10, 10 | 24 |
| 5 | -26, 10 | 32 |

### 97 MagicFire

Moves by the speed given by type 91, relative to the screen. Removed if x + 32 < `screenX` (23838-23844), or by its window. It
hurts and cannot be destroyed.

### 96 BadExplo

Each step (23891-23905): delay - 1. While it is > 0, waits. At 0: sound 12 if visible. From then on the animation advances, and
the object is removed at its end, in step (delay + 32). It does not move.

It hurts from its creation on, also during the delay: its first picture has no visible pixel but a box of 16 x 16.

## Events

| Event | Effect |
|---|---|
| Contact with a type that hurts | One heart and a push: [hero-fight.md](hero-fight.md) |
| Death of the hero in 5_e, 6_1 or 6_e | The records are not freed (3441-3449): the killed enemies stay dead. `enemyHitPoints` stays. In 6_1 the dragon is created again (3485-3489) |
| Death of the hero in 5_1, 7_1 or 7_2 | All records are freed (3441-3448, 6593-6601): all enemies come back |
| Helmsman beaten | Celebration of 150 steps, 3 seconds, then stage 11 |
| Lantern at 0 | Celebration of 200 steps, 100 frames, 4 seconds, then stage 12 |

The two celebrations begin once the hero has landed and lose 1 each time he is moved (26078-26094), so twice per frame in 6_e.

## Edge cases

Bugs and limits of the original, to keep.

| Where | Effect |
|---|---|
| 24706, 24723, 19539-19545 | A Killer chooses its first direction from the x left in the slot by the object before, because its own x is written later. It corrects itself by a turn when it begins to decide |
| 18861-18870 | When the laser goes off it removes its parts but keeps the link to them. If it is then destroyed or leaves the list before the next shot, the link is followed: whatever now uses these slots explodes or disappears |
| 18850-18854 | During the burning, the cut of the drawing is updated on flash B, not on the beam, which keeps the one of its start. Above a hovering ground the end of the beam does not follow |
| 22314-22321 | After the retreat `s` is -1, then -3, -5...: it never equals -20, the value that should stop it. So `forceX` and `noGround` are cleared in every step until the next hit. Without a hit, `s` wraps around to 32767 after 16,384 steps (8,192 frames, 5 min 28 s) and a retreat of 32,767 steps begins, this time without `noGround` |
| 414-419, 22317 | When a retreat ends in the second step of a frame, the main loop puts back the `forceX` of the first step, -4. The screen is told to go back for one frame more |
| 22355-22373 | The lantern can still be hit after its 4th hit, if the hero is not celebrating yet. It then has -1 and starts a retreat |
| 17565-17576 | A stone that falls into the water keeps its fall speed, and has it again if the water goes away |
| 17824-17825 | Division by 0 if the target is exactly on the object: the ghost (17767), type 93 (23469, 23517), type 91 (23079), type 83 with p3 = p4 = 0 (22537). The machine stops |
| 23706, 23714, 23899 | The mine and its explosion report that they still exist after their removal. They are moved once more but not drawn: no visible effect |
| 22920, 23014, 23362 | At the death of types 90 to 93 a variable is added to y. For 91 and 93 it is the number of the place. The explosion is placed from the box, so it does not show |
| 18358-18363 | If there is no free slot for the stone, the catapult is attached to itself |
| 21478-21480 | For the creation of a fire ball the world is 0 for a moment, so that it can use the 4 front slots which world 6 keeps free (6768-6771) |

## Hardware

| Dependency | Equivalent |
|---|---|
| Random numbers | Generator of the game ([game-loop.md](game-loop.md)). In this document only the metal dragon (wander, beam pause), the dust of the laser and type 53 use it, plus the homing of type 19 |
| `fastCPU` | Only the dust of the laser. Off on the 68000 of the reference configuration |
| Colours of the lantern written in the copper list | Change of the palette of the map for the frame |

## Display between steps

- In world 6 only the state after the second step exists for the display. Interpolate between two frames, not between two steps.
- All positions can be drawn in between, including the wave offsets of types 59, 61, 90, 92, 95 and the jump of type 76.
- Not in between: creation and removal of any object, type 94 in its first step, type 71 in its first step (x aligned), type 59
  when it is put on the ground or on the water, the x of type 98 when it changes from one bound to the other, the first link of
  the neck at the start.
- The flash of objects and the blinking colours of type 101 belong to the steps.

## Not established

| Point | What would settle it |
|---|---|
| Exact path of the neck: from the code only | A trace |
| Edge case of the laser (parts followed after the burning): how often it is seen | A recording, or a trace with a laser destroyed between two shots |
| Late retreat of the lantern after 5 min 28 s | A trace of 6_e left alone after one hit |
| Whether a Killer is seen looking the wrong way when it appears | A trace: it depends on the order of the objects before |
| Why type 64 and the records of types 59, 65 and 68 have parameters that the code does not read. The records may come from another version | Not needed for the port |
