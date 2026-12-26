# G34 and G35: after the story

What is still to do, one session per batch; the owner chooses the order ([README.md](README.md)). The names of the engine below are those of
the lionengine skill: read it before any call.

| Batch | Subject | Model, effort | Waits for | Can run with |
|---|---|---|---|---|
| G34 | Gamepad on the desktop, safe area of the touch controls | Opus, high | | |
| G35 | Sound of the remake | Opus, high | | |

## G34: gamepad on the desktop, safe area

The desktop launcher reads the keyboard and the mouse only, while the default bindings already name the buttons and Android plays with a
gamepad. Wire the gamepads in `desktop` (module `lionengine-input-sdl`, `SdlGamepads`, skill task "Play with gamepads on desktop"), with the
natives in the packages of Windows and Linux and a start that goes on without them when SDL cannot start (`SdlGamepads.openOrNone`, which logs
it), unless the desktop launcher of the engine gives them already (`context.getGamepads()`). The buttons in the keys panel of the launcher
menu, and the keys of the second player. The owner tries it with a pad: the cloud has none. The safe area of the touch controls: the engine
keeps the surface clear of the display cutout on Android but gives the game no insets; if the controls must also avoid the gesture
areas of the system, an engine change request first. The pad and the buttons have three sizes and a hand in the menu, no size in pixels.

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
