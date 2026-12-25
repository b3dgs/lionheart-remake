# Run: fourth playtest round of the owner
Mode: sequential
Branch: claude/quirky-noether-8kb0ik

Orchestrator: after each batch, look at its pictures and its diff. When every batch passes its checks, run `mvn -B verify`, `python3 -I scripts/check-docs.py`, `python3 -I scripts/check-sonar.py` and fix what they report, then push and open one pull request, ready for review.

Subagent header: You are a subagent of this run. You work unattended, alone, in `/home/user/lionheart-remake` on the branch of the run, on top of the batches before yours. AGENTS.md is binding (Javadoc on every member, license header, checkstyle, English), and docs/game.md "Rules of the code". For the engine use the lionengine skill only. Read only what you need: grep before reading, docs/reference/INDEX.tsv to find a section of the specs, never a whole spec. Reproduce each bug first by a headless test or a drawn frame, find its cause, then fix the cause; keep the test. The view of the original mode (280 x 208, "Original game") stays as it is unless the task says otherwise. A choice nobody made: the simplest, written in docs/game.md "Open points" as TO BE DEFINED. Text of the player in the six strings files. Never skip or weaken a test; a test that asserted what the owner now changes is changed to the new rule. Bring the documents concerned (docs/remake, docs/requirements.md, docs/game.md, pictures of docs/pictures that changed) to the present state, no batch name nor date of a batch in them. Checks: the tests of the classes concerned while working, `mvn -B -q verify` at the end (send logs to the scratchpad and read only the failing lines), `python3 -I scripts/check-docs.py`. One Conventional Commit with the trailers given, never push. Report in at most 30 lines: per item the cause and the fix, done, partial or gap, the pictures to look at, commands with results, commit hash.

## S1: launcher menu, sword level
Model: Opus. Effort: high (look of a screen). Depends on: nothing.
Files you may edit: `game/**`, `convert/**`, `docs/**`.

- Frame of the launcher menu: the owner finds the thin brown lines between the ornaments ugly. He gives two pictures of the ending as the
  source: `original/programs/x_3_ext/reunion.png` (silver frame, thin and angular, at the left, the bottom and two corners) and `original/programs/x_3_ext/hall.png`
  (gold frame with red gems, all around; the man covers part of its bottom and left sides, its symmetry gives them back). Extract both frames,
  rebuild each one whole by symmetry, without a pixel of the picture inside, extend them to the box of the menu by repeating their own motifs (no drawn line, no stretching,
  no visible seam), at the pixel density of the main menu (doubled) or their own, compare the candidates drawn in the real menu, keep the best match. Made by the
  converter `menu` from `original/`, never by hand; the previous frame picture leaves the resources if nothing uses it.
- Layout: equal use of the space, no large dark area at the bottom. The title at the top, the values (mode, story set, difficulty, ...) centred
  in the middle, the actions (Start game, Options, Quit; Done in the other panels) anchored on the bottom of the frame. The title may be
  the golden logo of the beginning of the intro. Every panel, six languages, base and wide views, touch and mouse areas follow.
- Sword level (S1, docs/game.md "Sword level in the panel (S1)" and batch G35 of game-6-more.md): the option is saved and nothing reads it.
  Add its row (the owner wants it among the first options of the menu, easily found) and draw it in the panel of the play as
  specified there; docs/reference/specs/hud-text.md has the place of the original if any. Remove that item from G35.

Acceptance: pictures of every panel in both views, of the panel of the play with each of the four levels, looked at.

## S2: intro
Model: Opus. Effort: high (timing and drawing). Depends on: S1.
Files you may edit: `game/**`, `docs/**`.

- First part (landscape), wide view: the background scrolling is not smooth. The scroll now runs at a speed scaled by the width of the frame
  ("up to 13 % slower"): its value must not depend on the view. Find a way that keeps the even steps of the original in every width and still never
  shows the end of the picture.
- Cave entrance (gate then corridor): with the dynamic effects on, the dust and the fog must fade and darken past the left and the right
  pillar, else the room seems too large for the place of the pillars. Both versions of the effect (shader and CPU) alike.

Acceptance: a test of the scroll by step in 320 and 426 columns; pictures before and after of the entrance in both views.

## S3: controls and actors
Model: Opus. Effort: high (several subsystems). Depends on: S2.
Files you may edit: `game/**`, `desktop/**`, `android/**`, `convert/**`, `docs/**`.

- Cheat: the action key that switches the free flight of the hero must not also start an attack: the press is consumed by the switch.
- Keys: the attack is also on the right Control key, by default, beside the left one (cheat keys that need CTRL held accept both). Think of the saved
  bindings of existing options files, the keys panel, and the second player's defaults.
- World 1, timed shooter (type 18): its place, or the place of its shot, is wrong when it points right, right when it points left.
- World 5, circling shooter (type 84): its shot (sheet `shot-2`) does not collide with the ground; it did in the original. Check the spec and the data.
- Mouse wheel in the play: zoom in and out of the picture, within a reasonable range, smooth and pixel-stable, in the base and wide views;
  never the logic, the panel, nor the original game. Choose how to come back to 1 and keep the flight by the mouse of the cheat mode working.

Acceptance: a headless test per item; pictures of the shooter in both directions against a capture or the data of the original, and of three zooms.

## S4: wide view and bosses
Model: Opus. Effort: high (camera). Depends on: S3.
Files you may edit: `game/**`, `convert/**`, `docs/**`.

- World 1, switch to the boss part 1-e, wide view: the camera (and maybe the hero) jumps at the switch. It must not: continuous at every step, as without the
  wide view. There, walking left against the invisible left wall does not give the hero his idle pose: he must stand at it.
- World 5, switch to the airship 5-e, wide view: the same jump of the camera.
- World 5, start of 5-1, wide view: the background scrolls by itself at the start, as if the view caught up with the camera of the original.
- `brood-boss` of 1-e: it is drawn but never flickers when hit, in the original mode either (bosses.md, "Hardware" and the flash palette every second step while the earthquake
  of a hit runs). Prove by drawn frames of consecutive steps what the player sees, after a real stroke of the hero, in the three views.
- World 7, 7-2, wide view: the first 16 columns filled with the next tiles are wrong. Leave them black as in the original (`FILLED_FIRST_COLUMN` goes, converter run again).

Acceptance: tests of the camera by step across each switch in the three views, frames looked at.

## S5: ambience of the worlds
Model: Opus. Effort: high (rendering). Depends on: S4.
Files you may edit: `game/**`, `desktop/**`, `convert/**`, `editor/**`, `docs/**`.

- Random, smooth and subtle effects by world: swamp, falling leaves in the colours of the copper sky at their height; spider cave, fog; ancient town, rain; lava, dust;
  dragonfly, breaths of wind. Data in the theme files (docs/remake/themes.md, particles exist already), no world name in the code, own seeded
  randomness of the drawing (the logic and its playtests do not change), never in the original game, an option of the display panel.
  Drawn between steps, still when the game is paused, in one and two views, cheap on Android.

Acceptance: pictures of each world in the base and the wide view, looked at; the playtests unchanged; cost of a frame measured.
