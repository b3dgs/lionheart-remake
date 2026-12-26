# Co-op

The story played by two heroes together on one screen and one keyboard. Each player has his own hearts, tries and crystals; the death of one does
nothing to the other. It is a mode of the launcher menu, with a save of its own.

![Four moments of a co-op: the swamp, the ride, the flight, the boss of world 7](../pictures/coop/moments.png)

## Scope

Covered: the mode Co-op of requirement G5 ([requirements.md](../requirements.md)) on one view for both, and the rules of a play with several
heroes outside an arena. Elsewhere: the questions and their defaults ([modes.md](modes.md), 1 to 8, 19 to 22), the menu
([launcher.md](launcher.md)), the keys, the colours and the arena of two players ([versus.md](versus.md)), the ride and the flight of one
hero ([hero.md](../reference/specs/hero.md), "Ride, world 5" and "Flight, world 6").

Units: pixels of the picture of the original, y downwards, and steps of 1/50 second.

Decided (owner, 2026-12-22, the defaults of modes.md): the whole story on its own save; a stock for each player; a death does nothing to the
other; a player without a try waits for the next stage, and the game is over when both have none; the camera follows the middle and stops both at its
edges; the first exit ends the stage for both; two mounts and one forced scrolling; the hit points of the bosses are unchanged; the strokes
between heroes hurt nobody.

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
| `PanelLayout.STORY_WIDTH` | 132 pixels | Width of the panel of a player |

## Placement

**Start.** The first hero is at the entry or the checkpoint, the second one 16 pixels to its left on the same ground; to its right if there is
a wall or no ground there, else at the same place. On the flight his dragon is 64 pixels under the first one, or over it in the lower part of
the map.

**Panels.** One for each player at the top of the view, the first at the left, the second at the right border: the hearts, the face in the
colours of the player, his tries, the crystals, the sword, the amulet when they have it. A third and a fourth panel would be under them.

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
3. A player without a try waits for the next stage, where he has one try again; his panel stays with 0 tries. The other one plays as if alone.
4. When no hero is left in the play, the stage starts again as for one hero: at the farthest checkpoint, for those who have a
   try, with the actors that lived.
5. When no player has a try left, the game is over: the continue of the story, which gives the tries of the difficulty to each.

In views of their own (`StagePlay` with one view for each player) the hero comes back at the checkpoint, and until then his view follows the
other one.

## Ride and flight

- **Mounts.** Each hero has his mount on the ride and his dragon on the flight. A dragon follows and obeys its own rider only, its fire balls take
  his orders, and it leaves with him.
- **Scrolling.** One for both: forced while one of them rides or flies, and both are kept in the picture and carried.
- **Height.** An order that would take a dragon more than 80 pixels over or under the other one is not obeyed.
- **Metal dragon.** Its neck reads the hero it looks at, the nearest one.

## Bosses

- The point of a boss starts it as soon as one hero reaches it. In the map of the stage, the hero left behind by the cage, farther than 200
  pixels or 40 pixels over or under the other one, is brought beside the one who is farther in the stage.
- In a map of its own (airship, metal dragon) both are moved by the same columns, and each has a new dragon where the boss part has one.
- The hit points of the boss are those of one hero. The one of world 8 counts the best sword of the two.
- After the victory both are protected and pose; a player who died before stays out until the next stage.

## End of a stage

The first hero in an exit ends the stage for both. Each keeps his hearts, tries, crystals and sword; the amulet that one takes is of both. The
passage without interruption ([passage.md](passage.md)) is for one player: with two, the next stage is loaded behind the black.

## Input

The keys are those of [versus.md](versus.md), "Keys". The pause, the quit and the cheat mode are the first player's.

## Events

| Event | What follows |
|---|---|
| Start in the launcher menu | The introduction, the main menu, then a new story for two; its save is `<story>-coop` |
| Stroke of a hero on the other | Nothing |
| Victory, exit, secret stage | As in the story, for both |
| Game over | The continue of the story; after a yes both play again |

## Edge cases

- **Plant that eats.** It holds one hero; the other one goes on.
- **Trembling platform.** One hero on it is enough for it to tremble and to hold the camera; each of them is carried.
- **Hanging companion.** A hero on a rope, a creeper or a ledge is not a place for two: the return waits for him to stand.
- **Companion who dies in the wait.** Both are out: the stage starts again.
- **Same place.** Two heroes may stand on the same place: they never stop each other.

## Display between steps

Each hero is drawn between two steps from his own places. A hero put at another place is drawn there at once.

## Tests

| Test | What it asserts |
|---|---|
| `scene.CoopTest#testStart`, `#testPanels` | Two heroes side by side at the start of the stages of the 8 worlds; the panels in the narrowest view |
| `scene.CoopTest#testDeathOfOne`, `#testDeathOfBoth`, `#testWait` | Nothing changes for the other nor for the actors; the start again; the wait, the game over, the continue |
| `scene.CoopTest#testEdge`, `#testBelow` | The edges, the hero brought back |
| `scene.CoopTest#testThrough`, `#testThroughAlone` | A stage of each world by two heroes; the end by one while the other one waits |
| `scene.CoopTest#testBoss`, `#testCage` | The switches to a boss part, a death in it, the hero left behind |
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
| Text `launcher.hint.coop` in fr, es, de, pt, it | Machine translation, to be reviewed by the owner |
