# G26 to G36: after the story

What is still to do, one session per batch; the owner chooses the order ([README.md](README.md)). The names of the engine below are those of
the lionengine skill: read it before any call.

| Batch | Subject | Model, effort | Waits for | Can run with |
|---|---|---|---|---|
| G26 | Beginner levels | Sonnet, medium. Opus, high for the match of the cells | | |
| G29 | Battle, versus, co-op, network | Opus, high | The owner plays each mode before the next | |
| G33 | Routes of the hard levels | Opus, high | | |
| G34 | Gamepad on the desktop, safe area of the touch controls | Opus, high | | |
| G35 | Sound of the remake, sword level in the panel | Opus, high | The decisions of the owner | |
| G36 | Hang of the engine | Opus, high | What the engine lacks ([game.md](../game.md), "Hang of the engine") | |

## G26: beginner levels

The difficulty beginner plays the normal levels (`"levels": "normal"` of `difficulties/beginner.json`). To do: the beginner levels of the
old remake, imported as levels of this difficulty for the stages of the original. The branch `old` has seven (swamp, spidercave1,
ancienttown, lava, secret, airship, tower, each a `.lvl` and its picture `stage.png` in `level/*/beginner/`, on the tile sheets of `old`) and the
twelve stage files of `stage/story/beginner/`. No table gives their cells as tiles of the original, as `cave3-map.tsv` does for the third
cave: the batch starts by matching each cell of `stage.png` with the tiles of the stage it comes from (requirement E6, import of a
level rip in PNG), or by asking the reference repository for such a table ([game.md](../game.md), "For the reference repository").

A stage names its difficulties and their levels ([levels.md](../levels.md), "Hard levels"). The format of a `.lvl` is in
[remake/underworld.md](../remake/underworld.md), "Format of a `.lvl`", with its reader in `convert.underworld`. The small maps of Underworld
(`original/underworld/`) are its beginner levels: same batch.

Test: no new picture in the resources; each imported stage loads, its objects are created, a route or a walk ends it; the four
difficulties of `scene.WholeStoryTest` still pass.

## G29: other modes

One session per mode, in this order, each played by the owner before the next: battle, versus, co-op on one screen then split, network
with `lionengine-multiplayer`. The speedrun is built ([remake/speedrun.md](../remake/speedrun.md)); the owner plays it before the battle.

[remake/modes.md](../remake/modes.md) has what the old remake had, what the game has today, the places of the code written for one player,
and the questions, whose defaults are taken (owner, 2026-12-22). The modes are listed in `menu.GameMode` and cannot be started; a mode
starts in `scene.LauncherFlow`. Each mode built gets its own page in `docs/remake/`.

- Battle: one player, one arena and its waves. No rule of several players.
- Versus: two players, so two devices (batch G34), colours, strokes that hurt a hero (`fight.FightRules` tests the actors only).
- Co-op: the places written for one player are corrected first: the stock of the story, one game over and one restart for all, the
  screen of the first player read by the actors of the ride and the flight, one `Flight` and one `DragonFight` for all, the dragon
  that follows the nearest hero and not its rider.
- Network: last.

## G33: routes of the hard levels

Requirements section 2, "Enemies, bosses". The hard levels are loaded and played 200 steps by `scene.HardLevelsTest`, and
`scene.WholeStoryTest` walks the story in hard and lionhard without playing the stages; no route plays one to its end. One playtest per
hard level, found with the tools of [levels.md](../levels.md), "Finding a playtest": the five levels of their own (1-1, 2-1, 2-2, 3-1, 3-2),
then the six made of differences (1-2, 1-3, 3-3, 4-1, 7-1, 8-1), each with the effects and poses it meets. The order of their checkpoints
by first touch (game.md, "Order of the checkpoints": the levels of their own keep x then y until then, since the converter does not tell
`Levels` the difficulty it builds). A whole story in hard chained from them, as `scene.WholeStoryRoutesTest` does in normal.

## G34: gamepad on the desktop, safe area

The desktop launcher reads the keyboard and the mouse only, while the default bindings already name the buttons and Android plays with a
gamepad. Wire the gamepads in `desktop` (module `lionengine-input-sdl`, `SdlGamepads`, skill task "Play with gamepads on desktop"), with the
natives in the packages of Windows and Linux and a start that goes on without them when SDL cannot start (`SdlGamepads.openOrNone`, which logs
it), unless the desktop launcher of the engine gives them already (`context.getGamepads()`). The buttons in the keys panel of the launcher
menu, and the keys of the second player. The owner tries it with a pad: the cloud has none. The safe area of the touch controls: the engine
keeps the surface clear of the display cutout on Android but gives the game no insets; if the controls must also avoid the gesture
areas of the system, an engine change request first. The pad and the buttons have three sizes and a hand in the menu, no size in pixels.

## G35: sound of the remake, sword level

Decided by the owner ([game.md](../game.md), "Open points", rows "Sound of the remake (S6)" and "Sword level in the panel (S1)").
The option "Original game" keeps the sound and the panel of the original: one centred voice, no sword.

- Overlap (S6), base and wide views: `sound.SoundArbiter` keeps the priority and the lock of the original to accept an effect, and
  `sound.AudioEffects` no longer stops the running effect: 4 voices, the lowest priority cut when they are busy, then the oldest.
  `AudioEffectsTest#testFullGainAnywhere` (one voice) stays true with "Original game" only.
- Stereo (S6), base and wide views: an effect is panned by the place of its source in the view, from the centre to at most 50 % to one
  side at the edges; the effects of the hero stay centred (`sound.SoundService` already takes the x of the source).
- The three unused effects of S6, in every view: 9 when the hero sinks in the water, 23 when the metal dragon spits its beam, 57 when the
  dragon of the hero spits (requirements.md, S6; audio.md, table of the effects): each one asked at that event, with a headless test of the
  event and its effect. The other effects with a sample that are never asked (10, 20, 24, 32, 33, 42, 44, 47, 54) stay silent; Underworld
  plays the effect 24 for a bubble.
- Sword level (S1): a row of the launcher menu sets `swordLevel` (off by default, strings in six languages); on, the panel shows the picture
  of the sword pickup (type 54), small, beside the crystal counter, in the colours of the trail of the current level (hud-text.md, "The
  sword"), in every view but "Original game". The place fits the panel in the three views and with two players.

## G36: hang of the engine

The hero on the `HangSystem` of the engine, once the engine has what the row "Hang of the engine" of [game.md](../game.md) names (a line
that follows a slope, letting go past the end of a line, the cancel of a climb). The hang code of the hero is in one class,
`hero.HeroRopes`, which goes; `hero.HeroHangTest` holds its numbers and the recorded playtests pass unchanged. To settle: the engine
catches before the collision, so a hero pressed on the ground by the slope tolerance would catch a line he never reaches.
