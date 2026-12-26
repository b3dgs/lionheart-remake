# Run: battle, versus, co-op, network
Mode: sequential
Branch: claude/quirky-noether-8kb0ik

Orchestrator: after each batch, look at its pictures and its diff. When every batch passes its checks, run `mvn -B verify`, `python3 -I scripts/check-docs.py`, `python3 -I scripts/check-sonar.py` and fix what they report, then push and open one pull request, ready for review.

Subagent header: You are a subagent of this run. You work unattended, alone, in `/home/user/lionheart-remake` on the branch of the run, on top of the batches before yours. AGENTS.md is binding (Javadoc on every member, license header, checkstyle, English, a package per subject), and docs/game.md "Rules of the code". Read docs/remake/modes.md first: its questions are answered by their defaults (owner). For the engine use the lionengine skill only; an engine lack is written in the report, never worked around in silence. Read only what you need: grep before reading. The branch `old` (`git fetch origin old`, `git show origin/old:<path>`) describes the rules and holds the data of the old modes, never a model for the code. The story, the training, the random mode, the speedrun and the original game play step for step as before: their playtests and hashes do not move. The logic stays in the shared update step, seeded, driven by the inputs of each player only, so that two machines can play it: never a rule in the drawing. A choice nobody made: the simplest, written in docs/game.md "Open points" as TO BE DEFINED. Text of the player in the six strings files. Never skip or weaken a test. A mode built gets its own page in docs/remake/ (listed in docs/remake/README.md), its row in docs/remake/modes.md and docs/requirements.md, its pictures in docs/pictures/ when useful, all in the present state, no batch name nor date of a batch. Checks: the tests of the classes concerned while working, `mvn -B -q verify` at the end (logs to the scratchpad, read only the failing lines), `python3 -I scripts/check-docs.py`, `./gradlew -q assembleDebug lintDebug` in android/ when game or android changes; the mode started once from the launcher menu in the packaged desktop game under xvfb and looked at. One Conventional Commit with the trailers given, never push. Report in at most 30 lines: per item done, partial or gap, the choices made, the pictures to look at, commands with results, commit hash.

## M1: battle
Model: Opus. Effort: high (new mode, converter). Depends on: nothing.
Files you may edit: `game/**`, `desktop/**`, `android/**`, `convert/**`, `editor/**`, `docs/**`.

- Battle (questions 13 to 15): one player in the arena of `old`, its 84 waves converted from the data of `old` then given to the actors of today, 8 hit points, no life,
  "stay alive", won at the end of the waves, lost when dead; then back to the launcher menu with the time held (and the best time, as the speedrun does).
- Waves as data (a file by arena, read by a generic class, order and step of each entry), no arena name in the code; the seeded random where a wave needs one.
- `menu.GameMode` can start it; its hint, its rows (difficulty as the other modes), the pause and the quit.
- Think of what comes after: the same arena serves the versus, and a second player may join later.

Acceptance: a headless test plays the whole battle to its victory and to its defeat; a recorded playtest of the arena; pictures of three moments looked at.

## M2: versus
Model: Opus. Effort: high (rules of several players). Depends on: M1.
Files you may edit: `game/**`, `desktop/**`, `android/**`, `convert/**`, `editor/**`, `docs/**`.

- Versus (questions 1, 2, 6 to 8, 16 to 18): two players in the arena of the battle without monsters, 8 hit points, no life, one round, the last one alive wins, both dead at
  the same step is a draw; one potion from time to time at a seeded place.
- Devices: the first player the arrows, the second the left part of the keyboard, each its actions; a touch screen or a gamepad is the first player's. No key given to both. The keys of the second player
  get their row in the keys panel, saved with the options.
- Strokes that hurt a hero: a rule of the mode (`fight.FightRules` tests the actors only today), 1 point, the throw of an enemy hit, the time without a new hit; off in every other mode.
- Colours: a colour of clothes for each player (`old`: blue, green, ochre, red), by palette, the first player keeps his own; the panel of each player tells his colour.
- One screen that shows both (the arena or the middle of both), result told at the end, then back to the menu.

Acceptance: headless tests of the stroke, the death, the draw, the devices; pictures of the fight and of the result looked at.

## M3: co-op on one screen
Model: Opus. Effort: high (places written for one player). Depends on: M2.
Files you may edit: `game/**`, `desktop/**`, `android/**`, `convert/**`, `editor/**`, `docs/**`.

- First the places written for one player of docs/remake/modes.md: the stock of each player through the story; a death does nothing to the other and creates no actor again; a player without
  lives waits for the next stage, the game over comes when both have none; the actors of the ride and the flight read the screen of a player that is there; a mount and a dragon for each,
  one forced scrolling (`Flight`, `DragonFight` for each rider); the dragon follows its rider.
- Then the co-op (questions 1 to 8, 19 to 22) on one screen: the whole story, its own save, the first exit ends the stage, bosses with the same hit points, friendly strokes hurt nobody; the camera
  follows the middle and stops both at its edges (never a hero out of the screen for good, nor crushed; think of ladders, lifts, falls, water and boss cages).

Acceptance: headless tests of each place, two heroes through one stage of each world and each boss switch; the hashes of one player unchanged; pictures of 1-1, 5-1, 6-1 and a boss looked at.

## M4: co-op, split screen
Model: Opus. Effort: high (views). Depends on: M3.
Files you may edit: `game/**`, `desktop/**`, `android/**`, `docs/**`.

- The choice "one screen" or "split" in the menu of the co-op (question 23): split is side by side, a camera and a panel for each hero, each free in the stage. The forced scrollings and the arenas of the bosses keep both views right.
- The wave of actors that live near a screen follows the two cameras. The ambience, the water and the effects are right in each view; cost of a frame measured.

Acceptance: headless tests of the two cameras far apart, across a boss switch and after a death; pictures of both choices in the base and the wide view looked at.

## M5: network
Model: Opus. Effort: high (engine network). Depends on: M4.
Files you may edit: `game/**`, `desktop/**`, `android/**`, `docs/**`, `pom.xml`.

- Network with `lionengine-multiplayer` (questions 24 to 28): co-op and versus, 2 players, one hosts and plays; the local games listed, an address typed for the others, no server of ours. The server decides, as the engine gives it,
  tried first with one stage of world 1, then the versus and the co-op.
- A player who leaves or lags: a wait of 10 s told on the screen, then the host plays on alone. Another version is refused with its reason. Nothing received is trusted: sizes, values and order are checked, a bad message never stops the host nor reaches a file.
- Screens in the launcher menu: host, join (list, address), wait, errors. Permissions of Android as few as possible.
- Nothing listens or sends before the player asks for a network game.

Acceptance: headless tests of a host and a client over the loopback with delay, loss, departure and another version; two desktop games under xvfb play together, pictures of both looked at.
