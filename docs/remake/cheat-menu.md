# Cheat menu

The keys of the cheat mode as buttons over the play, for a phone, which has no key, and a browser, which changes its tab with
Control + Page Down and never gives these keys to the game. The pause button of the touch controls leads to it.

## Scope

Covered: the menu (`scene.CheatMenu`, `scene.CheatMenuDrawing`, requirement P13), the button that opens it, the pause button of the
touch controls. Elsewhere: what each cheat does ([game-loop.md](../reference/specs/game-loop.md), "Keys" and "Cheat mode";
[game.md](../game.md), "Cheat mode"), the other touch controls (game.md, "Touch controls and bindings").

Units: pixels of the view, y downwards; steps of 1/50 second.

## State

The page shown, the button the keys are on, and whether the actions are kept from the play until they are released. Nothing is saved.
The cheat mode itself is in `scene.PlayCheats`, kept from stage to stage.

## Constants and tables

| Constant | Value | Where |
|---|---|---|
| `CheatMenu.BUTTON_WIDTH`, `BUTTON_HEIGHT` | 92, 28 | The button "Cheats" of the pause, in the middle of the view |
| `CheatMenu.COLUMNS`, `STAGE_COLUMNS` | 2, 3 | Columns of the two pages |
| `GridLayout.MARGIN`, `GAP` | 6, 4 | Around the buttons, between two of them |
| `CheatFlight.PAD_SPEED` | 6 by step, on each axis | The flight by the pad of a touch screen |
| `TouchLayout.PAUSE`, `PAUSE_Y` | 20, 46 | Diameter and vertical centre of the pause, at the right under the panel |

The buttons of the page of the cheats (`scene.CheatItem`), by row. The value of a switch is `On` or `Off`.

| Button | Text `cheat.` | Key | Mode needed | Then |
|---|---|---|---|---|
| Cheat mode, a switch | `mode` | Control + Page Down | No | Stays |
| Stage | `stage` | F1 to F10, 1 to 4 | Yes | The page of the stages |
| Flight, a switch | `flight` | Left Control | Yes | Plays |
| The stick pushed up jumps, a switch | `jump` | Page Down | Yes | Stays |
| Death, no life lost | `die` | D | Yes | Plays |
| Pose of the victory, then the extro | `pose` | 5 | Yes | Plays |
| Music, a switch | `music` | M | Yes | Stays |
| Test sound, then the next number | `sound` | S, up, down | Yes | Plays |
| Earthquake | `quake` | Return | Yes | Plays |
| Other alternation of the sky, a switch | `sky` | I | No | Stays |
| Single step, a switch | `step` | Right button of the mouse | Yes | Plays |
| Back | `back` | Escape | No | The pause |

The page of the stages has one button by stage of the story set (`cheats` of its file), named by its id, then "Back".

## Placement

The pages fill the view of the first player, darkened, above the panel (`panel.GridLayout`, `panel.GridView`); the touch controls are not
drawn under them. While the picture is zoomed, the buttons keep their size, as the panel.

## Input

| To | Phone | Browser | Desktop |
|---|---|---|---|
| Pause | Button at the top right | P | P |
| Open the menu in a pause | Button "Cheats" | Button "Cheats", or Page Down alone | Page Down alone, no button shown |
| Choose | Tap | Click, or directions then stroke, jump or Return | Same as the browser |
| Go back one page | "Back" | "Back", Escape | "Back", Escape |
| Back to the play | | P | P |

The button is shown on a touch screen and in a browser (`Edition.browser`).

## Each step

1. The actions of the first player are read, the touch controls added while the menu is closed.
2. In a pause where the mode can be used (`scene.CheatRule`), the menu opens, or its page reads the step.
3. The actions of a step that the menu read are cleared: the play stays in its pause.
4. Once the menu is closed, the actions stay cleared until the buttons and the fingers are released: what closed it starts no stroke
   nor jump.

## Edge cases

- In the speedrun, the battle, the versus, the co-op and a network game the menu does not open, but with the debug view.
- The flight on a touch screen is by the pad. In a browser it is by the mouse, as on the desktop.
- In the single step on a touch screen, a tap runs one step; the pause button still answers.

## Display between steps

Nothing moves.

## Tests

| Test | What it asserts |
|---|---|
| `scene.CheatMenuTest` | Each way to open and leave, each button, the stage loaded, the flight by the pad, the texts in the buttons in six languages |
| `input.TouchControlsTest#testPause` | The pause button |

## To be defined

- The texts `cheat.*` of five languages are machine translations.
- On the desktop the button "Cheats" is not shown.
