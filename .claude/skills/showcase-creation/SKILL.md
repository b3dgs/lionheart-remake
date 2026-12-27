---
name: showcase-creation
description: Add a new playable scene, mode or screen to the game, or turn this repository into a new game: the first frame, the controls, a deterministic rule with its headless test, the data, the texts and the two launchers.
---

# A new scene, or a new game from this one

## A new scene or mode

- [ ] 1. Write in `docs/game.md` what the player sees first, the controls, how the scene ends and what it keeps.
  A choice the owner did not make is recorded there as open, not taken.
- [ ] 2. Find each mechanic in the [lionengine](../lionengine/SKILL.md) pack (`tasks.md`) and the example to copy;
  what the engine lacks is an engine change request ([engine-batch](../engine-batch/SKILL.md)).
- [ ] 3. The rule first, headless: state in the update step, seconds, meters, Y up, the seeded generator, input
  through actions. One test per rule, in the package of what it tests.
- [ ] 4. Then the view: logical coordinates, pixels when drawing; data files in strict JSON with `format` and
  `version`, validated by the editor (`java -jar editor/target/lionheart-remake-editor.jar validate game/src/main/resources`).
- [ ] 5. Texts in the six strings files; assets with their provenance.
- [ ] 6. A playtest script of the scene when the editor launcher plays it, with what it expects to see at least once.
- [ ] 7. The checks of [game-batch](../game-batch/SKILL.md) section 4, with captures of the scene
  ([graphics-improvement](../graphics-improvement/SKILL.md)).

## A new game from this repository

- [ ] 1. `python3 -I scripts/rename-project.py <name> <package> "<Title>" --repository OWNER/REPO` renames the Maven
  coordinates, the packages and source paths, the Gradle namespace, the application identifiers, the JARs, the
  badges and the SonarCloud project. `python3 -I scripts/test_rename_project.py` proves it on a copy.
- [ ] 2. Replace the identity by hand: the icons (`desktop/src/main/package/icon.ico` and `icon.png` for the
  packages, the Android resources), the title strings, the design in `docs/game.md`, the batches.
- [ ] 3. Replace the first scene and its check `game/src/test/resources/first-scene-check.json`, read by the screen
  test and by the emulator check.
- [ ] 4. Keep the build, the tiers, the scripts and the skills as they are: they are shared by the games of the engine.
- [ ] 5. Split the code by subject from the first class: `scene`, `world`, `view`, `input`, `audio`, `save`, each
  package with its `package-info.java`, listed in `docs/game.md`; the root package only starts and wires the game.
- [ ] 6. Take from the engine what every game needs before writing it: the saved settings and progress
  (`SavedDocument`), the strings and their check (`StringTableLoader`, `StringTable.findProblems`), the window icons
  (`WindowIcons`), the argument checks (`Checks`), interpolation (`Values`), effects and particles.
