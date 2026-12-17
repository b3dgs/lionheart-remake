# G25 to G30: after the story

Independent batches, one session each. The owner chooses the order.

| Batch | Subject | Model, effort | Depends on | Can run with |
|---|---|---|---|---|
| G25 | Underworld | Opus, high | G24 | G27, G28 |
| G26 | Third cave, beginner levels | Sonnet, medium | G24 | G25, G28 |
| G27 | Website | Sonnet, medium | G24 | all |
| G28 | Training | Sonnet, medium | G24 | G25, G27 |
| G29 | Other modes, then the network | Opus, high | G24 | G27 |
| G30 | Transition without interruption, random levels | Opus, high | G14, E9 | G27 |

## G25: Underworld

Proof that a world is a folder: no change of the code of the other worlds. Converter of the old resources: pictures, levels, places. New behaviours only for its actors and its boss: there is no spec, so
read the old sources of this world in `old` for the rules of its actors, as a description and not as code to port, and ask the owner what is unclear, in one round.
Its own story. Music: `original/music/underworld.mus`, song 0, a new module made for this stage, 129 s, loops from its start.
It goes through the same converter and player as the others. It holds no sound effect: the world uses the common ones. If it cannot be played, the music of the
secret stage, and tell the owner. Swimming stays linked to no action. Files taken: list of `docs/reference/README.md`.

## G26: third cave, beginner levels

`docs/reference/README.md`, "Third spider cave". Level from `cave3-map.tsv`, the theme is a colour shift of world 2 at loading: one picture of the tiles and of each object, never a second one. Beginner
levels imported from `old`, as difficulties of the levels of the original.
Test: no new picture in the resources; each colour of the shift found in the drawn frame.

## G27: website

As the site of LionEngine v11. Pages: the game, downloads of the last release, how the remake works, how to mod (from `docs/modding.md`), how the original works: colours by line, 2.5D marsh without a picture per
line, waves one frame out of two, sound effects as instruments, double speed of the flight. From the specs and formats, with pictures of `original/screens/`. No line of the original source, no address.
Publication on request of the owner.

## G28: training

A level that teaches each move, with texts in six languages and the buttons the player chose. Ends with a fight.

## G29: other modes

One batch per mode, in this order, each played before the next: speedrun, battle, versus, co-op on one screen then split, network with `lionengine-multiplayer`. First a page of 1 page with the questions
for the owner, read the modes of the README of `old`.

## G30: transition and random levels

Transition: two new stages that meet, the next one loaded during the play (T5). No step over the budget.
Random levels: blocks with known entries and exits, joined, then checked with the real jumps of the hero by the same tool as the checks of the editor. 1,000 seeds, all can be finished. Time of each in the report.
