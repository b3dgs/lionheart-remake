# Sound of the remake

The effects of the original play on one voice, in the middle: each one cuts the one before. The remake keeps the one voice, places each effect
in the picture. Three effects that the original has and never asks are ready, and turned off.

## Scope

Covered: the voice of the effects, their side, the three effects 9, 23 and 57, requirement S6 ([requirements.md](../requirements.md)).
Elsewhere: the effects, their samples and priorities, the music ([audio.md](../reference/specs/audio.md)); the volumes and the sound test
([launcher.md](launcher.md)); what a network game sends ([network.md](network.md)).

Units: pixels of the view, steps of the play of 1/50 second; a side from -50 % (left) to 50 % (right), 0 in the middle.

Decided (owner): the sound is the same in every view, with the option "Original game" (and the original display) or not. One voice: an accepted
effect cuts the one before (2026-12-26). At most 50 % to one side, the effects of the hero in the middle (2026-12-25). The three effects are
kept in the code and turned off, as in the original (2026-12-26).

Not kept: up to 4 effects together (asked on 2026-12-25, taken out on 2026-12-26 once heard). Several talismans taken in a row played the same
effect at full gain on several voices, and the sound seemed saturated.

## State

| What | Where | Default |
|---|---|---|
| Last effect accepted, its lock | `sound.SoundArbiter` | None |
| Voice: the effect that plays, its note, its side | `sound.AudioEffects` | Silent |
| The three effects turned on or not | `core.Events` (`setNewSounds`), for every play; nothing of the game and no option turns them on | Off |
| Rule of the side | `sound.SoundPan`, given by the play (`scene.PlayPan`) | The middle |

Nothing of it is saved, and nothing of it is read by the rules of the play: a sound never moves the play nor its random numbers.

## Constants

| Constant | Value | Meaning |
|---|---|---|
| `SoundPan.MOST` | 0.5 | Most of a side, at the edge of the view and beyond |
| `HeroSystem.SOUND_SINK`, `SINK_STEP` | 9, 25 | The hero sinks: the effect, the step of the drowning (of 50) |
| `NeckHead.SOUND_BEAM` | 23 | The beam of the metal dragon |
| `Mount.SOUND_SPIT` | 57 | A fire ball of the dragon of the hero |
| `ShownPlay.SIDE` | 50 | Most of a side sent to the guest of a network game |

## Each step

After the simulation, `sound.Sounds`:

1. Each effect asked in the step goes to the arbiter, with its side. It is accepted when its priority is at least that of the last one, or when the
   lock of that one is over. The last one accepted in the step is kept: one effect starts per step at most, in every mode.
2. The effect kept cuts the one that plays.
3. It plays at full gain on the side found when it was asked, and keeps this side to its end, even if its source or the view moves.

The music is apart: no effect cuts it.

## Stereo

The side of an effect is the place of its source in the view, from left to right: 0 in the middle, 50 % at an edge, in proportion between them
and never more beyond. The height does not count. The source is the middle of the box of an actor, or the point given by the rule that asks.

In the middle whatever their place: the effects of the hero, that is his strokes, his wounds, his death, his fall in the water, his pickups, the
bite of a plant that eats him and the fire of his dragon. They carry the number of their player (`Events.heroSound`).

## Two players

The rule: an effect is heard at its place in the view of the player who hears it.

| Play | View of the rule | In the middle |
|---|---|---|
| One shared view (versus, co-op) | The shared view | The effects of both heroes |
| Split screen, one machine | The view that shows the source; if both or none do, the one whose middle is nearest | The effects of both heroes, each one in his view |
| Network, one view by player | The view of the player of this machine | The effects of his hero; those of the other hero at their place |
| Network, shared view | The shared view | The effects of both heroes |

A player whose hero is out of the play watches the view of the other one: the effects of this one are then in the middle for him.
"Nearest" counts the larger of the two distances to the middle, in half widths and half heights of the view.

The host finds the side for the view of the guest and sends it with the effect ([network.md](network.md), "What is sent").

## The three effects

They are silent, as in the original: heard on 2026-12-26, they seemed strange, the fire of the dragon the most, as it comes back at each
shot (owner). The code that asks each one is kept and tested, behind one switch, off: `Events.setNewSounds`. In a network game, the switch of
the host counts. Once turned on:

| Effect | Priority | When | Heard |
|---|---|---|---|
| 9 | 1 | Step 25 of the 50 of the drowning in the water, not in the lava nor in a plant | Every water that drowns |
| 23 | 0 | The metal dragon has kept its mouth open and its beam appears | Its fight, 6-e |
| 57 | 0 | Each fire ball of the dragon of the hero: he spits one every 21 steps by himself | 6-1; not in a boss part, where the dragon does not spit |

The effect 9 does not start with the splash (13): the splash has a higher priority and locks the arbiter for 20 steps, so the effect 9
would never be heard. At step 25 the lock is over, and its sample ends before the hero starts again.

The effects 23 and 57 have the lowest priority of the original: they never keep another effect from being heard, and one of them asked in the 20
steps after an effect of a higher priority is refused. After these steps, it cuts the end of the effect that still plays, as any other does.

The other effects with a sample that the original never asks (10, 20, 24, 32, 33, 42, 44, 47, 54) stay silent. Underworld plays the effect 24 for
a bubble ([underworld.md](underworld.md)).

## Edge cases

- Outside the play (menus, sound test, cinematics), the effects are in the middle.
- An effect without a sample in the module of the stage is silent and cuts nothing.
- A stage left, by its end or a load, stops the effect.

## Tests

| Test | Rules |
|---|---|
| `sound.AudioEffectsTest#testOneVoice` | One voice, full gain, the side, 50 % at most |
| `sound.EffectServiceTest`, `sound.SoundServiceTest` | Arbiter; the side of the effect kept |
| `scene.PlayPanTest` | Side in one view, split screen, network |
| `scene.PlayPanTest#testOneAtATime` | Talismans taken in a row: one effect at a time |
| `scene.PlayMirrorTest#testSounds` | The guest hears the effects of the host on the sides of his own view |
| `core.EventsTest#testNewSounds` | The three effects off until turned on |
| `hero.HeroStateTest#testWater`, `#testSinkHeard` | Effect 9: off, silent; on, its step, accepted after the splash |
| `actor.boss.weakpoint.MetalDragonTest#testBeam` | Effect 23, off and on |
| `scene.World6FlightTest#testFireBalls` | Effect 57, off and on |
| `scene.PlaytestViewsTest` | The routes of the original game: the same play, step by step |

## To be defined

| Question | Choice taken |
|---|---|
| The three effects: which ones to turn on, when, with an option or not | All off, no option |
| When the effect 9 is heard | In the middle of the drowning (step 25), for the reason above |
| Pickups, bite of a plant | Effects of the hero: in the middle |
| The other hero in a network game with one view by player | At his place in the view, not in the middle |
