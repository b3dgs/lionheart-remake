# Run: G24b, the airship enemies and the ride backgrounds in their real colours

Mode: one batch. Branch: `claude/nifty-hypatia-zkulru`. Source: the owner's commit 2796baeb ("Original: airship enemies and ride
backgrounds in their real colours"), 2026-12-21, and the owner's request to update 5_1 and 5_e with the fixed resources.

Orchestrator: merge the batch, apply the changes it asks of the lead (`docs/game.md`), run `mvn -B verify`, the converter check
and `python3 -I scripts/check-sonar.py`, then push and open one pull request, ready for review.

Subagent header: the shared header of [README.md](README.md), "Shared header", and the subagent header of
[run-playtest-review.md](run-playtest-review.md) (own worktree, never push, `docs/game.md` and `docs/batches/` belong to the lead,
a fix of converted data goes to the converter, each fixed rule gets a headless regression test, screenshots read by you).

## C1: colours of the objects of 5_x and of the ride layers
Model: Opus. Effort: high (converter and view, colours against the reference). Depends on: nothing.
Files you may edit: `convert/src/main/java/com/b3dgs/lionheart/convert/picture/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/picture/**`, `convert/src/main/java/com/b3dgs/lionheart/convert/theme/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/theme/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/test/java/com/b3dgs/lionheart/view/**`, `game/src/main/resources/worlds/world-5/**`, `game/src/main/resources/worlds/world-2/**`, `docs/levels.md`

- Objects (docs/reference/formats/obj.md, "Colours of the pictures"; `original/object-colors.tsv`): `objects/5_x/NN.png` now has
  the colours of the stage whose colours are written in the object (the airship 5_e for 45 objects, the ride 5_1 for 2, 3, 39,
  40, 41), `objects/5_x-as-<stage>/` the other stage. The pixel indexes did not change, so the converter output is the same:
  the sheets keep the indexes with the palette of the first stage of the set (5_1) and a template per other stage (`5-e`), and
  the game never applies these templates (`view.ActorSprites` draws the plain sheet), so the enemies of 5_e show the colours of
  5_1, and those of 2_2 the colours of 2_1. Make each stage draw the objects of its set in its own colours, as the original
  does, and check the result against `objects/<set>/NN.png` and `objects/<set>-as-<stage>/NN.png` with a headless test (every
  object of 5_x and 2_x that the sheets hold, in each stage that shows it). Keep the boss colours (`BossColours`) working.
- Ride layers (docs/reference/formats/plf.md, "Colours of the pictures of the ride"): `backgrounds/5_1-treetops1..5.png` and
  `5_1-wood.png` are now as on the screen, line by line; the pictures of indexes are the `-raw` files. The theme converter must
  keep converting the indexed pictures (read the `-raw` files, same theme output as before), and a headless test of the view
  must draw the ride layers with the list of 5_1 and compare each line of the treetops and the wood with the new pictures.
  When the drawing differs, find the cause in `view.Copper` or the theme (the place of each layer, the entry of each line) and
  fix it. Record what you find for the TO BE DEFINED of the ride layers (docs/game.md, "Layers and loading pictures").

Acceptance: `mvn -B verify` green, `java -jar convert/target/lionheart-remake-convert.jar all --check` with 0 differences.
