# `.MUS`, music and sound effects

Line numbers are those of `sources/lion.s`, offsets such as `19FE0` those of the player in
saplayer_lionheart.s. Decoder: tools/Decode.java, output
[original/sounds](../../../original/sounds). The music itself is not rendered: the brief leaves audio to human judgement.

Sonic Arranger modules. The header, the order of the blocks and the effects of the notes are in
asm/recovered/README.md. Details not given there:

## Time

The player and `timer_counter` are called by the timer A of CIA A, loaded with `$37F0` (6076-6081): 709,379 Hz / 14,321 is **49.53 calls per
second**, not 50. A video shot at 50 Hz drifts by one frame every 2 seconds against the music. The intro waits on this counter.

A row of the song lasts `speed` calls, and the sequence is `first` to `last`, then back to `loop`: `songs.tsv`. The field
`tempo` is 50 everywhere. `InitMusic` plays the song 0, `InitMusic1` the song 1, `InitMusic2` the song 2.

## Instrument: 152 bytes

Read at `19FE0`-`1A51C`. Words.

| Offset | Content |
|---|---|
| 00 | 0: sample. Else: waveform of 128 bytes |
| 02 | Number of the sample or waveform |
| 04 | Length in words |
| 06 | Length of the loop in words. 0: the whole sample. 1: no loop |
| 10 | Volume |
| 12 | Fine tuning, signed, subtracted from the period |
| 14 | Portamento |
| 16 | Vibrato: delay, `$FF` for none |
| 18, 1A | Vibrato: speed, divisor of the depth |
| 1C | Pitch table |
| 1E, 20, 22 | Pitch: delay, length of the start, length of the loop that follows it (`1A38C`-`1A3DA`) |
| 24 | Volume table |
| 26, 28, 2A | Volume: delay, length of the start, length of the loop that follows it (`1A40A`-`1A4D0`) |
| 2C, 2E | Sustain: position, delay |
| 40-48 | Waveforms only: second waveform, effect, two positions, delay |
| 4A | Three arpeggios of 16 bytes: length, loop, 14 values |
| 7A | Name, 30 bytes |

Periods: 34518-34531. The smallest one used is `$71`. Rate = 3,546,895 / period.

## Sound effects

They are instruments of the music of the stage. `PlayFX` (32511) plays one on the voice 3, from `fxTable` (32537-32638): 4 bytes,
instrument, note, lock time, priority.

- A new effect replaces the current one if its priority is the same or higher, or if the lock time is over (32514-32525).
- The music skips `lock / 6` rows on the voice 3 (32525-32529, player `19D98`-`19DA4`).
- The first 14 effects are common to all worlds, but their instrument has another number in each module:
  `realEffects` (32656-32663), or `specialEffects` (32664) with the boss music.
- Effects 3 and 4 in `1_e` and `6_e` name an instrument without sample, `fx7`. It is made by synthesis, so it is heard.

`effects.tsv` gives for each module the sample, the note and the period of every effect. `samples.tsv` gives the `.wav` files, 8 bits,
written at the rate of the period 428: play them at 3,546,895 / period to get the effect.

`1_e.MUS` and `6_e.MUS` are the same file.
