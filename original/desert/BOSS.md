# Boss of the Desert: the giant of bones

The skull of a horned beast rises from the sand of a table of rock, and the bones that lay under it fly to their places: ribs,
arms with claws, legs. It walks to the hero, strikes the ground with a hand, later spits bones, and falls to pieces twice before
it dies. Everything is drawn and computed by [tools/Desert.java](Desert.java) (`Boss`, `Fight`); nothing was played:
the rules are a proposal, written so that the boss code of the game fits.

![The moves](boss/moves.png)

Rows: rise, assemble, stand, walk, slam, spit, hurt, fall, die. `boss.mp4` shows a whole fight in the dusk, with a hero who
knows it: 852x480, 50 pictures per second, no sound. Each theme has `preview-boss.png` and `stage-boss.png`.

## Which kind of boss

| | Swamp, boss 1 | Volcano, boss 4 | Castle, boss 7 | Giant of bones |
|---|---|---|---|---|
| Made of | Tiles of the map | A head and 12 parts, each with its own animation | Several beings in turn, the last with 8 parts | A skull and 13 parts, each with its own animation |
| Can be hit | Only at one moment of its attack | The head, always | Each being its own way | The skull, always |
| Hurts | Body, eggs, chicks | Head, hands, feet | Balls, platforms, shots | Skull, hands, feet, thrown bones |
| Changes with its hit points | Colours | No | Colours | Falls to pieces at each third, then is faster |

The choice is **the simple rule of the volcano, with one opening**. The skull is the only target and can always be hit, so the
player understands the fight at once. But it stands too high for a stroke from the ground: the hero has to jump at it between
two hands that hurt, or to climb the stones and fall on it with the downward stroke. Once per turn the boss itself gives the
easy way: after its hand has struck the ground it stays bent for half a second with its skull low, in reach of the stroke
upward. A phase that cannot be hit at all, as in the swamp, was not kept: there the player waits; here he chooses his risk.

Against the strokes of [specs/hero-fight.md](../../docs/reference/specs/hero-fight.md), heights above the ground:

| Stroke | Reaches | Skull when it stands, 79 to 125 | Skull after the slam, 42 to 88 |
|---|---|---|---|
| Up | 45 to 72 | No, 7 lines short | Yes |
| Spin | 35 to 60 | No | Yes |
| Forward, leg sweep | Up to 38 | No | No |
| Jump | 20 to 70 above the feet | Yes, from a jump of 9 lines or more | Yes |
| Downward, 1.5 times the strength | From above | From a stone | From a stone |

## Parts

14 objects, drawn in this order from the back to the front. `boss/parts.tsv` gives their sizes and the point of each picture
that the animations place; `boss/<part>.png` holds the pictures of a part side by side.

| Part | Picture | Pictures | Hurts | |
|---|---|---|---|---|
| `foot-far`, `foot` | 48x32 | 1 | Yes | Flat on the ground |
| `shin-far`, `shin` | 32x32 | 8, 5 | | One picture per angle |
| `thigh-far`, `thigh` | 32x32 | 5, 9 | | |
| `hand-far`, `hand` | 48x48 | 8, 16 | Yes | Two thin bones and three claws |
| `arm-far`, `arm` | 48x48 | 8, 16 | | |
| `pelvis` | 48x32 | 1 | | |
| `chest` | 64x48 | 1 | | Spine and ribs |
| `jaw` | 64x32 | 1 | | Hangs from the skull and opens by moving down |
| `skull` | 96x96 | 2 | Yes, and it is the only part that can be hit | The second picture has a light in the eye: slam and spit |

The limbs do not turn: each has a picture for the angles it takes, 16 at most, and the next bone starts where
the picture ends. The far limbs are the same drawings, darker. All parts use the 7 colours of the tiles, as the monsters.

`boss/animations.tsv` has one line per part and move: the picture of each frame, and the place of its corner, `x,y`, from the
middle of the feet on the ground line, when the boss looks left. Looking right: mirror the picture and take `-x - width`.

| Move | Pictures | One picture lasts |
|---|---|---|
| `assemble` | 30 | 1 frame |
| `stand` | 20, in a loop | 1 |
| `walk` | 30, in a loop | 1 |
| `slam` | 60 | 1 |
| `spit` | 40 | 1 |
| `hurt` | 20 | 1 |
| `fall` | 50, then the last one stays | 1 |
| `die` | 150 | 2 frames, as the death of boss 4 |

`boss/bone.png`: the thrown bone, 8 pictures of 32x32, one every 3 frames.

## Numbers

| | Value | As |
|---|---|---|
| Hit points | 360 | Boss 4 has 400 |
| A hit | Hit points - strength of the stroke, flash of 21 frames; no hit counts while it flashes | Boss 4 |
| Falls to pieces | When the hit points reach 240, then 120 | New |
| Wait between two attacks | 60, 40, 24 frames: before the first fall, after it, after the second | |
| Walk | 1, 1.5, 2 pixels per frame | Boss 4 walks 2 |
| Rise | 140 lines, 1 per frame, the skull cut at the ground line | Boss 4: 124 |
| Hand on the ground | 66 pixels in front of the middle of the feet | |
| Ends of the walk | 96 pixels inside each end of the table: the middle of the feet at 128 and 448 of the map | New, so that the hand finds the rock |
| Thrown bone | Leaves the mouth 40 in front and 72 up; speed up 1.75, then 0.25 more downward each frame; speed forward = distance to the hero / 32, between 1 and 4 | The eggs of boss 1 fly this way |

With the strengths of the game the fight takes 12 strokes or 8 downward strokes with the sword 3, 9 or 6 with the sword 4. A slam
leaves time for two hits: the skull is low for 24 frames and rises for 10, and the flash lasts 21.

## Each frame

1. Flash counter - 1 if not 0.
2. A stroke on the skull, when the flash counter is 0 and the boss is not rising, assembling, fallen or dying: hit points -
   strength, flash 21. At 0 or less: `die`. Else if they reach the next third: `fall`. Else, in `stand` or `walk` only:
   `hurt`. In `slam` and `spit` the move goes on.
3. The thrown bones fly; one that reaches the ground line is erased with an explosion.
4. The move:

| Move | Work | Exit |
|---|---|---|
| Rise | Only the skull and the jaw, 140 lines under their place, 1 line up per frame. Can be hit: no. Hurts: yes | After 140 frames: `assemble` |
| `assemble` | The 12 other parts go from the heap to their places | 30 frames: `stand`, with the wait of its third |
| `stand` | Wait - 1 | Wait below 0 at the end of a loop: it turns to the hero, `walk`; `slam` at once if it is past the end of the walk on that side |
| `walk` | Forward at its speed. It does not turn | Every 15 frames: if a bone is due, the first fall is past and it has walked 30 frames, `spit`. Else if the hero is 72 pixels away or less, or after 150 frames, or past the end of the walk on its side, `slam`. A slam makes a bone due, a spit clears it |
| `slam` | Frames 0 to 19 the near arm rises above the skull; 20 to 25 it comes down; frame 26: earthquake of 16, as a landing of the statue of the last stage, and effect 10; 26 to 49 the boss stays bent, the skull low; 50 to 59 it stands up | 60 frames: `stand` |
| `spit` | The jaw opens; frame 14: a bone is thrown; after the second fall another one at frame 24 | 40 frames: `stand` |
| `hurt` | The skull is thrown back | 20 frames: `stand`, the wait as it was |
| `fall` | The parts drop in a heap and lie. Cannot be hit, does not hurt | 150 frames: `assemble`, then everything is faster |
| `die` | The bones whirl wider and higher, the skull shakes and goes back into the sand, 300 frames | Then every bone explodes; end of the stage as after boss 4 |

So the fight goes: walk, slam, wait, and from the first fall on a spit from afar before each slam. The boss never uses a random
number, as boss 4.

## Boxes

Proposed, from the pictures, around the point that the animations place:

| | Box |
|---|---|
| Skull, hit and hurt | 34 left to 32 right of its point, 24 above to 22 below |
| Hand | A square of 24 around the tip of the claws: the point of the picture, plus 20 pixels in the direction of the bone |
| Foot | The lower 12 lines of its picture, 32 wide |
| Thrown bone | 16x16 in the middle of its picture |

## The place

`stage-boss`: a table of rock 32 cells wide between two pits of quicksand, 36x16 cells, built with the tile set. Four floating
stones: two at 3 cells above the ground, two at 6. From a high one the hero falls on the skull, which is 125 lines up when the
boss stands. To fall in the quicksand is to die, so the pits are the cage of the fight.

`stage-boss-objects.tsv`: the hero starts 152 pixels from the left of the map and the boss rises at 400; the video has them at
150 and 400. The boss does not turn while it walks, so a hero who jumps over it would lead it off the table: the ends of the walk
prevent it. `verify` plays 20,000 frames in each third with a hero who runs anywhere: the feet stay between 98 and 478, so the
hand always strikes the rock. In the fight of the video no walk reaches an end.

## What the game already has

- Boss 4 ([specs/bosses.md](../../docs/reference/specs/bosses.md)): a head that carries the hit points and parts created with it, each with
  an animation of the same name and length that holds its path; the rise from the ground with the picture cut at the ground
  line; the flash of 21; the death where the parts fly without hurting, one picture for 2 frames.
- The statue of the last stage: earthquake of 16 when it lands.
- The eggs of boss 1: an object thrown up that gravity brings down and that explodes on the ground.

New: the fall to pieces at each third, and the choice of the next attack by the distance.

## Music and sounds

Decided by the owner on 2026-12-22: the same music as the other bosses, and only sounds that the game has.

**Music.** `1_e`, the boss music of the swamp that boss 4 and the metal dragon also play ([specs/audio.md](../../docs/reference/specs/audio.md),
"Which music plays when"). `stage-boss` is a stage of its own, so it is loaded with the boss music as the boss stage of world 1:
song 0 from the start. When the boss dies: song 2 of the same module, the jingle of the bosses 1, 4 and 6, and 200 frames of
celebration once the hero stands on the ground. The music of the stages of the Desert is `music/desert`.

**Sounds.** With the boss music the game has the 14 common effects, on the instruments of its row "boss", and the effects of the
boss module: 21 to 25 and 46. The boss only uses those, so nothing has to be added to the module:

| Event | Effect | In the game |
|---|---|---|
| The skull breaks the sand, first frame of the rise | 22 | Boss 4 leaves the ground |
| The parts fly to their places, first frame of `assemble` | 8 | Enemies jump: only boss 1 asks for it |
| A foot comes down, pictures 0 and 15 of `walk` | 2 | Landing after a jump |
| The hand strikes the ground, frame 26 of `slam` | 10 | "Big enemies land": in the table of the game, never asked |
| A bone is thrown | 24 | "Grenade thrown": the same, never asked |
| A thrown bone reaches the ground | 12 | Small explosion |
| The skull is hit | 46 | Boss 4 is hit |
| It falls to pieces, first frame of `fall` | 21 | Boss 1 is hit: the same instrument as 46, lower and with a longer lock |
| It dies | 21, then 12 for the bones that explode | As the parts of boss 4 |
| The hero sinks in the quicksand | 9 | "Hero sinks in the water", one of the three effects the remake plays though the game never does (R34) |

Effects 10 and 24 get their first use here. All these are proposals for the ear of the owner: nothing was heard.

## Decided by the owner, 2026-12-22

- **Colours**: the boss keeps the 7 colours of the tiles, as the monsters.
- **Place in the story**: none yet, "maybe before lava, or before ancient town": the Desert is a free world for now. The 360 hit
  points are 12 strokes of the sword 3, the one the hero has before the lava. Before the ancient town he has the sword 2 at
  best: the same fight is 240 hit points, with the falls at 160 and 80.

## Left open

- The boxes and the numbers were not played.