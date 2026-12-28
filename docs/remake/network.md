# Network

Two machines play the versus or the co-op together. One player hosts and plays, the other one joins him from the list of the games of the
local network or by an address. The host decides everything: his machine runs the play and tells the other one what to show. No server
of ours, no account, no name. It is a mode of the launcher menu.

![Two machines side by side: the panels, a duel, the co-op in 1-1 and 6-1, then a silence and another version](../pictures/network/moments.png)

## Scope

Covered: the mode Network of requirement G5 ([requirements.md](../requirements.md)), questions 24 to 28 of [modes.md](modes.md) with
their defaults. Elsewhere: the rules of the duel ([versus.md](versus.md)), of the story for two ([coop.md](coop.md)), the menu
([launcher.md](launcher.md)).

Units: steps of the play of 1/50 second, meters (16 pixels), bytes per second of the messages without the headers of UDP and IP.

Engine: the modules `network` (transport UDP, connection, discovery) and `multiplayer` (`Host`, `ServerWorld`, `ClientWorld`, replication).

## State

| What | Where | Kept |
|---|---|---|
| The sessions of the menu: a host, a search, a guest, one at most | `network.Lobby`, in `scene.NetworkStart` | No: closed when the panel is left |
| What the host plays: duel or co-op, saved or new game; the address typed | `menu.LauncherNetwork` | No, for the time of the program |
| Story set and difficulty of the co-op | The options of the host, those of the menu | Yes |
| Connection of the host, buttons and beat of the guest | `network.HostSession` | No |
| Connection of the guest, orders of the host | `network.GuestSession` | No |
| Save of the co-op | The one of the co-op of the host (`-coop`), written by the host only | Yes. The guest writes nothing |

## Constants and tables

| Constant | Value | Meaning |
|---|---|---|
| `UdpTransport.DEFAULT_PORT` | 19880 | UDP port of the host, the one of the engine; the guest takes a free one |
| `NetworkSchema.PLAYERS` | 2 | Players of a game |
| `NetworkSchema.TIMEOUT` | 10 s | Silence after which a player is lost, a load left out |
| `NetworkSchema.LOADING` | 60 s | Time a machine has to load a stage, the longest silence that the engine allows a connection |
| `Silence.SHORT` | 50 steps | Silence after which the wait is told and the play waits |
| `HostLink.TEXT_STEPS` | 200 steps | Time a departure is told |
| `NetworkSchema.BEAT_STEPS` | 10 steps | Between two beats of a machine |
| `GuestSession.MOST_OBJECTS` | 2,048 | Objects a host may show at once; 41 at most in the stages of the tests |
| `MirrorCheck.MOST_COLOURS` | 256 | Sets of colours a host may give to the bosses of a stage; the first boss has 4 |
| `GameSearch.MOST` | 4 | Games listed |
| `ActorWriter.MARGIN` | 96 pixels | Around the view of the guest, where the actors are sent |
| `ActorMirror.LEAP` | 48 pixels | Move in one step drawn as a jump, not as a slide |
| `ShownPlay.SOUNDS` | 12 | Last sounds sent with each snapshot |
| `ShownPlay.SIDE` | 50 | Most of the side of a sound, to the left (-50) or to the right |
| `NetworkGame.VIEW` | 426 x 240 | View of each player, on both machines |

## Version

A guest is refused unless both games are the same: `network.NetworkVersion` makes one number from the form of the state sent (kinds, fields,
bounds) and the content of the files that the play reads: stories, difficulties, stages, levels, maps, themes, musics. A file of the data
folder of the player ([modding.md](../modding.md)) which changes one of them makes another version. The number of the release is not in it. A
worker of the platform computes it once, when the player first hosts, searches or joins: about 0.2 s, longer on a phone. The menu goes on
and shows meanwhile what it shows of a search or a question without an answer yet. The
search shows a game of another version as "Other version", and the refusal of a connection tells the same.

## Launcher menu

`menu.LauncherNetworkPanels`. The mode Network shows no story nor difficulty on the first panel; Start game opens a panel of two rows.

| Panel | Rows |
|---|---|
| Network | Host a game; Join a game; Done |
| Host a game | Game mode (Co-op, Versus); Story set, Difficulty (co-op); Game (Saved, New), when the co-op has a save; Your address; Player 2 (Awaited, Connected); Start game, once player 2 is here; Done |
| Join a game | A row for each game found, its address and what is played, or why it cannot be joined (Other version, Full); Search again (Searching, None found); Type an address; Done |
| Type an address | Four numbers, first those of the own address: typed with the digits, left and right 1 by 1, the button by 10; Connect; Done |
| Join a game, after a choice | The address asked; Player 1 (Asked, Connected, Not connected); Done |

The address to give to the other player is the row "Your address": left and right show the ones of the other networks of the machine. The
first are the private ones of a local network. Over the Internet the host gives the address of his router, which must send the UDP port 19880
to his machine: the game does not open it.

The search asks every machine of the local network at the port of the game, by the general broadcast address and by the one of each private
network of the machine (8 at most), for 1 s.

Nothing listens, sends or asks a permission before Host a game or Join a game. Going back closes all: the panel of the host its game, the
one of the search its search, the one of the wait its connection. The game itself closes its connection when its scene is left.

Under the rows, the reason of the last end:

| `SessionEnd` | Text | When |
|---|---|---|
| `VERSION` | The other game has another version | Refused at the connection |
| `FULL` | This game is full | Two players already, or the game has started |
| `NO_ANSWER` | No game answers at this address | Nothing for 10 s |
| `LEFT` | The other player left the game | He quit, or closed his panel |
| `LOST` | The other player is lost | Silence of 10 s in the game |
| `UNAVAILABLE` | The network cannot be used | The port or the socket is refused by the system |
| `DENIED` | Allow the local network in the settings | The player refused the permission of the system |
| `BROKEN` | Closed: a wrong message came | What the host sent is out of its bounds, of its order or of the stage |
| `FINISHED`, `FINISHED_AMULET`, `GAME_OVER` | None | Told by the end of the duel, the ending or the game over |

## View

Both machines draw the wide view of 426 x 240 (`scene.NetworkStart` gives the one of the options back after the game), whatever their screens, the option View and the option Original game: the host computes the
camera of the guest, so he must know its size. The panels, the filters and the look of the effects stay those of the options of each machine.

- Co-op: each player has his camera and draws a full picture of his own hero, as in the split screen ([coop.md](coop.md)) with the
  whole size for each. On the ride and the flight both cameras share the column.
- Versus: both draw the same shared view.

## Host

`scene.HostLink`, given to the `scene.PlayScene` of every other mode. A step of the host, in the server of the engine:

1. The messages are read; the buttons of the guest of this step are taken (the seven of the play, no other).
2. The play runs one step (`StagePlay.step`), as with two players on one keyboard. The random numbers have the seed of every play
   (`Simulation.DEFAULT_SEED`): the guest computes nothing, so he needs none.
3. `scene.PlayWriter` writes what the guest shows, and the engine sends the changes in a snapshot.

A network game without its guest is the play of one player of the mode: the same steps, nothing sent.

## What is sent

To the guest, 50 snapshots per second, the changes only, all numbers whole and between the bounds of their field (`network.ShownField`):

| Object | Fields |
|---|---|
| Play | What it does (runs, paused, waits, asks the continue, told), black flash, boss switched, winner, music and its changes, steps, clock, water, waves, the 12 last sounds and their sides |
| View | The state of the camera of the guest, the count of its cuts |
| Hero, one by player | Look and animation, place, stock and panel, the player he waits for at an exit or a boss |
| Actor, near the view of the guest | Type, picture, state of its look, place; the weak point of a boss and its colours |
| Cell | A cell of the map whose tile changed |

By reliable messages: the order of a stage (`StageOrder`: its number, the mode, then the story, the difficulty, the stage and the checkpoint
as places in the lists of the game, the amulet, the kind of passage, and if both have the debug view). Never a name or a path.

To the host: the buttons of the play, and 5 times per second a beat (`GuestBeat`): the last stage loaded, his two options of the jump and if his
game has the debug view. The first one leaves with his connection. To
the guest, as often, a beat too (`HostBeat`), which says that the host is there when no stage is shown.

| Measured, two heroes who run and fight | To the guest | From the guest |
|---|---|---|
| Versus | 4.4 kB/s, 5.2 at most | 2.1 kB/s |
| 1-1 | 4.4 kB/s, 6.5 at most | 2.1 kB/s |
| 5-1 | 10 kB/s, 13 at most | 2.1 kB/s |
| 2-1 | 18 kB/s, 22 at most | 2.1 kB/s |
| 6-1 | 23 kB/s, 29 at most | 2.1 kB/s |

| Step, on the build machine | Play alone | Host | Guest |
|---|---|---|---|
| Versus | 0.007 ms | 0.016 ms | 0.008 ms |
| 1-1 | 0.025 ms | 0.037 ms | 0.011 ms |
| 2-1 | 0.097 ms | 0.119 ms | 0.020 ms |
| 6-1 | 0.065 ms | 0.086 ms | 0.023 ms |

A step has 20 ms.

## Mirror

`scene.PlayMirror` on the guest. He loads the same stage as the host, runs no rule in it, and puts in its actors, heroes, cells, camera and
panels what the last snapshot says. The drawing is the one of every mode: the same state gives the same picture, pixel by pixel.

- A place is drawn between two snapshots by the engine, two intervals late; a move of more than 48 pixels in a step is a jump.
- An actor appears and vanishes at once, up to 2 steps before its place is reached.
- The sounds and the music start on the guest from the numbers received; a sound lost with its datagram is found in the next one. The host gives
  each sound its side in the view of the guest ([sound.md](sound.md), "Two players").

## Guest

`scene.GuestScene`:

1. An order of a stage: refused, and the game left, when the stage before is not loaded, when its number does not follow, when its story,
   difficulty, stage or passage is not in the game, or when the mode changes during the game. Else the stage is loaded by the loader of every mode.
2. The loading picture stays until the first snapshot of the stage: the host decides when it is left. It fades then on both.
3. His buttons go to the host, 50 times per second.

The guest sees his hero move after the time his button takes to the host and back, and the two intervals of the drawing: 40 ms more than the
round trip. On a local network it is hardly seen.

## Wait

| What happens | On the screen of the host | On the one of the guest |
|---|---|---|
| The guest loads the stage | Waiting for player 2; the play waits, 60 s at most | His loading picture |
| The host loads the stage | His loading picture | His loading picture, 60 s at most, without a word of a silence |
| No message of the other for 1 s | Player 2 does not answer: 9 s, down to 1; the play waits | The same of player 1 |
| He answers again | The play goes on | The same |
| 10 s without a message | Player 2 left the game, 4 s; the host plays on alone | The launcher menu, with the reason |
| The guest quits | The same, at once | The launcher menu |
| The host quits | The launcher menu | The launcher menu: The other player left the game |
| The host pauses, or is asked to quit | Pause | Pause |

While the play waits, neither the actors nor the clock run.

A load blocks its machine, which neither reads nor sends until its end. Each machine counts the silence of the other one in its own steps, so its
own load is not in it, and gives him up by its own count: 10 s in the play, between two stages and before the first one, 60 s from the order of a
stage to the first news of it. News that say nothing of the play do not count: a guest without his beat, or a host without the states of the
stage, is silent whatever else he sends.

Alone, the host goes on with the rules of the mode: in the co-op the hero of player 2 leaves the stage and never comes back, his stock waits
in the save; in the versus the host wins. A guest cannot join again: the host starts another game, from the save in the co-op.

## Input

The first player of each machine: arrows or keys of its options, gamepad, touch controls. The pause belongs to the host. The button Quit asks
each one on his own screen.

**Cheat mode** (requirement P13). Its keys answer nothing in a network game, unless both games were started with the debug view (`--debug`, or
development builds). The guest tells that his was; the host decides it with the first stage, tells it in each order of a stage and keeps it to the end,
even once the guest left (`HostLink.hasDebug`). Then the first player of the host has it as on one machine: his keys count but the one of the
sky, those of the guest never do, and the guest is shown the same stage, flight, black and earthquake, without the clock
of a duel, whose end then leads both to their launcher menu at once. The pose of the extro ends the
game on both with the ending. A game with the debug view and one without play together, without the cheat mode.

## Events

| Event | Host | Guest |
|---|---|---|
| Next stage, checkpoint, passage | Orders the stage, loads it | Loads it, same fade or no cut |
| Game over with continues left | The question of the co-op | Player 1 is asked to continue; he waits |
| Continue refused, or none | Game over, then the launcher menu | The same picture, then the launcher menu |
| End of the story | Ending, then the launcher menu | The same |
| End of the duel | Winner and time; his button leaves | The same; his own button leaves |

## Trust

Nothing received is trusted, on both sides:

- The engine checks sizes, order and duplicates of the datagrams, and answers nothing larger than the question to an address not verified yet.
- Each number has its bounds, checked before it is kept; a value out of them ends the session, never the host.
- The guest checks what is in these bounds against the stage he loaded (`scene.MirrorCheck`): the start of the boss part, the winner, the
  music, the players, the view, the limits of the camera, the picture and the colours of a boss, the cells of the map and their tiles. A value
  that his stage does not have, or a hero who waits for himself, for nobody of the play or in a duel, ends the session. A picture that a sheet does not have is not drawn, a sound that does not exist is not played.
- He takes 2,048 objects at once. Whatever else fails while a state is put in the stage ends the session too, never the game.
- The guest sends buttons, a stage number and three switches, no more. A guest who lies about his debug view only lets the host cheat on his own
  machine. A beat which is not whole is refused, and says nothing. The host counts him lost when his beat is silent for 10 s, or when he does
  not load a stage in 60 s, even if his connection lives.
- The host names nothing: a story, a stage and a sound are places in the lists of the game. No text received is drawn, no file is named or written.
- The name of a player is a constant; the name of a game found is only compared with the two that exist.

The messages are not encrypted and the host is not proved: play with someone you know.

## Android

| Permission | Why |
|---|---|
| `INTERNET` | Any socket, on a local network too. Given at the installation |
| `CHANGE_WIFI_MULTICAST_STATE` | The Wi-Fi drops the broadcast of a search without the lock that the host takes. Given at the installation |
| `ACCESS_LOCAL_NETWORK` | Android 17 and above: the local network. Asked to the player when he hosts or joins, never before |

What the player asked (host, search, join) waits for his answer and starts with it. A refusal is told in the panel ("Allow the local network in
the settings"), and the next try asks again. No permission for the storage, the place or the state of the network.

## Edge cases

- The original display (`--original`) has no network game: the mode says so.
- A web page has no socket, so no network game (`scene.Edition`): the mode is listed and says so.
- Two hosts on one machine: the second one tells that the network cannot be used, the port being taken.
- The guest leaves while the menu of the host fades: the host plays alone. The host leaves while the one of the guest fades: the menu again.
- An address is IPv4.

## Tests

| Test | Rules |
|---|---|
| `network.SessionTest`, `network.LobbyTest` | Join, buttons, delay, loss, departure, another version, full; silence in the play, between two stages, in a load, with a connection that lives; the version off the menu, the permission answered later; one test over UDP on the loopback |
| `network.HostileTest`, `network.ShownTest` | Random, cut, huge and false messages against the host and the guest; too many objects; no answer larger than the question; bounds |
| `scene.FalseHostTest` | Well formed values at the limits of every field, and mixed, in four stages and the arena: refused or drawn; those that the stage does not have refused, the cells of the map too |
| `network.NetworkVersionTest` | Same files, same number; a changed file, another one |
| `scene.PlayMirrorTest` | 22 stages of every story set, a duel and the bosses, played at random: same pictures; delay and loss; less than 40 kB/s |
| `scene.PlayMirrorTest#testReady` | A hero who waits for the other one at an exit or a boss: the same pennant |
| `scene.NetworkGameTest#testCheats`, `scene.PlayMirrorTest#testCheats` | The cheat mode with the debug view on none, one and both machines; what the guest is shown |
| `scene.NetworkGameTest` | Two machines: stages, continue, game over, ending, duel, pause, quits, silence, save of the host only |
| `scene.NetworkMenuTest`, `menu.LauncherNetworkTest` | From the menu to the play and back; what each panel opens and closes |

## To be defined

| Subject | Choice taken |
|---|---|
| The hero of the guest answers after the round trip (prediction of the engine) | No prediction: the play of a hero needs the whole stage, which the guest does not run. To be judged by the owner over a slow network |
| A player who left comes back | No |
| Pause asked by the guest | Nothing: the host pauses |
| View of 426 x 240 for both | Yes, with borders on a screen of 4:3 |
| Desktop with Android | Allowed, same version. A desktop host accepts the game of the Android emulator, which shows the duel and is then too slow to answer; not played with a phone |
| Load of a stage longer than 60 s (a very slow phone) | The game ends: the engine loads on the loop, and gives no longer time to a connection |
| The port cannot be changed | 19880 |
| The code of a game, a password | None |
| Texts `network.*` and `launcher.*` in fr, es, de, pt, it | Machine translations, to be reviewed by the owner |
