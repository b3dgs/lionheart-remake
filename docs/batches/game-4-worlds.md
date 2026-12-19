# G15 to G20: the other worlds

Each batch: actors, then its stages made complete as G13 did for 1_1: themes, flow, three difficulties, one playtest per stage, comparison with the frames, rows of `docs/levels.md`.
Declared files of each: its packages of actors, the overrides of its levels, its playtests and tests. A change of a common package goes to the lead.
The lead writes the exact paths from the table of actors of `docs/architecture.md` before starting them.
The types of a batch are those of its rows in that table, which wins over the ranges below: 38 to 40 and 54 (pickups) are G08's,
51 to 53 G15's, 77 to 81, 87 and 88 G20's. The 100 types are the distinct values of `tactic`.

| Batch | Stages | Types, sections to read | Model, effort | After |
|---|---|---|---|---|
| G15 | 1_2, 1_3, boss 1 (1_e) | `bosses.md`: "Shared", "Boss 1", "Colours of boss 1", "Start of the fight", "Body", "Objects of boss 1", "Death of boss 1" | Opus, high | G13 |
| G16 | 2_1, 2_2 | `objects-swamp-tower.md`: types 27, 28. Theme without gradation | Sonnet, medium | G13 |
| G17 | 3_1, 3_2, 3_3 | `objects-swamp-tower.md`: types 29 to 44 | Opus, high | G13 |
| G18 | 4_1, its boss, 8_1 | `objects-swamp-tower.md`: types 48 to 57; `objects-castle-flight.md`: types 59, 61; `bosses.md`: "Boss 4" and its death; secret point in `game-loop.md`, "Order of the stages" | Opus, high | G17 |
| G19 | 5_1, 5_e, 6_1, 6_e | `hero.md`: "Ride, world 5", "Flight, world 6"; `collisions.md`: "Fire balls of the flight"; `objects-castle-flight.md`: types 65 to 76, 82 to 101; `bosses.md`: "Metal dragon and airship" | Opus, high | G15 |
| G15c | playtests left: 1_2, 1_3, 2_2, 3_2, 3_3 | none to read first; the notes below | Opus, high | G17 merged |
| G18c | playtests of 4_1 and its boss, 8_1, 5_1, 5_e, 6_1, 6_e | none to read first; the notes below and the reports of G18, G19a, G19b | Opus, high | G19 merged, the owner's recordings |
| G20 | 7_1, 7_2 | `objects-castle-flight.md`: types 62 to 64; `bosses.md`: "Boss 7" and its death, "The statue in colours 3, 4, 5" | Opus, high | G18 |
| G20c | playtests of 7_1 and 7_2 | none to read first; the notes below and the reports of G20a, G20b | Opus, high | G20 merged, the owner's recordings |

In parallel: G15, G16 and G17 first, then G18 and G19, then G20. G18, G19 and G20 make no playtest (owner, 2026-12-19): G18c and G20c make them from the owner's recordings, as G15c. Requirements to apply: G15: P10 to P12. G18: P9 (arc). G19: V5, B3, B4, B17. G20: P11, B17, rising water.

Boss parts (G15, G18, G19, G20): the switch keeps the whole display of the stage, background and foreground, water or lava and moon included; only the music and the other rules follow the original. The cuts of the original were performance decisions, not design (owner, docs/game.md "Display of the boss parts"). The sky of the boss part of 4_1 stays normal; the owner judges it when playing G18 (the original blacks its first 17 entries).

Tests: numbers of each type. Phases of each boss with their lengths, at 50 steps. A boss beaten by a playtest.

**The owner plays** in three times: G15 to G17, G18 and G19, G20. The lead opens one pull request each time.

## G15c: the playtests left of worlds 1 to 3

G15 to G17 and the follow-ups P1 and P2 left five stages without a playtest that reaches the exit: 1_2, 1_3, 2_2, 3_2 and 3_3.
Each one gets `playtests/stage-<stage>.json`, a test that runs it in `World1PlaytestTest`, `World2PlaytestTest` or
`World3PlaytestTest` with the expectations of the route (effects, poses, carried), and its first touch order of the checkpoints
in the order file of L13 (docs/levels.md, "Order of the checkpoints").

Tools: `scene.PlaytestSearch` (waypoints, beam, heart cost) and `scene.RouteSearch` (goals `x,feet,radius,mode`, holds, hurts),
both in docs/levels.md, "Finding a playtest". Search segment by segment from a saved prefix, never from the start for each try;
run only the test class needed, the whole verify once at the end.

**The owner's recordings.** The owner records a run of each stage in the original (WinUAE, one file per stage, 25 frames per
second, half size, H.264) and attaches them to the session; with the WinUAE input recording when possible. Turn each one into
frames (`ffmpeg -i <file> -vf "fps=5,tile=5x4" sheet-%02d.png` in the scratchpad), read them with the Read tool, and seed the
goals or waypoints of the search with its route and the timing of its jumps. Without a recording, use the notes below.

| Stage | Where the search stopped | Owner tips and what to check |
|---|---|---|
| 1_2 | x 424, y 46, step 6700, on the lower route below the exit (434, 84) | Climb the column of small ledges at x 320 to 324 (rows 30 to 64) to the branch y 73 (338, 364, 395, 416). The turning stones (`FreezablePlatform`) must be struck downward in a jump to stop them before standing on them; it works in the remake |
| 1_3 | Not tried (long stage) | Owner: wait close to the spike area (records 129 to 137, x 235 to 243, row 23) and a beetle comes within seconds and carries the hero. Candidate: record 132, path-platform-3 at (239, 28), parameters 0, 0, 0, 200 (speed 0, no waypoint in the placement): check that its path is read; if the converter drops it, that is a converter bug for the lead. The water from x 92 to 115 at the bottom has no ground and drowns: not the route. The vine wall under the canopy is cut with standing and jump strokes |
| 2_2 | x 88 to 91, y 50 to 52, step 2500, after checkpoints 1, 3, 33, 34, 39, 45 | The shaft of small spiders, a zig-zag of ledges at x 95 to 104, rows 42 to 61, up to checkpoint 10 (106, 61). The beam will not pay the one heart of striking through the two spiders at x 82: seed it by hand. Prefix of P1: 2112 steps |
| 3_2 | x 360.19, feet 11, step 3700, after checkpoint 115 | A gap from x 360 to 367 on row 10 that no jump crosses; the rotating chain arms (records 138 to 140) start at x 378. Owner clip: stand still on the plank of an arm while it swings, cross plank to plank, jump at the top of the arc onto the next rock. Check how the arms are reached; a gap the original crosses is a game bug for the lead |
| 3_3 | x 188.9, feet 19, step 3323, on the descending pillars toward (200, 15), after checkpoint 36 | The pit at x 16 to 22 and the duel cost hit points: keep a heart for the rest |

Files you may edit: `game/src/main/resources/playtests/` (new playtests, `provenance.json`), the World playtest tests,
`PlaytestSearch`, `RouteSearch` and their tests, the order files of L13, docs/levels.md ("Finding a playtest").
A game bug found on the way (a platform that does not carry, a missing path): stop that stage and report it to the lead with the
type, the file that owns it and the change wanted.

## G18c: the playtests of worlds 4 to 6 and 8

G18 and G19 (G19a world 5, G19b world 6, run file [run-worlds-2.md](run-worlds-2.md)) make no playtest (owner, 2026-12-19): their
bosses are beaten in headless tests. Each stage gets `playtests/stage-<stage>.json` (4-1 to the boss part and the boss beaten, 8-1 to
the amulet, 5-1 to the airship and 5-e beaten, 6-1 to the dragon and 6-e beaten), a test that runs it in `World4PlaytestTest`,
`World5PlaytestTest`, `World6PlaytestTest` or `World8PlaytestTest` with the expectations of the route (effects, poses, carried, the
ride and the flight), and its first touch order of the checkpoints in the order file of L13 (docs/levels.md, "Order of the
checkpoints").

The owner's recordings, tools and method: as G15c above (one recording per stage, frames by `ffmpeg`, goals and waypoints seeded from
them, search segment by segment from a saved prefix). Where each playtest starts and what it expects: the notes of the reports of G18,
G19a and G19b, written here by the lead when they are merged.

Files you may edit: `game/src/main/resources/playtests/` (new playtests, `provenance.json`), the World playtest tests of worlds 4 to
6 and 8, `PlaytestSearch`, `RouteSearch` and their tests, the order files of L13, docs/levels.md ("Finding a playtest").
A game bug found on the way: stop that stage and report it to the lead with the type, the file that owns it and the change wanted.

| Stage | Start and goal | What the run expects (G18 report) |
|---|---|---|
| 4_1 | Entry `start` (9.625, 6.875), to the boss part and the boss beaten | Effects 2, 6, 7, 12, 43 (fountain), 39 (fire arc), 40 (burning stone), 46 (boss hit), 22 (boss jump); carried by the burning stones, fountains and floating stones; boss rise of 153 steps; victory pose steps 199 to 400; next 5_1 |
| 8_1 | (10.625, 49.875), to the amulet at (287.5, 45) | Effects 2, 6, 7, 12, 30 (balls), 28 (launchers), 34 (swings); carried by the swinging platforms; the amulet song, no effect; pose of 350 steps; back to 4_1 |
| 5_1 | Entry `start`, to the boss point 7777 at x 536 m | Rider pictures 109 to 112 with the 14 pictures of the mount; stroke 10 while moving; the camera 3 px per step, no kneel; type 83 effect 49 and its balls blasting (type 70, effect 12); type 84 effect 48 |
| 5_e | The airship start, forceX 0.5 pixel per step, to the helmsman beaten | Barrels (effect 2 at each bounce, blast 19 steps after the second); catapult effect 53, turret 51, laser warning 52; helmsman hit 55, stroke 56, six hits about 106 to 112 steps apart; pose of 150 steps, then 6_1. A death restarts at the start of the airship |
| 6_1 | Entry `start` (9.0, 15.5), to the boss point 7777 (x about 11258 px) | On the saddle by step 4, pictures 117 to 120; the screen 0.5 px per step; fire balls every 21 steps; up and down move the dragon 2 px per step; flyers 90 to 97, the mines light up within 70 px |
| 6_e | From the boss point 7777 of 6_1, switched in place to the map of 800 px, to the metal dragon beaten | The hero lands on a new dragon that does not shoot; the records spawn about 200 steps later: head (460, 193), lantern (512, 192), thrower (528, 172); a beam every 100 steps or more, an attack when the hero stands on the deck; the lantern takes 4 hits, each blinks, shakes the screen and makes it retreat, the hero falls; at the 4th the head and the neck explode; victory pose of 200 steps once the hero rides his dragon, then 7_1 |

## G20c: the playtests of world 7

G20 (G20a 7_1, G20b 7_2, run file [run-worlds-3.md](run-worlds-3.md)) makes no playtest (owner, 2026-12-19): boss 7 is beaten in
headless tests. Each stage gets `playtests/stage-<stage>.json` (7-1 to its exit, 7-2 to boss 7 beaten and the end of the story), a
test that runs it in `World7PlaytestTest` with the expectations of the route (effects, poses, carried, the rising water and lava), and
its first touch order of the checkpoints in the order file of L13 (docs/levels.md, "Order of the checkpoints").

The owner's recordings, tools and method: as G15c above (one recording per stage, frames by `ffmpeg`, goals and waypoints seeded from
them, search segment by segment from a saved prefix). The water of 7_1 rises from the start: a route that waits drowns. Where each
playtest starts and what it expects: the notes of the reports of G20a and G20b, written here by the lead when they are merged.

Files you may edit: `game/src/main/resources/playtests/` (new playtests, `provenance.json`), `World7PlaytestTest`, `PlaytestSearch`,
`RouteSearch` and their tests, the order files of L13, docs/levels.md ("Finding a playtest").
A game bug found on the way: stop that stage and report it to the lead with the type, the file that owns it and the change wanted.

| Stage | Start and goal | What the run expects (G20 reports) |
|---|---|---|
| 7_1 | Entry `start` (24.625, 10.875), to the exit to 7_2 | The water starts 48 px above the bottom of the map (2512 px from the top) and rises 0.409 px per step, 0.229 from about step 115 (marker of record 76); standing still drowns at about step 357 (effect 13), then a restart with the water back; the markers p < 0 at y 864 and 1600 raise the water to y + 80 when passed. Effects 61 (stone heads spit), 62 and 63 (leapers near the generators at y 704, 1472, 1968); the hero stands on the heads (contact, no harm); leapers hurt, their shots can be destroyed, those of the heads cannot |
| 7_2 | Entry `start` (x 144), to boss 7 beaten and the end of the story | The figure sleeps on the throne 302 steps, then the flyer at (208, 28) with a scream (effect 64); the lava rises 116 px: stand on the posts; the flyer has 120 hit points, the lava goes down at its death. Statue at (200, 287): landing effect 65 and an earthquake, shots effect 67, a shot struck back hits it (effect 66, white flash 19), 7 hits. Demon after 204 + 116 + 276 steps: walk, platforms (effect 69), homing shots (70), balls (2), fall (65 and an earthquake); only the downward stroke hurts it (effect 68, flash 39). Victory: song 3, P11, happy pose of 400 steps after the landing, then the end of the story. A death restarts the whole fight |
