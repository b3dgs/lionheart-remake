# 0008 Converted files

Context: most resources come from `original/` through converters (G02 to G04, in parallel); an edited converted file is lost at the next conversion (game.md rule 5).

Decision: module `convert`, never shipped, one converter per package, all registered in its command line. A converter writes its whole output, the same bytes
for the same input (tested); the command line then writes its list `gallery/<converter>.json` and removes the files of the former list it no longer writes.
`--check` converts into a temporary folder and lists each file that differs, is missing or is no longer converted. A converted file is never edited: change the
converter, or write an override `<name>-override.<ext>` next to it, which the game reads instead (`core.DataFiles.resolve`) and no converter writes.

Consequences: `all --check` runs in the tests of `convert`, so a hand edit of a converted file fails the build.
A file written by hand in a folder that a converter fills (an override, an actor type file, a data file of the game) has its entry in a hand-written
`provenance-override.json` beside the converted `provenance.json`; `scripts/check-assets.py` adds its entries to those of `provenance.json`, a name in both is a problem.
