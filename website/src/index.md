---
layout: home
title: The game
description: Lionheart, the Amiga game of 1993, and its remake.
hero:
  name: Lionheart Remake
  text: The Amiga game of 1993, made again
  tagline: A remake on LionEngine 11, for Windows, Linux and Android, with the picture as close as possible to the original.
  image:
    src: /shots/original-1-1.png
    alt: The start of the first stage, rebuilt from the data of the original
  actions:
    - theme: brand
      text: Play in the browser
      link: /05-play/
    - theme: alt
      text: Downloads
      link: /01-download/
    - theme: alt
      text: How the original works
      link: /04-original/
features:
  - title: The whole story
    details: 14 stages in 8 worlds, five boss fights, the secret stage, both endings, the intro and the extro.
  - title: Three views
    details: Base 320 x 240 or wide up to 426 x 240, and the original 280 x 208 with the option "Original game".
  - title: Open to change
    details: Texts, pictures, sounds, levels, themes and worlds are plain files in folders, read and checked by the editor of the game.
---

<!-- Sources: README.md, docs/release-notes.md, docs/requirements.md -->

## What Lionheart is

Lionheart was made by Thalion Software and published in 1993 for the Amiga. Its authors, as the game names them in its
ending:

| Author | Part |
|---|---|
| Erwin Kloibhofer | General programming |
| Michael Bittner | Additional programming, intro, extro, 3D scroller, ideas |
| Henk Nieborg | Graphics, animations, ideas |
| Erik Simon | Concept, game design, some colours |
| Matthias Steinwachs | Composing, music, sound effects |
| Matthias Moerstedt | Sound routine patching |
| Jurie Horneman | Story writing, ideas |
| Dieter Rottermund | Cover illustration |

Testing and help: Manfred Trenz, Karsten Koeper, Matthias Rieke, Frans Beumer, Marcel Vloetgraven, Wolfgang Breyha and
Reinhardt Franz.

## What the remake is

The remake is written by Byron 3D Games Studio on [LionEngine](https://github.com/b3dgs/lionengine) 11, in Java 21,
under the GNU General Public License 3. It plays the whole story, and the gameplay follows the original. The code is in
the [repository](https://github.com/b3dgs/lionheart-remake).

<img src="/shots/remake-launcher.png" alt="The launcher menu of the remake: game mode, story set, difficulty, start, options">

| Difficulty | What it is |
|---|---|
| Beginner | New. One more heart and one more try than Normal, strokes twice as strong |
| Normal, Hard, Lionhard | As the original, with their own levels |

| View | Size | Note |
|---|---|---|
| Original | 280 x 208, on a screen of 320 x 240 in a window | With the option "Original game": the game as on the Amiga |
| Base | 320 x 240 | |
| Wide | 240 high, up to 426 wide | As wide as your screen, then black borders |

The option "Original game" makes the remake the original game in every way: its view, its rules and timings, the flicker
of the sky and of the waves on a screen of 50 Hz, the flight at 25 pictures per second, no dynamic effect in the
cinematics and no ambience in the worlds. Without it you choose Base or Wide.

You can play in six languages: English, French, German, Spanish, Portuguese and Italian.

<img src="/shots/remake-1-1-side-by-side.png" alt="The start of the first stage: the original on the left, the remake on the right">

## What differs, on purpose

| Change | In the remake |
|---|---|
| Bugs of the original | 13 are fixed, 4 are kept (broken tiles stay broken after a death, being hit on guard strikes back, a floating platform sinks without limit, the first boss ends its attack after it is killed) |
| Restart | At the farthest checkpoint, not at the last one touched |
| Picture of the hero | Shown at once, without the delay of two steps |
| Flicker | None by default: everything that takes turns, the sky colours and the waves of water and lava, is averaged. The option "Original game" brings the original back on a screen of 50 Hz |
| Explosions and debris | The effects of a fast Amiga everywhere, and a fire arc with twice as many parts |
| Extras | A launcher menu, the option "Original game", a beginner difficulty, an assisted jump, speedrun, battle, versus, co-op and network modes, dynamic effects in the cinematics and an ambience of the worlds |

::: tip What is not done yet
Some texts of the intro and the credits are in English only.
:::
