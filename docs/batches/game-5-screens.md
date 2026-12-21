# G21 to G24: menu, intro, extro, review

## G21: menu, options, saves

Model: Sonnet. Effort: medium. Depends on: G20.

Files you may edit: package of the menus and its tests, `strings/**`.

Files to read: `specs/menu.md`: "Screens", "Input", "What the values change in the game"; `original/programs/texts.tsv`; requirements S2, S4, P1, P2, V4 to V7; `docs/decisions/0003-views-and-borders.md`; skill area 110.

- Title menu, options, continue and end of game as the original. The new pages (picture, sound, controls, touch, language, choice of the
  story and of the save) wait for a new type of menu (owner, 2026-12-20: not enough space in the original frame), docs/game.md "Open points".
- Each page with keyboard, gamepad, mouse and finger, in the six languages and the three views.

## G22: intro

Model: Opus. Effort: high. Depends on: G20.

Files you may edit: package of the cinematics, part of the intro, its data and tests.

Files to read: `specs/cinematics.md`: sections 1, 3 to 8, 12, 14; `original/timelines/intro.tsv`; `specs/audio.md`, "Timer interrupt".

Tests: start of each scene against the music within 2 steps. Frames of `original/frames/` of the intro, in the original view.

## G23: extro

Model: Opus. Effort: high. Depends on: G22, whose player of scenes it uses.

Files you may edit: package of the cinematics, part of the extro, its data and tests.

Files to read: `specs/cinematics.md`: sections 2.2, 9 to 13; `original/timelines/extro.tsv`. Requirements S3: credits at 1 line per 4 steps. Both endings.

## G24: integrated review

Model: Fable. Effort: high. Depends on: G21, G23. The lead does it.

- The whole story with playtests, from the menu to the extro, in the three difficulties. Order of the stages, secret stage, amulet, both endings, saves.
- Requirements sections 1 to 6 and 8, row by row: done, partial, missing, with the proof. Fix or make a batch of each gap.
- Code: names of worlds or stages, logic in the drawing, doubles, dead code, numbers without their origin, files too long.
- Release candidate: packages, notes, `provenance.json` complete, names of the original authors in the credits of the game and the README.

**The owner plays the whole game.** The release is their decision.
