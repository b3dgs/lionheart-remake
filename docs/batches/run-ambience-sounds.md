# Run: sounds of the thunder and of the drops

Mode: sequential (owner, 2026-12-26): S1, then the documents and the checks by the orchestrator. Branch:
`claude/festive-darwin-ohoxju`, the one of the pull request of the review of the effects, still open. Source: the owner's note of
2026-12-26 on that review (requirement S10, and S6 for the voice of the effects).

Orchestrator: when the batch passes its checks, bring the requirements, the open points, the release notes and the website to the
present state, run `mvn -B verify`, the display tests, the converter with `all --check`, the Android build and lint,
`python3 -I scripts/check-docs.py` and `python3 -I scripts/check-sonar.py`, fix what they report, remove this file in the last
commit, then push the branch.

Subagent header: You are a subagent of this run. You work unattended on the run branch, in the checkout given: the work before
yours is committed on it, build on it. AGENTS.md is binding, and docs/game.md "Rules of the code". For the engine, use the
lionengine skill only. Read only the files you need, edit only "Files you may edit" (a need outside of them is reported with the
exact change wanted), run the stated checks and the build of the changed modules (`mvn -B -q verify`), send long output to a file
and read only the failing lines, commit in English, one signed Conventional Commit with the trailers given; subagents never push,
the orchestrator does. Never skip or disable a test. A capability the engine lacks: stop this part and report the need, no
workaround. A choice nobody made: take the simplest, write it in the "To be defined" table of the document of the sound, continue.
Report in at most 30 lines: per item done, partial or gap, commands with results, pictures written, commit hash.

## S1: thunder of the ancient town, drops of Underworld

Model: Opus. Effort: high (a design across the converter, the sound, the ambience and the scene). Depends on: none.
Files you may edit: `convert/src/main/java/com/b3dgs/lionheart/convert/sound/**`, `convert/src/test/**`, `game/src/main/resources/sounds/**`, `game/src/main/java/com/b3dgs/lionheart/sound/**`, `game/src/main/java/com/b3dgs/lionheart/view/ambience/**`, `game/src/main/java/com/b3dgs/lionheart/view/**`, `game/src/main/java/com/b3dgs/lionheart/scene/**`, `game/src/main/java/com/b3dgs/lionheart/menu/**`, `game/src/main/resources/strings/**`, `game/src/test/java/com/b3dgs/lionheart/**`, `docs/remake/sound.md`, `docs/remake/themes.md`, `docs/remake/underworld.md`, `docs/remake/launcher.md`, `docs/pictures/ambience/**`.

Read `docs/remake/sound.md` whole (118 lines: the one voice, the arbiter, the side, the three effects, two players, the
network), `docs/remake/themes.md` "Ambience of the worlds" for the rain with its lightnings and for the drops, and its "To be
defined" (rows "Thunder" and "Sound of a drop"), audio.md "Sound effects" (`PlayFX`, `SANewSynth`, "Which instrument") and
"Synthetic instruments" by their lines of `docs/reference/INDEX.tsv`, `original/sounds/effects.tsv` and `instruments.tsv` (what
each module holds), the package `convert.sound` (how an effect becomes a file: `SoundConverter`, `EffectFiles`,
`SyntheticEffect`, `PaulaWave`), `game/src/main/resources/sounds/sounds.json`, the package `sound` of the game.

- The owner, 2026-12-26: "add thunder and drop sounds, use the same synth sound as other sounds (to avoid breaking the audio
  theme)". The lightnings of the ancient town (`view.ambience.Lightning`) and the drops of Underworld (`view.ambience.DropField`)
  are silent today.
- **Same synth.** Each effect of the game is an instrument of the module of its stage, sampled or synthetic, played at a note by
  the player of the original; the converter renders it to a file with that player. The two new sounds are made the same way and
  with nothing else: an instrument that a module of the game already holds (the module of the stage first: `3-x` for the town;
  for Underworld, find which bank its stages play their effects from, and look at the instruments of its own music
  `original/music/underworld.mus` too), at a note of the period table, rendered by the converter as the other effects are. A
  synthetic instrument is preferred where one fits. No recording from elsewhere, no noise generator of our own, no filter, no
  reverb. If no instrument of the module fits as it is, a new instrument for the same player (its waves, its volume table, its
  synthetic effect, in the format of the modules) made from the waves the modules hold is the second choice; say why in the
  document.
- **Thunder.** One effect at a lightning, low and rough, with a long decay, of 1 to 2 s: a noisy or percussive instrument (an
  explosion, a landing, a rock) at a low note is the place to look. Close: it starts with the flash, the bolt is in the view. A
  few variants by the note (two or three), so that two thunders in a row differ, chosen from a value the lightning already has
  (no new draw of the random source: the weather of a stage stays the one it is).
- **Drop.** One short effect when a drop ends on a ground or on the water, in the view: a short tonal instrument, high, that
  falls fast. The size of the drop gives the note (a large drop is lower); `AudioEffects.play` already takes a count of notes, use
  it if it gives what is wanted. Soft and sparse: a drop is a detail, never a rhythm. Say the most there can be in a second and
  hold it (a least time between two, the smallest drops silent, or both).
- **How loud.** The thunder as loud as an explosion of the game; a drop clearly below every effect of the play. The level is in
  the file (the volume of the instrument for the player, 0 to 64, as the hardware has it), not a new gain in the mixer, unless the
  voice already has one.
- **One voice** (owner, 2026-12-26, sound.md): these two are sounds of the picture, not of the play. They never cut, delay nor
  hide an effect of the play: one is asked only when no effect of the play sounds and no lock holds, any effect of the play cuts
  it at once, it locks nothing and leaves the priority of the arbiter as it was. Between themselves, a thunder cuts a drop, a drop
  never cuts a thunder. The music is apart, as today.
- **Side.** As every effect: the place of the bolt or of the splash in the view, 50 % at most. With two views on one machine
  (each has its own ambience, the same weather), one sound for both, by the rule of sound.md for a source that two views show.
- **Kept.** The option "Ambience" off, "Original game" or the original display: no ambience, so no such sound. The volume of the
  effects applies. The play reads nothing of it, the routes of the playtests and what they expect to hear stay as they are; the
  sounds of the ambience are not among the events of the play and are never sent in a network game (each machine has its own).
  Nothing is created in a step once the stage started. A stage left stops them as it stops every effect.
- **To hear them.** The owner must be able to hear both without waiting for a storm: if the sound test of the launcher plays
  effects, the two are in it; else say in the report how to hear each the fastest (stage, place, seconds after its start).
- No sound device here: judge by the numbers. For each new file and for two effects of the same module taken as references (an
  explosion and a short one), write its length, its peak and its RMS level, the time its envelope takes to fall to a tenth, and
  the centre of its spectrum; draw the wave and a spectrogram of each side by side in one picture. A thunder that is shorter than
  0.8 s, brighter than the explosion or louder than it, or a drop that is longer than 0.3 s or as loud as a pickup, is not done.

Owns across systems: sound of the ambience and the voice of the effects; ambience and two views; ambience and the network game;
ambience and the sound test.

Acceptance: tests of the converter for the two effects (their files, their lengths, the same bytes at each run); tests that a
lightning asks the thunder at its flash and a drop its sound at its end, with the side, and that none is asked with the
ambience off or in the original game; tests of the voice (never over an effect of the play, cut by one, no lock, the priority
kept, thunder over drop, the most drops in a second); a test that two views ask one sound and that a network game sends none;
the playtests unchanged; `mvn -B -q verify` on the changed modules; the converter with `all --check`;
`python3 -I scripts/check-assets.py`; `python3 -I scripts/check-docs.py`. Documents: a part "Sounds of the ambience" in
`docs/remake/sound.md` (instrument, note, level, when, the rule of the voice, tests), the two rows of "To be defined" of
`docs/remake/themes.md` answered, `docs/remake/underworld.md` and `docs/remake/launcher.md` where they list the sounds.
Pictures: `/tmp/claude-0/s/309685885523/scratchpad/run/S1/` (waves and spectrograms, new sounds beside their references), one
of them in `docs/pictures/ambience/sounds.png` with its row in the README.
