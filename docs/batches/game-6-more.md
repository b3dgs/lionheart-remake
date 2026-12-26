# G35: after the story

What is still to do, one session per batch; the owner chooses the order ([README.md](README.md)). The names of the engine below are those of
the lionengine skill: read it before any call.

| Batch | Subject | Model, effort | Waits for | Can run with |
|---|---|---|---|---|
| G35 | Sound of the remake | Opus, high | | |

## G35: sound of the remake

Decided by the owner ([game.md](../game.md), "Open points", row "Sound of the remake (S6)").
The option "Original game" keeps the sound of the original: one centred voice.

- Overlap (S6), base and wide views: `sound.SoundArbiter` keeps the priority and the lock of the original to accept an effect, and
  `sound.AudioEffects` no longer stops the running effect: 4 voices, the lowest priority cut when they are busy, then the oldest.
  `AudioEffectsTest#testFullGainAnywhere` (one voice) stays true with "Original game" only.
- Stereo (S6), base and wide views: an effect is panned by the place of its source in the view, from the centre to at most 50 % to one
  side at the edges; the effects of the hero stay centred (`sound.SoundService` already takes the x of the source).
- The three unused effects of S6, in every view: 9 when the hero sinks in the water, 23 when the metal dragon spits its beam, 57 when the
  dragon of the hero spits (requirements.md, S6; audio.md, table of the effects): each one asked at that event, with a headless test of the
  event and its effect. The other effects with a sample that are never asked (10, 20, 24, 32, 33, 42, 44, 47, 54) stay silent; Underworld
  plays the effect 24 for a bubble.
