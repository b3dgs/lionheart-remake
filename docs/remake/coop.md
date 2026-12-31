# Co-op

The story played by two heroes together on one keyboard, or a gamepad each, on one view for both or on a view for each. Each player has his own hearts, tries and crystals; the death of one does
nothing to the other. It is a mode of the launcher menu, with a save of its own.

![Four moments of a co-op: the swamp, the ride, the flight, the boss of world 7](../pictures/coop/moments.png)

## Scope

Covered: the mode Co-op of requirement G5 ([requirements.md](../requirements.md)) on one view for both and on a view for each
("Split screen"), and the rules of a play with several heroes outside an arena. The sections from "View" to "Bosses" say the rules of
one view; "Split screen" says what differs. Elsewhere: the questions and their defaults ([modes.md](modes.md), 1 to 8, 19 to 23), the menu
([launcher.md](launcher.md)), the keys, the colours and the arena of two players ([versus.md](versus.md)), the ride and the flight of one
hero ([hero.md](../reference/specs/hero.md), "Ride, world 5" and "Flight, world 6").

Units: pixels of the picture of the original, y downwards, and steps of 1/50 second.

Decided (owner, 2026-12-22, the defaults of modes.md): the whole story on its own save; a stock for each player; a death does nothing to the
other; a player without a try waits for the next stage, and the game is over when both have none; the camera follows the middle and stops both at its
edges; two mounts and one forced scrolling; the hit points of the bosses are unchanged; the strokes
between heroes hurt nobody; the split is a choice in the menu, side by side.

Decided (owner, 2026-12-26): a boss starts and a stage ends only once all the players in play have reached its point or its exit, whatever the
screens, over the network too; the one who is ready has a pennant, and stays free.

## State

| What | Where | Default |
|---|---|---|
| Hearts, tries, crystals and sword of each player between two stages | `stage.StoryRun`, one `stage.StockKept` by player | Those of the difficulty |
| Stage, checkpoint, points, continues, amulet | `stage.StoryRun`, one for all | A new game |
| Save | `saves/<story>-coop-<difficulty>.json`: the file of the story, with the member `others` for the players after the first | None |
| Hero in the play or not | `core.Simulation.getHero`: no object while he is not (`scene.StagePlay.isIn`) | In |
| Deaths, returns, starts of the stage | `scene.PlayTeam` | None |
| Place the camera follows, its leader, steps of each hero out of the picture | `scene.SharedFocus` | The middle |
| Orders and saddle of each rider | `actor.scroller.Flight`, one `FlightRider` by player | None |
| Screen of the co-op, one or split | `save.Options.splitScreen`, read by `scene.PlayServices.createPlay` | One |
| Camera of each player in a split screen | `scene.PlayCameras`, `view.StageCamera.setApart` | At his hero |
| Last place that each player reached, an exit or the point of the boss | `stage.Arrivals`, one by play | None |
| End of the ground that stops the one who waits | `hero.HeroSystem`, given by `scene.PlayTeam` | None |

Every rule is by index of the player, from 0, and takes 4 players; the menu starts 2 (`menu.GameMode.getPlayers`). The save of a story
of one player has no member `others` and is not touched by the co-op.

## Constants and tables

| Constant | Value | Meaning |
|---|---|---|
| `PlayTeam.RETURN` | 50 | Least steps between the end of a death and the return |
| `PlayTeam.SAFE` | 124 | Steps without a new hit of a hero who comes back: those left after a hit once he obeys again |
| `PlayTeam.BESIDE` | 16 pixels | Distance between two heroes put side by side |
| `PlayTeam.STEP` | 12 pixels | Most height between the two grounds side by side |
| `PlayTeam.ABOVE` | 64 pixels | Height between two dragons put one above the other |
| `PlayCameras.SPAN` | 200 pixels | Most distance between two heroes on the ground |
| `PlayCameras.JUMP` | 40 pixels | More distance for a hero in the air |
| `PlayMounts.SPAN` | 80 pixels | Most height between two dragons |
| `SharedFocus.BELOW`, `ABOVE` | 60, 80 lines | Room under and over the place followed for the lowest and the highest hero |
| `SharedFocus.GLIDE_X`, `GLIDE_Y` | 4, 6 pixels | Most move of a glide of the camera by step |
| `SharedFocus.LOST` | 100 | Steps out of the picture, or held at the edge, before a hero is brought back |
| `SharedFocus.PATIENCE` | 50 | Steps in the air or without an order before the camera may leave a hero for another one |
| `BossWait.SIDE` | 16 pixels by player | Distance before the point of a boss where a hero is at it: they start again there side by side |
| `PlayTeam.UNDER` | 128 pixels | Most height of an exit or of the point of a boss over its ground |
| `PennantView.STEPS` | 8 | Steps of each of the 4 pictures of the pennant |
| `PennantView.OVER` | 58 pixels | Between the feet of a hero and his pennant |
| `PanelLayout.STORY_WIDTH` | 137 pixels | Width of the panel of a player |
| `PlayDrawing.SEPARATION` | 2 pixels | Width of the black line between the views of a split screen |
| `StageCamera.SIGHT_SIDE` | 40 pixels | Least distance from a hero to a side of his view in a split screen |

## Placement

**Start.** The first hero is at the entry or the checkpoint, the second one 16 pixels to its left on the same ground; to its right if there is
a wall or no ground there, else at the same place. On the flight his dragon is 64 pixels under the first one, or over it in the lower part of
the map.

**Panels.** One for each player at the top of the view, the first at the left, the second at the right border: the hearts, the face in the
colours of the player, his tries, the crystals, the sword (with the option "Sword level"), the amulet when they have it, after the place of the sword. A third and a fourth panel would be under them.

## View

The three views show one picture for both. The camera follows the middle of the heroes alive, by the rules of the camera of one hero. All
is measured in the picture of the original, so the same buttons give the same play in the three views.

1. **Side by side.** The one who walks more than 200 pixels away stops as at a wall; in the air he has 40 pixels more, so a jump near the
   limit does not fall short at once.
2. **One above the other.** Up to 140 lines apart both are in the picture. Farther, the camera keeps one of them, the leader: at first
   the one on the ground who gives orders. It leaves him for the other one once he is in the air, or gives no order, for 50 steps while the
   other one stands and plays.
3. **Glide.** When a hero dies, comes back, is brought or takes the lead, the camera glides to its new place.
4. **Lost hero.** A hero out of the picture for 100 steps is brought beside the other one. So is the one who stays at an edge while the
   other one walks against the opposite one for 100 steps: nobody blocks the stage by staying behind. He loses nothing, and blinks as after a hit.
   It waits for the other one to stand on something, free and not hurt; never on the flight, where the scrolling holds both.

## Deaths

1. A hero dies as in the story, and loses a try. At the end of his death he leaves the play: no actor sees him, the camera follows the
   other one alone.
2. 50 steps later, and once the other one stands on something, free and not hurt, he comes back beside him: on the ground at his right or his left, at the
   same place on a lift, a platform or a narrow ledge, 64 pixels over or under him on a new dragon. All his hearts are full. No actor is
   created again, no checkpoint is lost, the music goes on.
3. A player without a try waits for the next stage, where he has one try again, as when the game is quit and resumed; his panel stays with 0 tries. The other one plays as if alone.
4. When no hero is left in the play, the stage starts again as for one hero: at the farthest checkpoint, for those who have a
   try, with the actors that lived.
5. When no player has a try left, the game is over: the continue of the story, which gives the tries of the difficulty to each.

## Ride and flight

- **Mounts.** Each hero has his mount on the ride and his dragon on the flight. A dragon follows and obeys its own rider only, its fire balls take
  his orders, and it leaves with him.
- **Scrolling.** One for both: forced while one of them rides or flies, and both are kept in the picture and carried.
- **Height.** An order that would take a dragon more than 80 pixels over or under the other one is not obeyed.
- **Metal dragon.** Its neck reads the hero it looks at, the nearest one.

## Arrivals

The same rules for the exits of a stage and for the point of its boss, on one view, on a half each and over the network (`stage.Arrivals`):

1. A hero **reaches** an exit when he touches it, alive. He reaches the point of a boss when he is at it or farther, at its height or lower; on
   the ground, but for the volcano of world 4, which switches in place.
2. It is **remembered by player**: nobody has to stay there, nor both at once. The last place reached counts. A hero who dies loses it, and has it
   again if he comes back at the place.
3. It happens once every player **awaited** has reached the same place: those who play, and a dead hero who will come back. A player without a try
   and a player who left a network game are not awaited: when the last one missing goes out that way, it happens for the one there.
4. Until then nothing of it starts: no cage, no limit of the camera, no music, no boss, no end. The one there is free, and may go and meet the
   other one.
5. **Two exits** to different stages are two places: with a hero at each, the play goes on, and either goes to the other exit. Two exits to the same
   stage are one.
6. **End of the ground.** The exits and the bosses are at the right of the stages, where a hero could fall out of the map past them. The one who
   waits stops, as at a wall, at the last column with a ground at the height of the place or higher. The way back stays free, with its dangers.
7. What the end of a stage gives (stocks, amulet, next stage, save) comes once, when it ends.

**Pennant.** The hero who waits has a small pennant in the colours of the face of his panel, over his head and under this face. It goes when he dies, and
when the boss starts or the stage ends. **Text.** "Waiting for player 2" at the bottom of the view, or of the half of the one who waits.

![The exit of 1-1 on one view and on two halves, the point of the boss of 1-3, the exit seen by the guest of a network game](../pictures/coop/ready.png)

Stages where a hero could go past the ground, and the stop holds him: past the exits of 2-1, 2-2, 2-3, 3-1, 3-2 and the hard 1-1, of the levels
`spider-cave`, `ancient-town`, `tower`, `secret`, `u-1` and `u-2`, and past the point of the boss of the level `swamp`. In the others the ground
or a wall goes to the end of the map.

## Bosses

- The boss starts by the rules above; both are where they went, nobody is moved.
- One case is left: a hero who reached the point, then went out of the cage. When it closes he is put beside the other one, without a loss: the cage
  would hold him in a wall or over a hole.
- On the ride and the flight the scrolling takes both to the point and waits for nobody; one who dies there comes back beside the other one, at it.
- In a map of its own (airship, metal dragon) both are moved by the same columns, and each has a new dragon where the boss part has one.
- The hit points of the boss are those of one hero. The one of world 8 counts the best sword of the two.
- After the victory both are protected and pose; a player who died before stays out until the next stage.

## Split screen

The row Screen of the launcher menu, "Shared" or "Split" ([launcher.md](launcher.md), "Panels"), kept with the options.

![Four moments of a split screen: the swamp, the ride, the flight, the boss of world 1](../pictures/coop/split.png)

**Views.** Two halves side by side, the first player at the left, with a black line of 2 pixels between them: 212 pixels each of 426, 159 of
320. Each has its camera, its layers, its water, its ambience and its panel, at the left of its top: the panel of the story, with the face in the
colours of the player.

**Free heroes.** Each goes where he wants: no distance stops him, nobody is brought beside the other one. Each camera follows its hero by
the rules of one player, in the picture of the original. The half shows the part of it that keeps the hero 40 pixels or more
from its sides.

**Actors.** Those near one of the cameras live: the window of the logic, 426 x 240, goes with each camera whatever the size of the
view ([views.md](views.md)). The step reads no size of a view: the same buttons give the same play in the three views.

**Deaths.** The hero comes back alone 50 steps after the end of his death, at the checkpoint, with all his hearts; he does not wait for the
other one to stand. He comes back beside the other one where the checkpoint may be lost: in a stage whose water rises, on the
ride and on the flight. While he is out, his half shows the other hero, and so it does until the next stage for a player without a
try.

**Ride and flight.** One scrolling: the two cameras are at the same column at every step, each at the height of its own hero, so two
dragons may be at any height from each other. Both heroes are held by the edges of the picture of the original, wider than a half; each
half goes with its hero inside that picture, and keeps him at its middle or left of it, to show what comes. The most distance on the ride, the lost
hero and the return beside the other one are those of one view. The metal dragon and the monsters that turn read the screen of the hero they
look at.

**Bosses.** As on one view ("Arrivals"): the first one there waits for the other one, then the cage holds both, and both cameras. In a map of its
own both start in it.

**Cost of a frame.** `scene.SplitMeasure` steps the play and draws it on the software renderer of the desktop without a window, as
`scene.PassageMeasure` does ([passage.md](passage.md), "Budget"; the same commands with its name). The heroes walk to and fro, far from each
other in 1-1; the third run of 1000 steps is kept, its first 100 left out. Time of the processor, median, then the one that 99 of 100 do not
pass, 4 cores at 2.1 GHz:

| Stage, view of 426 x 240 | One player | One screen for two | Split |
|---|---|---|---|
| Step, 1-1 | 0.03, 0.05 ms | 0.03, 0.06 ms | 0.05, 0.11 ms |
| Step, 5-1, 6-1, 7-1 | 0.02 to 0.04, 0.14 ms | 0.02 to 0.05, 0.09 ms | 0.02 to 0.06, 0.09 ms |
| Drawing, 1-1 | 1.09, 1.31 ms | 1.15, 1.65 ms | 1.13, 1.91 ms |
| Drawing, 5-1 | 0.69, 1.01 ms | 0.72, 0.86 ms | 0.80, 0.94 ms |
| Drawing, 6-1 | 0.49, 0.56 ms | 0.52, 0.59 ms | 0.57, 0.68 ms |
| Drawing, 7-1 | 1.22, 4.57 ms | 1.19, 1.67 ms | 1.26, 1.78 ms |

In 320 x 240 the drawing takes 0.38 to 0.89 ms for one player and 0.49 to 1.05 ms split. A frame at 60 pictures a second has 16.7 ms. Not
measured: the window of a desktop, Android.

## End of a stage

The stage ends once both have reached its exit ("Arrivals"); the victory over a boss and the amulet of a secret stage end it for both at once. Each keeps his hearts, tries, crystals and sword; the amulet that one takes is of both. The
passage without interruption ([passage.md](passage.md)) is for one player: with two, the next stage is loaded behind the black.

## Input

The keys and the gamepads are those of [versus.md](versus.md), "Keys". The pause and the quit are the first player's. The keys of the cheat mode answer nothing (requirement P13), but with
the debug view (`--debug`) or in a development build, where the first player has it.

## Events

| Event | What follows |
|---|---|
| Start in the launcher menu | The introduction, then a new story for two; its save is `<story>-coop`. Continue resumes it ([launcher.md](launcher.md), "Events") |
| Stroke of a hero on the other | Nothing |
| Victory, amulet of a secret stage | As in the story, for both |
| Exit, point of a boss | As in the story, once both reached it |
| Game over | The continue of the story; after a yes both play again |

## Edge cases

- **Plant that eats.** It holds one hero; the other one goes on.
- **Trembling platform.** One hero on it is enough for it to tremble and to hold the camera; each of them is carried.
- **Hanging companion.** A hero on a rope, a creeper or a ledge is not a place for two: the return waits for him to stand.
- **Companion who dies in the wait.** Both are out: the stage starts again.
- **Boss of world 4.** It is a monster of the stage, created when a camera comes near: it stays out of the stage until both are there.
- **Hero lost by the shared view while he waits.** He is brought beside the other one, and stays ready.
- **Volcano.** The one who waits is on the ground under the points, from which he cannot climb back. Nothing hurts him there.
- **Same place.** Two heroes may stand on the same place: they never stop each other.

## Display between steps

Each hero is drawn between two steps from his own places. A hero put at another place is drawn there at once.

## Tests

| Test | What it asserts |
|---|---|
| `scene.SplitScreenTest#testViews`, `#testDrawing`, `#testChoice` | Two halves, their panels and the line between them; the choice of the menu |
| `scene.SplitScreenTest#testFar`, `#testSizes` | Two heroes far apart, the actors near each; the same places in the three views |
| `scene.SplitScreenTest#testDeath`, `#testDeathOverLava` | The return at the checkpoint, or beside the other one over lava; the view meanwhile |
| `scene.ArrivalsTest#testBoss`, `#testBossLeft`, `#testRide` | One hero at the point: no boss, he is free; both: the boss, nobody moved; the one who left the arena; a death just before the point of the ride and of the flight |
| `scene.ArrivalsTest#testExit`, `#testExitShared`, `#testTwoExits` | One hero at the exit of 14 stages: no end, no fall; both: one end; two different exits, two to one stage |
| `scene.ArrivalsTest#testDeathOfReady`, `#testDeathOfAwaited`, `#testDeparture`, `#testText` | Who is ready and who is awaited after a death, the last one, a departure; the view of the text |
| `scene.PlayMirrorTest#testReady` | The pennant on both machines of a network game, the same pictures |
| `scene.SplitScreenTest#testBoss`, `#testOwnMap` | A stage played to its boss by one, who waits for the other one; the maps of the bosses |
| `scene.SplitScreenTest#testScrolling`, `#testThrough` | One column for both cameras on the ride and the flight; a stage of each world but the flight, to its end |
| `scene.CoopTest#testStart`, `#testPanels` | Two heroes side by side at the start of the stages of the 8 worlds; the panels in the narrowest view |
| `scene.CoopTest#testDeathOfOne`, `#testDeathOfBoth`, `#testWait` | Nothing changes for the other nor for the actors; the start again; the wait, the game over, the continue |
| `scene.CoopTest#testEdge`, `#testBelow` | The edges, the hero brought back |
| `scene.CoopTest#testThrough`, `#testThroughAlone` | A stage of each world by two heroes; the end by one while the other one waits |
| `scene.CoopTest#testBoss`, `#testCage` | The switches to a boss part, a death in it, the cage around both |
| `scene.CoopTest#testFlight`, `#testRide` | A dragon and a mount for each, one scrolling |
| `scene.CoopTest#testStory`, `stage.StoryRunTest#testTwoPlayers`, `save.ProgressFileTest#testOthers` | The stocks through the stages, the save apart |
| `scene.PlaytestViewsTest`, `scene.StagePlaytestTest` | One hero plays as before |

## To be defined

| Subject | Choice taken |
|---|---|
| Place and time of a return | Beside the other hero, after 1 second, as soon as he stands |
| Hero left behind | Brought back after 2 seconds, without a loss |
| Player without a try | One try in the next stage |
| Distance on the ground and in the air | 200 and 240 pixels |
| Height between two dragons | 80 pixels |
| Best sword for the boss of world 8 | The better one of the two |
| Split: place of a return | The checkpoint, at once; beside the other one if the water rises, on the ride and on the flight |
| Hero ready for a boss, out of its cage when it starts | Put beside the other one, without a loss |
| Places waited for: distance before the point of a boss, place of the text, look and place of the pennant | 32 pixels for two; the bottom of the view; 9 x 10 pixels over the head and under the face of the panel |
| Split: ride and flight | One scrolling, held by the edges of the picture of the original, 200 pixels between the riders, any height between two dragons |
| Split: half of a player who is out | Shows the other hero |
| Split: line between the halves, screen by default | 2 black pixels; one screen |
| Texts `launcher.hint.coop`, `launcher.hint.coop-split`, `launcher.screens` and its two values in fr, es, de, pt, it | Machine translation, to be reviewed by the owner |
