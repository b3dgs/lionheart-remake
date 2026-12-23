# Presentation: how the remake of Lionheart was made

A talk of about 29 minutes (34 slides) for developers and for people who knew the Amiga: how the original was made in 1993,
why there is a new remake, how it was made, with what worked and what did not, what it adds and what is left.

| File | Language |
|---|---|
| [`how-the-remake-was-made.en.md`](how-the-remake-was-made.en.md) | English |
| [`how-the-remake-was-made.fr.md`](how-the-remake-was-made.fr.md) | French, translated from the English file, slide for slide |

English is the reference, and a change is made in both files: the same slides in the same order, the same pictures, the same
times in the notes. One picture has a version per language: the launcher menu (`home.png`, `home-fr.png`). French is the only other language of this folder (owner, 2026-12-22).
The technical words kept in English are those of [`website/AGENTS.md`](../website/AGENTS.md), "Words of a translation".

The decks are a summary for an audience, not a contract: [`docs/`](../docs/game.md) wins when they differ. The numbers that
change are those of 2026-12-22, and the slide says so.

| Part | Minutes |
|---|---|
| The game and the plan of the talk | 2 |
| 1. How the original was made | 6 |
| 2. Why a new remake | 2 |
| 3. How the remake was made | 15 and a half |
| 4. What it adds, what is left | 3 |

## To confirm before the talk

- **The first remake** (slide 12). The deck says what its release notes show, corrections of lengths, delays and forces release
  after release, and what follows: its repository holds nothing written to compare them with. How it was made is not written
  anywhere: only its author can say more.
- **The first person.** The notes speak as the owner ("I play", "I recorded myself playing the original"). Another speaker changes them.
- **The figures with a date**, those of 2026-12-22: the tests (more than 1,300: 1,338 run by the build of main, 1,358 with the random
  levels), the coverage (93 %, measured by the review), the converted files (about 1,100: the check reads 1,091), and the table of
  the slide "What is left", which changes as batches land (Underworld is built since 2026-12-22, not played yet).

## Rules of the content

- Every fact and every number comes from a document of the repository, or from a count that a command gives.
- The slides on the original follow the hard rules of [`website/AGENTS.md`](../website/AGENTS.md): our own words, no line and no
  place of the private source. `python3 -I scripts/check-website.py` reads the decks for the places.
- The words of the game (modes, difficulties, options) are those of its strings files.

## Format

Each file is a [Marp](https://marp.app/) deck: plain Markdown, slides separated by `---`. The speaker notes are in HTML comments,
one per slide: the first line gives the time at which the slide begins and its length, the rest is what is said. The pictures are
those of the [website](../website/src/public/shots/provenance.json) and of `docs/pictures/`, by relative path. The two drawings
are SVG written in the slide.

## Template

The look is the theme [`theme/lionheart.css`](theme/lionheart.css), in the colours of the launcher menu: black ground, gold titles,
large text. The title of a slide is one line in the band at the top; the name of the part is at the bottom left
(`<!-- footer: ... -->`); a slide with `<!-- _class: lead -->` is a title or closing slide.

A new deck starts from [`theme/template.md`](theme/template.md), which shows each layout: copy it into this folder and change the
`../../` of its picture paths to `../`. Pictures are drawn with square pixels: give them a whole multiple of their size. To preview
in "Marp for VS Code", add `presentation/theme/lionheart.css` to the setting `markdown.marp.themes` and allow HTML.

## Export

The workflow [`presentation`](../.github/workflows/presentation.yml) exports every deck to PDF and HTML and uploads them as the
artifact `presentation` of its run (kept 30 days): on a pull request or a push to `main` that changes this folder, after the merge
of an agent pull request that does, or by hand. Extract the artifact whole: the HTML files read their pictures from the folders
beside `presentation/`. Nothing is deployed, and the exported files are not committed.

The same export on a machine, with Node.js and Chrome or Chromium (`CHROME_PATH` names one that is not found by itself), from
the root of the repository:

```bash
presentation/export.sh <output-folder>
```

The PDF holds the notes as annotations. In the HTML file, press P for the presenter view with the notes. To look at the slides
as pictures after a change, from this folder (the version of the Marp CLI is the one pinned in the script):

```bash
npx @marp-team/marp-cli@4.5.1 --no-stdin how-the-remake-was-made.fr.md --theme-set theme --html --allow-local-files --images png -o <output-folder>/fr.png
```

French is longer than English: look at its slides first.
