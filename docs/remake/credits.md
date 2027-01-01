# Credits of the extro

The credits of the two endings: those of the original, in the language of the player, with the names and the messages of the remake.

## Scope

Covered: what the remake changes in the list of the credits (requirements S3 and S4, [requirements.md](../requirements.md)). The list
of the original, its fonts and its scroll are in [cinematics.md](../reference/specs/cinematics.md), "Credits (`scrollCredits 00850`)".

Units: pixels, and lines of the scroll, 1 line per 4 steps of 1/50 second.

## State

Nothing is kept. The language is that of the texts of the game (`StringTable.getLanguage()`), read when the extro starts. In the
original game (option "Original game" or the original display, `MenuScenes.isOriginalGame()`) the additions are left out and the
translations stay.

## Constants and tables

`cinematics/extro/credits.json` is the list of the original, converted, never edited. `cinematics/credits/<language>.json` (format
`lionheart.cinematic-credits-language`, `cinematic.CreditsLanguage`), one for each language of the strings, holds `parts`, in the
order of the list:

| Member of a part | Content |
|---|---|
| `at` | Entry of the original where the part starts, from 0 |
| `count` | Entries of the original it translates, 0 for an addition |
| `after` | Lines from the entry before to an addition, 0 by default; what is left of the wait of that entry comes after the addition |
| `credits` | The entries shown, as those of `credits.json`: `wait`, `x`, `large`, `text` |

An entry that no part names is the one of the original. The texts are those of the old remake (branch `old`,
`text/<language>/extro/credits.txt`), word for word, with these changes:

- The lines are cut again for the two fonts of the original, on 320 pixels; the lines of a role start at 32, those of a message at 0.
- The fonts have no `@` and no double quote: `tarr@EnglishAmigaBoard` is `tarr (EnglishAmigaBoard)`, a double quote is an apostrophe.
- The waits are those the original uses for the same kind of line.

## Screens, or Placement

| Place | Addition |
|---|---|
| Under the title (`at` 2) | "(remake version)" |
| End of the staff, before "Thanks" (`at` 25) | Pierre-Alexandre, and the translators of the remake |
| After the messages of the original, before the last line (`at` 197) | A second heading "Personal messages" with "(remake version)", the messages of Henk Nieborg, Erik Simon, Matthias Steinwachs and Pierre-Alexandre for the remake, the line in memory of the old games |

Translated: the title, the staff and its roles, the headings, the last line. The thanks for testing and the messages of 1993 have no
translation and stay as the original gives them, some of them in German or Dutch.

## Events

The additions take about 2300 lines, 3 minutes, after the 5597 lines of the original. A press ends the extro at any time.

## Tests

| Test | Rule |
|---|---|
| `cinematic.CreditsLanguageTest` | The entries of the original all there and in their order, the places of the additions, the translations, the width and the characters of every text |
| `scene.MenuScenesTest` | The language of the player, the additions left out in the original game |

## To be defined

| Point | Choice taken |
|---|---|
| The Portuguese file of `old` is in English | Shown in English |
| Lines that `old` leaves in English: the messages of Henk Nieborg, Erik Simon and Matthias Steinwachs but in Spanish, that of Pierre-Alexandre in German and Italian, the roles of the translators but in Spanish, "Personal messages" and the end in Italian | Shown in English |
| Typing slips of `old` ("hard-boiledand", "form X-Zone", "los los creadores", "ideee") | Kept word for word |
