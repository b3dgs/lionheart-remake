# Sound of the remake

The effects of the original play on one voice, in the middle: each one cuts the one before. The remake keeps the one voice, places each effect
in the picture, and gives a sound to three effects of its ambience: the thunder, the rain and the drops. A spike that rises
is heard in every world that has some, as in the first. Three effects that the original has and never
asks are ready, and turned off. The stages whose music was written for the remake, which holds no effect of the play, play those of world 2.

## Scope

Covered: the voice of the effects, their side, the three effects 9, 23 and 57, the effects of a stage whose music has none, the spikes, the
sounds of the ambience, requirement S6 ([requirements.md](../requirements.md)).
Elsewhere: the effects, their samples and priorities, the music ([audio.md](../reference/specs/audio.md)); the volumes and the sound test
([launcher.md](launcher.md)); what a network game sends ([network.md](network.md)).

Units: pixels of the view, steps of the play of 1/50 second; a side from -50 % (left) to 50 % (right), 0 in the middle.

Decided (owner): the effects of the play are the same in every view, with the option "Original game" (and the original display) or not; the
sounds of the ambience go with the ambience. One voice: an accepted
effect cuts the one before (2026-12-26). At most 50 % to one side, the effects of the hero in the middle (2026-12-25). The three effects are
kept in the code and turned off, as in the original (2026-12-26). A thunder and a sound of the drops, from the same synthesizer as
the other sounds; then a thunder louder by 30 %, and the sound of the spikes of world 1 in the worlds 5, 7
and 8 (2026-12-26). A sound of the rain that matches the one drawn, made after recordings of rain, in place of the single splashes
(2026-12-27). The stages of Underworld and of the Desert play the effects of the module of sounds `2-x`
([Effects of a stage](#effects-of-a-stage), 2026-12-26).

Not kept: up to 4 effects together (asked on 2026-12-25, taken out on 2026-12-26 once heard). Several talismans taken in a row played the same
effect at full gain on several voices, and the sound seemed saturated. The module of sounds `8-x` for Underworld, proposed beside `2-x`
(2026-12-26): the hop of its urchin would be silent.

## State

| What | Where | Default |
|---|---|---|
| Module of sounds in use | `sound.EffectService`, set by `sound.Sounds` at each song that starts, from `music/music.json` (`sound.MusicTable`) | None |
| Last effect accepted, its lock | `sound.SoundArbiter` | None |
| Voice: the effect that plays, its note, its side | `sound.AudioEffects` | Silent |
| The three effects turned on or not | `core.Events` (`setNewSounds`), for every play; nothing of the game and no option turns them on | Off |
| Sound of the rain: the strength heard, its two voices | `sound.RainBed` | 0, stopped |
| Thunder and drop: the one asked in the step, the one that plays, the rest after it, by sound | `sound.AmbientSounds`, `sound.EffectService` | None, none, 0 |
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
| `RainBed.FULL_LIGHT` | 0.4 | Strength of a rain whose near drops are all heard |
| `RainBed.FADE` | 15 | Fewest steps from silence to the strongest rain, and back |
| `ShownPlay.SIDE` | 50 | Most of a side sent to the guest of a network game |

## Each step

After the simulation, `sound.Sounds`:

1. Each effect asked in the step goes to the arbiter, with its side. It is accepted when its priority is at least that of the last one, or when the
   lock of that one is over. The last one accepted in the step is kept: one effect starts per step at most, in every mode.
2. The effect kept cuts the one that plays.
3. It plays at full gain on the side found when it was asked, and keeps this side to its end, even if its source or the view moves.
4. Once the pictures of the views have done their step, the thunder or the drop asked by them plays if the voice is free for it, and the
   rain follows the one they draw, on voices of its own ([Sounds of the ambience](#sounds-of-the-ambience)). In a step where the views stand
   still (a pause, a question, a jingle awaited), the rain goes silent.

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

Why `2-x`, kept by the owner for both worlds (2026-12-26):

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

## The spikes

A spike that rises after its peep plays the effect 17 of world 1: the instrument 28 `Fx4` of `1-x` at the note 55, 0.04 s, lock 15, priority 0. The
reference has it in world 1 only ([objects-swamp-tower.md](../reference/specs/objects-swamp-tower.md), "Type 17: spike"); the owner says that the
original has it in the worlds 1, 5, 7 and 8, and the owner decides (2026-12-26). So every type `spike` and `spike-2` of these worlds asks it
(member `peepSound` of the type file), in the same step, the 35th after the spike appears, if it is in the view, in the original game too.

| Module | Stages with spikes |
|---|---|
| `1-x` | 1-1 in hard, 1-2, 1-3, `swamp` |
| `5-x` | `airship-boss`; none in 5-1 nor in 5-e, whose files name the type without a place |
| `7-x` | 7-1, `tower`: `spike` only, no stage places `spike-2` |
| `8-x` | 8-1, `secret`: `spike` and `spike-2` |

The modules of the worlds 5, 7 and 8 do not have it: the converter adds the row of `1-x`, which plays the same file (`convert.sound.SpikeEffects`).
It is an effect of the play as the others: the arbiter, the side, the network.

## Sounds of the ambience

Three effects of [themes.md](themes.md), "Ambience", are heard: a lightning and the rain of the ancient town, and a drop of Underworld
and of the citadel, 7-1. The rain is a sound apart ([The rain](#the-rain)). The thunder and the drop are made as the
other effects: an instrument of a module of the game at a note of its period table, rendered by the converter as the player of the original
plays it (`convert.sound.AmbienceEffects`). They are two more rows of `sounds/sounds.json`, after those of the original.

| | Thunder, effect 73 of `3-x` | Drop, effect 74 of `underworld` |
|---|---|---|
| Instrument | 5, `Pau52`: the kettledrum of the music of the town, sample 4 | 10, `drop`, new: waveform 3 and volume table 5 of the module of Underworld |
| Volume of the instrument, of 64 | 49 | 6 |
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
| Thunder, note 43 | 1.99 s | -2.3 dB | -11.6 dB | -4.5 dB | 1.84 s | 274 Hz |
| Explosion, effect 12 of `3-x` | 0.25 s | 0.0 dB | -9.5 dB | -6.5 dB | 0.25 s | 580 Hz |
| Small potion, effect 4 of `3-x` | 0.19 s | 0.0 dB | -6.1 dB | -4.2 dB | 0.19 s | 438 Hz |
| Rain, near drops | 5.3 s, a loop | -11.8 dB | -34.9 dB | -32.0 dB | - | 4672 Hz |
| Rain, roar | 3.3 s, a loop | -9.8 dB | -26.0 dB | -24.8 dB | - | 3369 Hz |
| Drop, note 75 | 0.24 s | -22.7 dB | -29.3 dB | -26.0 dB | 0.24 s | 1455 Hz |
| Quietest effect heard in the play, 46 of `4-x` | 0.24 s | -1.1 dB | -9.2 dB | -8.7 dB | 0.24 s | 298 Hz |
| Small potion, effect 4 of `1-e` | 3.15 s | -0.9 dB | -14.5 dB | -4.0 dB | 1.69 s | 842 Hz |

Under the quietest effect heard in the play, by the loudest 50 ms: 17 dB for a drop, 16 dB for the strongest rain. The thunder is 1.26 times as
loud as the explosion. Picture: [sounds.png](../pictures/ambience/sounds.png).

When:

- A thunder starts in the step of its lightning, with the flash. Its variant comes from the shape of the bolt, never the one of the lightning
  before: no random number is drawn for it, so the weather of a stage is the same with or without sound.
- A drop is asked in the step of its splash, on a ground or on the water, when the splash is in the view. The smallest ones are silent, and a
  drop is heard 60 steps (1.2 s) or more after the one before: at most one in any second. In `u-1` and `u-2` about 25 are heard in a minute, of
  70 that end in the view; in 7-1, about 18 until the water reaches a hero who waits.

The voice of the thunder and of the drop. These are sounds of the picture, not of the play:

1. One is played only when no effect of the play sounds and no lock holds; else it is forgotten, not delayed.
2. Any effect of the play cuts it at once. It has no lock and never goes to the arbiter, whose last priority stays as it was.
3. A thunder is stronger than a drop. The strongest of those asked in a step is chosen, and cuts a
   weaker one that plays; none cuts a stronger one nor another of its kind.

The side is the place of the bolt or of the splash in its view, 50 % at most. With two views on one machine, one sound is played for both: of
those asked in a step, the one nearest to the middle of its view ("Two players").

They come and go with the ambience: none with the option "Dynamic effects" off, in the original game or on the original display. The volume of the
effects applies. They are not events of the play: no rule reads them, and they are never sent in a network game, where each machine plays those
of its own view. Their four files are read at the load of the stage. A stage left stops them.

Two themes in a slide: only a part shown is heard, and the drop is read from the module `underworld` whatever the music and the module of
sounds in use, so it is the same in 7-1, whose effects are those of `7-x`, in `u-e`, whose effects are those of `1-e`, and in `u-1` and `u-2`,
whose effects are those of `2-x` ([Effects of a stage](#effects-of-a-stage)): there an effect of the play cuts a drop, as in any stage.

## The rain

A bed of noise that is there as long as it rains and swells with the strength of the shower (`Showers.getStrength`, 0.12 for a drizzle, 1 for
the strongest downpour), as the drops drawn do. The converter makes it from random numbers alone (`convert.sound.RainLoops`): no recording,
no sample of the original, the same bytes at each run. Two loops play at once:

| | Near drops, `rain/light.wav` | Roar, `rain/strong.wav` |
|---|---|---|
| Heard | Its volume is the root of strength / 0.4, whole from 0.4 on | Its volume is the strength |
| Length | 5.3 s | 3.3 s: both start together again after 175 s only |
| Far drops: noise, each octave as strong as the next one | From 600 Hz to 12 kHz, 70 % of the power | From 150 Hz to 10 kHz, 80 % |
| Near drops: a hit of 0.6 to 2.5 ms at a random place, one in four with the note of a bubble, 1.5 to 5 kHz | 200 a second | 1200 a second |
| Format | 32 kHz, 16 bits, stereo, another noise in each ear | The same |

A loop is a ring: the filters and the drops that go over its end go on at its start, so nothing is heard there. No single drop is much louder
than the others, so that none is known again.

Beside eight recordings of rain in the public domain (CC0, 5 s each, of the data set ESC-50: light rain, medium and heavy rain, in
a wood, in a puddle), measured only, none of them kept here. Power by octave in dB of the whole; peak over the level and changes of the
level of 10 ms, over 300 Hz:

| | 250 | 500 | 1k | 2k | 4k | 8k | 16k Hz | Peak | Changes |
|---|---|---|---|---|---|---|---|---|---|
| Recordings, from | -23 | -25 | -17 | -14 | -11 | -11 | -17 | 16 dB | 0.7 dB |
| Recordings, to | -10 | -8 | -4 | -6 | -6 | -3 | -7 | 24 dB | 2.2 dB |
| Near drops | -23 | -16 | -11 | -6 | -5 | -7 | -12 | 22 dB | 1.9 dB |
| Roar | -11 | -10 | -9 | -6 | -6 | -8 | -14 | 15 dB | 1.0 dB |

How loud: 13 dB from a drizzle to the strongest rain. With the weight of the ear (A), the strongest is as loud as the loud parts of the music
of the town, a drizzle 13 dB under them; the music has little over 2 kHz, where the rain is, so both are heard.

Rules:

1. Two voices of its own: it cuts no effect and none cuts it, nor the thunder. It has the highest priority of the audio, so that no other
   sound takes its voices.
2. The strength is the one drawn, by the part of its theme in a slide between two themes; the strongest of the views, which have the same
   weather. It has no side.
3. It never jumps: from silence to the strongest in 15 steps at least, and back. So it goes silent in 0.3 s while the views
   stand still (a pause, the question of the quit, a jingle awaited), and comes back after. It is cut at the end of a stage, as the music.
4. No voice plays without rain. None at all without the dynamic effects, in the original game and on the original display. The
   volume of the effects applies: at 0 it is unheard.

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
| `convert.sound.RainLoopsTest` | The two loops of the rain: their level, their octaves, their peaks and changes in the bounds of the recordings, another noise in each ear; no seam; the same bytes at each run |
| `convert.sound.AmbienceEffectsTest#testSpikes` | The effect 17 in the modules of the worlds 1, 5, 7 and 8 only, the same row and file |
| `scene.SpikeSoundTest`, `actor.ground.GroundTest#testSpike` | The effect 17 in each stage with spikes: at the step of the rise, in the view only, heard at once |
| `view.ambience.RainTest#testThunder`, `#testThunderPlace` | One thunder by lightning, in the step of its flash, at its place, another variant each time |
| `view.ambience.RainTest#testTold` | The rain told in each step with the strength of the drops drawn, none without rain |
| `sound.RainBedTest` | The two loops follow the strength, start and stop by steps, the strongest view, the volume of the effects, no voice without rain, none taken by the effects |
| `scene.RainSoundTest` | The rain of 3-1 in the scene of the play: silent in a pause and at the question of the quit, back after them, stopped when the scene is left; the guest of a network game hears the one of his view |
| `view.ambience.DropFieldTest#testTold` | Each drop that ends in the view, in the step of its splash, with its size and its place |
| `sound.AmbientSoundsTest` | The voice: never over an effect of the play, cut by each one, no lock, the same effects of the play with and without; thunder over drop; most drops in a second; the nearest of two views; the rain beside them, never on their voice |
| `scene.PlayAmbienceTest` | 3-1, `u-1`, `u-2`, 7-1: what is heard is what is seen, on its side; the rain in each step as strong as the one drawn, none in a dry time; split screen; the events of the play; the end of a stage; a network game sends none |
| `scene.OptionsPictureTest#testAmbienceSounds` | None without the dynamic effects nor in the original game |
| `scene.PlaytestViewsTest` | The routes of the original game: the same play, step by step |

## To be defined

| Question | Choice taken |
|---|---|
| The three effects: which ones to turn on, when, with an option or not | All off, no option |
| When the effect 9 is heard | In the middle of the drowning (step 25), for the reason above |
| Pickups, bite of a plant | Effects of the hero: in the middle |
| The other hero in a network game with one view by player | At his place in the view, not in the middle |
| Thunder: instrument, notes, how loud | `Pau52` at 43, 45 and 47, at the volume 49: 30 % more than at first, which was as loud as the explosion (owner, 2026-12-26) |
| Rain: how loud | The strongest at -26 dB, 16 dB under the quietest effect of the play, 13 dB over a drizzle |
| Rain: single splashes heard over it, where they are drawn | None: too many end in a second in the view, the near drops of the loops are enough, and the voice of the effects stays free |
| Rain in a hall or under a roof | The same: it rains there too ([themes.md](themes.md)) |
| Spikes in other modules, as a stage of a custom level with another music | Silent: only the modules of the worlds 1, 5, 7 and 8 have the effect |
| Drop: instrument, notes, how loud | A new one, at 75, 78 and 82, at the volume 6, about half of the 11 that the module gives to its `far`: low, as there are a lot of them (owner, 2026-12-26) |
| How sparse the drops are | The smallest silent, 1.2 s at least between two |
| Drops in `u-e`, with the music and the effects of the boss | Heard as in the other stages, when no effect of the play sounds |
| Where a stage whose music has no effect takes its effects from: a rule of the stage, or a member of the table of the music | The table of the music, `effects` of the module: one place for every stage that plays it, and nothing to do for a continue, a passage or a guest |
| Effects of their own for these two worlds (a new sample for a monster) | None: only effects of the original |
