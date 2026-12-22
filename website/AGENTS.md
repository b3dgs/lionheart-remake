# Writing the website (agents)

Read this file only for a website task. The website tells people about the game. It is not a contract:
[docs/](../docs/game.md) stays the source of truth, and the website follows it.

## Reader and tone

- The reader knows games, and Java for the remake pages, not this code.
- Short sentences, plain words, the second person ("you"). Tables rather than long paragraphs. No jokes that age.

## Layout

```text
website/
  .vitepress/config.mts      languages (read from the folders), base, search
  .vitepress/locales/*.json  interface labels of each language
  .vitepress/sidebar.mts     navigation built from the folders: never list pages by hand
  .vitepress/theme/          colours of the launcher menu (style.css) and the picture viewer (viewer.ts)
  src/index.md               home page
  src/NN-chapter/index.md    a chapter; src/NN-chapter/NN-page.md a page
  src/public/shots/          pictures, each with its entry in provenance.json
```

A translation is added as a folder and a file, and nothing to list: the languages are read from the folders.

- `src/<lang>/` (two letters) holds every page of the English site, at the same path and no other, with the same `Sources`
  comment, pictures, link targets, headings and table rows. Translate the texts, the titles and the alternative texts,
  never a code span, a path or a command. A link of the site written from its root starts with `/<lang>/`; anchors follow
  the translated headings.
- `.vitepress/locales/<lang>.json` holds the keys of `en.json`, its `nav` links starting with `/<lang>/`, and the name of
  the language in `label`, shown in the language menu.
- The names of the game (modes, difficulties, options) are those of `game/src/main/resources/strings/<lang>.json`.

English is the root: a change of an English page changes its translations in the same pull request.

## A page

- Front-matter: `title` and `description`. Then a comment `<!-- Sources: file, file -->` with the repository documents
  every fact of the page comes from. Do not write a fact that no document gives.
- Link pages with relative `.md` links. Write pictures as `<img src="/shots/<name>.png" alt="...">`, never as a
  Markdown image with an absolute path (scripts/check-docs.py follows those).

## The pages on the original: hard rules

- Write in your own words from the specs and formats. Never copy a line of the source of the original nor assembly.
- Never write a place of the private source: no range of line numbers, no source file name, no folder of the assembly,
  no offset of a program, no memory address. Name a hardware register by what it does.
- No routine or variable name of the original.

## Pictures

Few of them. Copy from `original/screens/` or `docs/pictures/`, lowercase hyphenated, with an entry (author, source,
licence, tools) in `src/public/shots/provenance.json`.

## External addresses

Only the repository of the game and the repository of LionEngine. The site offers no file.

## Before committing

```sh
python3 -I scripts/check-website.py
```

```sh
python3 -I scripts/check-docs.py
```

```sh
cd website && npm ci && npm run build && npm run test:smoke
```

The smoke test serves the built site and visits every page with Chromium. Set `PW_CHROMIUM_PATH` to use a Chromium that
is already installed. The workflow [website.yml](../.github/workflows/website.yml) checks and builds the site on a pull
request that changes it, and deploys it to GitHub Pages from main.
