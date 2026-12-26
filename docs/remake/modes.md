# Other modes: what exists, what to decide

Status: page of questions for batch G29 of [game-6-more.md](../batches/game-6-more.md). Owner, 2026-12-22: the default of each of
the 28 questions is taken. Built: the speedrun ([speedrun.md](speedrun.md)), the battle ([battle.md](battle.md)) and the versus
([versus.md](versus.md)).

## What the old remake had

Read on `old`, as a description. Its README names no mode: the facts come from its menu texts, its stages (`stage/`, maps in
`level/`) and its rules (`World.java`, `StateDead.java`, `MenuLauncher.java`). Each mode ends in the old menu.

| Mode | What it was | Files on `old` |
|---|---|---|
| Speedrun | 1 to 4 players, 4 maps of 334 x 32 tiles, no monster, no item, a clock on screen | `stage/speedrun/` |
| | 1 hit point, no life. First at the last checkpoint wins, all stop. Ends too when all are dead | `level/*/speedrun/` |
| Battle | 1 to 4 players against waves: 84 waves, 169 objects, the last at 163 s. "Stay alive" | `stage/battle/` |
| | Map of 62 x 32 tiles, 8 hit points, no life. Won at 176.7 s, lost when all are dead | `level/swamp/coop/` |
| Versus | 2 to 4 players against each other, the map of the battle without monsters | `stage/versus/` |
| | 8 hit points, no life. The last one alive wins | `level/swamp/coop/` |
| Co-op | No mode of its own. The change log of 1.3.0 says "Coop". Story and training: 1 player | None |
| Local screen | Always split: 2 views for 2 players, 4 for 3 or 4 players. Never one shared screen | `GameConfig.java` |
| Devices | Three parts of the keyboard and 4 gamepads, a device given to each player | `input.xml` |
| Network | Never offered: its two buttons are commented out. Clients join a server by IP address and name | `Launcher.java` |
| | Speedrun, battle, versus. The server has no hero. It sends objects, hits, items, states, time, water | `PlayerNetwork.java` |

In speedrun, battle and versus a dead player does not come back. The rule of the strokes tests no
mode: a stroke hurts another player and pushes him away.

## What the new remake has today

| Mode | State | Where, and what is already true for it |
|---|---|---|
| Speedrun | Played | `LauncherFlow`, `PlayScene.alone`: any stage of the story set, with its enemies, for one player |
| | | Clock on screen, pauses out of it, time told at the end, best time by stage and difficulty in the menu |
| | | The stock of a new game; a game over gives 2 lives back, the time goes on |
| Battle | Played | The arena and the 84 waves of `old` with the actors of world 1, for one player: 8 hearts, no life |
| | | Won at 176.7 s, lost when dead; clock on screen, longest time by difficulty in the menu |
| Versus | Played | Two players on one keyboard in the arena, one view for both: 8 hearts, no life, one round |
| | | Strokes between heroes by a rule of the stage, a colour and a panel for each, a potion every 20 s |
| Co-op | Listed only | `StagePlay` plays two heroes: own inputs, stock, camera, panel, restart (`#testTwoHeroes`) |
| | | Views side by side (`PlayTouch.split`), each a half of the frame: 213 pixels of 426, 160 of 320 |
| Network | Listed only | Steps of 1/50 s, seeded random, inputs given by player or recorded (`Simulation.step`). No dependency yet |

Places written for one player:
- The story: `Game.PLAYERS` is 1 (the game has 2, `Game.LOCAL_PLAYERS`); at a stage end the stock of one player goes to all (after a boss, the first player's).
- One game over stops all. One exit ends the stage for all. The farthest checkpoint is shared. Any player pauses or quits.
- A restart of one player creates the actors alive again for all, and in some stages the killed ones too.
- Ride and flight: the actors read the screen of the first player; one `Flight` and one `DragonFight` serve all.
- A dragon follows the nearest hero, not its rider, and the orders of the last player replace those of the others.
- Every gamepad and the touch controls go to the first player; no gamepad on the desktop.

## Questions
### Every mode with several players
1. How many players on one machine? `old` had 4. Default: 2 now, no rule that forbids 4.
2. One stock for all, or hearts, lives and crystals for each? Default: each his own, as the code does.
3. What does a death do to the other? Default: nothing. He plays on, and the restart does not create the actors again.
4. A player without lives: is the game over for all? Default: no. He waits for the next stage; over when both have none.
5. One screen, two players far apart: what does the camera do? Default: it follows the middle and stops both at its edges.
6. Who owns the devices? Default: first player the arrows, second the left keyboard; each gamepad its player; touch the first only.
7. Do friendly strokes hurt? `old`: yes, everywhere. Default: in versus only.
8. How do we tell the heroes apart? Default: a colour of clothes for each, as `old` (blue, green, ochre, red).
### Speedrun
Built with the four defaults: [speedrun.md](speedrun.md).

9. The stages of the story, the 4 empty maps of `old`, or both? Default: the story now, the 4 maps later as a story set.
10. After a death? `old`: out. Today: back at the checkpoint, time running. Default: as today.
11. A clock on screen, a best time kept by stage and difficulty, pauses out of the time? Default: yes to the three.
12. One player, or a race on a split screen as `old`? Default: one player; the race after the co-op.
### Battle
Built with the three defaults: [battle.md](battle.md).

13. Waves in an arena (`old`) or the bosses in a row (`GameMode`)? Default: the waves, the bosses as a second choice later.
14. Convert the arena and the 84 waves of `old`, or a new arena? Default: convert them, then tune with the actors of world 1.
15. Alone or with a second player, ending at 176.7 s or without end? Default: alone first, the end of `old`.
### Versus
Built with the three defaults, and those of 1, 2 and 6 to 8: [versus.md](versus.md).

16. Last alive wins with 8 hit points (`old`), or rounds? Default: as `old`, one round; rounds once it is played.
17. What does a stroke do to a hero: hit points, push, time without a new hit? Default: 1 point, the throw of an enemy hit.
18. The arena of the battle, with or without items? Default: the same arena, without monsters, one potion from time to time.
### Co-op on one screen, then split
19. The whole story, or stages alone? Default: the whole story, on its own save.
20. Must both reach the exit? Today the first ends the stage. Default: the first ends it, the other follows with his own stock.
21. Ride (world 5) and flight (world 6): two mounts, one for two, or no co-op there? Default: two mounts, one forced scrolling.
22. Bosses: more hit points for two? Default: no, as the original.
23. Split: always, or only when far apart? Side by side or stacked? Default: a choice in the menu, side by side.
### Network
24. Which modes, how many players? Default: co-op and versus, 2 players, one hosts and plays.
25. The local network only, or the Internet by address, without a server of ours? Default: both, the local games listed alone.
26. The engine gives a server that decides, not steps in lockstep. Keep it? Default: yes, tried first with one stage of world 1.
27. A player leaves or lags: wait, or go on? Default: a wait of 10 s, then the host plays on alone.
28. Desktop with Android in the same game? Default: yes, same version only. Equal results on both are not established.

## Order proposed

1. Speedrun: built, to be played by the owner before the next mode.
2. Battle for one player: built, to be played by the owner. Its arena is also the one of the versus.
3. Versus: built, to be played by the owner. Next for it: `input-sdl` of the engine for gamepads on the desktop (G34).
4. Co-op: one screen, then split; the places above are corrected first. Engine: cameras and views, already there.
5. Network, last. Engine: `network`, `multiplayer` (`Host`, prediction). The game describes each state sent and its objects.
