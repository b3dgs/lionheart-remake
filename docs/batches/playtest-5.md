# Run: fifth playtest round
Mode: parallel (max 6)
Branch: claude/hopeful-thompson-4uxawt

Orchestrator: when every batch passes its checks, merge their commits on claude/hopeful-thompson-4uxawt, run `python3 -I scripts/check-sonar.py` and fix what it reports, then push it and open one pull request, ready for review.

Subagent header: You are a subagent of this run. You work unattended in your own worktree on its branch. AGENTS.md is binding. Read only the files you need, edit only "Files you may edit", run the stated checks and the build of the changed modules, send long output to a file, commit in English with the trailers given; subagents never push, the orchestrator does. The rows of docs/game.md and docs/requirements.md that must change are given as text in the report, not edited. Report in at most 30 lines: per item done, partial or gap, commands with results, commit hash.

## S1: Clouds and rays of the intro
Model: Opus. Effort: high (rendering). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/cinematic/effect/**`, `game/src/main/java/com/b3dgs/lionheart/cinematic/SceneEffects.java`, `game/src/main/java/com/b3dgs/lionheart/cinematic/Effect.java`, `game/src/main/resources/cinematics/effects/**`, `game/src/main/resources/cinematics/intro/intro.json`, `docs/remake/cinematic-effects.md`, `docs/pictures/intro/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/IntroEffectsTest.java`, `game/src/test/java/com/b3dgs/lionheart/cinematic/EffectsDrawingTest.java`, `game/src/test/java/com/b3dgs/lionheart/cinematic/effect/**`.

- Owner: "intro part 1: add more effects to clouds border (R217 G144 B68 top color) and static lights ray". The first scene of the intro (`landscape`, x-1-int): the lit border of the clouds, whose top colour is (217, 144, 68), gets an effect of its own (a glow that breathes and runs along the border, following the pixels of that colour and the ones next to it on the ramp), and the rays of light drawn still in the picture become clearly alive (stronger than the present `rays`). Visible at first sight in play, never garish, in the pixels and colours of the picture. Shader and CPU version equal, as every effect. Not shown when the effects are off.

Acceptance: pictures of the landscape at several moments, effects off and on, looked at; the tests of the effect; docs/remake/cinematic-effects.md.

## S2: Scenes of the intro and the extro
Model: Opus. Effort: high (lifecycle of the scripts). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/cinematic/*Script.java`, `game/src/main/java/com/b3dgs/lionheart/cinematic/Explosions.java`, `game/src/main/java/com/b3dgs/lionheart/cinematic/Shot.java`, `game/src/main/java/com/b3dgs/lionheart/cinematic/CinematicDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/cinematic/CinematicPlayer.java`, `game/src/main/java/com/b3dgs/lionheart/cinematic/Picture*.java`, `game/src/main/resources/cinematics/extro/**`, `game/src/main/resources/cinematics/intro/pictures.json`, `game/src/main/resources/cinematics/intro/*.png`, `convert/src/main/java/com/b3dgs/lionheart/convert/cinematic/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/cinematic/**`, `game/src/test/java/com/b3dgs/lionheart/cinematic/Extro*.java`, `game/src/test/java/com/b3dgs/lionheart/cinematic/Intro.java`, `game/src/test/java/com/b3dgs/lionheart/cinematic/IntroScenesTest.java`, `game/src/test/java/com/b3dgs/lionheart/cinematic/Cinematic*.java`, `game/src/test/java/com/b3dgs/lionheart/cinematic/WideCinematicTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/ExtroSceneTest.java`, `docs/pictures/extro/**`.

- Owner: "intro part 2: cave entrance: door rendering cut before full entrance (speedrun entrance movement or keep door rendering longer)". The scene `gate` then `zoom` of intro.json: the door disappears before the view has gone through it. Prefer to keep the door drawn until it has left the view; the time of the music and of the later scenes does not change.
- Owner: "extro part 1 (citadel explode): hero and dragon spawn only on first explode effect. Must be spawned and visible as the citadel is, when fade in".
- Owner: "extro part 3 (pictures): same problem as the intro last part (pictures) before its fix a few days ago: missing few pixels upper". Find that fix (`git log -p`, commits of the last days on the story pages of x-5-int) and do the same for the pictures of the extro, in every view.

Acceptance: a picture of each scene before and after, looked at, in the base, the wide and the original view; a headless test for each item.

## S3: Ambience over the actors, zoom
Model: Opus. Effort: high (rendering, camera). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/view/StagePicture.java`, `game/src/main/java/com/b3dgs/lionheart/view/ThemeScenery.java`, `game/src/main/java/com/b3dgs/lionheart/view/ThemeSlide.java`, `game/src/main/java/com/b3dgs/lionheart/view/StageCamera.java`, `game/src/main/java/com/b3dgs/lionheart/view/CameraLimits.java`, `game/src/main/java/com/b3dgs/lionheart/view/PlayerView.java`, `game/src/main/java/com/b3dgs/lionheart/view/ViewSize.java`, `game/src/main/java/com/b3dgs/lionheart/view/ViewMode.java`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/*Drawing.java`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/Fog*.java`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/AmbienceEffect.java`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/AmbienceView.java`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/AmbienceSetup.java`, `game/src/main/java/com/b3dgs/lionheart/theme/ThemeAmbience.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayZoom.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayViews.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayCameras.java`, `game/src/main/java/com/b3dgs/lionheart/scene/FrameRender.java`, `game/src/main/java/com/b3dgs/lionheart/scene/FrameSwitch.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayScene.java`, `desktop/**`, `docs/remake/views.md`, `docs/remake/themes.md`, `docs/pictures/ambience/fog*.png`, `docs/pictures/ambience/world*.png`, `game/src/test/java/com/b3dgs/lionheart/view/*.java`, `game/src/test/java/com/b3dgs/lionheart/view/ambience/AmbienceDrawingTest.java`, `game/src/test/java/com/b3dgs/lionheart/view/ambience/FogFieldTest.java`, `game/src/test/java/com/b3dgs/lionheart/view/ambience/PlacedView.java`, `game/src/test/java/com/b3dgs/lionheart/theme/ThemeAmbienceTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/PlayZoomTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/PlayAmbienceTest.java`.

- Owner: "dynamic effects must be over actors (including hero), especially fog (else seems odd)". Every kind of ambience of the play is drawn over the actors and the hero, in the worlds and over the waves; the panel, the masks of the guard and the debug view stay over it. The hero stays readable in the fog. The wobble of the water keeps to what is under the water.
- Owner: "mousewheel zoom: incorrect zoom rendering (must be because of camera view clamp). Zoom out or zoom in just once, you will see black borders, so nothing gained. Make also zoom smoother." Reproduce it in the desktop program under Xvfb with a real wheel (`xdotool click 4` and `5`), in the OpenGL and the AWT launcher, windowed: the picture must fill the window as without zoom at every notch and during the slide. Then a smooth slide, by the time of the frame and not by steps of the play if the engine allows it.

Owns across systems: ambience and water, ambience and a slide between two stages, zoom and the split screen.

Acceptance: screenshots of the window at each notch, looked at, and tests; the fog over the hero in a picture.

## S4: Boat of world 5, dragon of world 6
Model: Opus. Effort: high (order of the step, interpolation). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/actor/**`, `game/src/main/java/com/b3dgs/lionheart/hero/**`, `game/src/main/java/com/b3dgs/lionheart/view/ActorSprites.java`, `game/src/main/java/com/b3dgs/lionheart/view/HeroSprites.java`, `game/src/main/java/com/b3dgs/lionheart/view/HeroFrames.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/scene/StagePlay.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayStage.java`, `game/src/main/java/com/b3dgs/lionheart/view/ViewShift.java`, `game/src/main/java/com/b3dgs/lionheart/view/LayerDrawing.java`, `game/src/main/java/com/b3dgs/lionheart/view/LayerCounters.java`, `game/src/test/java/com/b3dgs/lionheart/actor/**`, `game/src/test/java/com/b3dgs/lionheart/hero/**`, `game/src/test/java/com/b3dgs/lionheart/scene/World5*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/World6*.java`.

- Owner: "world 5: hero on boat rendering feels unperfect, quirky, especially on jump (not same rendering as on other stages). Maybe a conflict with boat shifting effect (boat fly)".
- Owner: "world 6: hero and dragon does not seem to be perfectly synced on rendering or position (as if missing one loop turn, depending on priority order; at least rendering feels unperfect)".

Measure first: a headless play of 5-1 and 6-1 that records, at several parts of a step (0, 0.25, 0.5, 0.75), the drawn place in pixels of the hero, of the boat or the dragon, of the tiles and of the camera, at rest, moving, in a jump and at a landing. The distance hero to mount must be constant when he rides it, at every part of a step; a jump must be the smooth one of the other stages. Fix the cause found, not its look. The recorded routes and the numbers of the specs hold.

Owns across systems: hero and mount, hero and boat, camera and both.

Acceptance: the numbers before and after in the report, tests on them.

## S5: Keys of the cheat mode and of the stroke, debug view
Model: Sonnet. Effort: medium (decided contract). Depends on: nothing.
Files you may edit: `game/src/main/java/com/b3dgs/lionheart/input/**`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayCheats.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayPrompts.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayDebug.java`, `game/src/main/java/com/b3dgs/lionheart/save/OptionsFile.java`, `game/src/main/java/com/b3dgs/lionheart/menu/LauncherKeys.java`, `game/src/main/java/com/b3dgs/lionheart/debug/**`, `game/src/test/java/com/b3dgs/lionheart/input/**`, `game/src/test/java/com/b3dgs/lionheart/debug/**`, `game/src/test/java/com/b3dgs/lionheart/save/**`, `game/src/test/java/com/b3dgs/lionheart/menu/**`, `game/src/test/java/com/b3dgs/lionheart/scene/PlayCheatsTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/PlayDebugTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/CheatRuleTest.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Network*.java`, `game/src/test/java/com/b3dgs/lionheart/scene/Training*.java`, `docs/remake/debug-view.md`, `docs/remake/launcher.md`, `docs/remake/versus.md`, `docs/remake/coop.md`, `docs/remake/training.md`, `docs/remake/network.md`, `README.md`.

- Owner: "cheat mode: CTRL-LEFT (only) enables and disables the hero free fly mode". `Actions.CONTROL` is on the left control key only.
- Owner: "action keyboard: CTRL-RIGHT (only), to avoid colliding action with cheat fly mode". The default key of `Actions.ATTACK` of the first player is the right control key only (the buttons of the gamepads stay).
- An options file already written with the default keys of before (both control keys on the stroke and on the control) takes the new ones; a key the player chose himself stays.
- Owner: "debug mode: disable any debug layer by default (there is the actor id)". No family of the debug view is shown at the start.

Acceptance: tests of the default keys, of the older file, of a flight switched by the left key without a stroke and a stroke by the right key without a flight; no family at the start.

## S6: Sound of the rain
Model: Opus. Effort: high (a sound made by measure). Depends on: nothing.
Files you may edit: `convert/src/main/java/com/b3dgs/lionheart/convert/sound/**`, `convert/src/test/java/com/b3dgs/lionheart/convert/sound/**`, `game/src/main/resources/sounds/**`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/RainField.java`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/Showers.java`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/AmbienceEar.java`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/Lightning.java`, `game/src/main/java/com/b3dgs/lionheart/scene/PlayAmbience.java`, `game/src/test/java/com/b3dgs/lionheart/view/ambience/RainTest.java`, `game/src/test/java/com/b3dgs/lionheart/view/ambience/HeardEar.java`, `docs/pictures/ambience/sounds.png`, `game/src/test/java/com/b3dgs/lionheart/sound/**`, `docs/remake/sound.md`.

- Owner: "world 3: rain sound is not matching the effect, generate another sound (check some rain sound reference to find something closer)". Today a splash (a noise of the town) is asked 1 to 7 times a second: single ticks, while the picture is a
  downpour. The rain is a bed of noise that swells and falls with the strength of the rain drawn, with drops in it. Under the music
  and the effects, never cutting an effect of the play; silent without the effects, in a pause and out of the rain; in both launchers,
  with two players and over the network.

Acceptance: the spectrum and the envelope of the sound against a reference of rain, in the report; the tests; docs/remake/sound.md.

## Final pass
Full build, check of the documents, `scripts/check-sonar.py`, one pull request; this file and its row go.
