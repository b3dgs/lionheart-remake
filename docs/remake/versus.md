# Versus

Two heroes against each other on one keyboard, in the arena of the battle without its monsters: 8 hearts each, no life, one round. The last
one alive wins; two heroes who die in the same step make a draw. It is a mode of the launcher menu.

![Four moments of a versus: the start, a stroke that hurts, the potion, the result](../pictures/versus/moments.png)

## Scope

Covered: the mode Versus of requirement G5 ([requirements.md](../requirements.md)), and what every mode with several players on one
screen uses: keys, colours, one view, panels. Elsewhere: the story of two players ([coop.md](coop.md)), the questions and their defaults ([modes.md](modes.md), 1, 2, 6 to 8, 16
to 18), the menu ([launcher.md](launcher.md)), the arena ([battle.md](battle.md)), the clock and the look of the end of a run
([speedrun.md](speedrun.md)), the strokes of the hero ([hero-fight.md](../reference/specs/hero-fight.md)).

Units: meters (16 pixels), y upwards, in the data; pixels, y downwards, on the screen; steps of the play of 1/50 second.

Decided (owner, 2026-12-22, the defaults of modes.md): each player his own hearts; the arrows for the first player and the left part of the
keyboard for the second; strokes between heroes in the versus only; a colour of clothes for each; one round; a stroke takes 1 point.

## State

| What | Where | Default |
|---|---|---|
| Arena of a stage: hearts, supply, duel, starts | Member `arena` of the stage file (`stage.StageArena`) | None: the stage is no arena |
| Strokes that hurt the heroes | `fight.Fights.setDuel`, from the member `duel` | Off |
| Fight decided, its winner | `scene.PlayArena`, a system of the play | No, nobody |
| Steps to the next potion | `arena.Supply`, a system of the play | 0 |
| Run: what its end tells | `scene.Versus`, a `scene.ModeRun`, given to the play by `scene.LauncherFlow` | None |
| Keys of each player | `options.json`, member `bindings`, a document per player | The tables below |

The mode finds its stage in `stories/versus/story.json`, a story set of one stage that `stories.json` does not list. Every rule is by index of
the player, from 0. The rules take 4 players; the launcher starts 2 (`GameMode.getPlayers`), as many as the keyboard seats
(`PlayerBindings.PLAYERS`).

## Constants and tables

| Constant | Value | Meaning |
|---|---|---|
| `PlayerBindings.PLAYERS` | 2 | Players with keys on the keyboard |
| `PlayCameras.SPAN` | 200 pixels | Most distance between two heroes who share a view |
| `PlayArena.POSE` | 350 | Steps of the pose of the winner, those after an amulet |
| `ModeRun.DELAY` | 25 | Steps before a button leaves the end of a run ([speedrun.md](speedrun.md)) |
| `PanelLayout.SHARED_FACE_X` | 37 | Left of the face from the left of a panel in a shared view |
| `PanelLayout.SHARED_WIDTH` | 107 | Width of such a panel, to the right of the sword |
| `PanelLayout.SHARED_HEIGHT` | 18 | Lines from a panel to the one of the third player, under it |
| `Supply.SLOT` | `Slots.SPAWN` + 200 | After the objects of the level and the waves |

`worlds/arena/levels/versus/stage.json` has the level, the theme and the ambience of the battle, and these members:

| Member of `arena` | Value | Meaning |
|---|---|---|
| `hearts` | 8 | Hearts of each hero, all full; no life |
| `supply` | `supply.json` beside it | What comes from time to time. None: nothing comes |
| `duel` | true | The strokes hurt the other heroes and the last one alive wins. False by default |
| `starts` | 25.5, 36.5 | Middle of each hero at the start, by player; he looks to the middle of all. None: the checkpoint |

There is no monster, no exit and no hole. The music is the one of Norka, as in the old remake.

## Keys

| Action | First player | Second player | On a gamepad, each his own |
|---|---|---|---|
| Left, right | Left arrow, right arrow | Z, C | Direction pad, left stick |
| Up, down | Up arrow, down arrow | A, X | Direction pad, left stick |
| Jump | Space | V | A |
| Sword | Control, left or right | G | X |
| Pause, quit | P, Escape | None: those of the first player act for both | Start, Back, of the first player only |

The first gamepad plugged in is the first player's, the second one the second player's (`input.DeviceSet`), beside their keys: with one
gamepad the second player has the keyboard. The touch controls play for the first player. The panel Controls of the launcher menu has a row "Keys of player 2", with the
six actions of the table.

**One key, one player.** A key given to a player that another one has is swapped: the other one takes the key it replaces
(`PlayerBindings.give`). A file `options.json` edited by hand that gives one key to both leaves it to the first player; the action left without a key
takes a free one (`PlayerBindings.separate`).

**One device, several players.** The keyboard is shared by the inputs of both (`Player.share`, in `input.DeviceSet`), and each reads it with
his own keys. Each step the input of each player gives an `ActionFrame`: the play
reads no device, only these frames, so the same frames give the same fight.

## Fight

`fight.HeroDuel`, in the slot of the fight, after the moves of every hero:

1. For each player who can be hurt, the first other player alive whose stroke meets his body in this step is found. The zone of a stroke
   and the body are those used between a hero and an enemy.
2. Then every hit found is given: 1 heart whatever the sword and the difficulty, the throw of the touch of an enemy, away from the
   striker, and the time without a new hit after it. A stroke from above makes the striker bounce, as on an enemy.

Who can be hurt: a hero alive, out of the time without a new hit, and not protected by the end of the fight. All hits are found before any is
given, so the order of the players changes nothing: two strokes in one step hurt both.

A hero without heart dies as in the story: the outline of his death stays where he died and nothing brings him back.

## Potion

`supply.json` beside the stage file, format `lionheart.supply`, version 1 (`arena.SupplyFile`):

```json
{"format": "lionheart.supply", "version": 1, "every": 20.0, "left": 16.0, "right": 46.0,
 "object": {"record": 1, "enemy": 5, "type": 38, "area": [31.0, 32.0, 1.0, 1.0], "flags": 128}}
```

| Member | Type | Meaning |
|---|---|---|
| `every` | number over 0 | Seconds without an object of the supply before the next one |
| `left`, `right` | numbers, in this order | The left of the object is drawn between them, meters, by the seeded random of the play |
| `object` | record of a placement file | What comes. Here the small potion, which falls from the top of the arena |

One lies at most: the time starts again once it is taken.

## View

The players share one view. Its camera follows the middle of the heroes, dead or alive, and stops at the edges of the arena. The
heroes never go farther from each other than 200 pixels: the one who walks away stops as at a wall, and is never pulled back. The
distance is the same in every view, the narrowest one has room for it, so the same buttons give the same fight in the three views.

The zoom of the picture of a play of one player is off with several.

## Colours

`hero/colors.json`, format `lionheart.hero-colors`, version 1 (`view.HeroColors`): four colours of the clothes in the sheets of the hero, the outline and
the two colours of the clothes in the face of the panel, and what each player has in their place.

| Player | Name | Clothes | Face: outline, clothes |
|---|---|---|---|
| 1 | blue | `#222255` `#555566` `#111133` `#888899`, those of the original | `#77AAFF`, `#444477` `#666677` |
| 2 | green | `#225522` `#556655` `#113311` `#889988` | `#22AA22`, `#447744` `#667766` |
| 3 | ochre | `#555511` `#666644` `#333300` `#999966` | `#BBAA22`, `#777733` `#777755` |
| 4 | red | `#661111` `#664444` `#330000` `#AA6666` | `#DD2222`, `#883333` `#775555` |

The change is baked once in the images of the hero, with the colours of the sword, so it costs nothing in a step.

## Panels

One panel per player at the top of the view: the first at the left, the second at the right border, a third and a fourth under them. Each has the hearts,
the face with a bright outline of his colour, the crystals and the sword of its player. There is no number of lives. The clock is
between them, at line 1 with or without the swords.

## Screens

The end of a run is the one of the speedrun:

| Line | Text |
|---|---|
| 1 | "Player 2 wins!" (`versus.won`) or "Draw" (`versus.draw`) |
| 2 | "Time 0:36.48" (`speedrun.time`) |
| Last | "Push button" (`loading.push`) |

In the launcher menu the mode has no row of its own, not even Difficulty: a stroke takes 1 heart in all of them. The line under the
rows is `launcher.hint.versus`.

## Events

| Event | What follows |
|---|---|
| One hero left alive | He wins: the song of the victory over a boss, nothing hurts him, he poses for 350 steps, then the end of the run |
| Nobody left alive | A draw: the end of the run with the end of the deaths |
| End of a run | Nothing is kept; a button of any player, then the launcher menu |
| Pause, quit | The first player's keys; the fight and the clock stop; the quit leads to the launcher menu |

## Edge cases

- **Death of the winner.** Once one hero is left alive the fight is decided: he cannot die any more.
- **Death under a blow.** Two last hearts lost in the same step are a draw, whatever the order of the players.
- **Cheat mode.** Its keys answer nothing (requirement P13). With the debug view (`--debug`) or in a development build, it is the first player's; once it was on, the end leads to the launcher menu at once and tells nothing.

## Display between steps

Each hero is drawn between two steps from his own places; the camera between its two places, as with one player.

## Tests

| Test | What it asserts |
|---|---|
| `scene.VersusTest#testStart`, `#testDifficulty`, `#testPanels` | Hearts, places and looks at the start; a panel and a face for each player |
| `scene.VersusTest#testStroke`, `#testBothStrike` | 1 heart, the throw, the time without a new hit, from both sides; two strokes in one step |
| `scene.VersusTest#testVictory`, `#testDraw` | The winner, the dead one who stays, what the end tells, nothing kept, the button of the second player |
| `scene.VersusTest#testTogether`, `#testSamePlay` | Both in the view, nobody pulled back; the same fight in every view |
| `scene.VersusTest#testPotion`, `arena.SupplyFileTest` | Time, one at most, seeded place; format, values refused |
| `scene.StagePlayTest#testStrokeBetweenHeroes` | No hurt in a stage of the story |
| `scene.VersusTest#testGamepadOfTheSecondPlayer`, `input.DeviceSetTest` | The second gamepad moves the second hero only, and does not pause |
| `scene.VersusTest#testPressedBefore` | What the second player pressed in the menus is not played |
| `scene.VersusTest#testKeyboard` | The keys of each player move his hero only, also in a mode of one player |
| `input.KeyboardPlayersTest`, `menu.LauncherPanelsTest#testKeysOfSecondPlayer`, `#testHomeVersus` | Keys apart, swapped, one frame per player; the panel of the keys, the rows of the mode |
| `view.HeroColorsTest` | The first player unchanged, the others different; values refused |

## To be defined

| Subject | Choice taken |
|---|---|
| One gamepad for two players | The first player's, the second has the keyboard |
| Keys of the second player | Z, X, C, A for the sides, down and up, V and G: the free keys of the left part, W, S, D, E, F and T being those of the cheat mode and of the debug view |
| Potion | A small one, every 20 s, one at a time |
| Distance between the heroes | 200 pixels in every view |
| Difficulty | No row: it changes the strokes on the monsters only |
| Colours | The hues of the old remake in the colours of the Amiga; the outline of the face, which the original has black |
| Music | The one of Norka |
| Texts `versus.*`, `launcher.hint.versus` and `launcher.keys-player` in fr, es, de, pt, it | Machine translations, to be reviewed by the owner |
| Rounds | None |
