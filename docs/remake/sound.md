# Sound of the remake

The effects of the original play on one voice, in the middle: each one cuts the one before. The remake keeps the one voice, places each effect
in the picture, and gives a sound to two effects of its ambience: the thunder and the drops. Three effects that the original has and never
asks are ready, and turned off. The stages whose music was written for the remake, which holds no effect of the play, play those of world 2.

## Scope

Covered: the voice of the effects, their side, the three effects 9, 23 and 57, the effects of a stage whose music has none, the sounds of the
ambience, requirement S6 ([requirements.md](../requirements.md)).
Elsewhere: the effects, their samples and priorities, the music ([audio.md](../reference/specs/audio.md)); the volumes and the sound test
([launcher.md](launcher.md)); what a network game sends ([network.md](network.md)).

Units: pixels of the view, steps of the play of 1/50 second; a side from -50 % (left) to 50 % (right), 0 in the middle.

Decided (owner): the effects of the play are the same in every view, with the option "Original game" (and the original display) or not; the
sounds of the ambience go with the ambience. One voice: an accepted
effect cuts the one before (2026-12-26). At most 50 % to one side, the effects of the hero in the middle (2026-12-25). The three effects are
kept in the code and turned off, as in the original (2026-12-26). A thunder and a sound of the drops, from the same synthesizer as
the other sounds (2026-12-26).

Taken without the owner, to confirm ([To be defined](#to-be-defined)): the module of sounds of the stages of Underworld and of the Desert
(2026-12-26).

Not kept: up to 4 effects together (asked on 2026-12-25, taken out on 2026-12-26 once heard). Several talismans taken in a row played the same
effect at full gain on several voices, and the sound seemed saturated.

## State

| What | Where | Default |
|---|---|---|
| Module of sounds in use | `sound.EffectService`, set by `sound.Sounds` at each song that starts, from `music/music.json` (`sound.MusicTable`) | None |
| Last effect accepted, its lock | `sound.SoundArbiter` | None |
| Voice: the effect that plays, its note, its side | `sound.AudioEffects` | Silent |
| The three effects turned on or not | `core.Events` (`setNewSounds`), for every play; nothing of the game and no option turns them on | Off |
| Sound of the ambience: the one asked in the step, the one that plays, the rest after a drop | `sound.AmbientSounds`, `sound.EffectService` | None, none, 0 |
| Rule of the side | `sound.SoundPan`, given by the play (`scene.PlayPan`) | The middle |

Nothing of it is saved, and nothing of it is read by the rules of the play: a sound never moves the play nor its random numbers.

## Constants

| Constant | Value | Meaning |
|---|---|---|
| `SoundPan.MOST` | 0.5 | Most of a side, at the edge of the view and beyond |
| `HeroSystem.SOUND_SINK`, `SINK_STEP` | 9, 25 | The hero sinks: the effect, the step of the drowning (of 50) |
| `NeckHead.SOUND_BEAM` | 23 | The beam of the metal dragon |
| `Mount.SOUND_SPIT` | 57 | A fire ball of the dragon of the hero |
| `AmbientSounds.DROP_REST` | 60 | Fewest steps from a drop heard to the next one |
| `AmbienceEar.THUNDERS` | 3 | Variants of the thunder |
| `ShownPlay.SIDE` | 50 | Most of a side sent to the guest of a network game |

## Each step

After the simulation, `sound.Sounds`:

1. Each effect asked in the step goes to the arbiter, with its side. It is accepted when its priority is at least that of the last one, or when the
   lock of that one is over. The last one accepted in the step is kept: one effect starts per step at most, in every mode.
2. The effect kept cuts the one that plays.
3. It plays at full gain on the side found when it was asked, and keeps this side to its end, even if its source or the view moves.
4. Once the pictures of the views have done their step, the sound of the ambience asked by them plays if the voice is free for it (below).

The music is apart: no effect cuts it.

## Effects of a stage

In the original a module of music holds the instruments of its effects (audio.md, "Which instrument"): the effects of a stage are those of
the module of its music, and the game keeps this rule (`sounds/sounds.json`, one module of sounds by module of music). The two modules
written for the remake hold no instrument of an effect of the play: no module of sounds is named `desert`, and the one named `underworld`
has the drop of the ambience only ([Sounds of the ambience](#sounds-of-the-ambience)). Each one names the module of sounds heard while it
plays: the member `effects` of its module in `music/music.json`, written by the sound converter (`convert.sound.SoundConverter`), read by
`sound.MusicTable`. A module without this member gives its own.

| Music | Stages | Module of sounds |
|---|---|---|
| `underworld` | `u-1`, `u-2`, `u-1-small`, `u-2-small` | `2-x` |
| `desert` | `d-1`, `d-2` | `2-x` |
| A module of the original | Every other stage; `u-e` and `d-e` play `1-e` | Its own |

Why `2-x`:

- The effects 0 to 13 (the hero, a hit, an explosion, the pickups, the water) have the same samples, byte for byte, in the modules `1-x`,
  `2-x`, `3-x`, `4-x`, `6-x` and `8-x`. Between these six, the choice changes nothing for them.
- The choice counts for the effects of one world only. The urchin of Underworld asks the effect 26, "small spider jumps", when it starts
  to hunt ([underworld.md](underworld.md), "Sea urchin"): only `2-x` has it. The monsters of the Desert ask no such effect.
- Both musics are made with samples of the modules `2_x` and `8_x` (`original/music/underworld.txt`, `desert.txt`): the Desert takes
  three of its four from `2_x`, Underworld one from each.

`8-x`, the module of the secret stage whose music Underworld played on `old`, would give the same sounds but for the hop of the urchin,
silent.

The module of sounds changes where a song starts (`Sounds.play`): a load, a continue, the next stage reached without a load, the song the
host of a network game sends to its guest. A boss part or a jingle played in one of these stages gives the module of its own music.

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

## Sounds of the ambience

Two effects of [themes.md](themes.md), "Ambience", are heard: a lightning of the ancient town and a drop of Underworld. Both are made as the
other effects: an instrument of a module of the game at a note of its period table, rendered by the converter as the player of the original
plays it (`convert.sound.AmbienceEffects`). They are two more rows of `sounds/sounds.json`, after those of the original.

| | Thunder, effect 73 of `3-x` | Drop, effect 74 of `underworld` |
|---|---|---|
| Instrument | 5, `Pau52`: the kettledrum of the music of the town, sample 4 | 10, `drop`, new: waveform 3 and volume table 5 of the module of Underworld |
| Volume of the instrument, of 64 | 38 | 6 |
| Note, period | 43, 1208 | 75, 190; the pitch goes up by up to three half tones |
| Notes heard | 43, 45 or 47, by variant | 75 for the largest size, 78, 82; the smallest size is silent |
| Length | 1.99, 1.77 or 1.58 s | 0.24, 0.20 or 0.16 s |
| File | `3-x/sample-04.wav` | `underworld/synthetic-note-75.wav` |

The instruments. `Pau52` is taken as it is: a rough stroke whose high tones go first, then a low roll down to silence. The other samples of the
module are short noises or chords. No instrument of the module of Underworld is a drop as it is: its `far`, "drop far away", plays another volume
table than the one its score made for it, and swells for a second. So the drop is a new instrument of the same player, made of a waveform and a
volume table of this module.

How loud, measured on the files, and on two effects of the play in each module:

| Sound | Length | Peak | RMS | Loudest 50 ms | Falls to a tenth in | Centre of the spectrum |
|---|---|---|---|---|---|---|
| Thunder, note 43 | 1.99 s | -4.5 dB | -13.8 dB | -6.7 dB | 1.84 s | 274 Hz |
| Explosion, effect 12 of `3-x` | 0.25 s | 0.0 dB | -9.5 dB | -6.5 dB | 0.25 s | 580 Hz |
| Small potion, effect 4 of `3-x` | 0.19 s | 0.0 dB | -6.1 dB | -4.2 dB | 0.19 s | 438 Hz |
| Drop, note 75 | 0.24 s | -22.7 dB | -29.3 dB | -26.0 dB | 0.24 s | 1455 Hz |
| Small potion, effect 4 of `1-e` | 3.15 s | -0.9 dB | -14.5 dB | -4.0 dB | 1.69 s | 842 Hz |

The quietest effect heard in the play, 46 of `4-x`, has its loudest 50 ms at -8.7 dB: a drop is 17 dB under it, and 15 dB under the effect 9,
turned off, at -11 dB. Picture: [sounds.png](../pictures/ambience/sounds.png).

When:

- A thunder starts in the step of its lightning, with the flash. Its variant comes from the shape of the bolt, never the one of the lightning
  before: no random number is drawn for it, so the weather of a stage is the same with or without sound.
- A drop is asked in the step of its splash, on a ground or on the water, when the splash is in the view. The smallest ones are silent, and a
  drop is heard 60 steps (1.2 s) or more after the one before: at most one in any second. In `u-1` and `u-2` about 25 are heard in a minute, of
  70 that end in the view.

The voice. These are sounds of the picture, not of the play:

1. One is played only when no effect of the play sounds and no lock holds; else it is forgotten, not delayed.
2. Any effect of the play cuts it at once. It has no lock and never goes to the arbiter, whose last priority stays as it was.
3. A thunder cuts a drop, and is chosen when both are asked in a step. A drop cuts nothing, a thunder does not cut another thunder.

The side is the place of the bolt or of the splash in its view, 50 % at most. With two views on one machine, one sound is played for both: of
those asked in a step, the one nearest to the middle of its view ("Two players").

They come and go with the ambience: none with the option "Ambience" off, in the original game or on the original display. The volume of the
effects applies. They are not events of the play: no rule reads them, and they are never sent in a network game, where each machine plays those
of its own view. Their two files are read at the load of the stage. A stage left stops them.

Two themes in a slide: only a part shown is heard, and the drop is read from the module `underworld` whatever the music and the module of
sounds in use, so it is heard in `u-e`, whose effects are those of `1-e`, as in `u-1` and `u-2`, whose effects are those of `2-x`
([Effects of a stage](#effects-of-a-stage)): there an effect of the play cuts a drop, as in any stage.

## Edge cases

- Outside the play (menus, sound test, cinematics), the effects are in the middle.
- An effect without a sample in the module of sounds of the stage is silent and cuts nothing: an effect of one world asked in a stage of
  another.
- A module of music that names no module of sounds and has none of its name leaves its stages silent: `StageEffectsTest#testEveryStage`
  refuses a stage file of the game in this case.
- A stage left, by its end or a load, stops the effect.

## Tests

| Test | Rules |
|---|---|
| `sound.AudioEffectsTest#testOneVoice` | One voice, full gain, the side, 50 % at most |
| `sound.EffectServiceTest`, `sound.SoundServiceTest` | Arbiter; the side of the effect kept |
| `scene.StageEffectsTest#testStroke` | A stroke of the hero in `u-1`, `u-2`, their small maps, `d-1`, `d-2`: the voice plays its sample of `2-x`; in `u-e`, `d-e` and `1-1`, the one of the module of the music |
| `scene.StageEffectsTest#testUrchin` | The hop of the urchin of `u-1`: the effect 26 of `2-x` |
| `scene.StageEffectsTest#testDrop` | A drop of `u-1` keeps its sample of `underworld`; a stroke of the hero cuts it with the one of `2-x` |
| `scene.StageEffectsTest#testEveryStage` | Every stage file that names a music: its module of sounds has the stroke |
| `sound.TracksTest#testEffects`, `sound.SoundFilesTest#testGameEffects`, `#testTable` | The module of sounds of a module of music: its own, or the one it names; refused without a name |
| `convert.sound.SoundConverterTest#testEffectModules` | `effects` written for the two modules of the remake only |
| `scene.PlayPanTest` | Side in one view, split screen, network |
| `scene.PlayPanTest#testOneAtATime` | Talismans taken in a row: one effect at a time |
| `scene.PlayMirrorTest#testSounds` | The guest hears the effects of the host on the sides of his own view |
| `core.EventsTest#testNewSounds` | The three effects off until turned on |
| `hero.HeroStateTest#testWater`, `#testSinkHeard` | Effect 9: off, silent; on, its step, accepted after the splash |
| `actor.boss.weakpoint.MetalDragonTest#testBeam` | Effect 23, off and on |
| `scene.World6FlightTest#testFireBalls` | Effect 57, off and on |
| `convert.sound.AmbienceEffectsTest`, `convert.sound.PaulaWaveTest#testVolume` | The files of the thunder and of the drop, their lengths, how loud they are beside the explosion, the same bytes at each run |
| `view.ambience.RainTest#testThunder`, `#testThunderPlace` | One thunder by lightning, in the step of its flash, at its place, another variant each time |
| `view.ambience.DropFieldTest#testTold` | Each drop that ends in the view, in the step of its splash, with its size and its place |
| `sound.AmbientSoundsTest` | The voice: never over an effect of the play, cut by each one, no lock, the same effects of the play with and without; thunder over drop; most drops in a second; the nearest of two views |
| `scene.PlayAmbienceTest` | 3-1, `u-1`, `u-2`: what is heard is what is seen, on its side; split screen; the events of the play; the end of a stage; a network game sends none |
| `scene.OptionsPictureTest#testAmbienceSounds` | None without the ambience nor in the original game |
| `scene.PlaytestViewsTest` | The routes of the original game: the same play, step by step |

## To be defined

| Question | Choice taken |
|---|---|
| The three effects: which ones to turn on, when, with an option or not | All off, no option |
| When the effect 9 is heard | In the middle of the drowning (step 25), for the reason above |
| Pickups, bite of a plant | Effects of the hero: in the middle |
| The other hero in a network game with one view by player | At his place in the view, not in the middle |
| Thunder: instrument, notes, how loud | `Pau52` at 43, 45 and 47, at the volume 38: its loudest part as loud as the one of the explosion |
| Drop: instrument, notes, how loud | A new one, at 75, 78 and 82, at the volume 6, about half of the 11 that the module gives to its `far`: low, as there are a lot of them (owner, 2026-12-26) |
| How sparse the drops are | The smallest silent, 1.2 s at least between two |
| Drops in `u-e`, with the music and the effects of the boss | Heard as in the other stages, when no effect of the play sounds |
| Where a stage whose music has no effect takes its effects from: a rule of the stage, or a member of the table of the music | The table of the music, `effects` of the module: one place for every stage that plays it, and nothing to do for a continue, a passage or a guest |
| Module of sounds of Underworld: `8-x` (the secret stage, whose music it played on `old`) or `2-x` | `2-x`: the same samples for the effects 0 to 13, and the only one with the hop of the urchin (26). To be heard by the owner |
| Module of sounds of the Desert, to choose by ear | `2-x`: nothing differs by ear between the six modules above for what its stages ask. To be heard by the owner |
| Effects of their own for these two worlds (a new sample for a monster) | None: only effects of the original |
