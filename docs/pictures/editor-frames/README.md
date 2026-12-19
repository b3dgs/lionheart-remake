# Objects drawn with their frame in the editor (G14b)

The level view of the editor window (`java -jar editor/target/lionheart-remake-editor.jar game/src/main/resources`), toggle `Game` on,
grid off, the file tree and the problems hidden, at 1280 x 800 under xvfb, cut to the view (720 x 650). Before: origin/main at the
engine `f8918944`; after: G14b at the engine `2b631cee`, the same place of each level.

| File | What to look at |
|---|---|
| `before-1-1.png` | 1-1, around column 236: the records of the pickups, the hole jumper and the platforms as data only (area, start, name, link) |
| `after-1-1.png` | The same records with the default frame of their type under the data: pickups, hole jumper, platforms |
| `before-3-1.png` | 3-1, columns 19 to 39 at the bottom of the level: the records kept there (chain links, explosions, barrier, sinking platform) as data only |
| `after-3-1.png` | The same records with their frames; the generator at the top right with its frame |
| `before-1-e.png` | 1-e, the egg under the boss as data only |
| `after-1-e.png` | The egg with its frame under its data |
