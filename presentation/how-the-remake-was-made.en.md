---
marp: true
theme: lionheart
size: 16:9
paginate: true
lang: en
title: How the remake of Lionheart was made
description: How an Amiga game of 1993 was made, and how it was made again from its own rules
footer: The game
---

<!-- _class: lead -->
<!-- _paginate: false -->

![w:560 The first stage of the original](../website/src/public/shots/original-1-1.png)

# How the remake of Lionheart was made

An Amiga game of 1993, made again from its own rules

<!--
[0:00 - 25 s]
Hello. This talk is about one game, made twice. The first time in 1993, on an Amiga, by a small team at Thalion.
The second time in December 2026, in Java, for today's computers and phones.
I will show you how each of the two was made, and what went wrong on the way.
-->

---

# Lionheart, Thalion, 1993

| Author | Part |
|---|---|
| Erwin Kloibhofer | General programming |
| Michael Bittner | More programming, intro, extro, 3D scroller |
| Henk Nieborg | Graphics, animations |
| Erik Simon | Concept, game design, some colours |
| Matthias Steinwachs | Music, sound effects |
| Matthias Moerstedt | Sound routine patching |
| Jurie Horneman | Story writing |
| Dieter Rottermund | Cover illustration |

<!--
[0:25 - 1 min]
Lionheart was made by Thalion Software and published in 1993 for the Amiga. You play Valdyn, who crosses a swamp, a cave
of spiders, a tower, a volcano, then rides, flies on a dragon, and ends in a flying citadel.
These are the people who made it, as the game itself names them in its ending. Two names for the programming, one
for most of the graphics, one for the music. The ending also thanks seven people for testing and help.
Please keep this table in mind for the whole talk. Every picture, every level, every sound and every piece of music that
you will see or hear about is their work. What we made again is the program, and the program follows the rules they chose.
The remake shows these names too: five of them in the intro, and all of them in the credits.
-->

---

# What this talk covers

1. How the original was made: a few tricks of the machine
2. Why there is a new remake, after a first one
3. How the new one was made: **what worked, and what did not**
4. What it adds, and what is left to do

> The code is new. The rules of the game are not.

<!--
[1:25 - 40 s]
There are four parts. First, about six minutes on the original: the machine, and five tricks that I like.
Then a short part on the first remake, and on why we started again.
The longest part is the method: how you go from an old game to a new program that plays the same, and how you know that it does.
I will also show you two serious faults that we found late, because they taught us more than the rest.
And at the end, what the remake adds, and what is missing.
-->

---

<!-- footer: 1. How the original was made -->

# The machine: an Amiga 500

| What helps the program | What the game does with it |
|---|---|
| **The copper**, a small co-processor | Changes settings while the screen is being drawn |
| **The blitter**, a copier of graphics | Draws the tiles, the enemies and the objects |
| **Sprites**, laid over the picture | The hero, the waves, the moon, the hearts |
| **Four sound voices** | The music, and the effects inside it |

50 pictures per second. A layer of the picture has 8 or 16 colours, most often.

<!--
[2:05 - 45 s]
Lionheart ran on an Amiga 500. The screen shows fifty pictures per second, and a layer of the picture has eight colours or sixteen,
most often. That is not much for a sky, a swamp and its monsters.
But the program is not alone. A small co-processor, the copper, follows the drawing of the screen and changes settings
on the way, line after line. The blitter copies graphics. Sprites are laid over the picture without touching it. And the sound
has four voices. The next three tricks come from the copper.
-->

---

# One picture, five things laid over each other

<div class="shot">

![w:560 The first stage](../website/src/public/shots/original-1-1.png)

<svg width="560" height="416" viewBox="0 0 560 416">
<g font-size="25">
<rect x="0" y="0" width="560" height="72" fill="#1c2c3e" stroke="#88bbee"/><text x="20" y="45">The hero and the panel: sprites</text>
<rect x="0" y="86" width="560" height="72" fill="#332619" stroke="#bb7744"/><text x="20" y="131">Tiles, enemies, objects: first layer</text>
<rect x="0" y="172" width="560" height="72" fill="#332619" stroke="#bb7744"/><text x="20" y="217">Clouds, mountains, marsh: second layer</text>
<rect x="0" y="258" width="560" height="72" fill="#1c2c3e" stroke="#88bbee"/><text x="20" y="303">The moon: two sprites</text>
<rect x="0" y="344" width="560" height="72" fill="#3b1c30" stroke="#ffee99"/><text x="20" y="389">The sky: one single colour, number 0</text>
</g>
</svg>
</div>

<!--
[2:50 - 50 s]
Here is the first stage, and what it is made of, from the front to the back.
In front, the hero and the panel with the hearts: these are sprites. Then a first layer, with the tiles, the enemies and the
objects. Then a second layer, with the clouds, the mountains and the marsh. The moon is made of two sprites behind both layers.
And at the very back, the sky. Look at it: it goes from purple to pink. And yet, for the machine, it is one single colour, the
colour number zero, the one you see where nothing is drawn. We will see how in two slides.
-->

---

# What a stage is made of

<div class="shot">

![w:560 The first cave](../website/src/public/shots/original-2-1.png)

<div>

- A **map** of tiles of 16 x 16 pixels
- The **ground**, cell by cell: flat, or slopes of 30, 45 and 60 degrees
- The **objects**, and where each one waits
- The layers of the background
- The **lists of colours**, line by line
- The music, **with the sound effects**

</div>
</div>

<!--
[3:40 - 40 s]
A stage is a small set of files. A map of tiles, sixteen pixels by sixteen, three bytes for each cell. The longest map is
almost nine hundred tiles wide. The ground, with three kinds of slopes. The enemies and the objects, with their places.
The background. And then two things that are less usual: lists of colours, and a music that also holds the sound effects.
The harder difficulties have their own maps. Please remember that one, it comes back later.
-->

---

# Trick 1: colours by line

<div class="shot">

![w:560 A castle under a sky that fades from yellow to pink](../website/src/public/shots/original-3-2.png)

<div>

- The copper waits for a line, then writes **a new colour**
- Three lists: the sky, the tiles, the background
- One entry changes **one colour only**
- The list of the tiles follows the map: the shade belongs to the place

> The hero is made of sprites: he keeps his colours.

</div>
</div>

<!--
[4:20 - 1 min]
So, the sky. The copper waits for a line of the screen, writes a new value in the colour number zero, waits for the next line, and
so on. One colour for the machine, a full gradation for your eye.
The game does the same with the tiles and with the background, from two other lists. And here is the clever part: one entry of a list
changes one colour only. The list goes round the colours, one per line, and a colour stays until something changes it. So two
lines in a row are almost the same, and the shade is smooth, for very little work.
The list of the tiles follows the line of the map, not of the screen. The stone changes tone as you climb the
tower, wherever the camera is. An enemy that jumps changes colour. The hero does not: he is made of sprites, with other colours.
-->

---

# Trick 2: a floor in depth, from one flat picture

<div class="shot">

![w:560 A floor of lava seen in depth under red mountains](../website/src/public/shots/original-4-1.png)

<div>

One picture, 640 pixels wide, 96 lines high. **Each line scrolls by its own amount.**

| Line | Moves, for 1 pixel of the map |
|---|---|
| The farthest | 0.31 pixel |
| The nearest | 1.06 pixel |

> Your eye reads speed as depth.

</div>
</div>

<!--
[5:20 - 50 s]
The second trick is the floor, lava here, marsh in the first world. When you walk, it moves like a real plane going to the horizon.
You could think that there is a picture for each position, or some kind of 3D. There is neither.
There is one flat picture, ninety-six lines high. For each line, the copper sets how far it is scrolled. The farthest line moves by
a third of a pixel when the map moves by one pixel. The nearest one moves a little more than one. Between them, the speed grows by
the same amount at each line. The cost is one number per line, and no extra memory for the picture.
-->

---

# Trick 3: one picture out of two

<div class="wide">

![w:640 The hero half under water, in the remake](../docs/pictures/play-1-1/1-1-water-320x240-x3.png)

<div>

- 50 pictures per second: what is drawn **one time out of two** looks half there
- The waves: drawn, not drawn. The water looks clear
- The sky: two lists in turn. The eye sees **their mean**
- Under the surface, the lines slide by groups of 8

</div>
</div>

<!--
[6:10 - 50 s]
The third trick uses your eye. The screen shows fifty pictures per second. If you draw the waves in one picture and not in the
next, you see them half transparent. The machine did not mix anything, your eye did.
The same goes for the sky of five stages. There are two lists of colours, and they take turns. You see the mean of the two, a colour
that the machine cannot make by itself.
Under the surface, the lines are also pushed to the right, by groups of eight, and the push travels upwards: that is the wobble.
This picture is the remake. A modern screen does not run at fifty, so by default we draw the mean ourselves, without flicker.
-->

---

# Trick 4: the sound effects are notes

<div class="shot">

![w:560 The third stage of the swamp](../website/src/public/shots/original-1-3.png)

<div>

- No file of sounds: an effect is **a note**, played with an instrument of the music
- One voice out of four
- A priority, and a time during which the voice is kept

| Priority | Effect |
|---|---|
| 5 | The hero is hit |
| 2 | A potion |

</div>
</div>

<!--
[7:00 - 40 s]
The fourth trick is for the ears. There is no file of sound effects. An effect is a note, played with an instrument that sits
in the music of the stage. A table gives the instrument, the note and a priority. All the effects share one voice, the fourth.
When a hit comes, it takes the voice, then the music takes it back at its next note.
The music never stops, and the effects sound as part of the same world.
-->

---

# Trick 5: two steps for one picture

![w:1128 The flight on the dragon: the original on the left, the remake on the right](../website/src/public/shots/remake-6-1-side-by-side.png)

**25 pictures** per second, still **50 steps** of the game. On the left, the original.

<!--
[7:40 - 30 s]
The last one is a matter of counting. In the flight on the dragon, the game draws one picture, then waits for two refreshes of the screen.
So it runs the hero and the enemies twice for each picture.
You see twenty-five pictures per second, but the speeds and the timers do not change.
-->

---

<!-- footer: 2. Why a new remake -->

# A first remake: 2021 to 2023

| Version | Date | Release notes |
|---|---|---|
| 1.0.0 | 2021-06-30 | "Original game 99.9% cloned" |
| 1.1.0 | 2021-10-03 | 13 corrections |
| 1.2.0 | 2022-01-29 | 26 corrections |
| 1.3.0 | 2023-05-12 | 27 corrections |

"Tower Rotating length a little bit too short", "Geyzer default delay and height", "Lava FloaterCube hit force too low"

> A length, a delay, a force: compared with what?

<!--
[8:10 - 1 min]
There was already a remake. Its first version came out in June 2021, and its release note says: original game, ninety-nine point nine per
cent cloned. The three versions after it list sixty-six corrections. Some are ordinary bugs. But read the ones on the screen:
a chain a little too short, a delay, a height, a force too low. These are numbers of the original that were not right,
corrected one by one, release after release.
That remake works, and it added a lot. The weak point is elsewhere: its repository holds no document with the numbers of the original.
So when a length or a delay is corrected, nothing written tells whether the new value is the right one.
And without that, you cannot answer the simple question: how much is really the same?
-->

---

# The decision: the original is the reference

<svg width="1160" height="330" viewBox="0 0 1160 330">
<defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#ffee99"/></marker></defs>
<g stroke="#bb7744" stroke-width="2" fill="#332619">
<rect x="0" y="20" width="180" height="290"/><rect x="245" y="20" width="190" height="120"/><rect x="245" y="190" width="190" height="120"/><rect x="500" y="20" width="190" height="120"/><rect x="500" y="190" width="190" height="120"/><rect x="755" y="20" width="180" height="120"/><rect x="755" y="190" width="180" height="120"/>
</g>
<rect x="1000" y="20" width="160" height="290" fill="#1c2c3e" stroke="#88bbee" stroke-width="2"/>
<g stroke="#ffee99" stroke-width="3" marker-end="url(#arrow)">
<path d="M182 80H241"/><path d="M182 250H241"/><path d="M437 80H496"/><path d="M437 250H496"/><path d="M692 80H751"/><path d="M692 250H751"/><path d="M937 80H996"/><path d="M937 250H996"/>
</g>
<g font-size="25" text-anchor="middle">
<text x="90" y="157">The game</text><text x="90" y="189">of 1993</text>
<text x="340" y="74">Analysis,</text><text x="340" y="106">private</text>
<text x="595" y="74">Specs:</text><text x="595" y="106">the rules</text>
<text x="845" y="74">Code</text><text x="845" y="106">and tests</text>
<text x="340" y="244">Decoded</text><text x="340" y="276">files</text>
<text x="595" y="244">Converters</text><text x="595" y="276">in Java</text>
<text x="845" y="244">Plain files:</text><text x="845" y="276">levels, art</text>
<text x="1080" y="157">The</text><text x="1080" y="189">remake</text>
</g>
</svg>

- 17 December 2026: start again from an empty project
- The first remake is **never** a reference for the code
- Same gameplay, picture as close as possible, not bit-perfect

<!--
[9:10 - 1 min 15]
So on the 17th of December 2026, the project started again from an empty project, with one decision: the reference is the original
game, and only the original game. The old remake stays on its own branch, and its code is never a reference.
From it we take only what the original does not have, such as the translations, and there is a list of what was taken.
This drawing is the whole method. There are two paths. At the top, the behaviour: the original is analysed, the rules
are written down in words and numbers, and the code and the tests are written from these words. At the bottom, the material: the
decoded files of the original go through converters, which write plain files that the game reads.
Both paths meet in the remake. And note the last line: the goal is the same gameplay and a picture as close as possible. It is not bit-perfect,
nobody asked for that. The game I show now was written between that day and the 22nd of December.
-->

---

<!-- footer: 3. How the remake was made -->

# First, write down what the original does

<div class="cols">
<div>

- **14 documents** on the behaviour, others on the file formats
- Rules, numbers, order, edge cases
- The bugs as they are, not repaired
- "Not established": nobody knows, and **the document says so**

> A document you can test against.

</div>
<div>

**The jump, from the document on the hero**

| "Up" is held | Highest point |
|---|---|
| 1 step | 20.3 pixels |
| 5 steps | 38.4 pixels |
| 12 steps | 60.8 pixels |
| 23 steps, or more | 70.3 pixels |

A step is 1/50 second.

</div>
</div>

<!--
[10:25 - 1 min 05]
First step of the method: before any code, write down what the original does. There are fourteen documents on the behaviour: the hero,
his fight, the collisions, the camera, the bosses, the sound, the intro. Others describe the file formats.
They hold rules, numbers, the order of things, and the edge cases. Here is a small piece: the jump. You hold up for one step, the hero
rises by twenty pixels. You hold it for twenty-three steps or more, he rises by seventy, and never higher. With a table like this,
nobody needs to feel whether the jump is right. You can check it.
Two rules of writing matter. The bugs of the original are described as they are; what we do with them is decided somewhere
else. And when the analysis did not find the answer, the document says "not established". That is worth a lot: the reader knows that he must choose,
and that he must say so.
-->

---

# A line that is not crossed

<div class="cols">
<div>

## Private

- The analysis of the program
- Its listings, and any place in them

</div>
<div>

## Public

- The rules, **in our own words**
- The numbers of the game
- The decoded files, with their authors

</div>
</div>

- The code is written from the documents, **never from the program of 1993**
- The review found **105 places** where a comment still pointed to the private source: removed

<!--
[11:30 - 45 s]
There is a line that we do not cross. The analysis of the original program stays in a private repository. What comes out of it is
generated as documents: our own words, no line of the original source.
The person, or the agent, who writes the code reads the documents and nothing else.
Did we respect it perfectly? No. The documents carry references to the private listings, and some were copied into comments
of our code: not code, only places. The review counted one hundred and five of them, and removed them. For the website and for this talk,
a script now refuses them.
-->

---

# The files are converted, never touched

- Levels, pictures, colours, sounds, texts: **about 1,100 files** written by converters
- Same input, same bytes: a check can compare

```text
java -jar convert/target/lionheart-remake-convert.jar all --check
```

- A file changed by hand **fails the build**
- A wrong file? Correct the converter, or write an override beside it

> A correction made once is made for every stage.

<!--
[12:15 - 55 s]
Second path: the material. The remake does not read the files of the Amiga. Converters read them and write plain files: levels, pictures,
lists of colours, sounds, texts. On the 22nd of December that made about eleven hundred files, and each new world adds some.
One rule holds all this together: a converted file is never edited by hand. The converter always writes the same bytes, so the build converts again
and compares. If somebody moved one tile by hand, the build fails.
It looks strict, but think of the other way. You correct a file by hand, two days later somebody runs the converter for another
reason, and your correction is gone, in silence. Here, if something must differ, it is written in a separate file, next to the other, and everybody can see it.
-->

---

# The engine: LionEngine 11

- The remake is built on **one exact revision** of the engine
- It comes with an **agent pack**: tasks, examples, signatures of that revision
- What is missing goes **to the engine first**, never hidden in the game

| Asked by the game | Now in the engine |
|---|---|
| Draw the objects in the level editor | Yes, issue #1397 |
| A menu sharper than the play | Yes, issue #1399 |
| The music at the rate of the Amiga | Yes, issue #1401 |

<!--
[13:10 - 1 min]
The remake runs on LionEngine, version 11, a Java engine for 2D games. The two projects live side by side, so there is a rule for the border
between them.
The game names one exact revision of the engine, and moves to another one on purpose, never by surprise. With each revision comes what we call the agent pack:
the list of tasks, the examples and the signatures. If something is not in it, it does not exist, and nobody has to guess.
And when the game needs something that the engine does not have, the game does not work around it. It opens an issue with a reproducer. For instance the
music of the original does not run at fifty ticks per second, but at forty-nine and a half. The engine could not play at such a rate. Now it can, and the next game has it for free.
-->

---

# A few rules of the code

| Rule | Why |
|---|---|
| 50 steps per second for the game, any rate for the drawing | The timing of 1993, smooth on a modern screen |
| No name of a world in the code | **A world is a folder** |
| No global hero | Several players later |
| Chance comes from a seed | Same inputs, same play |
| One class converts the units | Pixels there, metres here |

> The fourth one makes everything else testable.

<!--
[14:10 - 1 min 05]
The code has few rules, but they are strict. The game advances by fifty steps per second, as in 1993. The drawing runs at the rate of your
screen and only fills in between two steps. So the timing is the one of the Amiga, and it is smooth at a hundred and forty-four hertz.
No name of a world in the code. A world is a folder of files: its look, its enemies, its special rules. To add a world, you add
a folder. I must be honest: the review still found eight places where the code asked "is this world six?". They are gone.
No global hero, because we want several players one day.
And chance comes from a seed. That one looks like a detail, and it carries the rest: with the same inputs, you get exactly the same play, every time,
on every machine. So a play can be recorded, and it can be a test.
-->

---

# One rule, one test, no window

| In the original | In the remake | Its test |
|---|---|---|
| "Up" held 12 steps: 60.8 pixels | The same | Jumps, measures |
| 100 crystals are lost when 8 hearts are reached | An extra life | Picks up the last crystal |
| Damaging ground hurts 16 pixels too early | 4 at most | Falls on it |

- **More than 1,300 tests** on 22 December 2026, 93 % of the code covered
- Bugs of the original: **13 fixed, 4 kept**, each by a decision

<!--
[15:15 - 45 s]
Now the tests. Each rule has one that runs without a window, with the numbers of the documents. The test holds "up" for twelve steps and measures
the height. There are more than thirteen hundred of them.
The bugs of the original have a table of their own. Thirteen are fixed, like the hundred crystals that you lost when you already had eight hearts. Four are
kept, because they are part of the game: a broken tile stays broken when you die, for instance. Each one was a decision, and it is written.
-->

---

# Playtests: a search plays the real hero

<div class="shot">

![w:560 The boss of the fourth world](../docs/pictures/4-e/boss-stand.png)

<div>

- Press keys for **12 steps**, look, keep the best tries, go on
- A lost life ends a try
- Where it fails: guided by **a recording of the original**, played on an emulator
- The route is saved, and **played again at each build**
- 17 routes: the 14 stages and three boss parts

</div>
</div>

<!--
[16:00 - 1 min 25]
But a thousand small tests do not tell you that a stage can be finished. For that, somebody must play it. So we wrote a search that plays.
It starts at the beginning of the stage, with the real hero, the real enemies, no window. It tries twelve ways to hold the keys, for twelve steps, about a
quarter of a second. It keeps the best tries, those that come nearer to the next checkpoint, and it goes on from there. A try that loses a life is
thrown away.
Alone, it goes far, and then it gets stuck: it does not understand that it must wait for a platform, or accept the loss of a heart. So I recorded myself playing
the original in an emulator, and the search used my route as a guide. The boss you see here is beaten by such a route.
The result is a list of key presses. The build plays it again each time: seventeen routes, for the fourteen stages and three boss parts. If somebody
changes the jump by one pixel, one of them falls in a hole, and we know it the same day.
-->

---

# The whole story, from the menu to the ending

| Test | What it does | Difficulties |
|---|---|---|
| **The walk** | Every screen in order. The hero is put at the exit, each boss is struck until it falls | All four |
| **The play** | The recorded routes, one after the other, lives and hearts carried along | Normal |

- The play: **127,078 steps, 42 minutes** of game, no life lost, in **less than a minute**
- The secret stage and both endings included

<!--
[17:25 - 50 s]
Then we chained everything. Two tests go through the whole story with the real screens: the menu, the introduction, the loading pictures, the stages, the ending.
The first one walks. It does not play the stages: it puts the hero at the exit, and it checks the order, the lives, the saves, the endings, in the four difficulties.
The second one plays. The recorded routes follow each other, with the hearts and the lives carried from one stage to the next. That is about forty-two minutes of game, and the machine needs
less than a minute.
Notice the last column. The hard levels are walked, not played to their end. It is a known gap.
-->

---

# Compared with the original, picture by picture

<div class="full">

![w:1280 The hero meets his dragon in the intro: the original on the left, the remake on the right](../docs/pictures/intro/frame-05075-side-by-side.png)

</div>

- **12 stage starts**: at most 0.5 % of the pixels may differ, tested
- **52 frames** of the intro compared, on the same points of the music

<!--
[18:15 - 50 s]
And the picture? On the left the original, on the right the remake, at the same moment of the introduction. If you see no difference, good: that is
the point.
For twelve stages, a test draws the first screen and compares it, pixel by pixel, with the screen rebuilt from the original data. It allows a difference
of half a per cent. For the introduction, fifty-two frames were compared, and the scenes change on the same points of the music. The enemies cannot be compared like this:
for them we used the numbers of the documents, the recordings, and our eyes.
-->

---

# The work, cut in batches

```text
R4: the actors aim at the feet of the hero
Model: Opus. Effort: high. Depends on: R3.
Files you may edit: actor/, their tests, playtests/, docs/levels.md
Acceptance: a test per caller family with a hero of 48 pixels;
            every playtest ends its stage.
```

- One batch, **one agent**, one copy of the repository
- Two batches at once never share a file
- The memory is **the repository**, not a conversation
- A choice nobody made is written as **"to be defined"**

<!--
[19:05 - 1 min 15]
Who wrote the code? Agents did, and I want to show you how, because the speed comes from there. The work is cut in batches. This is a real one, shortened.
It says what to do, which model does it, which files it may touch, and how we know that it is finished.
One agent takes one batch, in its own copy of the repository. Several can work at the same time, as long as they do not share a file, and a script
checks that before the start. The first foundation, levels, pictures, music, texts, was built this way in half a day.
An agent forgets everything when its session ends. So nothing important stays in a conversation: the rules, the state of each batch and the open questions are files
in the repository.
And the last line is the most useful. An agent will always find an answer, even when nobody has decided. So it must take the simplest one, and write
it down as "to be defined". I read this list, and I decide.
-->

---

# What each change must pass

<div class="cols">
<div>

## Short build, every change

- Compiles, desktop and Android
- Style of the code
- All the tests, playtests included
- Converted files compared
- Quality analysis

</div>
<div>

## Long build, each day of change

- Windows and Linux, two versions of Java
- The game in a real window
- An Android emulator
- The packages to download

</div>
</div>

> All green: an agent's change merges by itself. Any other waits for me.

<!--
[20:20 - 40 s]
Each change goes through the same door. A short build, on one system: it compiles, the style is checked, all the tests run, the converted
files are compared, and an analysis looks at the quality. A long build adds Windows, a real window, an Android emulator, and makes the packages. It runs
once a day when something changed, or when a change touches the platforms.
And then, if everything is green, the change of an agent merges by itself. I do not press a button any more. A change from anyone else
never merges alone: it waits for me.
-->

---

# The owner plays, and judges

<div class="shot">

![w:560 The first boss over the water, which the original leaves out](../docs/pictures/1-e/boss-trunk.png)

<div>

What playing the first stage gave:

- Picking up a crystal **made no sound**
- 23 effects at a wrong pitch
- "Explosions have 3 variants." **The original has 4**

What only a person decides:

- The first boss keeps its water, which the original removes

</div>
</div>

<!--
[21:00 - 1 min 10]
Then comes the part that no machine does. I am the owner of the project, so I play.
On the 19th of December I played the first stage. I picked up a crystal: no sound. The crystals do not have a recorded sound but a small synthetic
wave, and we had left it silent. No test had asked for it. Twenty-three other effects had a wrong pitch.
It also works the other way round. I said: an explosion has three variants, I remember it well. We looked in the documents: there are four. My memory was wrong, and
the reference was right. That is exactly why you want one.
And some things are not right or wrong, they are choices. When the first boss comes, the original removes the water. We believe that it was to save time for the machine.
The remake has the time, so the water stays, as you can see here. That is a difference with the original, on purpose, and it is written as such.
-->

---

# The integrated review: read everything again

<div class="cols">
<div>

## Three questions

1. Is each requirement **in the code, and tested**?
2. Does the code follow its own rules?
3. Can the story be played from start to end?

</div>
<div>

## 81 points checked, before the fixes

| State | Points |
|---|---|
| Done | 41 |
| Partial | 34 |
| Missing, or unsure | 6 |

</div>
</div>

> A sentence in a document is never a proof.

<!--
[22:10 - 50 s]
When all the stages were there, and all the builds were green, we stopped and read the whole game again. It is what we call the integrated review.
For each thing that had been asked, there was one question: show me the code, and show me the test. A sentence in our own documents did not count as a proof.
Here is the result, before the fixes. Eighty-one points, forty-one done. So half of the points were not fully done, or not proven, in a project where
everything was green. Some were planned for later, but some were real faults. I will show you two.
-->

---

# Fault 1: the hard levels were not played

| What existed | State |
|---|---|
| The hard maps, converted | Correct |
| The file that lists the differences | Correct, and tested |
| **A reader of this file in the game** | **Nobody had written it** |

- In **6 stages**, "Hard" played the normal level
- In stage 1-2 alone: **352 cells and 30 objects** lost
- A test called "hard" passed: it was playing the normal level too

> Each batch was done. The gap was between two batches.

<!--
[23:00 - 55 s]
Do you remember that the harder difficulties have their own maps? For five stages, the converter writes a complete hard level. For six others, the two maps are so
close that it writes only the differences.
The converter was correct. The file was correct, a test checked it. And nothing in the game read it. So in six stages, if you chose Hard, you played the normal level, with fewer enemies
than you should have, and no message at all.
Worse, there was a test with the word "hard" in its name, and it passed. It was loading the normal level too.
Each batch had done its part. Nobody owned the space between two of them. Now a test walks the story in the four difficulties, and checks which level is really there.
-->

---

# Fault 2: everyone aimed 24 pixels too high

<div class="cols">
<svg width="560" height="410" viewBox="0 0 560 410">
<defs><marker id="blue" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#88bbee"/></marker><marker id="gold" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto"><path d="M0 0L10 5L0 10z" fill="#ffee99"/></marker></defs>
<path d="M0 370H560" stroke="#bb7744" stroke-width="4"/>
<rect x="370" y="40" width="130" height="328" fill="#332619" stroke="#f2ece0" stroke-width="2"/>
<rect x="20" y="180" width="70" height="50" fill="#bb7744"/>
<path d="M95 205H362" stroke="#88bbee" stroke-width="4" stroke-dasharray="12 8" marker-end="url(#blue)"/>
<path d="M95 215L362 362" stroke="#ffee99" stroke-width="4" marker-end="url(#gold)"/>
<path d="M370 204H500" stroke="#88bbee" stroke-width="2"/>
<g font-size="24"><text x="435" y="130" text-anchor="middle">The hero</text><text x="435" y="160" text-anchor="middle">48 pixels</text><text x="118" y="188">before: his middle</text><text x="96" y="346">after: his feet</text><text x="55" y="168" text-anchor="middle">shot</text></g>
</svg>
<div>

- In the documents, the place of the hero is **the line of his feet**
- In our code, it was the middle of his body
- The comment said "his feet"
- The hero of the tests **had no size**: feet and middle at the same place

**12 of the 17 routes** had to be searched again

</div>
</div>

<!--
[23:55 - 1 min 05]
The second one is my favourite. In the original, when a cannon aims at the hero, it uses the line of his feet. In our code, the position of the hero is the
middle of his body, twenty-four pixels higher. Ten groups of enemies took this position. So all their shots, all their distances, were
twenty-four pixels too high.
Why did no test see it? Because the hero of the tests was a simple point, without a size. His feet and his middle were at the same place. So every test
passed, with the right number, for the wrong reason. The comment above the function even said "the line of his feet".
The correction sits in one place. But it changed the game: the shots no longer went where they used to. Twelve of the seventeen recorded routes
no longer reached their end, and had to be searched again. It was a good sign, in a way: the routes do notice when the game changes.
-->

---

# What these faults have in common

| Written and tested, but... | In the game |
|---|---|
| The sparks of the laser | Nothing created them |
| "No harm after a victory" | Lava and water still killed |
| Checkpoints of the flight | 8 of 15 did not count |
| "A continue keeps the stage" | The stage was loaded again |

> A part that passes its test is not yet a part of the game.

**What we changed:** tests that start from the menu, and a review that asks for proofs

<!--
[25:00 - 50 s]
There were others. The sparks of the laser were written, tested, and nothing in the game created them. After a victory over a boss the hero is protected; but only against
the enemies: he could still die in the lava. In the flight, eight checkpoints out of fifteen never counted.
They are all the same fault. A piece is right, its test is right, and the piece is not connected, or not in the way the real game uses it.
So if you keep one thing from this talk: agents, and people, are very good at finishing the piece you gave them. Somebody must own the whole. Test from the menu,
and ask for proofs.
-->

---

<!-- footer: 4. What it adds, what is left -->

# What the remake adds

<div class="cols">
<div>

- **Three views**: original, 4:3 and wide
- A launcher menu, **six languages**
- A beginner difficulty, an assisted jump
- A training level, a race against the clock
- Light, dust and wind in the intro, as an option

</div>
<div class="smooth">

![w:560 The launcher menu](../docs/pictures/launcher/home.png)

</div>
</div>

Each addition has its own document, **apart from the rules of the original**.

<!--
[25:50 - 45 s]
The last part: what the remake adds where the original does nothing. You can play in the size of the Amiga, 280 pixels by 208, or as wide as your screen. There is a launcher menu with all the options,
in six languages. There is a beginner difficulty, a training level, and a mode against the clock.
The introduction can have moving light, dust and wind. It is off by default.
All this is described apart from the rules of the original. So you always know which game a rule comes from, the one of 1993 or ours.
-->

---

# Random levels, with a proof

<div class="crop">

![w:1600 Four of the blocks cut from the swamp](../docs/pictures/random/blocks.png)

</div>

- **27 blocks** cut from the swamp, 10 to 14 per level, chosen by a number
- One route per block, found by the search with the real hero
- **1,000 levels played to the end**, no heart lost, in 28 seconds

<!--
[26:35 - 45 s]
There are also random levels. We cut twenty-seven blocks from the maps of the swamp, and a number chooses ten to fourteen of them. The same number always gives the same level.
The hard question with random levels is: can it be finished? Here we do not hope, we play. The search found one route for each block. Put the blocks together, put the
routes together, and the real hero runs the level. We did it for the first thousand numbers: all of them reach the exit, without losing one heart, in twenty-eight seconds.
-->

---

# An editor and a website

<div class="wide">

![w:640 A new short stage at dusk](../docs/pictures/brush/dusk-start.png)

<div>

- An editor for the levels and the themes; the picture is **a new stage** made with it
- Its brush learns the ground from the maps: every cell filled on a map it knows, **17 to 27 % left empty** on a new one
- A website: the game, how to mod it, how the original works

</div>
</div>

<!--
[27:20 - 30 s]
There is an editor, to change the levels or to make new ones. This stage at dusk was made with it. Its brush learns from the original maps, and it is not perfect: on a map it does not know,
it leaves about a fifth of the cells to be filled by hand.
And there is a website, in six languages, which tells the tricks of the original with more details.
-->

---

# What is left

| Not there yet, on 22 December 2026 | |
|---|---|
| Hard levels | Walked, not played to their end by a route |
| Gamepad on a computer | Works on Android only |
| A saved story | Written, but no screen resumes it |
| Underworld, a world of the first remake | Built, three stages and its boss; not played by a person yet |
| Several players, network | Questions answered, not built |

Version 2.0.0 is a **release candidate**: the release waits for a person who plays it whole.

<!--
[27:50 - 35 s]
What is missing? The hard levels have no recorded route. There is no gamepad on a computer. The progress is saved, but no screen lets you resume it. One world of the first remake
is built, with its boss, but nobody has played it yet; the modes for several players are described and not built.
The version is a release candidate. All the builds are green, and you know now what that is worth. So the release waits until I have played the whole
game.
-->

---

<!-- _class: lead -->
<!-- _paginate: false -->

![w:280 The hero on his dragon, facing the metal dragon](../docs/pictures/6-e/dragon.png)

# Thank you

| | |
|---|---|
| The game and its documents | [github.com/b3dgs/lionheart-remake](https://github.com/b3dgs/lionheart-remake) |
| The website | [b3dgs.github.io/lionheart-remake](https://b3dgs.github.io/lionheart-remake/) |
| The engine | [github.com/b3dgs/lionengine](https://github.com/b3dgs/lionengine) |

<!--
[28:25 - 15 s]
Everything I showed is public: the game, its documents, the website and the engine. Thank you to the team of Thalion, and thank you for listening.
I am happy to take your questions.
-->
